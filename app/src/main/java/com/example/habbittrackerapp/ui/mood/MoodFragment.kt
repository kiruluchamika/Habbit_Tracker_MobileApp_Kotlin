package com.example.habbittrackerapp.ui.mood

import android.os.Bundle
import android.view.View
import android.widget.Button
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.RecyclerView
import com.example.habbittrackerapp.R

class MoodFragment : Fragment(R.layout.fragment_mood) {

    private lateinit var btnAddMood: Button
    private lateinit var rv: RecyclerView

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        btnAddMood = view.findViewById(R.id.btnAddMood)
        rv = view.findViewById(R.id.rvMood)

        // TODO: set adapter, load entries from prefs
        btnAddMood.setOnClickListener { openAddMoodDialog() }
    }

    fun openAddMoodDialog() {
        // TODO: emoji picker + note dialog
    }
}
