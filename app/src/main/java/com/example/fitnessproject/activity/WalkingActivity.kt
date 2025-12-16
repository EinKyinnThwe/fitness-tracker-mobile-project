package com.example.fitnessproject.activity

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.fitnessproject.R
import com.example.fitnessproject.SessionManager
import com.example.fitnessproject.api.ApiClient
import com.example.fitnessproject.databinding.ActivityWalkingBinding
import com.example.fitnessproject.network.LogActivityRequest
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.Polyline
import com.google.android.gms.maps.model.PolylineOptions
import com.google.maps.android.PolyUtil
import kotlinx.coroutines.launch

class WalkingActivity : AppCompatActivity(), OnMapReadyCallback, SensorEventListener {
    private val TAG = "WalkingActivityDebug"
    private lateinit var binding: ActivityWalkingBinding
    private lateinit var sessionManager: SessionManager
    private var googleMap: GoogleMap? = null

    private lateinit var fusedLocationProviderClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback
    private val pathPoints = mutableListOf<LatLng>()
    private var polyline: Polyline?= null
    private var sensorManager: SensorManager? = null
    private var stepCounterSensor: Sensor? = null
    private var initialStepCount: Float = -1f
    private var currentSessionSteps: Int = 0
    private var timerHandler = Handler(Looper.getMainLooper())
    private var startTime = 0L
    private var timeInSeconds = 0L
    private var caloriesBurned = 0.0
    private var currentLocationMarker: Marker? = null
    private var initialDailySteps = 0
    private var stepGoal: Int = 10000

