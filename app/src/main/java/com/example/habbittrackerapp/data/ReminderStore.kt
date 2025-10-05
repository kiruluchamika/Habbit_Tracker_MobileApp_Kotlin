package com.example.habbittrackerapp.data

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.*

class ReminderStore(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("reminders", Context.MODE_PRIVATE)
    private val gson = Gson()

    companion object {
        private const val KEY_EVENT_REMINDERS = "event_reminders"
        private const val KEY_WEEKLY_SLOTS = "weekly_slots"
    }

    // Event Reminders
    fun saveEventReminder(reminder: EventReminder) {
        val reminders = getEventReminders().toMutableList()
        val existingIndex = reminders.indexOfFirst { it.id == reminder.id }
        if (existingIndex >= 0) {
            reminders[existingIndex] = reminder
        } else {
            reminders.add(reminder)
        }
        saveEventReminders(reminders)
    }

    fun getEventReminders(): List<EventReminder> {
        val json = prefs.getString(KEY_EVENT_REMINDERS, "[]") ?: "[]"
        val type = object : TypeToken<List<EventReminder>>() {}.type
        return try {
            gson.fromJson(json, type) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun deleteEventReminder(reminderId: String) {
        val reminders = getEventReminders().filter { it.id != reminderId }
        saveEventReminders(reminders)
    }

    fun getUpcomingEventReminders(limitDays: Int = 30): List<EventReminder> {
        val currentTime = System.currentTimeMillis()
        val limitTime = currentTime + (limitDays * 24 * 60 * 60 * 1000L)
        
        return getEventReminders()
            .filter { it.date >= currentTime && it.date <= limitTime }
            .sortedBy { it.date }
    }

    private fun saveEventReminders(reminders: List<EventReminder>) {
        prefs.edit().putString(KEY_EVENT_REMINDERS, gson.toJson(reminders)).apply()
    }

    // Weekly Planner Slots
    fun saveWeeklySlot(slot: WeeklyPlannerSlot) {
        val slots = getWeeklySlots().toMutableList()
        val existingIndex = slots.indexOfFirst { it.id == slot.id }
        if (existingIndex >= 0) {
            slots[existingIndex] = slot
        } else {
            slots.add(slot)
        }
        saveWeeklySlots(slots)
    }

    fun getWeeklySlots(): List<WeeklyPlannerSlot> {
        val json = prefs.getString(KEY_WEEKLY_SLOTS, "[]") ?: "[]"
        val type = object : TypeToken<List<WeeklyPlannerSlot>>() {}.type
        return try {
            gson.fromJson(json, type) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun getSlotsForDay(dayOfWeek: Int): List<WeeklyPlannerSlot> {
        return getWeeklySlots()
            .filter { it.dayOfWeek == dayOfWeek && it.isActive }
            .sortedBy { it.startTime }
    }

    fun deleteWeeklySlot(slotId: String) {
        val slots = getWeeklySlots().filter { it.id != slotId }
        saveWeeklySlots(slots)
    }

    fun getTodaysSlots(): List<WeeklyPlannerSlot> {
        val calendar = Calendar.getInstance()
        val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK) // 1=Sunday, 2=Monday, ..., 7=Saturday
        // WeeklyPlannerSlot uses the same format as Calendar: 1=Sunday, 2=Monday, ..., 7=Saturday
        return getSlotsForDay(dayOfWeek)
    }

    private fun saveWeeklySlots(slots: List<WeeklyPlannerSlot>) {
        prefs.edit().putString(KEY_WEEKLY_SLOTS, gson.toJson(slots)).apply()
    }

    // Utility methods
    fun clearAllReminders() {
        prefs.edit()
            .remove(KEY_EVENT_REMINDERS)
            .remove(KEY_WEEKLY_SLOTS)
            .apply()
    }

    fun getUpcomingTodaySlots(): List<WeeklyPlannerSlot> {
        val currentTime = Calendar.getInstance()
        val currentHour = currentTime.get(Calendar.HOUR_OF_DAY)
        val currentMinute = currentTime.get(Calendar.MINUTE)
        val currentTimeString = String.format("%02d:%02d", currentHour, currentMinute)
        
        return getTodaysSlots().filter { it.startTime > currentTimeString }
    }
}