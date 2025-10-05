package com.example.habbittrackerapp.ui.reminders

import android.app.TimePickerDialog
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.habbittrackerapp.R
import com.example.habbittrackerapp.data.ReminderStore
import com.example.habbittrackerapp.data.SlotCategory
import com.example.habbittrackerapp.data.WeeklyPlannerSlot
import com.example.habbittrackerapp.notifications.ReminderScheduler
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.FloatingActionButton

class WeeklyPlannerFragment : Fragment(R.layout.fragment_weekly_planner_cards) {

    private lateinit var store: ReminderStore
    private lateinit var scheduler: ReminderScheduler
    private lateinit var containerDayCards: LinearLayout
    private lateinit var emptyStateLayout: LinearLayout
    private val dayCardAdapters = mutableMapOf<Int, DayCardAdapter>()
    private val dayNames = listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        store = ReminderStore(requireContext())
        scheduler = ReminderScheduler(requireContext())
        initViews(view)
        setupDayCards()
        setupListeners()
        loadSlots()
    }

    private fun initViews(view: View) {
        containerDayCards = view.findViewById(R.id.containerDayCards)
        emptyStateLayout = view.findViewById(R.id.emptyStateLayout)
        
        // Set up add buttons
        view.findViewById<View>(R.id.btnAddFirstSlot)?.setOnClickListener {
            showAddEditDialog()
        }
        view.findViewById<View>(R.id.btnAddSlot)?.setOnClickListener {
            showAddEditDialog()
        }
    }

    private fun setupDayCards() {
        // Create day cards for each day of the week (1=Sunday, 2=Monday, ..., 7=Saturday to match Calendar.DAY_OF_WEEK)
        for (dayOfWeek in 1..7) {
            val dayName = dayNames[dayOfWeek - 1]
            val adapter = DayCardAdapter(
                dayOfWeek = dayOfWeek,
                dayName = dayName,
                onAddSlot = { day -> showAddEditDialog(null, day, "09:00") },
                onSlotClick = { slot -> showAddEditDialog(slot) },
                onSlotOptions = { slot -> showSlotOptionsMenu(slot) }
            )
            dayCardAdapters[dayOfWeek] = adapter
            
            // Create and add the day card view
            val dayCardView = adapter.createDayCardView(containerDayCards)
            containerDayCards.addView(dayCardView)
        }
    }

    private fun setupListeners() {
        // No local FAB listeners needed - handled by parent fragment
    }

    private fun loadSlots() {
        val slots = store.getWeeklySlots()
        android.util.Log.d("WeeklyPlanner", "Loaded ${slots.size} slots from store")
        slots.forEach { slot ->
            android.util.Log.d("WeeklyPlanner", "Slot: ${slot.title}, day: ${slot.dayOfWeek}")
        }
        
        dayCardAdapters.forEach { (dayOfWeek, adapter) ->
            adapter.updateSlots(slots)
        }
        updateEmptyState(slots.isEmpty())
    }

    private fun updateEmptyState(isEmpty: Boolean) {
        if (isEmpty) {
            containerDayCards.visibility = View.GONE
            emptyStateLayout.visibility = View.VISIBLE
        } else {
            containerDayCards.visibility = View.VISIBLE
            emptyStateLayout.visibility = View.GONE
        }
    }

    private fun showSlotOptionsMenu(slot: WeeklyPlannerSlot) {
        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle(slot.title)
            .setItems(arrayOf("✏️ Edit", "🗑️ Delete")) { _, which ->
                when (which) {
                    0 -> showAddEditDialog(slot)
                    1 -> deleteSlot(slot)
                }
            }
            .show()
    }

    private fun showAddEditDialog(existingSlot: WeeklyPlannerSlot? = null, dayOfWeek: Int = 1, timeSlot: String = "09:00") {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_weekly_slot, null)
        
        val etTitle = dialogView.findViewById<EditText>(R.id.etSlotTitle)
        val etDescription = dialogView.findViewById<EditText>(R.id.etSlotDescription)
        val etEmoji = dialogView.findViewById<EditText>(R.id.etSlotEmoji)
        val spinnerDay = dialogView.findViewById<Spinner>(R.id.spinnerDay)
        val spinnerCategory = dialogView.findViewById<Spinner>(R.id.spinnerCategory)
        val btnStartTime = dialogView.findViewById<Button>(R.id.btnStartTime)
        val btnEndTime = dialogView.findViewById<Button>(R.id.btnEndTime)
        
        var selectedStartTime = timeSlot
        var selectedEndTime = addMinutesToTime(timeSlot, 30)

        // Pre-fill if editing
        existingSlot?.let { slot ->
            etTitle.setText(slot.title)
            etDescription.setText(slot.description)
            etEmoji.setText(slot.emoji)
            spinnerDay.setSelection(slot.dayOfWeek - 1)
            selectedStartTime = slot.startTime
            selectedEndTime = slot.endTime
            updateTimeButtons(btnStartTime, btnEndTime, selectedStartTime, selectedEndTime)
        } ?: run {
            spinnerDay.setSelection(dayOfWeek - 1)
            updateTimeButtons(btnStartTime, btnEndTime, selectedStartTime, selectedEndTime)
        }

        btnStartTime.setOnClickListener {
            showTimePicker(selectedStartTime) { time ->
                selectedStartTime = time
                // Only update end time if it's before the new start time
                val startMinutes = timeToMinutes(selectedStartTime)
                val endMinutes = timeToMinutes(selectedEndTime)
                if (endMinutes <= startMinutes) {
                    selectedEndTime = addMinutesToTime(time, 30)
                }
                updateTimeButtons(btnStartTime, btnEndTime, selectedStartTime, selectedEndTime)
            }
        }

        btnEndTime.setOnClickListener {
            showTimePicker(selectedEndTime) { time ->
                selectedEndTime = time
                updateTimeButtons(btnStartTime, btnEndTime, selectedStartTime, selectedEndTime)
            }
        }

        AlertDialog.Builder(requireContext())
            .setTitle(if (existingSlot == null) "📋 Add Weekly Slot" else "✏️ Edit Weekly Slot")
            .setView(dialogView)
            .setPositiveButton("Save") { _, _ ->
                saveWeeklySlot(
                    existingSlot,
                    etTitle.text.toString(),
                    etDescription.text.toString(),
                    etEmoji.text.toString().ifEmpty { "⏰" },
                    spinnerDay.selectedItemPosition + 1,
                    selectedStartTime,
                    selectedEndTime,
                    SlotCategory.values()[spinnerCategory.selectedItemPosition]
                )
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showTimePicker(currentTime: String, onTimeSelected: (String) -> Unit) {
        val timeParts = currentTime.split(":")
        TimePickerDialog(
            requireContext(),
            { _, hour, minute ->
                val timeString = String.format("%02d:%02d", hour, minute)
                onTimeSelected(timeString)
            },
            timeParts[0].toInt(),
            timeParts[1].toInt(),
            true
        ).show()
    }

    private fun updateTimeButtons(startBtn: Button, endBtn: Button, start: String, end: String) {
        startBtn.text = start
        endBtn.text = end
    }

    private fun timeToMinutes(time: String): Int {
        val timeParts = time.split(":")
        val hour = timeParts[0].toInt()
        val minute = timeParts[1].toInt()
        return hour * 60 + minute
    }
    
    private fun addMinutesToTime(time: String, minutes: Int): String {
        val timeParts = time.split(":")
        val hour = timeParts[0].toInt()
        val minute = timeParts[1].toInt()
        
        val totalMinutes = hour * 60 + minute + minutes
        val newHour = (totalMinutes / 60) % 24
        val newMinute = totalMinutes % 60
        
        return String.format("%02d:%02d", newHour, newMinute)
    }

    private fun saveWeeklySlot(
        existing: WeeklyPlannerSlot?,
        title: String,
        description: String,
        emoji: String,
        dayOfWeek: Int,
        startTime: String,
        endTime: String,
        category: SlotCategory
    ) {
        if (title.isBlank()) {
            android.util.Log.d("WeeklyPlanner", "Title is blank, not saving")
            return
        }

        android.util.Log.d("WeeklyPlanner", "Saving slot: $title, day: $dayOfWeek (${dayNames[dayOfWeek - 1]}), time: $startTime-$endTime")

        val slot = existing?.copy(
            title = title,
            description = description,
            emoji = emoji,
            dayOfWeek = dayOfWeek,
            startTime = startTime,
            endTime = endTime,
            category = category
        ) ?: WeeklyPlannerSlot(
            title = title,
            description = description,
            emoji = emoji,
            dayOfWeek = dayOfWeek,
            startTime = startTime,
            endTime = endTime,
            category = category
        )

        android.util.Log.d("WeeklyPlanner", "Created slot with id: ${slot.id}")
        store.saveWeeklySlot(slot)
        
        // Schedule notification (15 minutes before the slot starts)
        scheduler.scheduleWeeklySlot(slot)
        
        android.util.Log.d("WeeklyPlanner", "Slot saved and scheduled, reloading slots")
        loadSlots()
    }

    private fun deleteSlot(slot: WeeklyPlannerSlot) {
        AlertDialog.Builder(requireContext())
            .setTitle("Delete Slot")
            .setMessage("Are you sure you want to delete '${slot.title}'?")
            .setPositiveButton("Delete") { _, _ ->
                // Cancel scheduled notification for this slot
                scheduler.cancelWeeklySlot(slot.id)
                
                store.deleteWeeklySlot(slot.id)
                loadSlots()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // Public method for parent fragment to trigger add dialog
    fun showAddSlotDialog() {
        showAddEditDialog()
    }
    
    // Debug method to test weekly reminders
    fun testWeeklyReminders() {
        android.util.Log.d("WeeklyPlanner", "🧪 Testing weekly reminders...")
        
        // Force reschedule all weekly reminders
        scheduler.forceRescheduleWeeklyReminders()
        
        // Show a test notification immediately
        val slots = store.getWeeklySlots()
        if (slots.isNotEmpty()) {
            val firstSlot = slots.first()
            android.util.Log.d("WeeklyPlanner", "🧪 Sending test notification for slot: ${firstSlot.title}")
            
            // Send a test notification
            val notificationHelper = com.example.habbittrackerapp.notifications.NotificationHelper(requireContext())
            notificationHelper.sendWeeklyPlannerReminder(firstSlot, isBefore = true)
        } else {
            android.util.Log.d("WeeklyPlanner", "🧪 No weekly slots found to test")
        }
    }
    
    // Debug method to create a test weekly slot for immediate testing
    fun createTestWeeklySlot() {
        android.util.Log.d("WeeklyPlanner", "🧪 Creating test weekly slot...")
        
        val calendar = java.util.Calendar.getInstance()
        val currentDay = calendar.get(java.util.Calendar.DAY_OF_WEEK)
        val currentHour = calendar.get(java.util.Calendar.HOUR_OF_DAY)
        val currentMinute = calendar.get(java.util.Calendar.MINUTE)
        
        // Create a slot for today, 2 minutes from now
        val testTime = String.format("%02d:%02d", currentHour, (currentMinute + 2) % 60)
        
        val testSlot = WeeklyPlannerSlot(
            title = "Test Weekly Reminder",
            description = "This is a test reminder to verify notifications work",
            emoji = "🧪",
            dayOfWeek = currentDay,
            startTime = testTime,
            endTime = String.format("%02d:%02d", currentHour, (currentMinute + 32) % 60),
            category = SlotCategory.PERSONAL,
            isActive = true
        )
        
        android.util.Log.d("WeeklyPlanner", "🧪 Created test slot: ${testSlot.title} for day ${testSlot.dayOfWeek} at ${testSlot.startTime}")
        
        store.saveWeeklySlot(testSlot)
        scheduler.scheduleWeeklySlot(testSlot)
        
        // Send immediate test notification
        val notificationHelper = com.example.habbittrackerapp.notifications.NotificationHelper(requireContext())
        notificationHelper.sendWeeklyPlannerReminder(testSlot, isBefore = true)
        
        android.util.Log.d("WeeklyPlanner", "🧪 Test slot created and scheduled!")
        loadSlots()
    }
}