    private val locationPermissionRequest = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        isGranted ->
        if (isGranted) {
            enableMyLocationOnMap()
        }
    }

    private val activityRecognitionPermissionRequest = registerForActivityResult(
        ActivityResultContracts.RequestPermission()) {
        isGranted ->
        if (isGranted) {
            startStepCounter()
        } else {
            Toast.makeText(this, "Step counting permission denied!", Toast.LENGTH_LONG).show()
        }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWalkingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(this)
        fusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(this)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        binding.mapView.onCreate(savedInstanceState)
        binding.mapView.getMapAsync(this)

        fetchDailySteps()
        setUpClickListener()
        setUpLocationCallBack()
    }

    private fun fetchDailySteps() {
        val userId = sessionManager.getUserId()
        if (userId == -1) {
            return
        }

        binding.loadingProgressBar.visibility = View.VISIBLE
        binding.controlsLayout.visibility = View.INVISIBLE

        lifecycleScope.launch {
            try {
                val response = ApiClient.instance.getWalkingDetails(userId)
                if (response.isSuccessful && response.body()?.status == true) {
                    val data = response.body()!!

                    initialDailySteps = data.totalSteps
                    stepGoal = if (data.stepsGoal > 0) {
                        data.stepsGoal
                    } else {
                        10000
                    }

                    Log.d(TAG, "Fetched from server -> initialDailySteps: $initialDailySteps, stepGoal: $stepGoal")

                    binding.tvGoalTitle.text = "Daily Goal: $stepGoal Steps"
                    binding.stepsProgressBar.max = stepGoal
                    binding.stepsProgressBar.progress = initialDailySteps
                    binding.tvStepsCount.text = "$initialDailySteps / $stepGoal"
                } else {
                    Toast.makeText(this@WalkingActivity, "Could not load daily goal!", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e("Walking Activity:", "Failed to fetch daily steps!", e)
                Toast.makeText(this@WalkingActivity, "Error Loading Goal: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                binding.loadingProgressBar.visibility = View.GONE
                binding.controlsLayout.visibility = View.VISIBLE
            }
        }
    }

    private fun setUpClickListener() {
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

    private fun startTracking() {
        pathPoints.clear()
        polyline?.remove()
        currentLocationMarker?.remove()
        currentLocationMarker = null
        val polyLineOptions = PolylineOptions().color(ContextCompat.getColor(this, R.color.midnightNavy)).width(10f)
        polyline = googleMap?.addPolyline(polyLineOptions)
        startLocationUpdates()
        startTimer()
        initialStepCount = -1f
        currentSessionSteps = 0
        caloriesBurned = 0.0

        activityRecognitionPermissionRequest.launch(Manifest.permission.ACTIVITY_RECOGNITION)
        binding.tvCalories.text = "0.0 kcal"
        binding.tvTimer.text = "00:00:00"
        binding.btnStart.isEnabled = false
        binding.btnStop.isEnabled = true
        binding.btnSave.isEnabled = false
    }

    private fun stopTracking() {
        stopLocationUpdates()
        stopTimer()
        stopStepCounter()
        binding.btnStop.isEnabled = false
        binding.btnStart.isEnabled = true
        binding.btnSave.isEnabled = true
    }

    private fun saveActivity() {
        val userId = sessionManager.getUserId()
        val durationMinutes = (timeInSeconds / 60).toInt()
        if (userId == -1 || durationMinutes == 0) {
            Toast.makeText(this, "Please record an activity first.", Toast.LENGTH_LONG).show()
            return
        }
        lifecycleScope.launch {
            try {
                val encodedPath = if (pathPoints.isNotEmpty()) {
                    PolyUtil.encode(pathPoints)
                } else {
                    null
                }
                val request = LogActivityRequest(
                    user_id = userId,
                    activity_type = "Walking",
                    duration_minutes = durationMinutes,
                    calories_burned = caloriesBurned.toInt(),
                    distance_km = null,
                    steps = currentSessionSteps,
                    path_polyline = encodedPath,
                    pool_length_m = null,
                    laps = null,
                    stroke_type = null
                )
                val response = ApiClient.instance.logActivity(request)
                if (response.isSuccessful && response.body()?.status == true) {
                    Toast.makeText(this@WalkingActivity, "Walk Save!", Toast.LENGTH_LONG).show()
                    finish()
                } else {
                    Toast.makeText(this@WalkingActivity, "Failed to save activity!", Toast.LENGTH_LONG).show()
                }
            }catch (e: Exception) {
                Toast.makeText(this@WalkingActivity, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onMapReady(map: GoogleMap) {
        googleMap = map
        val yangon = LatLng(16.8409, 96.1735)
        googleMap?.moveCamera(CameraUpdateFactory.newLatLngZoom(yangon, 12f))
        locationPermissionRequest.launch(Manifest.permission.ACCESS_FINE_LOCATION)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {

    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_STEP_COUNTER) {
            val totalStepReboot = event.values[0]
            if (initialStepCount == -1f) {
                initialStepCount = totalStepReboot
            }
            currentSessionSteps = (totalStepReboot - initialStepCount).toInt()
            Log.d(TAG, "Sensor Changed -> totalSinceReboot: $totalStepReboot, initialStepCount: $initialStepCount, currentSessionSteps: $currentSessionSteps")
            //val combinedSteps = initialDailySteps + currentSessionSteps
            val totalStepsToday = initialDailySteps + currentSessionSteps
            val safeSteps = totalStepsToday.coerceAtMost(stepGoal)
            binding.stepsProgressBar.progress = safeSteps
            binding.tvStepsCount.text = "$safeSteps / $stepGoal"
            Log.d(TAG, "UI Updated -> combinedSteps: $safeSteps")
            caloriesBurned = currentSessionSteps * 0.04
            binding.tvCalories.text = String.format("%.1f kcal", caloriesBurned)
        }
    }

    @SuppressLint("MissingPermission")
    private fun enableMyLocationOnMap() {
        //googleMap?.isMyLocationEnabled = true
        googleMap?.isMyLocationEnabled = true
        fusedLocationProviderClient.lastLocation.addOnSuccessListener {
            location ->
            if (location != null) {
                val currentLatLng = LatLng(location.latitude, location.longitude)
                googleMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(currentLatLng, 15f))
            }
        }
    }

    private fun setUpLocationCallBack() {
        locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                locationResult.lastLocation?.let {
                    location ->
                    val newPoint = LatLng(location.latitude, location.longitude)
//                    if (currentLocationMarker == null) {
//                        val markerOptions = MarkerOptions()
//                            .position(newPoint)
//                            .title("Your Location")
//                            .icon(BitmapDescriptorFactory.fromResource(R.drawable.place))
//                            .anchor(0.05f, 1.0f)
//                        currentLocationMarker = googleMap?.addMarker(markerOptions)
//                    } else {
//                        currentLocationMarker?.position = newPoint
//                    }
                    pathPoints.add(newPoint)
                    polyline?.points = pathPoints
                    googleMap?.animateCamera(CameraUpdateFactory.newLatLng(newPoint))
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 10000L).build()
        fusedLocationProviderClient.requestLocationUpdates(locationRequest, locationCallback,
            Looper.getMainLooper())
    }

    private fun startStepCounter() {
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        stepCounterSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        if (stepCounterSensor != null) {
            sensorManager?.registerListener(this, stepCounterSensor, SensorManager.SENSOR_DELAY_UI)
            Toast.makeText(this, "Step tracking started!", Toast.LENGTH_LONG).show()
        } else {
            Toast.makeText(this, "Step counter sensor not available!", Toast.LENGTH_LONG).show()
        }
    }

    private fun stopLocationUpdates() {
        fusedLocationProviderClient.removeLocationUpdates(locationCallback)
    }

    private fun stopStepCounter() {
        sensorManager?.unregisterListener(this)
    }

    private val timeRunnable = object : Runnable {
        override fun run() {
            timeInSeconds = (System.currentTimeMillis() - startTime) / 1000
            val hour = timeInSeconds / 3600
            val minute = (timeInSeconds % 3600) / 60
            val second = timeInSeconds % 60
            binding.tvTimer.text = String.format("%02d:%02d:%02d", hour, minute, second)
            timerHandler.postDelayed(this, 1000)
        }
    }

    private fun startTimer() {
        startTime = System.currentTimeMillis()
        timerHandler.postDelayed(timeRunnable, 0)
    }

    private fun stopTimer() {
        timerHandler.removeCallbacks(timeRunnable)
    }

    override fun onResume() {
        super.onResume()
        binding.mapView.onResume()
    }

    override fun onStart() {
        super.onStart()
        binding.mapView.onStart()
    }

    override fun onStop() {
        super.onStop()
        binding.mapView.onStop()
    }

    override fun onPause() {
        super.onPause()
        binding.mapView.onPause()
    }

    override fun onLowMemory() {
        super.onLowMemory()
        binding.mapView.onLowMemory()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        binding.mapView.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        super.onDestroy()
        binding.mapView.onDestroy()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}