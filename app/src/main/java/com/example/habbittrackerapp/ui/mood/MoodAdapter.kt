package com.example.habbittrackerapp.ui.mood

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.habbittrackerapp.R
import com.example.habbittrackerapp.data.MoodEntry
import java.text.SimpleDateFormat
import java.util.*

class MoodAdapter(
    private val onRelogToday: (MoodEntry) -> Unit,
    private val onEdit: (MoodEntry) -> Unit,
    private val onDelete: (MoodEntry) -> Unit
) : RecyclerView.Adapter<MoodAdapter.VH>() {

    private val items = mutableListOf<MoodEntry>()
    private val timeFmt = SimpleDateFormat("h:mm a", Locale.getDefault())

    inner class VH(v: View) : RecyclerView.ViewHolder(v) {
        val emoji: TextView = v.findViewById(R.id.tvEmoji)
        val title: TextView = v.findViewById(R.id.tvTitle)
        val note: TextView = v.findViewById(R.id.tvNote)
        val tags: TextView = v.findViewById(R.id.tvTags)
        val relog: Button = v.findViewById(R.id.btnRelog)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.row_mood, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(h: VH, pos: Int) {
        val e = items[pos]
        h.emoji.text = e.emoji
        val label = when (e.score) { 1->"Very low"; 2->"Low"; 3->"OK"; 4->"Good"; else->"Great" }
        h.title.text = "$label · ${timeFmt.format(Date(e.timeMillis))}"
        h.note.visibility = if (e.note.isNullOrBlank()) View.GONE else View.VISIBLE
        h.note.text = e.note
        h.tags.visibility = if (e.tags.isEmpty()) View.GONE else View.VISIBLE
        h.tags.text = e.tags.joinToString(prefix="#", separator="  #")

        h.itemView.setOnLongClickListener { onEdit(e); true }
        h.itemView.setOnClickListener { onEdit(e) }

        h.relog.setOnClickListener { onRelogToday(e) }

        h.itemView.setOnCreateContextMenuListener { menu, _, _ ->
            menu.add("Edit").setOnMenuItemClickListener { onEdit(e); true }
            menu.add("Delete").setOnMenuItemClickListener { onDelete(e); true }
        }
    }

    override fun getItemCount() = items.size

    fun replaceAll(newItems: List<MoodEntry>) {
        items.clear(); items.addAll(newItems)
        notifyDataSetChanged()
    }

    fun current(): List<MoodEntry> = items.toList()
}
