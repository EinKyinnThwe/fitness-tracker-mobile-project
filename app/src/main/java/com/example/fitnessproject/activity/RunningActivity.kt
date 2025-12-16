package com.example.fitnessproject.activity

import android.Manifest
import android.annotation.SuppressLint
import android.icu.text.DecimalFormat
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
import com.example.fitnessproject.databinding.ActivityRunningBinding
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
import com.google.maps.android.SphericalUtil
import kotlinx.coroutines.launch

class RunningActivity : AppCompatActivity(), OnMapReadyCallback {
    private lateinit var binding: ActivityRunningBinding
    private lateinit var sessionManager: SessionManager
    private var googleMap: GoogleMap? = null
    private lateinit var fusedLocationProviderClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback
    private val pathPoints = mutableListOf<LatLng>()
    private var polyline: Polyline? = null
    private var currentLocationMarker: Marker? = null
    private var totalDistanceMeters = 0.0
    private var timerHandler = Handler(Looper.getMainLooper())
    private var startTime = 0L
    private var timeInSeconds = 0L
    private var caloriesBurned = 0.0
    private var userWeightKg: Double = 70.0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRunningBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(this)
        fusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(this)
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        binding.mapView.onCreate(savedInstanceState)
        binding.mapView.getMapAsync(this)

