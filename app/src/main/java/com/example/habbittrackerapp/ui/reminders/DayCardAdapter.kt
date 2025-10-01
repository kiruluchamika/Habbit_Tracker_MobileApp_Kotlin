package com.example.habbittrackerapp.ui.reminders

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.habbittrackerapp.R
import com.example.habbittrackerapp.data.WeeklyPlannerSlot

class DayCardAdapter(
    private val dayOfWeek: Int,
    private val dayName: String,
    private val onAddSlot: (Int) -> Unit,
    private val onSlotClick: (WeeklyPlannerSlot) -> Unit,
    private val onSlotOptions: (WeeklyPlannerSlot) -> Unit
) {

    private var slots: List<WeeklyPlannerSlot> = emptyList()
    private var dayCardView: View? = null

    fun updateSlots(newSlots: List<WeeklyPlannerSlot>) {
        slots = newSlots.filter { it.dayOfWeek == dayOfWeek }
            .sortedBy { it.startTime }
        
        // Refresh the UI if view exists
        dayCardView?.let { view ->
            refreshSlotsDisplay(view)
        }
    }

    fun createDayCardView(parent: ViewGroup): View {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_day_card_modern, parent, false)
        
        dayCardView = view
        setupDayCard(view)
        
        // Add entrance animation
        val animation = android.view.animation.AnimationUtils.loadAnimation(parent.context, R.anim.card_enter_animation)
        view.startAnimation(animation)
        
        return view
    }

    private fun setupDayCard(view: View) {
        val tvDayName = view.findViewById<TextView>(R.id.tvDayName)
        val tvSlotCount = view.findViewById<TextView>(R.id.tvSlotCount)
        val btnAddDaySlot = view.findViewById<ImageView>(R.id.btnAddDaySlot)
        val btnAddFirstDaySlot = view.findViewById<View>(R.id.btnAddFirstDaySlot)
        val containerSlots = view.findViewById<LinearLayout>(R.id.containerSlots)
        val emptyDayState = view.findViewById<LinearLayout>(R.id.emptyDayState)

        // Set day name
        tvDayName.text = dayName

        // Add click listeners
        btnAddDaySlot.setOnClickListener { onAddSlot(dayOfWeek) }
        btnAddFirstDaySlot.setOnClickListener { onAddSlot(dayOfWeek) }

        // Update slots display
        updateSlotsDisplay(containerSlots, emptyDayState, tvSlotCount)
    }

    private fun refreshSlotsDisplay(view: View) {
        val tvSlotCount = view.findViewById<TextView>(R.id.tvSlotCount)
        val containerSlots = view.findViewById<LinearLayout>(R.id.containerSlots)
        val emptyDayState = view.findViewById<LinearLayout>(R.id.emptyDayState)
        
        updateSlotsDisplay(containerSlots, emptyDayState, tvSlotCount)
    }

    private fun updateSlotsDisplay(
        containerSlots: LinearLayout, 
        emptyDayState: LinearLayout, 
        tvSlotCount: TextView
    ) {
        containerSlots.removeAllViews()
        
        if (slots.isEmpty()) {
            emptyDayState.visibility = View.VISIBLE
            containerSlots.visibility = View.GONE
            tvSlotCount.text = "No slots"
        } else {
            emptyDayState.visibility = View.GONE
            containerSlots.visibility = View.VISIBLE
            tvSlotCount.text = "${slots.size} slot${if (slots.size != 1) "s" else ""}"
            
            // Add slot items
            slots.forEach { slot ->
                val slotView = createSlotView(containerSlots, slot)
                containerSlots.addView(slotView)
            }
        }
    }

    private fun createSlotView(parent: ViewGroup, slot: WeeklyPlannerSlot): View {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_slot_detail_modern, parent, false)
        
        val tvEmoji = view.findViewById<TextView>(R.id.tvEmoji)
        val tvTitle = view.findViewById<TextView>(R.id.tvTitle)
        val tvDescription = view.findViewById<TextView>(R.id.tvDescription)
        val tvTime = view.findViewById<TextView>(R.id.tvTime)
        val tvCategory = view.findViewById<TextView>(R.id.tvCategory)
        val categoryIndicator = view.findViewById<View>(R.id.categoryIndicator)
        val btnOptions = view.findViewById<ImageView>(R.id.btnOptions)

        // Set slot data
        tvEmoji.text = slot.emoji
        tvTitle.text = slot.title
        tvTime.text = "${slot.startTime}-${slot.endTime}"
        tvCategory.text = slot.category.displayName
        
        // Show description if available
        if (slot.description.isNotBlank()) {
            tvDescription.text = slot.description
            tvDescription.visibility = View.VISIBLE
        } else {
            tvDescription.visibility = View.GONE
        }

        // Set category colors
        val categoryColor = getCategoryColor(slot.category, parent.context)
        categoryIndicator.setBackgroundColor(categoryColor)

        // Click listeners with animation
        view.setOnClickListener { 
            val animation = android.view.animation.AnimationUtils.loadAnimation(view.context, R.anim.card_press_animation)
            view.startAnimation(animation)
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ onSlotClick(slot) }, 150)
        }
        
        btnOptions.setOnClickListener { 
            val animation = android.view.animation.AnimationUtils.loadAnimation(btnOptions.context, R.anim.card_press_animation)
            btnOptions.startAnimation(animation)
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ onSlotOptions(slot) }, 150)
        }

        // Add entrance animation for new slots
        val animation = android.view.animation.AnimationUtils.loadAnimation(parent.context, R.anim.card_enter_animation)
        view.startAnimation(animation)

        return view
    }

    private fun getCategoryColor(category: com.example.habbittrackerapp.data.SlotCategory, context: android.content.Context): Int {
        return when (category) {
            com.example.habbittrackerapp.data.SlotCategory.WORK -> 
                androidx.core.content.ContextCompat.getColor(context, android.R.color.holo_blue_bright)
            com.example.habbittrackerapp.data.SlotCategory.STUDY -> 
                androidx.core.content.ContextCompat.getColor(context, android.R.color.holo_green_light)
            com.example.habbittrackerapp.data.SlotCategory.HEALTH -> 
                androidx.core.content.ContextCompat.getColor(context, android.R.color.holo_orange_light)
            com.example.habbittrackerapp.data.SlotCategory.PERSONAL -> 
                androidx.core.content.ContextCompat.getColor(context, android.R.color.holo_purple)
            com.example.habbittrackerapp.data.SlotCategory.SOCIAL -> 
                androidx.core.content.ContextCompat.getColor(context, android.R.color.holo_red_light)
            com.example.habbittrackerapp.data.SlotCategory.OTHER -> 
                androidx.core.content.ContextCompat.getColor(context, android.R.color.darker_gray)
        }
    }
}