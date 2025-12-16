package com.example.fitnessproject.network

import com.google.gson.annotations.SerializedName

data class CyclingDetailsResponse(
    val status: Boolean,
    @SerializedName("monthly_distance")
    val monthlyDistance: Float,
    @SerializedName("cycling_goal")
    val cyclingGoal: Float
)
