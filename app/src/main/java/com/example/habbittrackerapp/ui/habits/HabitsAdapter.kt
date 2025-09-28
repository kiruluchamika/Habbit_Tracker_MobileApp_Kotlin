package com.example.habbittrackerapp.ui.habits

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.habbittrackerapp.R
import com.example.habbittrackerapp.data.Habit

class HabitsAdapter(
    private val onToggle: (Habit, Boolean) -> Unit,
    private val onEdit: (Habit) -> Unit,
    private val onDelete: (Habit) -> Unit
) : RecyclerView.Adapter<HabitsAdapter.VH>() {

    // Adapter keeps its OWN list (independent from the fragment's list)
    private val items = mutableListOf<Habit>()

    inner class VH(v: View) : RecyclerView.ViewHolder(v) {
        val cb: CheckBox = v.findViewById(R.id.cbDone)
        val title: TextView = v.findViewById(R.id.tvTitle)
        val sub: TextView = v.findViewById(R.id.tvSub)
        val more: ImageButton = v.findViewById(R.id.btnMore)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.row_habit, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(h: VH, pos: Int) {
        val item = items[pos]
        h.title.text = item.title

        if (item.target != null && item.target!! > 0) {
            h.sub.visibility = View.VISIBLE
            h.sub.text = "Target: ×${item.target}/day"
        } else {
            h.sub.visibility = View.GONE
        }

        h.cb.setOnCheckedChangeListener(null)
        h.cb.isChecked = item.doneToday
        h.cb.setOnCheckedChangeListener { _, isChecked -> onToggle(item, isChecked) }

        h.more.setOnClickListener { v ->
            val popup = android.widget.PopupMenu(v.context, h.more)
            popup.menu.add("Edit").setOnMenuItemClickListener { onEdit(item); true }
            popup.menu.add("Delete").setOnMenuItemClickListener { onDelete(item); true }
            popup.show()
        }
    }

    override fun getItemCount() = items.size

    /** Replace contents with a COPY of the provided list */
    fun replaceAll(newItems: List<Habit>) {
        items.clear()
        items.addAll(newItems) // safe because caller should pass a different list (e.g., toList())
        notifyDataSetChanged()
    }
}
