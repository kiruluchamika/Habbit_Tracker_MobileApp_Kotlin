package com.example.habbittrackerapp.ui.profile

import android.app.Activity
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import com.example.habbittrackerapp.R
import com.example.habbittrackerapp.auth.AuthManager
import com.example.habbittrackerapp.data.ProfileStore
import com.example.habbittrackerapp.data.UserProfile
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.io.File
import java.io.FileOutputStream

class ProfileFragment : Fragment(R.layout.fragment_profile) {

    private lateinit var authManager: AuthManager
    private lateinit var profileStore: ProfileStore
    private lateinit var currentProfile: UserProfile
    
    // Views
    private lateinit var ivProfilePicture: ImageView
    private lateinit var tvProfileName: TextView
    private lateinit var tvProfileEmail: TextView
    private lateinit var tvGender: TextView
    private lateinit var tvAge: TextView
    private lateinit var tvBloodType: TextView
    private lateinit var tvHeight: TextView
    private lateinit var tvWeight: TextView
    private lateinit var tvPhoneNumber: TextView
    private lateinit var tvEmergencyContact: TextView
    private lateinit var tvMedicalConditions: TextView
    private lateinit var tvAllergies: TextView
    private lateinit var tvMedications: TextView
    private lateinit var tvBio: TextView
    
    private val imagePickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                saveProfileImage(uri)
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        authManager = AuthManager(requireContext())
        profileStore = ProfileStore(requireContext())
        
