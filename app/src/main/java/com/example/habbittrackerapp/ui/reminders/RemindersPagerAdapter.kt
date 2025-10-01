package com.example.habbittrackerapp.ui.reminders

import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter

class RemindersPagerAdapter(fragment: Fragment) : FragmentStateAdapter(fragment) {

    private val eventsFragment = EventRemindersFragment()
    private val weeklyPlannerFragment = WeeklyPlannerFragment()

    override fun getItemCount(): Int = 2

    override fun createFragment(position: Int): Fragment {
        return when (position) {
            0 -> eventsFragment
            1 -> weeklyPlannerFragment
            else -> throw IllegalArgumentException("Invalid position: $position")
        }
    }

    fun getEventsFragment(): EventRemindersFragment = eventsFragment
    fun getWeeklyPlannerFragment(): WeeklyPlannerFragment = weeklyPlannerFragment
}