package com.example.fitnessproject.network

import com.google.gson.annotations.SerializedName

data class RunningDetailsResponse(
    val status: Boolean,
    @SerializedName("weekly_distance")
    val weeklyDistance: Float,
    @SerializedName("running_goal")
    val runningGoal: Float
)
