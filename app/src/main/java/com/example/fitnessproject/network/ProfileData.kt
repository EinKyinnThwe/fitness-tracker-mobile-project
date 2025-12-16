package com.example.fitnessproject.network

data class ProfileData(
    val username: String,
    val email: String,
    val weight: Double?,
    val height: Double?,
    val profile_image_url: String?
)

// The response wrapper for the GET request
data class ProfileResponse(
    val status: Boolean,
    val message: String,
    val data: ProfileData?,
    val newUsername: String?
)

// The request body for the POST (update) request
data class UpdateProfileRequest(
    val user_id: Int,
    val username: String,
    val weight: Double,
    val height: Double
)
