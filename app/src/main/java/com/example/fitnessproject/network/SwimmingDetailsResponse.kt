package com.example.fitnessproject.network

import com.google.gson.annotations.SerializedName

data class SwimmingDetailsResponse(
    val status: Boolean,
    @SerializedName("monthly_duration")
    val monthlyDuration: Int,
    @SerializedName("swimming_goal")
    val swimmingGoal: Int
)
