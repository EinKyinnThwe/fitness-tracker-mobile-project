package com.example.fitnessproject.network

data class ImageUploadedResponse(
    val status: Boolean,
    val message: String,
    val image_url: String? = null
)
