package com.example.habbittrackerapp.ui.habits

import android.app.AlertDialog
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.habbittrackerapp.R
import com.example.habbittrackerapp.data.Habit
import com.example.habbittrackerapp.data.Prefs
import java.text.SimpleDateFormat
import java.util.*

class HabitsFragment : Fragment(R.layout.fragment_habits) {

    private lateinit var prefs: Prefs
    private lateinit var adapter: HabitsAdapter

    private lateinit var tvDate: TextView
    private lateinit var tvProgress: TextView
    private lateinit var progress: ProgressBar
    private lateinit var rv: RecyclerView
    private lateinit var empty: View
    private lateinit var btnAddEmpty: Button

    private val items = mutableListOf<Habit>()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        prefs = Prefs(requireContext())

        tvDate = view.findViewById(R.id.tvDate)
        tvProgress = view.findViewById(R.id.tvProgress)
        progress = view.findViewById(R.id.progress)
        rv = view.findViewById(R.id.rvHabits)
        empty = view.findViewById(R.id.emptyState)
        btnAddEmpty = view.findViewById(R.id.btnAddHabit)

        rv.layoutManager = LinearLayoutManager(requireContext())
        adapter = HabitsAdapter(
            onToggle = { habit, checked ->
                habit.doneToday = checked
                habit.lastUpdated = System.currentTimeMillis()
                saveAndRefresh()
            },
            onEdit = { habit -> openAddHabitDialog(habit) },
            onDelete = { habit -> confirmDelete(habit) }
        )
        rv.adapter = adapter

        btnAddEmpty.setOnClickListener { openAddHabitDialog() }

        setTodayLabel()
        loadAndMaybeReset()
        refreshUI()
    }

    private fun setTodayLabel() {
        val sdf = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
        tvDate.text = sdf.format(Date())
    }

    private fun loadAndMaybeReset() {
        val todays = prefs.todayString()
        val last = prefs.getLastOpenDate()
        val list = prefs.loadHabits()

        if (last == null || last != todays) {
            list.forEach { it.doneToday = false }
            prefs.setLastOpenDate(todays)
            prefs.saveHabits(list)
        }

        items.clear()
        items.addAll(list)
    }

    private fun refreshUI() {
        // IMPORTANT: pass a COPY so adapter doesn't mutate our list
        adapter.replaceAll(items.toList())

        empty.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
        rv.visibility = if (items.isEmpty()) View.GONE else View.VISIBLE

        val total = items.size
        val done = items.count { it.doneToday }
        val pct = if (total == 0) 0 else (done * 100 / total)
        progress.progress = pct
        tvProgress.text = "Today: $pct% ($done/$total)"
    }

    private fun saveAndRefresh() {
        prefs.saveHabits(items)
        refreshUI()
    }

    private fun confirmDelete(habit: Habit) {
        AlertDialog.Builder(requireContext())
            .setTitle("Delete habit?")
            .setMessage("This will remove “${habit.title}”.")
            .setPositiveButton("Delete") { d, _ ->
                items.removeAll { it.id == habit.id }
                saveAndRefresh()
                d.dismiss()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    /** Add OR Edit dialog; pass habit to edit, or null to add */
    fun openAddHabitDialog(toEdit: Habit? = null) {
        val v = layoutInflater.inflate(R.layout.dialog_habit, null)
        val etTitle = v.findViewById<android.widget.EditText>(R.id.etTitle)
        val etTarget = v.findViewById<android.widget.EditText>(R.id.etTarget)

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
                    android.widget.Toast.makeText(requireContext(), "Title required", android.widget.Toast.LENGTH_SHORT).show()
                    d.dismiss(); return@setPositiveButton
                }

                if (toEdit == null) {
                    items.add(
                        Habit(
                            id = java.util.UUID.randomUUID().toString(),
                            title = title,
                            target = target,
                            doneToday = false,
                            lastUpdated = System.currentTimeMillis()
                        )
                    )
                } else {
                    toEdit.title = title
                    toEdit.target = target
                }

                saveAndRefresh()
                d.dismiss()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
