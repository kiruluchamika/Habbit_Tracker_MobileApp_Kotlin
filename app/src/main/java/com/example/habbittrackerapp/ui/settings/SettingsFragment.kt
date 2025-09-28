package com.example.habbittrackerapp.ui.settings

import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.fragment.app.Fragment
import com.example.habbittrackerapp.R

class SettingsFragment : Fragment(R.layout.fragment_settings) {

    private lateinit var etGoal: EditText
    private lateinit var etInterval: EditText
    private lateinit var swReminders: Switch
    private lateinit var btnSave: Button
    private lateinit var btnSignOut: Button

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        etGoal = view.findViewById(R.id.etGoal)
        etInterval = view.findViewById(R.id.etInterval)
        swReminders = view.findViewById(R.id.swReminders)
        btnSave = view.findViewById(R.id.btnSave)
        btnSignOut = view.findViewById(R.id.btnSignOut)

        // TODO: load current values from Prefs/AuthManager

        btnSave.setOnClickListener {
            // TODO: save goal + interval + reminders to Prefs
            Toast.makeText(requireContext(), "Saved.", Toast.LENGTH_SHORT).show()
        }
        btnSignOut.setOnClickListener {
            // TODO: AuthManager.signOut(); go to SignInActivity
        }
    }
}
