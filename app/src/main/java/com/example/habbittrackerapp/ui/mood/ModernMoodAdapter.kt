package com.example.habbittrackerapp.ui.mood

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.habbittrackerapp.R
import com.example.habbittrackerapp.data.MoodEntry
import com.google.android.material.card.MaterialCardView
import java.text.SimpleDateFormat
import java.util.*

class ModernMoodAdapter(
    private val onItemClick: (MoodEntry) -> Unit,
    private val onItemLongClick: (MoodEntry) -> Unit
) : RecyclerView.Adapter<ModernMoodAdapter.MoodViewHolder>() {

    private val items = mutableListOf<MoodEntry>()
    private val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    private val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())

    fun updateItems(newItems: List<MoodEntry>) {
        items.clear()
        items.addAll(newItems.sortedByDescending { it.timeMillis })
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MoodViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_mood_modern, parent, false)
        return MoodViewHolder(view)
    }

    override fun onBindViewHolder(holder: MoodViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount() = items.size

    inner class MoodViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val cardView: MaterialCardView = itemView.findViewById(R.id.cardMood)
        private val tvEmoji: TextView = itemView.findViewById(R.id.tvEmoji)
        private val tvMoodName: TextView = itemView.findViewById(R.id.tvMoodName)
        private val tvDate: TextView = itemView.findViewById(R.id.tvDate)
        private val tvTime: TextView = itemView.findViewById(R.id.tvTime)
        private val tvNote: TextView = itemView.findViewById(R.id.tvNote)

        fun bind(entry: MoodEntry) {
            tvEmoji.text = entry.emoji
            tvMoodName.text = getMoodName(entry.score)
            tvDate.text = dateFormat.format(Date(entry.timeMillis))
            tvTime.text = timeFormat.format(Date(entry.timeMillis))
            
            if (entry.note.isNullOrBlank()) {
                tvNote.visibility = View.GONE
            } else {
                tvNote.visibility = View.VISIBLE
                tvNote.text = entry.note
            }

            // Set background color based on mood
            val backgroundColor = when (entry.score) {
                5 -> "#E8F5E8"  // Awesome - Green
                4 -> "#E3F2FD"  // Good - Blue
                3 -> "#FFF8E1"  // Okay - Yellow
                2 -> "#FFEBEE"  // Bad - Light Red
                1 -> "#FCE4EC"  // Terrible - Pink
                else -> "#F5F5F5"
            }
            cardView.setCardBackgroundColor(android.graphics.Color.parseColor(backgroundColor))

            cardView.setOnClickListener { onItemClick(entry) }
            cardView.setOnLongClickListener { 
                onItemLongClick(entry)
                true
            }
        }

        private fun getMoodName(score: Int): String {
            return when (score) {
                5 -> "Awesome"
                4 -> "Good"
                3 -> "Okay"
                2 -> "Bad"
                1 -> "Terrible"
                else -> "Unknown"
            }
        }
    }
}