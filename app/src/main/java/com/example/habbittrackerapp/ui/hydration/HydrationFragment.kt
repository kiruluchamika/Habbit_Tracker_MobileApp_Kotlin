package com.example.habbittrackerapp.hydration

import android.Manifest
import android.app.AlertDialog
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.*
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.habbittrackerapp.R
import com.example.habbittrackerapp.data.DrinkEntry
import com.example.habbittrackerapp.data.HydrationState
import com.example.habbittrackerapp.data.HydrationStore
import com.google.android.material.progressindicator.CircularProgressIndicator
import com.google.android.material.snackbar.Snackbar
import java.text.SimpleDateFormat
import java.util.*

class HydrationFragment : Fragment(R.layout.fragment_hydration) {

    private lateinit var store: HydrationStore
    private lateinit var state: HydrationState

    private lateinit var ring: CircularProgressIndicator
    private lateinit var tvTotal: TextView
    private lateinit var tvPace: TextView
    private lateinit var tvStreak: TextView
    private lateinit var tvDate: TextView
    private lateinit var rowPresets: LinearLayout
    private lateinit var btnBottle: Button

    private lateinit var cbReminders: CheckBox
    private lateinit var tvReminderInfo: TextView
    private lateinit var btnSnooze: Button

    private lateinit var empty: TextView
    private lateinit var rv: RecyclerView
    private lateinit var adapter: LogAdapter

    private val timeFmt = SimpleDateFormat("h:mm a", Locale.getDefault())

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        store = HydrationStore(requireContext())
        state = store.ensureToday(store.load()); store.save(state)

        ring = view.findViewById(R.id.ring)
        tvTotal = view.findViewById(R.id.tvTotal)
        tvPace = view.findViewById(R.id.tvPace)
        tvStreak = view.findViewById(R.id.tvStreak)
        tvDate = view.findViewById(R.id.tvDate)
        rowPresets = view.findViewById(R.id.rowPresets)
        btnBottle = view.findViewById(R.id.btnBottle)
        cbReminders = view.findViewById(R.id.cbReminders)
        tvReminderInfo = view.findViewById(R.id.tvReminderInfo)
        btnSnooze = view.findViewById(R.id.btnSnooze)
        empty = view.findViewById(R.id.empty)
        rv = view.findViewById(R.id.rvLog)

