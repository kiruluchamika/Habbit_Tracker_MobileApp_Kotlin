package com.example.habbittrackerapp.ui.habits

import android.app.AlertDialog
import android.graphics.Canvas
import android.os.Bundle
import android.text.TextWatcher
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
import com.example.habbittrackerapp.auth.AuthManager
import com.example.habbittrackerapp.ui.reminders.RemindersFragment
import com.example.habbittrackerapp.widget.WidgetUpdateHelper
import com.example.habbittrackerapp.utils.HabitValidator
import com.google.android.material.snackbar.Snackbar
import java.text.SimpleDateFormat
import java.util.*

class HabitsFragment : Fragment(R.layout.fragment_habits) {

    private lateinit var prefs: Prefs
    private lateinit var adapter: HabitsAdapter
    private lateinit var auth: AuthManager
    private lateinit var habitValidator: HabitValidator

    private lateinit var tvWelcome: TextView
    private lateinit var tvDate: TextView
    private lateinit var tvDateSubtitle: TextView
    private lateinit var tvLevel: TextView
    private lateinit var levelBar: ProgressBar
    private lateinit var tvProgress: TextView
    private lateinit var circularProgress: CircularProgressView
    private lateinit var banner: View
    private lateinit var tvHabitCount: TextView

    private lateinit var rv: RecyclerView
    private lateinit var empty: View
    private lateinit var btnAddEmpty: Button
    private lateinit var btnMarkAll: Button
    private lateinit var btnResetAll: Button
    private lateinit var fabAddHabit: View
    private lateinit var ivReminders: ImageView

    private val items = mutableListOf<Habit>()
    private lateinit var touchHelper: ItemTouchHelper

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        prefs = Prefs(requireContext())
        auth = AuthManager(requireContext())
        habitValidator = HabitValidator()

        // find views
        tvWelcome = view.findViewById(R.id.tvWelcome)
        tvDate = view.findViewById(R.id.tvDate)
        tvDateSubtitle = view.findViewById(R.id.tvDateSubtitle)
        tvLevel = view.findViewById(R.id.tvLevel)
        levelBar = view.findViewById(R.id.levelBar)
        tvProgress = view.findViewById(R.id.tvProgress)
        circularProgress = view.findViewById(R.id.circularProgress)
        tvHabitCount = view.findViewById(R.id.tvHabitCount)
        banner = view.findViewById(R.id.bannerCongrats)
        rv = view.findViewById(R.id.rvHabits)
        empty = view.findViewById(R.id.emptyState)
        btnAddEmpty = view.findViewById(R.id.btnAddHabit)
        btnMarkAll = view.findViewById(R.id.btnMarkAll)
        btnResetAll = view.findViewById(R.id.btnResetAll)
        fabAddHabit = view.findViewById(R.id.fabAddHabit)
        ivReminders = view.findViewById(R.id.ivReminders)

        rv.layoutManager = LinearLayoutManager(requireContext())
        adapter = HabitsAdapter(
            onToggle = { habit, checked -> toggleHabit(habit, checked, fromSwipe = false) },
            onEdit = { habit -> openAddHabitDialog(habit) },
            onDelete = { habit -> confirmDelete(habit) },
            onPlusOne = { habit -> plusOne(habit) },
            onAddHabitClick = { openAddHabitDialog() },
            onStartDrag = { vh -> touchHelper.startDrag(vh) },
            onMinusOne = { habit -> minusOne(habit) }
        )
        rv.adapter = adapter

        btnAddEmpty.setOnClickListener { openAddHabitDialog() }
        fabAddHabit.setOnClickListener { openAddHabitDialog() }
        ivReminders.setOnClickListener { navigateToReminders() }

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
        // Set personalized welcome message
        val userName = auth.name() ?: "User"
        val firstName = userName.split(" ").firstOrNull() ?: userName
        tvWelcome.text = "Welcome back, $firstName!"
        
        tvDate.text = "Your habits"
        val sdf = SimpleDateFormat("EEEE, MMMM d", Locale.getDefault())
        tvDateSubtitle.text = "for ${sdf.format(Date()).lowercase()}"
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
        
        // Update circular progress with animation
        circularProgress.setProgress(pct.toFloat(), animate = true)
        tvProgress.text = "$pct%"
        
        // Update habit count
        tvHabitCount.text = "$done of $total"

        // Achievement banner with enhanced animation
        if (total > 0 && done == total) {
            if (banner.visibility != View.VISIBLE) {
                banner.scaleX = 0.8f; banner.scaleY = 0.8f; banner.alpha = 0f
                banner.visibility = View.VISIBLE
                banner.animate()
                    .alpha(1f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(400)
                    .setInterpolator(android.view.animation.OvershootInterpolator())
                    .start()
            }
        } else {
            if (banner.visibility == View.VISIBLE) {
                banner.animate()
                    .alpha(0f)
                    .scaleX(0.8f)
                    .scaleY(0.8f)
                    .setDuration(200)
                    .withEndAction { banner.visibility = View.GONE }
                    .start()
            }
        }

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
            
            // Update widget in real-time
            WidgetUpdateHelper.updateAllWidgets(requireContext())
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
        
        // Update widget in real-time
        WidgetUpdateHelper.updateAllWidgets(requireContext())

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
        
        // Update widget in real-time
        WidgetUpdateHelper.updateAllWidgets(requireContext())
    }

