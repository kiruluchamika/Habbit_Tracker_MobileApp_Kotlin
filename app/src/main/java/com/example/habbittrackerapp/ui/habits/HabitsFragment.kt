package com.example.habbittrackerapp.ui.habits

import android.app.AlertDialog
import android.graphics.Canvas
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.habbittrackerapp.R
import com.example.habbittrackerapp.data.Habit
import com.example.habbittrackerapp.data.Prefs
import com.google.android.material.snackbar.Snackbar
import java.text.SimpleDateFormat
import java.util.*

class HabitsFragment : Fragment(R.layout.fragment_habits) {

    private lateinit var prefs: Prefs
    private lateinit var adapter: HabitsAdapter

    private lateinit var tvDate: TextView
    private lateinit var tvLevel: TextView
    private lateinit var levelBar: ProgressBar
    private lateinit var tvProgress: TextView
    private lateinit var progress: ProgressBar
    private lateinit var banner: TextView

    private lateinit var rv: RecyclerView
    private lateinit var empty: View
    private lateinit var btnAddEmpty: Button
    private lateinit var btnMarkAll: Button
    private lateinit var btnResetAll: Button

    private val items = mutableListOf<Habit>()
    private lateinit var touchHelper: ItemTouchHelper

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        prefs = Prefs(requireContext())

        // find views
        tvDate = view.findViewById(R.id.tvDate)
        tvLevel = view.findViewById(R.id.tvLevel)
        levelBar = view.findViewById(R.id.levelBar)
        tvProgress = view.findViewById(R.id.tvProgress)
        progress = view.findViewById(R.id.progress)
        banner = view.findViewById(R.id.bannerCongrats)
        rv = view.findViewById(R.id.rvHabits)
        empty = view.findViewById(R.id.emptyState)
        btnAddEmpty = view.findViewById(R.id.btnAddHabit)
        btnMarkAll = view.findViewById(R.id.btnMarkAll)
        btnResetAll = view.findViewById(R.id.btnResetAll)

        rv.layoutManager = LinearLayoutManager(requireContext())
        adapter = HabitsAdapter(
            onToggle = { habit, checked -> toggleHabit(habit, checked, fromSwipe = false) },
            onEdit = { habit -> openAddHabitDialog(habit) },
            onDelete = { habit -> confirmDelete(habit) },
            onPlusOne = { habit -> plusOne(habit) },
            onInlineAdd = { title, target -> inlineAdd(title, target) },
            onStartDrag = { vh -> touchHelper.startDrag(vh) },
            onMinusOne = { habit -> minusOne(habit) } // NEW
        )
        rv.adapter = adapter

        btnAddEmpty.setOnClickListener { openAddHabitDialog() }   // <-- wire the button

        setTodayLabel()
        loadAndRollOverIfNeeded()
        prefs.ensureWeeklyFreeze(items)
        bindLevel()
        refreshUI()

        // Bulk actions
        btnMarkAll.setOnClickListener { markAllDone() }
        btnResetAll.setOnClickListener { resetAll() }

