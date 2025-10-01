package com.example.habbittrackerapp.ui.reminders

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.viewpager2.widget.ViewPager2
import com.example.habbittrackerapp.R
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator

class RemindersFragment : Fragment(R.layout.fragment_reminders) {

    private lateinit var tabLayout: TabLayout
    private lateinit var viewPager: ViewPager2
    private lateinit var fabAdd: FloatingActionButton
    private lateinit var pagerAdapter: RemindersPagerAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        initViews(view)
        setupViewPager()
        setupFab()
    }

    private fun initViews(view: View) {
        tabLayout = view.findViewById(R.id.tabLayout)
        viewPager = view.findViewById(R.id.viewPager)
        fabAdd = view.findViewById(R.id.fabAdd)
    }

    private fun setupViewPager() {
        pagerAdapter = RemindersPagerAdapter(this)
        viewPager.adapter = pagerAdapter

        TabLayoutMediator(tabLayout, viewPager) { tab, position ->
            when (position) {
                0 -> {
                    tab.text = "📅 Events"
                    tab.contentDescription = "Event Reminders"
                }
                1 -> {
                    tab.text = "📋 Weekly Plan"
                    tab.contentDescription = "Weekly Planner"
                }
            }
        }.attach()
        
        // Update FAB content description based on current tab
        viewPager.registerOnPageChangeCallback(object : androidx.viewpager2.widget.ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                when (position) {
                    0 -> fabAdd.contentDescription = "Add Event Reminder"
                    1 -> fabAdd.contentDescription = "Add Weekly Slot"
                }
            }
        })
    }

    private fun setupFab() {
        fabAdd.setOnClickListener {
            val currentPosition = viewPager.currentItem
            when (currentPosition) {
                0 -> {
                    // Events tab - trigger add event
                    pagerAdapter.getEventsFragment().showAddEventDialog()
                }
                1 -> {
                    // Weekly Plan tab - trigger add slot
                    pagerAdapter.getWeeklyPlannerFragment().showAddSlotDialog()
                }
            }
        }
    }
}