    private fun resetAll() {
        val before = items.map { it.copy() }
        items.forEach { it.doneToday = false; it.countToday = 0 }
        saveFromItemsAndRefresh()
        
        // Update widget in real-time
        WidgetUpdateHelper.updateAllWidgets(requireContext())
        
        Snackbar.make(requireView(), "Reset all", Snackbar.LENGTH_LONG)
            .setAction("UNDO") { 
                items.clear()
                items.addAll(before)
                saveFromItemsAndRefresh()
                WidgetUpdateHelper.updateAllWidgets(requireContext())
            }
            .show()
    }

    // -------- Dialog (Add/Edit) --------
    fun openAddHabitDialog(toEdit: Habit? = null) {
        showModernAddHabitDialog(toEdit)
    }

    private fun showModernAddHabitDialog(toEdit: Habit? = null) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_habit_modern, null)
        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create()

        // Initialize views
        val tvDialogTitle = dialogView.findViewById<TextView>(R.id.tvDialogTitle)
        val chipGroupHabits = dialogView.findViewById<com.google.android.material.chip.ChipGroup>(R.id.chipGroupHabits)
        val chipGroupTargets = dialogView.findViewById<com.google.android.material.chip.ChipGroup>(R.id.chipGroupTargets)
        val tilTitle = dialogView.findViewById<com.google.android.material.textfield.TextInputLayout>(R.id.tilTitle)
        val etTitle = dialogView.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.etTitle)
        val tilTarget = dialogView.findViewById<com.google.android.material.textfield.TextInputLayout>(R.id.tilTarget)
        val etTarget = dialogView.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.etTarget)
        val btnCancel = dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnCancel)
        val btnSave = dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnSave)
        val btnSaveAnother = dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnSaveAnother)

        // Set title
        tvDialogTitle.text = if (toEdit == null) "Add New Habit" else "Edit Habit"
        if (toEdit != null) {
            btnSaveAnother.visibility = View.GONE
        }

        // Popular habit suggestions with reasonable defaults
        val habitSuggestions = listOf(
            "💧 Drink water" to 8,           // 8 glasses per day
            "💪 Exercise" to 1,              // 1 session per day
            "📚 Read books" to 1,            // 1 reading session per day
            "🧘 Meditate" to 1,              // 1 meditation session per day
            "🚶 Walk steps" to 8000,         // 8000 steps per day (more reasonable than 10000)
            "😴 Sleep early" to 8,           // 8 hours of sleep
            "🍎 Eat fruits" to 3,            // 3 fruit servings per day
            "✍️ Journal" to 1,               // 1 journal entry per day
            "🎵 Practice instrument" to 1,   // 1 practice session per day
            "🧹 Clean house" to 1,           // 1 cleaning session per day
            "💊 Take medication" to 2,       // 2 doses per day (more reasonable than 10000)
            "🏃 Run" to 1,                   // 1 run per day
            "🧠 Study" to 2,                 // 2 study sessions per day
            "🍽️ Cook healthy meals" to 1,    // 1 cooking session per day
            "📱 Limit screen time" to 2      // 2 hours of screen time
        )

        habitSuggestions.forEach { (habitName, defaultTarget) ->
            val chip = com.google.android.material.chip.Chip(requireContext())
            chip.text = habitName
            chip.isCheckable = true
            chip.setOnClickListener {
                etTitle.setText(habitName)
                if (defaultTarget != null) {
                    etTarget.setText(defaultTarget.toString())
                    // Auto-select corresponding target chip
                    updateTargetChipSelection(chipGroupTargets, defaultTarget)
                } else {
                    etTarget.setText("")
                    chipGroupTargets.clearCheck()
                }
                chipGroupHabits.clearCheck()
                chip.isChecked = false
            }
            chipGroupHabits.addView(chip)
        }

        // Target suggestions
        val targetSuggestions = listOf(1, 2, 3, 5, 8, 10)
        targetSuggestions.forEach { target ->
            val chip = com.google.android.material.chip.Chip(requireContext())
            chip.text = target.toString()
            chip.isCheckable = true
            chip.setOnClickListener {
                etTarget.setText(target.toString())
                chipGroupTargets.check(chip.id)
            }
            chipGroupTargets.addView(chip)
        }

        // Pre-fill for editing
        if (toEdit != null) {
            etTitle.setText(toEdit.title)
            etTarget.setText(toEdit.target?.toString() ?: "")
            if (toEdit.target != null) {
                updateTargetChipSelection(chipGroupTargets, toEdit.target!!)
            }
        }

        // Button listeners
        btnCancel.setOnClickListener { dialog.dismiss() }
        
        btnSave.setOnClickListener { 
            if (saveHabit(etTitle, etTarget, toEdit)) {
                dialog.dismiss()
            }
        }

        btnSaveAnother.setOnClickListener {
            if (saveHabit(etTitle, etTarget, null)) {
                // Clear fields for next habit
                etTitle.setText("")
                etTarget.setText("")
                chipGroupHabits.clearCheck()
                chipGroupTargets.clearCheck()
                tilTitle.error = null
                tilTarget.error = null
            }
        }

        // Real-time validation for title
        etTitle.addTextChangedListener(object : android.text.TextWatcher {
            override fun afterTextChanged(s: android.text.Editable?) {
                val title = s?.toString()?.trim() ?: ""
                val titleResult = habitValidator.validateTitle(title)
                
                if (title.isNotEmpty() && !titleResult.isValid) {
                    tilTitle.error = titleResult.error
                } else {
                    tilTitle.error = null
                }
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        // Custom target input listener with real-time validation
        etTarget.addTextChangedListener(object : android.text.TextWatcher {
            override fun afterTextChanged(s: android.text.Editable?) {
                val inputTarget = s?.toString()?.toIntOrNull()
                val title = etTitle.text.toString().trim()
                
                if (inputTarget != null) {
                    updateTargetChipSelection(chipGroupTargets, inputTarget)
                    
                    // Real-time target validation
                    val targetResult = habitValidator.validateTarget(title, inputTarget)
                    if (!targetResult.isValid) {
                        tilTarget.error = targetResult.error
                        // Show suggestions
                        val suggestions = habitValidator.getTargetSuggestions(title)
                        if (suggestions.isNotEmpty()) {
                            tilTarget.helperText = "Suggestions: ${suggestions.joinToString(", ")}"
                            tilTarget.setHelperTextColor(android.content.res.ColorStateList.valueOf(
                                ContextCompat.getColor(requireContext(), android.R.color.holo_orange_dark)
                            ))
                        }
                    } else {
                        tilTarget.error = null
                        tilTarget.helperText = "Leave empty for simple yes/no habits"
                        tilTarget.setHelperTextColor(android.content.res.ColorStateList.valueOf(
                            ContextCompat.getColor(requireContext(), R.color.modern_text_secondary)
                        ))
                    }
                } else {
                    chipGroupTargets.clearCheck()
                    tilTarget.error = null
                    tilTarget.helperText = "Leave empty for simple yes/no habits"
                    tilTarget.setHelperTextColor(android.content.res.ColorStateList.valueOf(
                        ContextCompat.getColor(requireContext(), R.color.modern_text_secondary)
                    ))
                }
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        dialog.show()
    }

    private fun updateTargetChipSelection(chipGroup: com.google.android.material.chip.ChipGroup, target: Int) {
        for (i in 0 until chipGroup.childCount) {
            val chip = chipGroup.getChildAt(i) as com.google.android.material.chip.Chip
            if (chip.text.toString() == target.toString()) {
                chipGroup.check(chip.id)
                return
            }
        }
        chipGroup.clearCheck()
    }

    private fun saveHabit(etTitle: com.google.android.material.textfield.TextInputEditText, 
                         etTarget: com.google.android.material.textfield.TextInputEditText, 
                         toEdit: Habit?): Boolean {
        val title = etTitle.text.toString().trim()
        val target = etTarget.text.toString().trim().toIntOrNull()
        
        // Get the TextInputLayouts for error display
        val tilTitle = etTitle.parent.parent as com.google.android.material.textfield.TextInputLayout
        val tilTarget = etTarget.parent.parent as com.google.android.material.textfield.TextInputLayout
        
        // Clear any previous errors
        tilTitle.error = null
        tilTarget.error = null
        
        // Use comprehensive validation
        val validationResult = habitValidator.validateHabit(title, target)
        
        if (!validationResult.isValid) {
            // Show appropriate errors
            if (validationResult.titleError != null) {
                tilTitle.error = validationResult.titleError
                etTitle.requestFocus()
            }
            if (validationResult.targetError != null) {
                tilTarget.error = validationResult.targetError
                etTarget.requestFocus()
            }
            
            // Show suggestions if available
            if (validationResult.suggestions.isNotEmpty()) {
                val suggestions = validationResult.suggestions.joinToString(", ")
                tilTarget.helperText = "Suggestions: $suggestions"
                tilTarget.setHelperTextColor(android.content.res.ColorStateList.valueOf(
                    ContextCompat.getColor(requireContext(), android.R.color.holo_orange_dark)
                ))
            }
            
            return false
        }
        
        // Clear helper text if validation passes
        tilTarget.helperText = "Leave empty for simple yes/no habits"
        tilTarget.setHelperTextColor(android.content.res.ColorStateList.valueOf(
            ContextCompat.getColor(requireContext(), R.color.modern_text_secondary)
        ))
        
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
        
        saveFromItemsAndRefresh()
        return true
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

    private fun navigateToReminders() {
        parentFragmentManager.beginTransaction()
            .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
            .replace(R.id.navHost, RemindersFragment())
            .commit()
    }
}
