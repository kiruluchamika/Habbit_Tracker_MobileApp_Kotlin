package com.example.habbittrackerapp.ui.reminders

import android.app.TimePickerDialog
import android.os.Bundle
import android.view.View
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
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.FloatingActionButton

class WeeklyPlannerFragment : Fragment(R.layout.fragment_weekly_planner) {

    private lateinit var store: ReminderStore
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: WeeklyPlannerAdapter
    private lateinit var emptyStateLayout: LinearLayout

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        store = ReminderStore(requireContext())
        initViews(view)
        setupRecyclerView()
        setupListeners()
        loadSlots()
    }

    private fun initViews(view: View) {
        recyclerView = view.findViewById(R.id.recyclerViewWeekly)
        emptyStateLayout = view.findViewById(R.id.emptyStateLayout)
        
        // Set up add buttons
        view.findViewById<View>(R.id.btnAddFirstSlot)?.setOnClickListener {
            showAddEditDialog()
        }
        view.findViewById<View>(R.id.btnAddSlot)?.setOnClickListener {
            showAddEditDialog()
        }
    }

    private fun setupRecyclerView() {
        adapter = WeeklyPlannerAdapter(
            onSlotClick = { slot -> showAddEditDialog(slot) },
            onDeleteClick = { slot -> deleteSlot(slot) },
            onAddClick = { dayOfWeek, timeSlot -> showAddEditDialog(null, dayOfWeek, timeSlot) }
        )
        recyclerView.adapter = adapter
        recyclerView.layoutManager = GridLayoutManager(requireContext(), 8) // 7 days + 1 time column
    }

    private fun setupListeners() {
        // No local FAB listeners needed - handled by parent fragment
    }

    private fun loadSlots() {
        val slots = store.getWeeklySlots()
        adapter.updateSlots(slots)
        updateEmptyState(slots.isEmpty())
    }

    private fun updateEmptyState(isEmpty: Boolean) {
        if (isEmpty) {
            recyclerView.visibility = View.GONE
            emptyStateLayout.visibility = View.VISIBLE
        } else {
            recyclerView.visibility = View.VISIBLE
            emptyStateLayout.visibility = View.GONE
        }
    }

    private fun showAddEditDialog(existingSlot: WeeklyPlannerSlot? = null, dayOfWeek: Int = 1, timeSlot: String = "09:00") {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_weekly_slot, null)
        
        val etTitle = dialogView.findViewById<EditText>(R.id.etSlotTitle)
        val etDescription = dialogView.findViewById<EditText>(R.id.etSlotDescription)
        val etEmoji = dialogView.findViewById<EditText>(R.id.etSlotEmoji)
        val spinnerDay = dialogView.findViewById<Spinner>(R.id.spinnerDay)
        val spinnerCategory = dialogView.findViewById<Spinner>(R.id.spinnerCategory)
        val btnStartTime = dialogView.findViewById<MaterialButton>(R.id.btnStartTime)
        val btnEndTime = dialogView.findViewById<MaterialButton>(R.id.btnEndTime)
        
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
                selectedEndTime = addMinutesToTime(time, 30)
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

    private fun updateTimeButtons(startBtn: MaterialButton, endBtn: MaterialButton, start: String, end: String) {
        startBtn.text = start
        endBtn.text = end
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
        if (title.isBlank()) return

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

        store.saveWeeklySlot(slot)
        loadSlots()
    }

    private fun deleteSlot(slot: WeeklyPlannerSlot) {
        AlertDialog.Builder(requireContext())
            .setTitle("Delete Slot")
            .setMessage("Are you sure you want to delete '${slot.title}'?")
            .setPositiveButton("Delete") { _, _ ->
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
}