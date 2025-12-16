package com.example.fitnessproject.network

import com.google.gson.annotations.SerializedName

data class LogActivityRequest(
    @SerializedName("user_id")
    val user_id: Int,
    @SerializedName("activity_type")
    val activity_type: String,
    @SerializedName("duration_minutes")
    val duration_minutes: Int,
    @SerializedName("distance_km")
    val distance_km: Double?,
    @SerializedName("calories_burned")
    val calories_burned: Int?,
    @SerializedName("steps")
    val steps: Int?,
    @SerializedName("path_polyline")
    val path_polyline: String?,
    @SerializedName("pool_length_m")
    val pool_length_m: Int?,
    @SerializedName("laps")
    val laps: Int?,
    @SerializedName("stroke_type")
    val stroke_type: String?
)
