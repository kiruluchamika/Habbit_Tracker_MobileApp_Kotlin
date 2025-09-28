package com.example.habbittrackerapp.ui.hydration

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.example.habbittrackerapp.R

class HydrationFragment : Fragment(R.layout.fragment_hydration) {

    private lateinit var tvGoal: TextView
    private lateinit var tvConsumed: TextView
    private lateinit var btnAdd250: Button
    private lateinit var btnAdd500: Button

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        tvGoal = view.findViewById(R.id.tvGoal)
        tvConsumed = view.findViewById(R.id.tvConsumed)
        btnAdd250 = view.findViewById(R.id.btnAdd250)
        btnAdd500 = view.findViewById(R.id.btnAdd500)

        // TODO: load today's hydration state from prefs

        btnAdd250.setOnClickListener { addWater(250) }
        btnAdd500.setOnClickListener { addWater(500) }
    }

    fun addWater(ml: Int) {
        // TODO: update prefs + UI
    }
}
