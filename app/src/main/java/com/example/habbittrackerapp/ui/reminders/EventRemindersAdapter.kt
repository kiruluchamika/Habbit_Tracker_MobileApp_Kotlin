package com.example.habbittrackerapp.ui.reminders

import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.habbittrackerapp.R
import com.example.habbittrackerapp.data.EventReminder
import com.google.android.material.card.MaterialCardView
import java.text.SimpleDateFormat
import java.util.*
import java.util.Calendar

class EventRemindersAdapter(
    private val onEditClick: (EventReminder) -> Unit,
    private val onDeleteClick: (EventReminder) -> Unit,
    private val onCompleteClick: (EventReminder) -> Unit
) : RecyclerView.Adapter<EventRemindersAdapter.ViewHolder>() {

    private var reminders = listOf<EventReminder>()
    private val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

    fun updateReminders(newReminders: List<EventReminder>) {
        reminders = newReminders.sortedBy { it.date }
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_event_reminder, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(reminders[position])
    }

    override fun getItemCount(): Int = reminders.size

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val card: MaterialCardView = itemView.findViewById(R.id.cardEventReminder)
        private val tvEmoji: TextView = itemView.findViewById(R.id.tvEventEmoji)
        private val tvTitle: TextView = itemView.findViewById(R.id.tvEventTitle)
        private val tvDescription: TextView = itemView.findViewById(R.id.tvEventDescription)
        private val tvDateTime: TextView = itemView.findViewById(R.id.tvEventDateTime)
        private val tvTimeUntil: TextView = itemView.findViewById(R.id.tvTimeUntil)
        private val btnEdit: ImageButton = itemView.findViewById(R.id.btnEditEvent)
        private val btnDelete: ImageButton = itemView.findViewById(R.id.btnDeleteEvent)
        private val btnComplete: ImageButton = itemView.findViewById(R.id.btnCompleteEvent)

        fun bind(reminder: EventReminder) {
            tvEmoji.text = reminder.emoji
            tvTitle.text = reminder.title
            tvDescription.text = reminder.description
            tvDescription.visibility = if (reminder.description.isNotEmpty()) View.VISIBLE else View.GONE
            
            val eventDate = Date(reminder.date)
            tvDateTime.text = "${dateFormat.format(eventDate)} at ${reminder.time}"
            
            updateTimeUntil(reminder)
            updateCompletionStatus(reminder)
            
            btnEdit.setOnClickListener { onEditClick(reminder) }
            btnDelete.setOnClickListener { onDeleteClick(reminder) }
            btnComplete.setOnClickListener { onCompleteClick(reminder) }
            
            card.setOnClickListener { onEditClick(reminder) }
        }

        private fun updateTimeUntil(reminder: EventReminder) {
            val now = System.currentTimeMillis()
            
            // Calculate actual event time including the time component
            val eventCalendar = Calendar.getInstance().apply {
                timeInMillis = reminder.date
                val timeParts = reminder.time.split(":")
                set(Calendar.HOUR_OF_DAY, timeParts[0].toInt())
                set(Calendar.MINUTE, timeParts[1].toInt())
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            
            val eventTime = eventCalendar.timeInMillis
            val diff = eventTime - now
            
            when {
                diff < 0 -> {
                    tvTimeUntil.text = "⏰ Past event"
                    tvTimeUntil.setTextColor(itemView.context.getColor(R.color.modern_text_secondary))
                }
                diff < 60 * 60 * 1000 -> {
                    val minutes = (diff / (60 * 1000)).toInt()
                    tvTimeUntil.text = "⏰ In ${minutes}m"
                    tvTimeUntil.setTextColor(itemView.context.getColor(R.color.colorPrimary))
                }
                diff < 24 * 60 * 60 * 1000 -> {
                    val hours = (diff / (60 * 60 * 1000)).toInt()
                    tvTimeUntil.text = "⏰ In ${hours}h"
                    tvTimeUntil.setTextColor(itemView.context.getColor(R.color.colorPrimary))
                }
                else -> {
                    val days = (diff / (24 * 60 * 60 * 1000)).toInt()
                    tvTimeUntil.text = "⏰ In ${days} days"
                    tvTimeUntil.setTextColor(itemView.context.getColor(R.color.modern_text_secondary))
                }
            }
        }

        private fun updateCompletionStatus(reminder: EventReminder) {
            if (reminder.isCompleted) {
                tvTitle.paintFlags = tvTitle.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                tvDescription.paintFlags = tvDescription.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                btnComplete.setImageResource(R.drawable.ic_check)
                card.alpha = 0.6f
            } else {
                tvTitle.paintFlags = tvTitle.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
                tvDescription.paintFlags = tvDescription.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
                btnComplete.setImageResource(R.drawable.ic_check_bold)
                card.alpha = 1.0f
            }
        }
    }
}