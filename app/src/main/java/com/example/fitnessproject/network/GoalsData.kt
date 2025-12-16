package com.example.fitnessproject.network

import com.google.gson.annotations.SerializedName

data class GoalValues(
    @SerializedName("daily_steps")
    val dailyStepsGoal: Int,
    @SerializedName("weekly_running_distance")
    val weeklyRunningGoal: Float,
    @SerializedName("monthly_cycling_distance")
    val monthlyCyclingGoal: Float,
    @SerializedName("monthly_swimming_duration")
    val monthlySwimmingGoal: Int
)

data class GoalProgress(
    @SerializedName("daily_steps")
    val dailyStepsProgress: Int,
    @SerializedName("weekly_running_distance")
    val weeklyRunningProgress: Float,
    @SerializedName("monthly_cycling_distance")
    val monthlyCyclingProgress: Float,
    @SerializedName("monthly_swimming_duration")
    val monthlySwimmingProgress: Int
)

data class AllGoalsResponse(
    @SerializedName("status")
    val status: Boolean,
    @SerializedName("goals")
    val goals: GoalValues?,
    @SerializedName("progress")
    val progress: GoalProgress?
)

data class UpdateGoalRequest(
    @SerializedName("user_id")
    val user_id: Int,
    @SerializedName("goal_type")
    val goal_type: String,
    @SerializedName("goal_value")
    val goal_vlaue: Float
)
