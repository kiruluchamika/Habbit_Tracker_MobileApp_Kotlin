package com.example.habbittrackerapp.ui.habits

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.core.content.ContextCompat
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
            val v = inf.inflate(R.layout.item_habit_modern, parent, false)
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

            // Set habit details
            holder.habitIcon.text = getHabitEmoji(item.title)
            holder.habitName.text = item.title
            holder.habitStreak.text = "🔥 ${item.streak} day streak"
            holder.habitTime.text = getHabitTimeLabel(item)

            // Update completion state with animation
            updateCompletionState(holder, item)

            // Completion button click
            holder.completionButton.setOnClickListener {
                onToggle(item, !item.doneToday)
                animateCompletionToggle(holder, !item.doneToday)
            }

            // Long press for menu
            holder.itemView.setOnLongClickListener { v ->
                val p = android.widget.PopupMenu(v.context, v)
                p.menu.add("Edit").setOnMenuItemClickListener { onEdit(item); true }
                p.menu.add("Delete").setOnMenuItemClickListener { onDelete(item); true }
                p.show()
                true
            }

            // Handle stepper functionality if item has target
            if (item.target != null && item.target!! > 0) {
                holder.habitTime.text = "${item.countToday}/${item.target} today"
                
                // Add plus/minus actions via click and long-click
                holder.completionButton.setOnClickListener { onPlusOne(item) }
                holder.completionButton.setOnLongClickListener { onMinusOne(item); true }
            }

            // Add entrance animation for smooth appearance
            if (animateItemsOnFirstLoad) {
                animateItemEntrance(holder, position)
            }
        }
    }

    override fun getItemCount(): Int = items.size + 1

    fun replaceAll(newItems: List<Habit>) {
        val wasEmpty = items.isEmpty()
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
        
        // Add staggered animation for initial load
        if (wasEmpty && items.isNotEmpty()) {
            animateItemsOnFirstLoad = true
        }
    }
    
    private var animateItemsOnFirstLoad = false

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
        val habitIcon: TextView = v.findViewById(R.id.tvHabitIcon)
        val habitName: TextView = v.findViewById(R.id.tvHabitName)
        val habitStreak: TextView = v.findViewById(R.id.tvHabitStreak)
        val habitTime: TextView = v.findViewById(R.id.tvHabitTime)
        val completionButton: androidx.cardview.widget.CardView = v.findViewById(R.id.cardCompletionButton)
        val completionCheck: ImageView = v.findViewById(R.id.ivCompletionCheck)
        val completionCircle: TextView = v.findViewById(R.id.tvCompletionCircle)
        
        // For backward compatibility with existing logic
        val drag: ImageView? = null // Not used in modern layout
        val cb: CheckBox? = null // We'll handle completion differently
        val title: TextView = habitName // Map to new field
        val tvMini: TextView? = null
        val streak: TextView = habitStreak
        val more: ImageButton? = null // Will use long-press instead
        
        val stepper: LinearLayout? = null // Not used in this layout
        val btnMinus: ImageButton? = null
        val btnPlus: ImageButton? = null
        val tvCount: TextView? = null
    }

    private fun getHabitEmoji(title: String): String {
        return when {
            title.contains("water", ignoreCase = true) || title.contains("drink", ignoreCase = true) -> "💧"
            title.contains("exercise", ignoreCase = true) || title.contains("workout", ignoreCase = true) -> "💪"
            title.contains("read", ignoreCase = true) || title.contains("book", ignoreCase = true) -> "📚"
            title.contains("sleep", ignoreCase = true) || title.contains("bed", ignoreCase = true) -> "😴"
            title.contains("meditat", ignoreCase = true) -> "🧘"
            title.contains("walk", ignoreCase = true) -> "🚶"
            title.contains("run", ignoreCase = true) -> "🏃"
            title.contains("eat", ignoreCase = true) || title.contains("food", ignoreCase = true) -> "🍎"
            title.contains("study", ignoreCase = true) -> "📖"
            title.contains("write", ignoreCase = true) -> "✍️"
            title.contains("music", ignoreCase = true) -> "🎵"
            title.contains("clean", ignoreCase = true) -> "🧹"
            else -> "⭐"
        }
    }

    private fun getHabitTimeLabel(item: Habit): String {
        return if (item.target != null && item.target!! > 0) {
            "${item.countToday}/${item.target} today"
        } else {
            if (item.doneToday) "Completed today" else "Not completed yet"
        }
    }

    private fun updateCompletionState(holder: ItemVH, item: Habit) {
        if (item.doneToday) {
            holder.completionButton.setCardBackgroundColor(
                ContextCompat.getColor(holder.itemView.context, R.color.modern_success)
            )
            holder.completionCheck.visibility = View.VISIBLE
        } else {
            holder.completionButton.setCardBackgroundColor(
                ContextCompat.getColor(holder.itemView.context, android.R.color.transparent)
            )
            holder.completionCheck.visibility = View.GONE
        }
    }

    private fun animateCompletionToggle(holder: ItemVH, isCompleted: Boolean) {
        // Scale animation for completion feedback
        val scaleX = ObjectAnimator.ofFloat(holder.completionButton, "scaleX", 1f, 1.2f, 1f)
        val scaleY = ObjectAnimator.ofFloat(holder.completionButton, "scaleY", 1f, 1.2f, 1f)
        
        val animatorSet = AnimatorSet()
        animatorSet.playTogether(scaleX, scaleY)
        animatorSet.duration = 200
        animatorSet.start()

        // Update visual state
        if (isCompleted) {
            holder.completionButton.setCardBackgroundColor(
                ContextCompat.getColor(holder.itemView.context, R.color.modern_success)
            )
            holder.completionCheck.visibility = View.VISIBLE
        } else {
            holder.completionButton.setCardBackgroundColor(
                ContextCompat.getColor(holder.itemView.context, android.R.color.transparent)
            )
            holder.completionCheck.visibility = View.GONE
        }
    }

    private fun animateItemEntrance(holder: ItemVH, position: Int) {
        holder.itemView.alpha = 0f
        holder.itemView.translationY = 100f
        
        holder.itemView.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(300)
            .setStartDelay((position * 50).toLong()) // Stagger animations
            .setInterpolator(android.view.animation.DecelerateInterpolator())
            .withEndAction {
                // Reset animation flag after last item animates
                if (position == items.size) {
                    animateItemsOnFirstLoad = false
                }
            }
            .start()
    }
}