        fetchWeeklyDistance()
        fetchUserProfile()
        setupClickListeners()
        setUpLocationCallback()
    }

    private val locationPermissionRequest = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        isGranted ->
        if (isGranted) {
            enableMyLocationOnMap()
        }
    }

    private fun setupClickListeners() {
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
        totalDistanceMeters = 0.0
        caloriesBurned = 0.0
        polyline?.remove()
        currentLocationMarker?.remove()
        currentLocationMarker = null
        val polylineOptions = PolylineOptions().color(ContextCompat.getColor(this, R.color.midnightNavy)).width(10f)
        polyline = googleMap?.addPolyline(polylineOptions)
        startLocationUpdates()
        startTimer()
        binding.btnStart.isEnabled = false
        binding.btnStop.isEnabled = true
        binding.btnSave.isEnabled = false
    }

    private fun stopTracking() {
        stopLocationUpdates()
        stopTimer()
        binding.btnStop.isEnabled = false
        binding.btnStart.isEnabled = true
        binding.btnSave.isEnabled = true
    }

    private fun saveActivity() {
        val userId = sessionManager.getUserId()
        val durationMinutes = (timeInSeconds / 60).toInt()
        if (userId == -1 || durationMinutes == 0) {
            Toast.makeText(this, "Please record an activity first!", Toast.LENGTH_LONG).show()
            return
        }
        lifecycleScope.launch {
            try {
                val encodedPath = if (pathPoints.isNotEmpty()) {
                    PolyUtil.encode(pathPoints)
                } else {
                    null
                }
                val distanceKm = totalDistanceMeters / 1000.0
                val request = LogActivityRequest(
                    user_id = userId,
                    activity_type = "Running",
                    duration_minutes = durationMinutes,
                    calories_burned = caloriesBurned.toInt(),
                    distance_km = distanceKm,
                    steps = null,
                    path_polyline = encodedPath,
                    pool_length_m = null,
                    laps = null,
                    stroke_type = null
                )
                val response = ApiClient.instance.logActivity(request)
                if (response.isSuccessful && response.body()?.status == true) {
                    Toast.makeText(this@RunningActivity, "Run Saved!", Toast.LENGTH_LONG).show()
                    finish()
                } else {
                    Toast.makeText(this@RunningActivity, "Failed to save activity!", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@RunningActivity, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onMapReady(map: GoogleMap) {
        googleMap = map
        val yangon = LatLng(16.8409, 96.1735)
        googleMap?.moveCamera(CameraUpdateFactory.newLatLngZoom(yangon, 12f))
        locationPermissionRequest.launch(Manifest.permission.ACCESS_FINE_LOCATION)
    }

    @SuppressLint("MissingPermission")
    private fun enableMyLocationOnMap() {
        googleMap?.isMyLocationEnabled = true
        fusedLocationProviderClient.lastLocation.addOnSuccessListener {
            location ->
            if (location != null) {
                val currentLatLng = LatLng(location.latitude, location.longitude)
                googleMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(currentLatLng, 15f))
            }
        }
    }

    private fun setUpLocationCallback() {
        locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                locationResult.lastLocation?.let {
                    location ->
                    val newPoint = LatLng(location.latitude, location.longitude)

                    if (pathPoints.isNotEmpty()) {
                        totalDistanceMeters += SphericalUtil.computeDistanceBetween(pathPoints.last(), newPoint)
                    }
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
        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5000L).build()
        fusedLocationProviderClient.requestLocationUpdates(locationRequest, locationCallback,
            Looper.getMainLooper())
    }

    private fun stopLocationUpdates() {
        fusedLocationProviderClient.removeLocationUpdates(locationCallback)
    }

    private val timerRunnable = object : Runnable {
        override fun run() {
            timeInSeconds = (System.currentTimeMillis() - startTime) / 1000
            val hour = timeInSeconds / 3600
            val minute = (timeInSeconds % 3600) / 60
            val second = timeInSeconds % 60
            binding.tvTimer.text = String.format("%02d:%02d:%02d", hour, minute, second)
            val distanceKm = totalDistanceMeters / 1000.0
            binding.tvDistance.text = String.format("%.2f km", distanceKm)
            if (timeInSeconds > 0) {
                val hourElapsed = timeInSeconds / 3600.0
                val speedKph = if (hourElapsed > 0) {
                    distanceKm / hourElapsed
                } else {
                    0.0
                }

                val metValue = when {
                    speedKph < 8 -> 6.0
                    speedKph < 10 -> 8.0
                    speedKph < 12 -> 11.0
                    else -> 14.5
                }
                val caloriePerMinute = (metValue * userWeightKg * 3.5) / 200
                val caloriePerSecond = caloriePerMinute / 60.0
                caloriesBurned += caloriePerSecond
                binding.tvCalories.text = String.format("%.0f kcal", caloriesBurned)
            }
            timerHandler.postDelayed(this, 1000)
        }
    }

    private fun startTimer() {
        startTime = System.currentTimeMillis()
        timerHandler.postDelayed(timerRunnable, 0)
    }

    private fun stopTimer() {
        timerHandler.removeCallbacks(timerRunnable)
    }

    private fun fetchWeeklyDistance() {
        val userId = sessionManager.getUserId()
        if (userId == -1) {
            return
        }
        binding.loadingProgressBar.visibility = View.VISIBLE
        binding.controlsLayout.visibility = View.INVISIBLE

        lifecycleScope.launch {
            try {
                val response = ApiClient.instance.getRunningDetails(userId)
                if (response.isSuccessful && response.body()?.status == true) {
                    val data = response.body()!!
                    val weeklyDistance = data.weeklyDistance
                    val runningGoal = data.runningGoal
                    binding.tvGoalTitle.text = "Weekly Goal: $runningGoal km"
                    binding.distanceProgressBar.max = runningGoal.toInt()
                    binding.distanceProgressBar.progress = weeklyDistance.toInt()
                    val decimalFormat = DecimalFormat("#.#")
                    binding.tvDistanceProgress.text = "${decimalFormat.format(weeklyDistance)} / ${runningGoal} km"
                }
            } catch (e: Exception) {
                Log.e("RunningActivity", "Failed to fetch weekly distance", e)
                Toast.makeText(this@RunningActivity, "Could not load weekly goal!", Toast.LENGTH_LONG).show()
            } finally {
                binding.loadingProgressBar.visibility = View.GONE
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
                Log.e("RunningActivity", "Could not fetch user profile for weight", e)
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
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

    override fun onDestroy() {
        super.onDestroy()
        binding.mapView.onDestroy()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        binding.mapView.onSaveInstanceState(outState)
    }
}