        initViews(view)
        loadProfile()
        setupListeners(view)
    }
    
    private fun initViews(view: View) {
        ivProfilePicture = view.findViewById(R.id.ivProfilePicture)
        tvProfileName = view.findViewById(R.id.tvProfileName)
        tvProfileEmail = view.findViewById(R.id.tvProfileEmail)
        tvGender = view.findViewById(R.id.tvGender)
        tvAge = view.findViewById(R.id.tvAge)
        tvBloodType = view.findViewById(R.id.tvBloodType)
        tvHeight = view.findViewById(R.id.tvHeight)
        tvWeight = view.findViewById(R.id.tvWeight)
        tvPhoneNumber = view.findViewById(R.id.tvPhoneNumber)
        tvEmergencyContact = view.findViewById(R.id.tvEmergencyContact)
        tvMedicalConditions = view.findViewById(R.id.tvMedicalConditions)
        tvAllergies = view.findViewById(R.id.tvAllergies)
        tvMedications = view.findViewById(R.id.tvMedications)
        tvBio = view.findViewById(R.id.tvBio)
    }
    
    private fun loadProfile() {
        currentProfile = profileStore.loadProfile()
        
        // If profile is empty, create initial profile from auth data
        if (currentProfile.name.isEmpty()) {
            currentProfile = UserProfile(
                name = authManager.name() ?: "User",
                email = authManager.email() ?: ""
            )
            profileStore.saveProfile(currentProfile)
        }
        
        updateUI()
    }
    
    private fun updateUI() {
        tvProfileName.text = currentProfile.name
        tvProfileEmail.text = currentProfile.email
        tvGender.text = currentProfile.gender
        tvAge.text = currentProfile.age
        tvBloodType.text = currentProfile.bloodType
        
        // Format height and weight
        tvHeight.text = if (currentProfile.height != "-") "${currentProfile.height} cm" else "-"
        tvWeight.text = if (currentProfile.weight != "-") "${currentProfile.weight} kg" else "-"
        
        tvPhoneNumber.text = currentProfile.phoneNumber
        tvEmergencyContact.text = currentProfile.emergencyContact
        tvMedicalConditions.text = currentProfile.medicalConditions
        tvAllergies.text = currentProfile.allergies
        tvMedications.text = currentProfile.medications
        tvBio.text = currentProfile.bio
        
        // Load profile image
        if (currentProfile.profileImagePath.isNotEmpty()) {
            val file = File(currentProfile.profileImagePath)
            if (file.exists()) {
                val bitmap = BitmapFactory.decodeFile(file.absolutePath)
                ivProfilePicture.setImageBitmap(bitmap)
                ivProfilePicture.scaleType = ImageView.ScaleType.CENTER_CROP
            }
        }
    }
    
    private fun setupListeners(view: View) {
        // Back button
        view.findViewById<View>(R.id.btnBack).setOnClickListener {
            parentFragmentManager.popBackStack()
        }
        
        // Profile picture click
        view.findViewById<MaterialCardView>(R.id.cardProfilePicture).setOnClickListener {
            showImagePickerDialog()
        }
        
        // Edit profile button
        view.findViewById<View>(R.id.btnEditProfile).setOnClickListener {
            showEditProfileDialog()
        }
    }
    
    private fun showImagePickerDialog() {
        val options = arrayOf("Choose from Gallery", "Remove Photo")
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Profile Picture")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> openImagePicker()
                    1 -> removeProfileImage()
                }
            }
            .show()
    }
    
    private fun openImagePicker() {
        val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
        imagePickerLauncher.launch(intent)
    }
    
    private fun saveProfileImage(uri: Uri) {
        try {
            val inputStream = requireContext().contentResolver.openInputStream(uri)
            val file = File(requireContext().filesDir, "profile_image.jpg")
            val outputStream = FileOutputStream(file)
            
            inputStream?.copyTo(outputStream)
            inputStream?.close()
            outputStream.close()
            
            profileStore.updateProfileImage(file.absolutePath)
            currentProfile = currentProfile.copy(profileImagePath = file.absolutePath)
            
            val bitmap = BitmapFactory.decodeFile(file.absolutePath)
            ivProfilePicture.setImageBitmap(bitmap)
            ivProfilePicture.scaleType = ImageView.ScaleType.CENTER_CROP
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    private fun removeProfileImage() {
        profileStore.updateProfileImage("")
        currentProfile = currentProfile.copy(profileImagePath = "")
        ivProfilePicture.setImageResource(R.drawable.ic_person)
        ivProfilePicture.scaleType = ImageView.ScaleType.CENTER
    }
    
    private fun showEditProfileDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_edit_profile, null)
        
        val etGender = dialogView.findViewById<EditText>(R.id.etGender)
        val etAge = dialogView.findViewById<EditText>(R.id.etAge)
        val etBloodType = dialogView.findViewById<EditText>(R.id.etBloodType)
        val etHeight = dialogView.findViewById<EditText>(R.id.etHeight)
        val etWeight = dialogView.findViewById<EditText>(R.id.etWeight)
        val etPhoneNumber = dialogView.findViewById<EditText>(R.id.etPhoneNumber)
        val etEmergencyContact = dialogView.findViewById<EditText>(R.id.etEmergencyContact)
        val etMedicalConditions = dialogView.findViewById<EditText>(R.id.etMedicalConditions)
        val etAllergies = dialogView.findViewById<EditText>(R.id.etAllergies)
        val etMedications = dialogView.findViewById<EditText>(R.id.etMedications)
        val etBio = dialogView.findViewById<EditText>(R.id.etBio)
        
        // Pre-fill existing data
        if (currentProfile.gender != "-") etGender.setText(currentProfile.gender)
        if (currentProfile.age != "-") etAge.setText(currentProfile.age)
        if (currentProfile.bloodType != "-") etBloodType.setText(currentProfile.bloodType)
        if (currentProfile.height != "-") etHeight.setText(currentProfile.height)
        if (currentProfile.weight != "-") etWeight.setText(currentProfile.weight)
        if (currentProfile.phoneNumber != "-") etPhoneNumber.setText(currentProfile.phoneNumber)
        if (currentProfile.emergencyContact != "-") etEmergencyContact.setText(currentProfile.emergencyContact)
        if (currentProfile.medicalConditions != "-") etMedicalConditions.setText(currentProfile.medicalConditions)
        if (currentProfile.allergies != "-") etAllergies.setText(currentProfile.allergies)
        if (currentProfile.medications != "-") etMedications.setText(currentProfile.medications)
        if (currentProfile.bio != "-") etBio.setText(currentProfile.bio)
        
        MaterialAlertDialogBuilder(requireContext())
            .setView(dialogView)
            .setPositiveButton("Save") { _, _ ->
                saveProfileChanges(
                    gender = etGender.text.toString().ifEmpty { "-" },
                    age = etAge.text.toString().ifEmpty { "-" },
                    bloodType = etBloodType.text.toString().ifEmpty { "-" },
                    height = etHeight.text.toString().ifEmpty { "-" },
                    weight = etWeight.text.toString().ifEmpty { "-" },
                    phoneNumber = etPhoneNumber.text.toString().ifEmpty { "-" },
                    emergencyContact = etEmergencyContact.text.toString().ifEmpty { "-" },
                    medicalConditions = etMedicalConditions.text.toString().ifEmpty { "-" },
                    allergies = etAllergies.text.toString().ifEmpty { "-" },
                    medications = etMedications.text.toString().ifEmpty { "-" },
                    bio = etBio.text.toString().ifEmpty { "-" }
                )
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun saveProfileChanges(
        gender: String,
        age: String,
        bloodType: String,
        height: String,
        weight: String,
        phoneNumber: String,
        emergencyContact: String,
        medicalConditions: String,
        allergies: String,
        medications: String,
        bio: String
    ) {
        currentProfile = currentProfile.copy(
            gender = gender,
            age = age,
            bloodType = bloodType,
            height = height,
            weight = weight,
            phoneNumber = phoneNumber,
            emergencyContact = emergencyContact,
            medicalConditions = medicalConditions,
            allergies = allergies,
            medications = medications,
            bio = bio
        )
        
        profileStore.saveProfile(currentProfile)
        updateUI()
    }
}

