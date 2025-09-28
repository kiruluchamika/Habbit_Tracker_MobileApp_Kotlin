package com.example.habbittrackerapp.hydration

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.habbittrackerapp.MainActivity
import com.example.habbittrackerapp.R
import com.example.habbittrackerapp.data.DrinkEntry
import com.example.habbittrackerapp.data.HydrationState
import com.example.habbittrackerapp.data.HydrationStore
import kotlin.math.max

class HydrationReceiver : BroadcastReceiver() {

    companion object {
        const val CHANNEL_ID = "hydration_reminders"
        private const val NOTI_ID = 2011
    }

    override fun onReceive(context: Context, intent: Intent) {
        createChannel(context)

        when (intent.action) {
            HydrationScheduler.ACTION_REMINDER -> {
                // show notification with actions
                showReminder(context)
                // schedule next based on user interval (quiet hours & adaptive tweak in showReminder)
            }
            HydrationScheduler.ACTION_DRANK_250 -> {
                val store = HydrationStore(context)
                val state = store.ensureToday(store.load())
                state.drankTodayMl += 250
                state.entries.add(0, DrinkEntry(System.currentTimeMillis(), 250))
                store.save(state)
                // schedule next for normal interval from now
                scheduleByIntervalRespectingQuietHours(context, state)
            }
            HydrationScheduler.ACTION_SNOOZE_10 -> {
                val trigger = System.currentTimeMillis() + 10 * 60 * 1000L
                HydrationScheduler.scheduleNext(context, trigger)
                // keep state.nextAlarmAt mainly for UI; we won’t persist here for brevity
            }
        }
    }

    private fun showReminder(context: Context) {
        val store = HydrationStore(context)
        val state = store.ensureToday(store.load())
        store.save(state) // persist potential rollover

        val openAppPI = PendingIntent.getActivity(
            context, 2001,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0)
        )

        val drankPI = PendingIntent.getBroadcast(
            context, 2002,
            Intent(context, HydrationReceiver::class.java).setAction(HydrationScheduler.ACTION_DRANK_250),
            PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0)
        )
        val snoozePI = PendingIntent.getBroadcast(
            context, 2003,
            Intent(context, HydrationReceiver::class.java).setAction(HydrationScheduler.ACTION_SNOOZE_10),
            PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0)
        )

        val text = "Time to drink water 💧  (${state.drankTodayMl}/${state.goalMl} ml)"
        val noti = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_water)  // your blue drop
            .setContentTitle("Hydration reminder")
            .setContentText(text)
            .setContentIntent(openAppPI)
            .setAutoCancel(true)
            .addAction(0, "I drank 250 ml", drankPI)
            .addAction(0, "Snooze 10 min", snoozePI)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        NotificationManagerCompat.from(context).notify(NOTI_ID, noti)

        // schedule next (adaptive + quiet hours)
        scheduleByIntervalRespectingQuietHours(context, state)
    }

    private fun scheduleByIntervalRespectingQuietHours(context: Context, state: HydrationState) {
        // Quiet hours: 22:00 - 07:00 (simple demo)
        val now = System.currentTimeMillis()
        val cal = java.util.Calendar.getInstance()
        cal.timeInMillis = now
        val hour = cal.get(java.util.Calendar.HOUR_OF_DAY)
        var nextDelay = state.intervalMin * 60 * 1000L

        // Adaptive interval (simple rule): if <40% after 2 PM, shorten to 40 min next time.
        val pct = if (state.goalMl == 0) 0f else state.drankTodayMl.toFloat() / state.goalMl
        if (hour >= 14 && pct < 0.4f) nextDelay = max(nextDelay, 40 * 60 * 1000L) // shorter but not shorter than 40 min

        var trigger = now + nextDelay

        // Quiet hours shift
        val quietStart = timeTodayMillis(22, 0)
        val quietEnd = timeTodayMillis(7, 0) + 24 * 60 * 60 * 1000L  // next day 07:00
        if (now in quietStart..quietEnd) {
            // inside quiet hours → move to 07:00 today or tomorrow
            trigger = timeTodayMillis(7, 0)
            if (trigger <= now) trigger += 24 * 60 * 60 * 1000L
        } else if (trigger in quietStart..quietEnd) {
            trigger = timeTodayMillis(7, 0) + 24 * 60 * 60 * 1000L // next morning
        }

        HydrationScheduler.scheduleNext(context, trigger)
    }

    private fun timeTodayMillis(h: Int, m: Int): Long {
        val c = java.util.Calendar.getInstance()
        c.set(java.util.Calendar.HOUR_OF_DAY, h)
        c.set(java.util.Calendar.MINUTE, m)
        c.set(java.util.Calendar.SECOND, 0)
        c.set(java.util.Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    private fun createChannel(ctx: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(CHANNEL_ID, "Hydration reminders",
                        NotificationManager.IMPORTANCE_DEFAULT).apply {
                        description = "Reminds you to drink water"
                        enableVibration(true)
                        lightColor = Color.CYAN
                    }
                )
            }
        }
    }
}
