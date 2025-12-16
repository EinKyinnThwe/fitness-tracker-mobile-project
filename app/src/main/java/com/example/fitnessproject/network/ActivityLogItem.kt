package com.example.fitnessproject.network

import com.google.gson.annotations.SerializedName

data class ActivityLogItem(
    @SerializedName("log_id")
    val logId: Int,
    @SerializedName("activity_type")
    val activityType: String,
    @SerializedName("log_date")
    val logDate: String,
    @SerializedName("duration_minutes")
    val durationMinutes: Int,
    @SerializedName("Distance_km")
    val distanceKm: Double?,
    @SerializedName("steps")
    val steps: Int?,
    @SerializedName("pool_length_m")
    val poolLengthM: Int?,
    @SerializedName("laps")
    val laps: Int?,
    @SerializedName("stroke_type")
    val strokeType: String?
)

data class ActivityHistoryResponse(
    val status: Boolean,
    val data: List<ActivityLogItem>
)

data class ActivityLogItemDetail(
    @SerializedName("log_id")
    val logId: Int,
    @SerializedName("user_id")
    val userId: Int,
    @SerializedName("activity_type")
    val activityType: String,
    @SerializedName("duration_minutes")
    val durationMinutes: Int,
    @SerializedName("distance_km")
    val distanceKm: Double?,
    @SerializedName("calories_burned")
    val caloriesBurned: Int?,
    @SerializedName("steps")
    val steps: Int?,
    @SerializedName("path_polyline")
    val pathPolyline: String?,
    @SerializedName("pool_length_m")
    val poolLengthM: Int?,
    @SerializedName("laps")
    val laps: Int?,
    @SerializedName("stroke_type")
    val strokeType: String?,
    @SerializedName("log_date")
    val logDate: String
)

data class LogDetailResponse(
    @SerializedName("status")
    val status: Boolean,
    @SerializedName("data")
    val data: ActivityLogItemDetail?
)
