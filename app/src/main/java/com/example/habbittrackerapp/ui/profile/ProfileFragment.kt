package com.example.habbittrackerapp.ui.profile

import android.app.Activity
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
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
    
    // Country codes data
    private val countryCodes = mapOf(
        "Sri Lanka" to "+94",
        "India" to "+91",
        "USA" to "+1",
        "UK" to "+44",
        "Australia" to "+61",
        "Canada" to "+1",
        "Germany" to "+49",
        "France" to "+33",
        "Japan" to "+81",
        "China" to "+86",
        "Brazil" to "+55",
        "Russia" to "+7",
        "South Korea" to "+82",
        "Italy" to "+39",
        "Spain" to "+34"
    )
    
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
    
    override fun onResume() {
        super.onResume()
        // Reload profile when returning to this fragment
        loadProfile()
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
                try {
                    val bitmap = BitmapFactory.decodeFile(file.absolutePath)
                    if (bitmap != null) {
                        ivProfilePicture.setImageBitmap(bitmap)
                        ivProfilePicture.scaleType = ImageView.ScaleType.CENTER_CROP
                        // Remove tint when showing custom image
                        ivProfilePicture.imageTintList = null
                    } else {
                        // Fallback to default icon if bitmap is null
                        ivProfilePicture.setImageResource(R.drawable.ic_person)
                        ivProfilePicture.imageTintList = ContextCompat.getColorStateList(requireContext(), R.color.reminder_text_primary)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    // Fallback to default icon on error
                    ivProfilePicture.setImageResource(R.drawable.ic_person)
                    ivProfilePicture.imageTintList = ContextCompat.getColorStateList(requireContext(), R.color.reminder_text_primary)
                }
            } else {
                // File doesn't exist, use default icon
                ivProfilePicture.setImageResource(R.drawable.ic_person)
                ivProfilePicture.imageTintList = ContextCompat.getColorStateList(requireContext(), R.color.reminder_text_primary)
            }
        } else {
            // No profile image path, use default icon
            ivProfilePicture.setImageResource(R.drawable.ic_person)
            ivProfilePicture.imageTintList = ContextCompat.getColorStateList(requireContext(), R.color.reminder_text_primary)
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
            
            // Reload the profile to ensure it's updated
            loadProfile()
            
            // Also directly update the image view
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
        
        // Get all input fields
        val etGender = dialogView.findViewById<AutoCompleteTextView>(R.id.etGender)
        val etAge = dialogView.findViewById<EditText>(R.id.etAge)
        val etBloodType = dialogView.findViewById<AutoCompleteTextView>(R.id.etBloodType)
        val etHeight = dialogView.findViewById<EditText>(R.id.etHeight)
        val etWeight = dialogView.findViewById<EditText>(R.id.etWeight)
        val etCountryCode = dialogView.findViewById<AutoCompleteTextView>(R.id.etCountryCode)
        val etPhoneNumber = dialogView.findViewById<EditText>(R.id.etPhoneNumber)
        val etEmergencyCountryCode = dialogView.findViewById<AutoCompleteTextView>(R.id.etEmergencyCountryCode)
        val etEmergencyContact = dialogView.findViewById<EditText>(R.id.etEmergencyContact)
        val etMedicalConditions = dialogView.findViewById<EditText>(R.id.etMedicalConditions)
        val etAllergies = dialogView.findViewById<EditText>(R.id.etAllergies)
        val etMedications = dialogView.findViewById<EditText>(R.id.etMedications)
        val etBio = dialogView.findViewById<EditText>(R.id.etBio)
        
        // Setup dropdowns
        setupGenderDropdown(etGender)
        setupBloodTypeDropdown(etBloodType)
        setupCountryCodeDropdown(etCountryCode)
        setupCountryCodeDropdown(etEmergencyCountryCode)
        
        // Add listeners for country code selection
        etCountryCode.setOnItemClickListener { _, _, position, _ ->
            val selectedCountry = etCountryCode.adapter.getItem(position).toString()
            val countryCode = countryCodes[selectedCountry] ?: ""
            etPhoneNumber.hint = "Phone Number ($countryCode)"
        }
        
        etEmergencyCountryCode.setOnItemClickListener { _, _, position, _ ->
            val selectedCountry = etEmergencyCountryCode.adapter.getItem(position).toString()
            val countryCode = countryCodes[selectedCountry] ?: ""
            etEmergencyContact.hint = "Emergency Contact ($countryCode)"
        }
        
        // Pre-fill existing data
        if (currentProfile.gender != "-") etGender.setText(currentProfile.gender)
        if (currentProfile.age != "-") etAge.setText(currentProfile.age)
        if (currentProfile.bloodType != "-") etBloodType.setText(currentProfile.bloodType)
        if (currentProfile.height != "-") etHeight.setText(currentProfile.height)
        if (currentProfile.weight != "-") etWeight.setText(currentProfile.weight)
        
        // Parse phone numbers with country codes
        val phoneParts = parsePhoneNumber(currentProfile.phoneNumber)
        etCountryCode.setText(phoneParts.first)
        etPhoneNumber.setText(phoneParts.second)
        
        val emergencyParts = parsePhoneNumber(currentProfile.emergencyContact)
        etEmergencyCountryCode.setText(emergencyParts.first)
        etEmergencyContact.setText(emergencyParts.second)
        
        if (currentProfile.medicalConditions != "-") etMedicalConditions.setText(currentProfile.medicalConditions)
        if (currentProfile.allergies != "-") etAllergies.setText(currentProfile.allergies)
        if (currentProfile.medications != "-") etMedications.setText(currentProfile.medications)
        if (currentProfile.bio != "-") etBio.setText(currentProfile.bio)
        
        MaterialAlertDialogBuilder(requireContext())
            .setView(dialogView)
            .setPositiveButton("Save") { _, _ ->
                if (validateInputs(etGender, etAge, etBloodType, etHeight, etWeight, etPhoneNumber, etEmergencyContact)) {
                    val countryCode = countryCodes[etCountryCode.text.toString()] ?: ""
                    val emergencyCountryCode = countryCodes[etEmergencyCountryCode.text.toString()] ?: ""
                    
                    saveProfileChanges(
                        gender = etGender.text.toString().ifEmpty { "-" },
                        age = etAge.text.toString().ifEmpty { "-" },
                        bloodType = etBloodType.text.toString().ifEmpty { "-" },
                        height = etHeight.text.toString().ifEmpty { "-" },
                        weight = etWeight.text.toString().ifEmpty { "-" },
                        phoneNumber = if (etPhoneNumber.text.toString().isNotEmpty()) "$countryCode ${etPhoneNumber.text}" else "-",
                        emergencyContact = if (etEmergencyContact.text.toString().isNotEmpty()) "$emergencyCountryCode ${etEmergencyContact.text}" else "-",
                        medicalConditions = etMedicalConditions.text.toString().ifEmpty { "-" },
                        allergies = etAllergies.text.toString().ifEmpty { "-" },
                        medications = etMedications.text.toString().ifEmpty { "-" },
                        bio = etBio.text.toString().ifEmpty { "-" }
                    )
                }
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
    
    private fun setupGenderDropdown(etGender: AutoCompleteTextView) {
        val genderOptions = arrayOf("Male", "Female", "Other")
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, genderOptions)
        etGender.setAdapter(adapter)
    }
    
    private fun setupBloodTypeDropdown(etBloodType: AutoCompleteTextView) {
        val bloodTypeOptions = arrayOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-")
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, bloodTypeOptions)
        etBloodType.setAdapter(adapter)
    }
    
    private fun setupCountryCodeDropdown(etCountryCode: AutoCompleteTextView) {
        val countryOptions = countryCodes.keys.toTypedArray()
        val adapter = object : ArrayAdapter<String>(requireContext(), R.layout.item_country_dropdown, countryOptions) {
            override fun getView(position: Int, convertView: android.view.View?, parent: android.view.ViewGroup): android.view.View {
                val view = convertView ?: layoutInflater.inflate(R.layout.item_country_dropdown, parent, false)
                val countryName = getItem(position) ?: ""
                val countryCode = countryCodes[countryName] ?: ""
                
                view.findViewById<TextView>(R.id.tvCountryName).text = countryName
                view.findViewById<TextView>(R.id.tvCountryCode).text = countryCode
                
                return view
            }
        }
        etCountryCode.setAdapter(adapter)
        
        // Set minimum width to ensure country codes fit
        etCountryCode.minWidth = 120
    }
    
    private fun parsePhoneNumber(phoneNumber: String): Pair<String, String> {
        if (phoneNumber == "-" || phoneNumber.isEmpty()) return Pair("", "")
        
        // Find matching country code
        for ((country, code) in countryCodes) {
            if (phoneNumber.startsWith(code)) {
                val number = phoneNumber.substring(code.length).trim()
                return Pair(country, number)
            }
        }
        
        // If no country code found, return as is
        return Pair("", phoneNumber)
    }
    
    private fun validateInputs(
        etGender: AutoCompleteTextView,
        etAge: EditText,
        etBloodType: AutoCompleteTextView,
        etHeight: EditText,
        etWeight: EditText,
        etPhoneNumber: EditText,
        etEmergencyContact: EditText
    ): Boolean {
        var isValid = true
        
        // Validate Gender
        val gender = etGender.text.toString()
        if (gender.isNotEmpty() && !arrayOf("Male", "Female", "Other").contains(gender)) {
            etGender.error = "Please select Male, Female, or Other"
            isValid = false
        }
        
        // Validate Age
        val ageText = etAge.text.toString()
        if (ageText.isNotEmpty()) {
            val age = ageText.toIntOrNull()
            if (age == null || age < 3 || age > 110) {
                etAge.error = "Age must be between 3 and 110"
                isValid = false
            }
        }
        
        // Validate Blood Type
        val bloodType = etBloodType.text.toString()
        if (bloodType.isNotEmpty() && !arrayOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-").contains(bloodType)) {
            etBloodType.error = "Please select a valid blood type"
            isValid = false
        }
        
        // Validate Height
        val heightText = etHeight.text.toString()
        if (heightText.isNotEmpty()) {
            val height = heightText.toDoubleOrNull()
            if (height == null || height < 30 || height > 300) {
                etHeight.error = "Height must be between 30 and 300 cm"
                isValid = false
            }
        }
        
        // Validate Weight
        val weightText = etWeight.text.toString()
        if (weightText.isNotEmpty()) {
            val weight = weightText.toDoubleOrNull()
            if (weight == null || weight < 5 || weight > 500) {
                etWeight.error = "Weight must be between 5 and 500 kg"
                isValid = false
            }
        }
        
        // Validate Phone Number
        val phoneText = etPhoneNumber.text.toString()
        if (phoneText.isNotEmpty() && (phoneText.length < 7 || phoneText.length > 15)) {
            etPhoneNumber.error = "Phone number must be 7-15 digits"
            isValid = false
        }
        
        // Validate Emergency Contact
        val emergencyText = etEmergencyContact.text.toString()
        if (emergencyText.isNotEmpty() && (emergencyText.length < 7 || emergencyText.length > 15)) {
            etEmergencyContact.error = "Emergency contact must be 7-15 digits"
            isValid = false
        }
        
        return isValid
    }
}

