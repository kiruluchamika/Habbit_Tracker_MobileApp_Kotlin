package com.example.habbittrackerapp.ui.hydration

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.habbittrackerapp.R
import com.example.habbittrackerapp.data.HydrationEntry
import java.text.SimpleDateFormat
import java.util.*

class HydrationActivityAdapter(
    private val onDeleteEntry: (HydrationEntry) -> Unit
) : RecyclerView.Adapter<HydrationActivityAdapter.ActivityViewHolder>() {

    private var entries = listOf<HydrationEntry>()
    private val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())

    fun updateEntries(newEntries: List<HydrationEntry>) {
        entries = newEntries.sortedByDescending { it.timestamp }
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ActivityViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_hydration_activity, parent, false)
        return ActivityViewHolder(view)
    }

    override fun onBindViewHolder(holder: ActivityViewHolder, position: Int) {
        val entry = entries[position]
        holder.bind(entry, getRunningTotal(position), onDeleteEntry)
    }

    override fun getItemCount() = entries.size

    private fun getRunningTotal(position: Int): Int {
        return entries.take(position + 1).sumOf { it.amount }
    }

    class ActivityViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvActivityTime: TextView = itemView.findViewById(R.id.tvActivityTime)
        private val tvActivityAmount: TextView = itemView.findViewById(R.id.tvActivityAmount)
        private val tvActivityNote: TextView = itemView.findViewById(R.id.tvActivityNote)
        private val tvRunningTotal: TextView = itemView.findViewById(R.id.tvRunningTotal)
        private val btnDelete: ImageButton = itemView.findViewById(R.id.btnDelete)
        private val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())

        fun bind(entry: HydrationEntry, runningTotal: Int, onDeleteEntry: (HydrationEntry) -> Unit) {
            tvActivityTime.text = timeFormat.format(Date(entry.timestamp))
            tvActivityAmount.text = "${entry.amount}ml water"
            
            // Set note based on amount
            val note = when {
                entry.amount >= 500 -> "Large glass"
                entry.amount >= 250 -> "Regular glass"
                entry.amount >= 100 -> "Small glass"
                else -> "Sip"
            }
            tvActivityNote.text = note
            
            val totalLiters = runningTotal / 1000.0
            tvRunningTotal.text = String.format("%.1fL", totalLiters)
            
            // Set up delete button
            btnDelete.setOnClickListener {
                onDeleteEntry(entry)
            }
        }
    }
}