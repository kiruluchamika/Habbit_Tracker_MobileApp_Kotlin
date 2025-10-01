package com.example.habbittrackerapp.ui.reminders

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.habbittrackerapp.R
import com.example.habbittrackerapp.data.WeeklyPlannerSlot

class WeeklyTableAdapter(
    private val onSlotClick: (Int, Int) -> Unit // hour, dayOfWeek
) : RecyclerView.Adapter<WeeklyTableAdapter.TimeRowViewHolder>() {

    private var slots: List<WeeklyPlannerSlot> = emptyList()
    private val timeSlots = (7..23).toList() // 7 AM to 11 PM

    fun updateSlots(newSlots: List<WeeklyPlannerSlot>) {
        slots = newSlots
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = timeSlots.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TimeRowViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_weekly_table_row, parent, false)
        return TimeRowViewHolder(view)
    }

    override fun onBindViewHolder(holder: TimeRowViewHolder, position: Int) {
        val hour = timeSlots[position]
        holder.bind(hour)
    }

    inner class TimeRowViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val timeSlot: TextView = view.findViewById(R.id.tvTimeSlot)
        private val daySlots = arrayOf(
            view.findViewById<FrameLayout>(R.id.slotMon) to view.findViewById<TextView>(R.id.tvMonday),
            view.findViewById<FrameLayout>(R.id.slotTue) to view.findViewById<TextView>(R.id.tvTuesday),
            view.findViewById<FrameLayout>(R.id.slotWed) to view.findViewById<TextView>(R.id.tvWednesday),
            view.findViewById<FrameLayout>(R.id.slotThu) to view.findViewById<TextView>(R.id.tvThursday),
            view.findViewById<FrameLayout>(R.id.slotFri) to view.findViewById<TextView>(R.id.tvFriday),
            view.findViewById<FrameLayout>(R.id.slotSat) to view.findViewById<TextView>(R.id.tvSaturday),
            view.findViewById<FrameLayout>(R.id.slotSun) to view.findViewById<TextView>(R.id.tvSunday)
        )

        fun bind(hour: Int) {
            // Set time label
            timeSlot.text = String.format("%02d:00", hour)

            // Set up each day slot
            daySlots.forEachIndexed { dayIndex, (frameLayout, textView) ->
                val dayOfWeek = dayIndex + 1 // 1=Monday, 7=Sunday
                
                // Find slot for this time and day
                val slot = slots.find { 
                    it.dayOfWeek == dayOfWeek && 
                    it.startTime.split(":")[0].toInt() == hour 
                }

                if (slot != null) {
                    // Has a slot
                    textView.text = "${slot.emoji}\n${slot.title}"
                    textView.setTextColor(itemView.context.getColor(android.R.color.black))
                    frameLayout.setBackgroundResource(getCategoryBackground(slot.category.name))
                    
                    frameLayout.setOnClickListener {
                        // Edit existing slot
                    }
                } else {
                    // Empty slot
                    textView.text = "+"
                    textView.setTextColor(itemView.context.getColor(android.R.color.darker_gray))
                    frameLayout.setBackgroundResource(R.drawable.bg_table_cell)
                    
                    frameLayout.setOnClickListener {
                        onSlotClick(hour, dayOfWeek)
                    }
                }
            }
        }

        private fun getCategoryBackground(category: String): Int {
            return when (category) {
                "WORK" -> R.drawable.bg_slot_work
                "STUDY" -> R.drawable.bg_slot_study
                "HEALTH" -> R.drawable.bg_slot_health
                "PERSONAL" -> R.drawable.bg_slot_personal
                "SOCIAL" -> R.drawable.bg_slot_social
                else -> R.drawable.bg_slot_other
            }
        }
    }
}