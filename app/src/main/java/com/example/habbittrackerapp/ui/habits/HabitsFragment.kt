package com.example.habbittrackerapp.ui.habits

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.RecyclerView
import com.example.habbittrackerapp.R

class HabitsFragment : Fragment(R.layout.fragment_habits) {

    private lateinit var tvProgress: TextView
    private lateinit var rv: RecyclerView
    private lateinit var btnAdd: Button

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        tvProgress = view.findViewById(R.id.tvProgress)
        rv = view.findViewById(R.id.rvHabits)
        btnAdd = view.findViewById(R.id.btnAddHabit)

        // TODO: set adapter, load from prefs, update progress
        btnAdd.setOnClickListener { openAddHabitDialog() }
    }

    fun openAddHabitDialog() {
        // TODO: show dialog for add/edit
    }
}
