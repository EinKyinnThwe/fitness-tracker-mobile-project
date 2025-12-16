package com.example.fitnessproject.network

import com.google.gson.annotations.SerializedName

data class WalkingDetailsResponse(
    val status: Boolean,
    @SerializedName("total_steps")
    val totalSteps : Int,
    @SerializedName("steps_goal")
    val stepsGoal: Int
)
