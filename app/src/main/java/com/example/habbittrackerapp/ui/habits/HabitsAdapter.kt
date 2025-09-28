package com.example.habbittrackerapp.ui.habits

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.recyclerview.widget.RecyclerView
import com.example.habbittrackerapp.R
import com.example.habbittrackerapp.data.Habit

class HabitsAdapter(
    private val onToggle: (Habit, Boolean) -> Unit,
    private val onEdit: (Habit) -> Unit,
    private val onDelete: (Habit) -> Unit,
    private val onPlusOne: (Habit) -> Unit,
    private val onInlineAdd: (title: String, target: Int?) -> Unit,
    private val onStartDrag: (RecyclerView.ViewHolder) -> Unit,
    private val onMinusOne: (Habit) -> Unit    // NEW
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val items = mutableListOf<Habit>()

    companion object {
        private const val TYPE_INLINE_ADD = 0
        private const val TYPE_ITEM = 1
    }

    override fun getItemViewType(position: Int): Int =
        if (position == 0) TYPE_INLINE_ADD else TYPE_ITEM

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inf = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_INLINE_ADD) {
            val v = inf.inflate(R.layout.row_habit_add_inline, parent, false)
            InlineVH(v)
        } else {
            val v = inf.inflate(R.layout.row_habit, parent, false)
            ItemVH(v)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder is InlineVH) {
            holder.btn.setOnClickListener {
                val title = holder.title.text.toString().trim()
                val target = holder.target.text.toString().trim().toIntOrNull()
                onInlineAdd(title, target)
                holder.title.setText("")
                holder.target.setText("")
            }
        } else if (holder is ItemVH) {
            val item = items[position - 1]

            holder.title.text = item.title
            holder.streak.text = "  🔥 ${item.streak}"

            // Checkbox
            holder.cb.setOnCheckedChangeListener(null)
            holder.cb.isChecked = item.doneToday
            holder.cb.setOnCheckedChangeListener { _, isChecked -> onToggle(item, isChecked) }

            // Stepper vs mini text
            if (item.target != null && item.target!! > 0) {
                holder.stepper.visibility = View.VISIBLE
                holder.tvMini.text = "${item.countToday}/${item.target} today"
                holder.tvCount.text = "${item.countToday}/${item.target}"

                holder.btnPlus.setOnClickListener { onPlusOne(item) }
                holder.btnMinus.setOnClickListener { onMinusOne(item) }
            } else {
                holder.stepper.visibility = View.GONE
                holder.tvMini.text = if (item.doneToday) "Completed" else "Not yet"
            }

            // menu
            holder.more.setOnClickListener { v ->
                val p = android.widget.PopupMenu(v.context, holder.more)
                p.menu.add("Edit").setOnMenuItemClickListener { onEdit(item); true }
                p.menu.add("Delete").setOnMenuItemClickListener { onDelete(item); true }
                p.show()
            }

            // drag
            holder.drag.setOnTouchListener { _, _ ->
                onStartDrag(holder); false
            }
        }
    }

    override fun getItemCount(): Int = items.size + 1

    fun replaceAll(newItems: List<Habit>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    fun swap(from: Int, to: Int) {
        val f = from - 1
        val t = to - 1
        if (f in items.indices && t in items.indices) {
            java.util.Collections.swap(items, f, t)
            notifyItemMoved(from, to)
        }
    }

    fun current(): List<Habit> = items.toList()

    inner class InlineVH(v: View) : RecyclerView.ViewHolder(v) {
        val title: EditText = v.findViewById(R.id.etNewTitle)
        val target: EditText = v.findViewById(R.id.etNewTarget)
        val btn: Button = v.findViewById(R.id.btnAddInline)
    }

    inner class ItemVH(v: View) : RecyclerView.ViewHolder(v) {
        val drag: ImageView = v.findViewById(R.id.dragHandle)
        val cb: CheckBox = v.findViewById(R.id.cbDone)
        val title: TextView = v.findViewById(R.id.tvTitle)
        val tvMini: TextView = v.findViewById(R.id.tvMini)
        val streak: TextView = v.findViewById(R.id.tvStreak)
        val more: ImageButton = v.findViewById(R.id.btnMore)

        val stepper: LinearLayout = v.findViewById(R.id.stepper)
        val btnMinus: ImageButton = v.findViewById(R.id.btnMinus)
        val btnPlus: ImageButton = v.findViewById(R.id.btnPlus)
        val tvCount: TextView = v.findViewById(R.id.tvCount)
    }
}
