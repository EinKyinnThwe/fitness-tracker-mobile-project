package com.example.fitnessproject

import android.Manifest
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import coil.load
import com.example.fitnessproject.api.ApiClient
import com.example.fitnessproject.databinding.FragmentProfileBinding
import com.example.fitnessproject.network.UpdateProfileRequest
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.IOException

class ProfileFragment: Fragment() {
    private var _binding : FragmentProfileBinding? = null
    private val binding get() = _binding!!

    private lateinit var sessionManager: SessionManager
    private var userId: Int = -1

    // Activity Result Launchers for picking image and requesting permission
    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) {
        uri: Uri? ->
        uri?.let {
            binding.profileImage.setImageURI(it)
            uploadImage(it)
        }
    }

    private val requestPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        isGranted: Boolean ->
        if (isGranted) {
            pickImageLauncher.launch("image/*")
        } else {
            Toast.makeText(context, "Permission denied to read storage", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        sessionManager = SessionManager(requireContext())
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setUpUserDetailsFromSession()
        fetchProfileData()

        binding.profileImage.setOnClickListener {
            requestPermissionLauncher.launch(Manifest.permission.READ_MEDIA_IMAGES)
        }

        binding.logoutBtn.setOnClickListener {
            (activity as? HomeActivity)?.logoutUser()
        }

        binding.btnSaveProfile.setOnClickListener {
            saveProfileData()
        }
    }

    // Upload Image
    private fun uploadImage(imageUri: Uri) {
        if (userId == -1) {
            Toast.makeText(context, "User not logged in.", Toast.LENGTH_SHORT).show()
            return
        }

        binding.progressBar.isVisible = true
        lifecycleScope.launch {
            try {
                // Convert Uri to MultipartBody.Part
                val inputStream = requireContext().contentResolver.openInputStream(imageUri)
                val fileBytes = inputStream?.readBytes()
                inputStream?.close()

                if (fileBytes != null) {
                    val requestFile = fileBytes.toRequestBody("image/*".toMediaTypeOrNull())
                    val body = MultipartBody.Part.createFormData("profile_image", "image.jpg", requestFile)
                    val userIdBody = userId.toString().toRequestBody("text/plain".toMediaTypeOrNull())

                    // Make the API call
                    val response = ApiClient.instance.uploadProfileImage(userIdBody, body)
                    if (response.isSuccessful && response.body()?.status == true) {
                        Toast.makeText(context, "Image uploaded successfully!", Toast.LENGTH_SHORT).show()
                        val newImageUrl = ApiClient.BASE_URL + (response.body()?.image_url ?: "")
                        binding.profileImage.load(newImageUrl)
                    } else {
                        val errorBody = response.errorBody()?.string() ?: response.body()?.message ?: "Unknown Error"
                        Log.e("ProfileFragmentUpload", "Upload Failed: $errorBody")
                        Toast.makeText(context, "Image upload Failed!", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                binding.progressBar.isVisible = false
            }
        }
    }

    // Set Up User Details from Session
    private fun setUpUserDetailsFromSession() {
        val userDetails = sessionManager.getUserDetails()
        userId = userDetails[SessionManager.KEY_USER_ID]?.toIntOrNull() ?: -1
        binding.tvEmail.text = userDetails[SessionManager.KEY_EMAIL]
        binding.tvUsername.setText(userDetails[SessionManager.KEY_USERNAME])
    }

    // Save Profile Data
    private fun saveProfileData() {
        val username = binding.tvUsername.text.toString().trim()
        val weightStr = binding.etWeight.text.toString()
        val heightStr = binding.etHeight.text.toString()

        if (username.isBlank() || weightStr.isBlank() || heightStr.isBlank()) {
            Toast.makeText(context, "Username, Weight and Height can't be empty!", Toast.LENGTH_SHORT).show()
            return
        }

        val weight = weightStr.toDoubleOrNull()
        val height = heightStr.toDoubleOrNull()

        if (userId == -1 || weight == null || height == null) {
            Toast.makeText(context, "Invalid Data!", Toast.LENGTH_SHORT).show()
            return
        }

        val request = UpdateProfileRequest(user_id = userId, username = username, weight = weight, height = height)
        lifecycleScope.launch {
            try {
                val response = ApiClient.instance.updateProfile(request)
                if (response.isSuccessful && response.body()?.status == true) {
                    val newUsername = response.body()?.newUsername
                    if (newUsername != null) {
                        sessionManager.updateUsername(newUsername)
                    }
                    Toast.makeText(context, "Profile Updated Successfully!", Toast.LENGTH_SHORT).show()
                    binding.btnSaveProfile.text = "UPDATE"
                } else {
                    Toast.makeText(context, "Failed to updated profile!", Toast.LENGTH_SHORT).show()
                }
            } catch (e: IOException) {
                Toast.makeText(context, "Network Error: Please check your internet connection!",
                    Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Fetch Profile Data
    private fun fetchProfileData() {
        if (userId == -1) return
        binding.progressBar.isVisible = true
        binding.profileContent.isVisible = false
        lifecycleScope.launch {
            try {
                val response = ApiClient.instance.getProfile(userId)
                binding.progressBar.isVisible = false
                binding.profileContent.isVisible = true

                if (response.isSuccessful && response.body()?.status == true) {
                    val profileData = response.body()?.data
                    profileData?.let {
                        // Load image profile is using Coil
                        if (!it.profile_image_url.isNullOrEmpty()) {
                            val fullImageUrl = ApiClient.BASE_URL + it.profile_image_url
                            binding.profileImage.load(fullImageUrl) {
                                placeholder(R.drawable.baseline_person_24)
                                error(R.drawable.baseline_person_24)
                            }
                        }
                        if (it.weight != null) {
                            binding.etWeight.setText(it.weight.toString())
                            binding.etHeight.setText(it.height.toString())
                            binding.btnSaveProfile.text = "UPDATE"
                        } else {
                            binding.btnSaveProfile.text = "SAVE"
                        }
                    }
                } else {
                    Toast.makeText(context, "Failed to Fetch Profile!", Toast.LENGTH_SHORT).show()
                }
            } catch (e: IOException) {
                Toast.makeText(context, "Network Error: Please check your internet connection!",
                    Toast.LENGTH_SHORT).show()
            }
        }
    }


    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}