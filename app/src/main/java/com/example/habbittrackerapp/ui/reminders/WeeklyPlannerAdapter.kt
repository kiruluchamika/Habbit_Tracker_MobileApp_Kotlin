package com.example.habbittrackerapp.ui.reminders

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.habbittrackerapp.R
import com.example.habbittrackerapp.data.WeeklyPlannerSlot
import com.example.habbittrackerapp.data.SlotCategory

class WeeklyPlannerAdapter(
    private val onSlotClick: (WeeklyPlannerSlot?) -> Unit,
    private val onDeleteClick: (WeeklyPlannerSlot) -> Unit,
    private val onAddClick: (Int, String) -> Unit
) : RecyclerView.Adapter<WeeklyPlannerAdapter.SlotViewHolder>() {
    
    private var slots: List<WeeklyPlannerSlot> = emptyList()
    
    fun updateSlots(newSlots: List<WeeklyPlannerSlot>) {
        slots = newSlots
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SlotViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_weekly_slot, parent, false)
        return SlotViewHolder(view)
    }

    override fun onBindViewHolder(holder: SlotViewHolder, position: Int) {
        holder.bind(slots[position])
    }

    override fun getItemCount(): Int = slots.size

    inner class SlotViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val titleText: TextView = view.findViewById(R.id.tvSlotTitle)
        private val timeText: TextView = view.findViewById(R.id.tvSlotTime)
        private val categoryText: TextView = view.findViewById(R.id.tvSlotCategory)
        private val emojiText: TextView = view.findViewById(R.id.tvSlotEmoji)

        fun bind(slot: WeeklyPlannerSlot) {
            titleText.text = slot.title
            timeText.text = "${slot.startTime} - ${slot.endTime}"
            categoryText.text = slot.category.displayName
            emojiText.text = slot.emoji

            itemView.setOnClickListener {
                onSlotClick(slot)
            }

            itemView.setOnLongClickListener {
                onDeleteClick(slot)
                true
            }
        }
    }
}