        // Swipe + Drag
        attachItemTouchHelpers()
    }

    // -------- Dates & daily rollover --------
    private fun setTodayLabel() {
        val sdf = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
        tvDate.text = sdf.format(Date())
    }

    private fun loadAndRollOverIfNeeded() {
        val today = prefs.todayString()
        val yesterday = prefs.yesterdayString()
        val last = prefs.getLastOpenDate()
        val list = prefs.loadHabits()

        if (last == null || last != today) {
            list.forEach { h ->
                val completedYesterday = h.lastCompletionDate == yesterday
                if (completedYesterday) {
                    h.streak += 1
                    if (h.streak > h.longestStreak) h.longestStreak = h.streak
                } else {
                    if (h.freezePasses > 0) h.freezePasses -= 1 else h.streak = 0
                }
                h.countToday = 0
                h.doneToday = false
            }
            prefs.setLastOpenDate(today)
            prefs.saveHabits(list)
        }

        list.sortBy { it.order }
        items.clear()
        items.addAll(list)
    }

    // -------- Header & progress --------
    private fun bindLevel() {
        val (level, into) = prefs.currentLevel()
        tvLevel.text = "Level $level  ($into/100 XP)"
        levelBar.progress = into
    }

    private fun refreshUI() {
        adapter.replaceAll(items.toList())  // pass a COPY
        empty.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
        rv.visibility = if (items.isEmpty()) View.GONE else View.VISIBLE

        val total = items.size
        val done = items.count { it.doneToday }
        val pct = if (total == 0) 0 else (done * 100 / total)
        progress.progress = pct
        tvProgress.text = "Today: $pct% ($done/$total)"

        if (total > 0 && done == total) {
            if (banner.visibility != View.VISIBLE) {
                banner.scaleX = 0.8f; banner.scaleY = 0.8f; banner.alpha = 0f
                banner.visibility = View.VISIBLE
                banner.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(250).start()
            }
        } else banner.visibility = View.GONE

        bindLevel()
    }

    // -------- Persistence helpers (the key fix) --------
    /** Use this for add/edit/delete/toggle/plus-one/bulk actions */
    private fun saveFromItemsAndRefresh() {
        // keep existing order; just persist items
        prefs.saveHabits(items)
        refreshUI()
    }

    /** Use this ONLY after drag reorder */
    private fun saveFromAdapterAndRefresh() {
        val ordered = adapter.current().toMutableList()
        ordered.forEachIndexed { index, habit -> habit.order = index }
        items.clear(); items.addAll(ordered)
        prefs.saveHabits(items)
        refreshUI()
    }

    // -------- Actions --------
    private fun inlineAdd(title: String, target: Int?) {
        if (title.isBlank()) {
            Toast.makeText(requireContext(), "Title required", Toast.LENGTH_SHORT).show()
            return
        }
        val h = Habit(
            id = UUID.randomUUID().toString(),
            title = title.trim(),
            target = target?.takeIf { it > 0 },
            order = items.size
        )
        items.add(h)
        saveFromItemsAndRefresh()
    }

    private fun plusOne(h: Habit) {
        val t = h.target ?: return
        if (h.countToday < t) {
            h.countToday += 1
            if (h.countToday >= t) {
                h.doneToday = true
                h.lastCompletionDate = prefs.todayString()
                prefs.addXp(10)
            }
            saveFromItemsAndRefresh()
        }
    }

    // NEW: minus-one handler
    private fun minusOne(h: Habit) {
        val t = h.target ?: return
        if (h.countToday > 0) {
            h.countToday -= 1
            if (h.countToday < t) {
                h.doneToday = false
            }
            saveFromItemsAndRefresh()
        }
    }

    private fun toggleHabit(h: Habit, checked: Boolean, fromSwipe: Boolean) {
        if (h.target != null && h.target!! > 0) {
            h.doneToday = checked
            if (checked) {
                h.countToday = h.target!!
                h.lastCompletionDate = prefs.todayString()
                prefs.addXp(10)
            } else h.countToday = 0
        } else {
            h.doneToday = checked
            if (checked) {
                h.lastCompletionDate = prefs.todayString()
                prefs.addXp(10)
            }
        }
        saveFromItemsAndRefresh()

        if (fromSwipe) {
            Snackbar.make(requireView(), if (checked) "Marked done" else "Marked undone", Snackbar.LENGTH_SHORT)
                .setAction("UNDO") { toggleHabit(h, !checked, fromSwipe = false) }
                .show()
        }
    }

    private fun confirmDelete(h: Habit) {
        AlertDialog.Builder(requireContext())
            .setTitle("Delete habit?")
            .setMessage("This will remove “${h.title}”.")
            .setPositiveButton("Delete") { d, _ ->
                val index = items.indexOfFirst { it.id == h.id }
                if (index >= 0) {
                    val removed = items.removeAt(index)
                    saveFromItemsAndRefresh()
                    Snackbar.make(requireView(), "Deleted", Snackbar.LENGTH_LONG)
                        .setAction("UNDO") { items.add(index, removed); saveFromItemsAndRefresh() }
                        .show()
                }
                d.dismiss()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun markAllDone() {
        items.forEach {
            it.doneToday = true
            if (it.target != null) it.countToday = it.target!!
            it.lastCompletionDate = prefs.todayString()
        }
        prefs.addXp(10)
        saveFromItemsAndRefresh()
    }

    private fun resetAll() {
        val before = items.map { it.copy() }
        items.forEach { it.doneToday = false; it.countToday = 0 }
        saveFromItemsAndRefresh()
        Snackbar.make(requireView(), "Reset all", Snackbar.LENGTH_LONG)
            .setAction("UNDO") { items.clear(); items.addAll(before); saveFromItemsAndRefresh() }
            .show()
    }

    // -------- Dialog (Add/Edit) --------
    fun openAddHabitDialog(toEdit: Habit? = null) {
        val v = layoutInflater.inflate(R.layout.dialog_habit, null)
        val etTitle = v.findViewById<EditText>(R.id.etTitle)
        val etTarget = v.findViewById<EditText>(R.id.etTarget)

        if (toEdit != null) {
            etTitle.setText(toEdit.title)
            etTarget.setText(toEdit.target?.toString() ?: "")
        }

        AlertDialog.Builder(requireContext())
            .setTitle(if (toEdit == null) "Add Habit" else "Edit Habit")
            .setView(v)
            .setPositiveButton("Save") { d, _ ->
                val title = etTitle.text.toString().trim()
                val target = etTarget.text.toString().trim().toIntOrNull()
                if (title.isEmpty()) {
                    Toast.makeText(requireContext(), "Title required", Toast.LENGTH_SHORT).show()
                    d.dismiss(); return@setPositiveButton
                }
                if (toEdit == null) {
                    items.add(
                        Habit(
                            id = UUID.randomUUID().toString(),
                            title = title,
                            target = target?.takeIf { it > 0 },
                            order = items.size
                        )
                    )
                } else {
                    toEdit.title = title
                    toEdit.target = target?.takeIf { it > 0 }
                }
                saveFromItemsAndRefresh()   // <-- save from items (not adapter)
                d.dismiss()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // -------- Swipe & Drag --------
    private fun attachItemTouchHelpers() {
        val swipeColorDone = ContextCompat.getColor(requireContext(), android.R.color.holo_green_light)
        val swipeColorDelete = ContextCompat.getColor(requireContext(), android.R.color.holo_red_light)

        val callback = object : ItemTouchHelper.SimpleCallback(
            ItemTouchHelper.UP or ItemTouchHelper.DOWN,
            ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT
        ) {
            override fun onMove(rv: RecyclerView, vh: RecyclerView.ViewHolder, target: RecyclerView.ViewHolder): Boolean {
                if (vh.bindingAdapterPosition == 0 || target.bindingAdapterPosition == 0) return false
                adapter.swap(vh.bindingAdapterPosition, target.bindingAdapterPosition)
                return true
            }

            override fun onSwiped(vh: RecyclerView.ViewHolder, dir: Int) {
                val pos = vh.bindingAdapterPosition
                if (pos == 0) { adapter.notifyItemChanged(pos); return }
                val habit = adapter.current()[pos - 1]
                if (dir == ItemTouchHelper.RIGHT) {
                    toggleHabit(habit, !habit.doneToday, fromSwipe = true)
                    adapter.notifyItemChanged(pos)
                } else {
                    adapter.notifyItemChanged(pos)
                    AlertDialog.Builder(requireContext())
                        .setTitle(habit.title)
                        .setItems(arrayOf("Edit", "Delete")) { d, which ->
                            if (which == 0) openAddHabitDialog(habit) else confirmDelete(habit)
                            d.dismiss()
                        }.show()
                }
            }

            override fun clearView(rv: RecyclerView, viewHolder: RecyclerView.ViewHolder) {
                super.clearView(rv, viewHolder)
                saveFromAdapterAndRefresh()   // <-- persist order after drag
            }

            override fun onChildDraw(
                c: Canvas, rv: RecyclerView, vh: RecyclerView.ViewHolder,
                dX: Float, dY: Float, actionState: Int, isCurrentlyActive: Boolean
            ) {
                if (actionState == ItemTouchHelper.ACTION_STATE_SWIPE) {
                    val bg = android.graphics.drawable.ColorDrawable(if (dX > 0) swipeColorDone else swipeColorDelete)
                    bg.setBounds(vh.itemView.left, vh.itemView.top, vh.itemView.right, vh.itemView.bottom)
                    bg.draw(c)
                }
                super.onChildDraw(c, rv, vh, dX, dY, actionState, isCurrentlyActive)
            }
        }
        touchHelper = ItemTouchHelper(callback)
        touchHelper.attachToRecyclerView(rv)
    }
}
