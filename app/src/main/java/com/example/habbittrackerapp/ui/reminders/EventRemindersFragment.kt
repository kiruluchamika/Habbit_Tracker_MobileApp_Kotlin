package com.example.habbittrackerapp.ui.reminders

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.habbittrackerapp.R
import com.example.habbittrackerapp.data.EventReminder
import com.example.habbittrackerapp.data.NotificationTiming
import com.example.habbittrackerapp.data.ReminderStore
import com.example.habbittrackerapp.data.RepeatType
import com.example.habbittrackerapp.notifications.ReminderScheduler
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.FloatingActionButton
import java.text.SimpleDateFormat
import java.util.*

class EventRemindersFragment : Fragment(R.layout.fragment_event_reminders) {

    private lateinit var store: ReminderStore
    private lateinit var scheduler: ReminderScheduler
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: EventRemindersAdapter
    private lateinit var emptyStateLayout: LinearLayout
    
    private val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        store = ReminderStore(requireContext())
        scheduler = ReminderScheduler(requireContext())
        initViews(view)
        setupRecyclerView()
        setupListeners()
        loadReminders()
    }

    private fun initViews(view: View) {
        recyclerView = view.findViewById(R.id.recyclerViewEvents)
        emptyStateLayout = view.findViewById(R.id.emptyStateLayout)
        
        // Set up add buttons
        view.findViewById<View>(R.id.btnAddFirstEvent)?.setOnClickListener {
            showAddEditDialog()
        }
        view.findViewById<View>(R.id.btnAddEvent)?.setOnClickListener {
            showAddEditDialog()
        }
    }

    private fun setupRecyclerView() {
        adapter = EventRemindersAdapter(
            onEditClick = { reminder -> showAddEditDialog(reminder) },
            onDeleteClick = { reminder -> deleteReminder(reminder) },
            onCompleteClick = { reminder -> toggleComplete(reminder) }
        )
        recyclerView.adapter = adapter
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
    }

    private fun setupListeners() {
        // No local FAB listeners needed - handled by parent fragment
    }

    private fun loadReminders() {
        val reminders = store.getEventReminders()
        adapter.updateReminders(reminders)
        updateEmptyState(reminders.isEmpty())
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

    // Public method for parent fragment to trigger add dialog
    fun showAddEventDialog() {
        showAddEditDialog()
    }

    private fun showAddEditDialog(existingReminder: EventReminder? = null) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_event_reminder, null)
        
        val etTitle = dialogView.findViewById<EditText>(R.id.etEventTitle)
        val etDescription = dialogView.findViewById<EditText>(R.id.etEventDescription)
        val etEmoji = dialogView.findViewById<EditText>(R.id.etEventEmoji)
        val tvSelectedDate = dialogView.findViewById<TextView>(R.id.tvSelectedDate)
        val tvSelectedTime = dialogView.findViewById<TextView>(R.id.tvSelectedTime)
        val btnSelectDate = dialogView.findViewById<MaterialButton>(R.id.btnSelectDate)
        val btnSelectTime = dialogView.findViewById<MaterialButton>(R.id.btnSelectTime)
        
        var selectedDate = Calendar.getInstance()
        var selectedTime = "10:00"

        // Pre-fill if editing
        existingReminder?.let { reminder ->
            etTitle.setText(reminder.title)
            etDescription.setText(reminder.description)
            etEmoji.setText(reminder.emoji)
            selectedDate.timeInMillis = reminder.date
            selectedTime = reminder.time
            updateDateTimeDisplay(tvSelectedDate, tvSelectedTime, selectedDate, selectedTime)
        }

        // Initial display
        updateDateTimeDisplay(tvSelectedDate, tvSelectedTime, selectedDate, selectedTime)
        
        btnSelectDate.setOnClickListener {
            DatePickerDialog(
                requireContext(),
                { _, year, month, day ->
                    selectedDate.set(year, month, day)
                    updateDateTimeDisplay(tvSelectedDate, tvSelectedTime, selectedDate, selectedTime)
                },
                selectedDate.get(Calendar.YEAR),
                selectedDate.get(Calendar.MONTH),
                selectedDate.get(Calendar.DAY_OF_MONTH)
            ).apply {
                datePicker.minDate = System.currentTimeMillis() - 1000 // Allow today
            }.show()
        }

        btnSelectTime.setOnClickListener {
            val timeParts = selectedTime.split(":")
            TimePickerDialog(
                requireContext(),
                { _, hour, minute ->
                    selectedTime = String.format("%02d:%02d", hour, minute)
                    updateDateTimeDisplay(tvSelectedDate, tvSelectedTime, selectedDate, selectedTime)
                },
                timeParts[0].toInt(),
                timeParts[1].toInt(),
                true
            ).show()
        }

        AlertDialog.Builder(requireContext())
            .setTitle(if (existingReminder == null) "📅 Add Event Reminder" else "✏️ Edit Event Reminder")
            .setView(dialogView)
            .setPositiveButton("Save") { _, _ ->
                saveEventReminder(
                    existingReminder,
                    etTitle.text.toString(),
                    etDescription.text.toString(),
                    etEmoji.text.toString().ifEmpty { "📅" },
                    selectedDate,
                    selectedTime
                )
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun updateDateTimeDisplay(dateView: TextView, timeView: TextView, date: Calendar, time: String) {
        dateView.text = dateFormat.format(date.time)
        timeView.text = time
    }

    private fun saveEventReminder(
        existing: EventReminder?,
        title: String,
        description: String,
        emoji: String,
        date: Calendar,
        time: String
    ) {
        if (title.isBlank()) return

        val reminder = existing?.copy(
            title = title,
            description = description,
            emoji = emoji,
            date = date.timeInMillis,
            time = time
        ) ?: EventReminder(
            title = title,
            description = description,
            emoji = emoji,
            date = date.timeInMillis,
            time = time,
            notificationSettings = listOf(NotificationTiming.ONE_DAY, NotificationTiming.ONE_HOUR, NotificationTiming.FIFTEEN_MINUTES, NotificationTiming.AT_EVENT_TIME)
        )

        store.saveEventReminder(reminder)
        
        // Schedule notifications for this event
        scheduler.scheduleEventReminder(reminder)
        
        loadReminders()
    }

    private fun deleteReminder(reminder: EventReminder) {
        AlertDialog.Builder(requireContext())
            .setTitle("Delete Reminder")
            .setMessage("Are you sure you want to delete '${reminder.title}'?")
            .setPositiveButton("Delete") { _, _ ->
                // Cancel all scheduled notifications for this event
                scheduler.cancelEventReminder(reminder.id)
                
                store.deleteEventReminder(reminder.id)
                loadReminders()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun toggleComplete(reminder: EventReminder) {
        val updatedReminder = reminder.copy(isCompleted = !reminder.isCompleted)
        store.saveEventReminder(updatedReminder)
        
        // If marking as complete, cancel notifications. If uncomplete, reschedule
        if (updatedReminder.isCompleted) {
            scheduler.cancelEventReminder(updatedReminder.id)
        } else {
            scheduler.scheduleEventReminder(updatedReminder)
        }
        
        loadReminders()
    }
}