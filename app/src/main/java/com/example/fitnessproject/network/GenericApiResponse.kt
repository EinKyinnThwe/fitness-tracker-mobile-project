package com.example.fitnessproject.network

import com.google.gson.annotations.SerializedName

data class GenericApiResponse(
    @SerializedName("status")
    val status: Boolean,
    @SerializedName("message")
    val message: String,
    @SerializedName("newUsername")
    val newUsername: String
)
