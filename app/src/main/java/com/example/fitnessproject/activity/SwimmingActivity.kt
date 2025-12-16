package com.example.fitnessproject.activity

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.fitnessproject.SessionManager
import com.example.fitnessproject.api.ApiClient
import com.example.fitnessproject.databinding.ActivitySwimmingBinding
import com.example.fitnessproject.network.LogActivityRequest
import kotlinx.coroutines.launch

class SwimmingActivity : AppCompatActivity() {
    private lateinit var binding: ActivitySwimmingBinding
    private lateinit var sessionManager: SessionManager
    private var lapCount = 0
    private var poolLengthMeter = 25
    private var strokeType = "Freestyle"
    private var timeHandler = Handler(Looper.getMainLooper())
    private var startTime = 0L
    private var timeInSeconds = 0L
    private var caloriesBurned = 0.0
    private var userWeightKg: Double = 70.0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySwimmingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(this)
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        setUpCustomSpinners()
        setUpClickListener()
        fetchUserProfile()
        fetchMonthlyDuration()
    }

    private fun setUpCustomSpinners() {
        val poolLength = arrayOf("25m", "50m", "75m", "100m")
        val strokeType: Array<String> = arrayOf("Freestyle", "Breaststroke", "Butterfly", "Backstroke")
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, strokeType)
        binding.tvPoolLength.text = poolLength[0]
        binding.tvStrokeType.text = strokeType[0]
        binding.poolLengthSpinnerLayout.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Select Pool Length")
                .setItems(poolLength) {
                    _, which ->
                    val selectedItem = poolLength[which]
                    binding.tvPoolLength.text = selectedItem
                    this.poolLengthMeter = selectedItem.replace("m", "").toInt()
                    updateLapAndDistanceUI()
                }
                .show()
        }
        binding.strokeTypeSpinnerLayout.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Select Stroke Type")
                .setItems(strokeType) {
                    _, which ->
                    val selectedItem = strokeType[which]
                    binding.tvStrokeType.text = selectedItem
                    this@SwimmingActivity.strokeType = selectedItem
                }
                .show()
        }
    }

    private fun updateLapAndDistanceUI() {
        binding.tvLapCount.text = lapCount.toString()
        val totalDistanceMeter = lapCount * poolLengthMeter
        binding.tvDistance.text = "$totalDistanceMeter m"
    }

    private fun setUpClickListener() {
        binding.btnAddLap.setOnClickListener {
            lapCount++
            updateLapAndDistanceUI()
        }
        binding.btnRemoveLap.setOnClickListener {
            if (lapCount > 0) {
                lapCount--
                updateLapAndDistanceUI()
            }
        }
        binding.btnStart.setOnClickListener {
            startTracking()
        }
        binding.btnStop.setOnClickListener {
            stopTracking()
        }
        binding.btnSave.setOnClickListener {
            saveActivity()
        }
    }

    private val timerRunnable = object : Runnable {
        override fun run() {
            timeInSeconds = (System.currentTimeMillis() - startTime) / 1000
            val hour = timeInSeconds / 3600
            val minute = (timeInSeconds % 3600) / 60
            val second = timeInSeconds % 60
            binding.tvTimer.text = String.format("%02d:%02d:%02d", hour, minute, second)
            val metValue = when(strokeType) {
                "Freestyle" -> 7.0
                "Breaststroke" -> 5.5
                "Butterfly" -> 11.0
                "Backstroke" -> 7.0
                else -> 7.0
            }
            val caloriePerMinute = (metValue * userWeightKg * 3.5) / 200
            val caloriePerSecond = caloriePerMinute / 60.0
            caloriesBurned = (timeInSeconds * caloriePerSecond)
            binding.tvCalories.text = "${caloriesBurned.toInt()} kcal"
            timeHandler.postDelayed(this, 1000)
        }

    }

    private fun startTracking() {
        lapCount = 0
        caloriesBurned = 0.0
        updateLapAndDistanceUI()

        startTime = System.currentTimeMillis()
        timeHandler.postDelayed(timerRunnable, 0)
        binding.btnStart.isEnabled = false
        binding.btnStop.isEnabled = true
        binding.btnSave.isEnabled = false
        binding.poolLengthSpinnerLayout.isEnabled = false
        binding.strokeTypeSpinnerLayout.isEnabled = false
    }

    private fun stopTracking() {
        timeHandler.removeCallbacks(timerRunnable)
        binding.btnStop.isEnabled = false
        binding.btnStart.isEnabled = true
        binding.btnSave.isEnabled = true
        binding.poolLengthSpinnerLayout.isEnabled = true
        binding.strokeTypeSpinnerLayout.isEnabled = true
    }

    private fun saveActivity() {
        val userId = sessionManager.getUserId()
        val durationMinute = (timeInSeconds / 60).toInt()
        val distanceKm = (lapCount * poolLengthMeter) / 1000.0
        if (userId == -1 || durationMinute == 0) {
            Toast.makeText(this, "Please record an activity first!", Toast.LENGTH_LONG).show()
            return
        }
        lifecycleScope.launch {
            try {
                val request = LogActivityRequest(
                    user_id = userId,
                    activity_type = "Swimming",
                    duration_minutes = durationMinute,
                    distance_km = distanceKm,
                    calories_burned = caloriesBurned.toInt(),
                    steps = null,
                    path_polyline = null,
                    pool_length_m = poolLengthMeter,
                    laps = lapCount,
                    stroke_type = strokeType
                )
                val response = ApiClient.instance.logActivity(request)
                if (response.isSuccessful && response.body()?.status == true) {
                    Toast.makeText(this@SwimmingActivity, "Swimming Saved!", Toast.LENGTH_LONG).show()
                    finish()
                } else {
                    Toast.makeText(this@SwimmingActivity, "Failed to save swimming activity!",
                        Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@SwimmingActivity, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun fetchMonthlyDuration() {
        val userId = sessionManager.getUserId()
        if (userId == -1) {
            return
        }
        binding.loadingProgressBar.visibility = View.VISIBLE
        binding.contentScrollView.visibility = View.INVISIBLE
        binding.controlsLayout.visibility = View.INVISIBLE
        lifecycleScope.launch {
            try {
                val response = ApiClient.instance.getSwimmingDetails(userId)
                if (response.isSuccessful && response.body()?.status == true) {
                    val data = response.body()!!
                    val monthDuration = data.monthlyDuration
                    val swimmingGoal = data.swimmingGoal
                    binding.tvGoalTitle.text = "Monthly Goal : ${swimmingGoal} min"
                    binding.durationProgressBar.max = swimmingGoal
                    binding.durationProgressBar.progress = monthDuration
                    binding.tvDurationProgress.text = "$monthDuration / $swimmingGoal min"
                }
            } catch (e: Exception) {
                Log.e("SwimmingActivity", "Failed to fetch monthly duration!", e)
                Toast.makeText(this@SwimmingActivity, "Could not load monthly goal!", Toast.LENGTH_LONG).show()
            } finally {
                binding.loadingProgressBar.visibility = View.GONE
                binding.contentScrollView.visibility = View.VISIBLE
                binding.controlsLayout.visibility = View.VISIBLE
            }
        }
    }

    private fun fetchUserProfile() {
        val userId = sessionManager.getUserId()
        if (userId == -1) {
            return
        }
        lifecycleScope.launch {
            try {
                val response = ApiClient.instance.getProfile(userId)
                if (response.isSuccessful && response.body()?.status == true) {
                    response.body()?.data?.weight?.let {
                        userWeightKg = it
                    }
                }
            } catch (e: Exception) {
                Log.e("SwimmingActivity", "Could not fetch user profile for weight!", e)
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

}