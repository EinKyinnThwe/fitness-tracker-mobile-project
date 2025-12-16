package com.example.fitnessproject.api

import com.example.fitnessproject.network.ActivityHistoryResponse
import com.example.fitnessproject.network.AllGoalsResponse
import com.example.fitnessproject.network.CyclingDetailsResponse
import com.example.fitnessproject.network.WalkingDetailsResponse
import com.example.fitnessproject.network.GenericApiResponse
import com.example.fitnessproject.network.ImageUploadedResponse
import com.example.fitnessproject.network.LogActivityRequest
import com.example.fitnessproject.network.LogDetailResponse
import com.example.fitnessproject.network.LoginRequest
import com.example.fitnessproject.network.LoginResponse
import com.example.fitnessproject.network.ProfileResponse
import com.example.fitnessproject.network.RegisterRequest
import com.example.fitnessproject.network.RegisterResponse
import com.example.fitnessproject.network.RunningDetailsResponse
import com.example.fitnessproject.network.SwimmingDetailsResponse
import com.example.fitnessproject.network.UpdateGoalRequest
import com.example.fitnessproject.network.UpdateProfileRequest
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Query

interface ApiService {
    @POST("register.php")
    suspend fun registerUser(
        @Body requestBody: RegisterRequest
    ) : Response<RegisterResponse>

    @POST("login.php")
    suspend fun loginUser(
        @Body requestBody: LoginRequest
    ) : Response<LoginResponse>

    @GET("profile.php")
    suspend fun getProfile(
        @Query("user_id") userId: Int
    ) : Response<ProfileResponse>

    @POST("profile.php")
    suspend fun updateProfile(
        @Body request: UpdateProfileRequest
    ) : Response<GenericApiResponse>

    @Multipart
    @POST("upload_profile_image.php")
    suspend fun uploadProfileImage(
        @Part("user_id") userId: RequestBody,
        @Part image: MultipartBody.Part
    ) : Response<ImageUploadedResponse>

    @GET("get_walking_details.php")
    suspend fun getWalkingDetails(
        @Query("user_id") userId: Int
    ) : Response<WalkingDetailsResponse>

    @POST("log_activity.php")
    suspend fun logActivity(
        @Body request: LogActivityRequest
    ) : Response<GenericApiResponse>

    @GET("get_running_details.php")
    suspend fun getRunningDetails(
        @Query("user_id") userId: Int
    ) : Response<RunningDetailsResponse>

    @GET("get_cycling_details.php")
    suspend fun getCyclingDetails(
        @Query("user_id") userId: Int
    ) : Response<CyclingDetailsResponse>

    @GET("get_swimming_details.php")
    suspend fun getSwimmingDetails(
        @Query("user_id") userId: Int
    ) : Response<SwimmingDetailsResponse>

    @GET("get_activity_history.php")
    suspend fun getActivityHistory(
        @Query("user_id")
        userId: Int,
        @Query("filter")
        filter: String
    ) : Response<ActivityHistoryResponse>

    @GET("get_log_detail.php")
    suspend fun getLogDetail(
        @Query("log_id")
        logId: Int,
        @Query("type")
        activityType: String
    ) : Response<LogDetailResponse>

    @GET("get_all_goals_summary.php")
    suspend fun getAllGoalSummary(
        @Query("user_id")
        userId: Int
    ) : Response<AllGoalsResponse>

    @POST("goals_manager.php")
    suspend fun updateGoal(
        @Body request: UpdateGoalRequest
    ) : Response<GenericApiResponse>
}