        tvDate.text = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date())

        rv.layoutManager = LinearLayoutManager(requireContext())
        adapter = LogAdapter(
            onEdit = { editEntry(it) },
            onDelete = { deleteEntry(it) }
        )
        rv.adapter = adapter

        buildPresets()
        btnBottle.setOnClickListener { addAmount(state.bottleSize) }

        cbReminders.isChecked = state.reminderEnabled
        cbReminders.setOnCheckedChangeListener { _, checked ->
            state.reminderEnabled = checked
            store.save(state)
            if (checked) ensureNotificationPermissionThenSchedule()
            else HydrationScheduler.cancel(requireContext())
            refreshUI()
        }
        btnSnooze.setOnClickListener {
            // same as notification action
            HydrationScheduler.scheduleNext(requireContext(), System.currentTimeMillis() + 10*60*1000L)
            Snackbar.make(requireView(), "Snoozed for 10 minutes", Snackbar.LENGTH_SHORT).show()
        }

        refreshUI()
        // If reminders enabled, make sure there is a scheduled alarm
        if (state.reminderEnabled) ensureNotificationPermissionThenSchedule()
    }

    // --- Presets row (editable on long press) ---
    private fun buildPresets() {
        rowPresets.removeAllViews()
        listOf(state.presetA, state.presetB, state.presetC).forEachIndexed { idx, amt ->
            val b = Button(requireContext()).apply {
                text = "+${amt} ml"
                minHeight = 48
                setOnClickListener { addAmount(amt) }
                setOnLongClickListener {
                    val input = EditText(requireContext()).apply {
                        hint = "Amount (ml)"; inputType = InputType.TYPE_CLASS_NUMBER
                        setText(amt.toString())
                    }
                    AlertDialog.Builder(requireContext())
                        .setTitle("Change preset")
                        .setView(input)
                        .setPositiveButton("Save") { d,_ ->
                            val v = input.text.toString().toIntOrNull()?.coerceAtLeast(50) ?: amt
                            when (idx) {
                                0 -> state.presetA = v
                                1 -> state.presetB = v
                                else -> state.presetC = v
                            }
                            store.save(state); buildPresets()
                            d.dismiss()
                        }.setNegativeButton("Cancel", null).show()
                    true
                }
            }
            rowPresets.addView(b)
        }
        btnBottle.text = "Bottle +${state.bottleSize} ml"
        btnBottle.setOnLongClickListener {
            val input = EditText(requireContext()).apply {
                hint = "Bottle size (ml)"; inputType = InputType.TYPE_CLASS_NUMBER
                setText(state.bottleSize.toString())
            }
            AlertDialog.Builder(requireContext())
                .setTitle("Bottle size")
                .setView(input)
                .setPositiveButton("Save") { d,_ ->
                    state.bottleSize = input.text.toString().toIntOrNull()?.coerceAtLeast(100) ?: state.bottleSize
                    store.save(state); buildPresets(); d.dismiss()
                }.setNegativeButton("Cancel", null).show()
            true
        }
    }

    // --- Add / Edit / Delete ---
    private fun addAmount(ml: Int) {
        state = store.ensureToday(store.load())
        state.drankTodayMl += ml
        state.entries.add(0, DrinkEntry(System.currentTimeMillis(), ml))
        store.save(state)
        refreshUI()
        Snackbar.make(requireView(), "+$ml ml", Snackbar.LENGTH_LONG)
            .setAction("UNDO") { deleteAt(0, mlAdded = ml) }
            .show()
    }

    private fun deleteAt(index: Int, mlAdded: Int? = null) {
        val removed = state.entries.removeAt(index)
        state.drankTodayMl -= removed.amountMl
        if (state.drankTodayMl < 0) state.drankTodayMl = 0
        store.save(state)
        refreshUI()
        if (mlAdded == null) {
            Snackbar.make(requireView(), "Deleted", Snackbar.LENGTH_LONG)
                .setAction("UNDO") {
                    state.entries.add(index, removed)
                    state.drankTodayMl += removed.amountMl
                    store.save(state); refreshUI()
                }.show()
        }
    }

    private fun deleteEntry(entry: DrinkEntry) {
        val idx = state.entries.indexOf(entry)
        if (idx >= 0) deleteAt(idx)
    }

    private fun editEntry(entry: DrinkEntry) {
        val input = EditText(requireContext()).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(entry.amountMl.toString())
        }
        AlertDialog.Builder(requireContext())
            .setTitle("Edit amount (ml)")
            .setView(input)
            .setPositiveButton("Save") { d,_ ->
                val old = entry.amountMl
                val v = input.text.toString().toIntOrNull()?.coerceAtLeast(50) ?: old
                entry.amountMl = v
                state.drankTodayMl += (v - old)
                store.save(state); refreshUI()
                Snackbar.make(requireView(), "Updated", Snackbar.LENGTH_LONG)
                    .setAction("UNDO") {
                        entry.amountMl = old
                        state.drankTodayMl += (old - v)
                        store.save(state); refreshUI()
                    }.show()
                d.dismiss()
            }.setNegativeButton("Cancel", null).show()
    }

    // --- UI binding ---
    private fun refreshUI() {
        // ring
        val pct = if (state.goalMl == 0) 0 else (state.drankTodayMl * 100 / state.goalMl).coerceIn(0, 100)
        ring.progress = pct
        tvTotal.text = "${state.drankTodayMl} / ${state.goalMl} ml"
        tvStreak.text = "🔥 ${state.streak} day streak"

        // hourly pace guide (very simple)
        val now = Calendar.getInstance()
        val dayProgress = (now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)).toFloat() / (24 * 60)
        val shouldHave = (state.goalMl * dayProgress).toInt()
        val delta = state.drankTodayMl - shouldHave
        val sign = if (delta >= 0) "+" else "–"
        tvPace.text = "Target now: ${shouldHave}/${state.goalMl} (you’re $sign${kotlin.math.abs(delta)} ml)"

        // reminders line
        tvReminderInfo.text = if (state.reminderEnabled) "Every ${state.intervalMin} min" else "Off"

        // list
        empty.visibility = if (state.entries.isEmpty()) View.VISIBLE else View.GONE
        adapter.submit(state.entries)
    }

    private fun ensureNotificationPermissionThenSchedule() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 909)
            return
        }
        // schedule next alarm for interval from now
        val trigger = System.currentTimeMillis() + state.intervalMin * 60 * 1000L
        HydrationScheduler.scheduleNext(requireContext(), trigger)
    }

    override fun onRequestPermissionsResult(code: Int, perms: Array<out String>, res: IntArray) {
        super.onRequestPermissionsResult(code, perms, res)
        if (code == 909 && res.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            ensureNotificationPermissionThenSchedule()
        } else if (code == 909) {
            cbReminders.isChecked = false
            state.reminderEnabled = false
            store.save(state)
            Snackbar.make(requireView(), "Notifications denied", Snackbar.LENGTH_SHORT).show()
        }
    }

    // --- tiny adapter for the log ---
    private inner class LogAdapter(
        val onEdit: (DrinkEntry) -> Unit,
        val onDelete: (DrinkEntry) -> Unit
    ) : RecyclerView.Adapter<LogVH>() {
        private val items = mutableListOf<DrinkEntry>()
        fun submit(list: List<DrinkEntry>) { items.clear(); items.addAll(list); notifyDataSetChanged() }
        override fun onCreateViewHolder(p: android.view.ViewGroup, vt: Int): LogVH {
            val v = layoutInflater.inflate(R.layout.row_drink, p, false); return LogVH(v)
        }
        override fun onBindViewHolder(h: LogVH, i: Int) {
            val e = items[i]
            h.amount.text = "+${e.amountMl} ml"
            h.time.text = timeFmt.format(Date(e.timeMillis))
            h.edit.setOnClickListener { onEdit(e) }
            h.itemView.setOnLongClickListener { onDelete(e); true }
        }
        override fun getItemCount() = items.size
    }

    private inner class LogVH(v: View) : RecyclerView.ViewHolder(v) {
        val amount: TextView = v.findViewById(R.id.tvAmount)
        val time: TextView = v.findViewById(R.id.tvTime)
        val edit: Button = v.findViewById(R.id.btnEdit)
    }
}
