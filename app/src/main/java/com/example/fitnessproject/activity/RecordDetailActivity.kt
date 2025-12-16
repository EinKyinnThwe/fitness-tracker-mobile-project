package com.example.fitnessproject.activity

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.fitnessproject.R
import com.example.fitnessproject.api.ApiClient
import com.example.fitnessproject.databinding.ActivityRecordDetailBinding
import com.example.fitnessproject.network.ActivityLogItemDetail
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.PolylineOptions
import com.google.maps.android.PolyUtil
import kotlinx.coroutines.launch
import java.util.Locale

class RecordDetailActivity : AppCompatActivity(), OnMapReadyCallback {
    private lateinit var binding: ActivityRecordDetailBinding
    private var googleMap: GoogleMap? = null
    private var polyLinePath: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRecordDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        val logId = intent.getIntExtra("LOG_ID", -1)
        val activityType = intent.getStringExtra("ACTIVITY_TYPE")
        if (logId != -1 && activityType != null) {
            fetchLogDetail(logId, activityType)
        } else {
            Toast.makeText(this, "Error: Log ID not found!", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private fun fetchLogDetail(logId: Int, activityType: String) {
        binding.progressBar.visibility = View.VISIBLE
        binding.contentScrollView.visibility = View.GONE
        lifecycleScope.launch {
            try {
                val response = ApiClient.instance.getLogDetail(logId, activityType)
                if (response.isSuccessful && response.body()?.status == true) {
                    val logDetails = response.body()?.data
                    logDetails?.let {
                        polyLinePath = it.pathPolyline
                        binding.mapView.onCreate(null)
                        binding.mapView.getMapAsync(this@RecordDetailActivity)
                        updateUI(it)
                    }
                } else {
                    Toast.makeText(this@RecordDetailActivity, "Could not load details!", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Log.e("LogDetailError: ", "Error in Log detail page!", e)
            } finally {
                binding.progressBar.visibility = View.GONE
                binding.contentScrollView.visibility = View.VISIBLE
            }
        }
    }

    override fun onMapReady(map: GoogleMap) {
        googleMap = map
        if (!polyLinePath.isNullOrEmpty()) {
            binding.mapView.visibility = View.VISIBLE
            val point = PolyUtil.decode(polyLinePath)
            if (point.isNotEmpty()) {
                googleMap?.addPolyline(
                    PolylineOptions()
                        .addAll(point)
                        .color(ContextCompat.getColor(this, R.color.midnightNavy))
                        .width(10f)
                )
                val builder = LatLngBounds.Builder()
                for (points in point) {
                    builder.include(points)
                }
                googleMap?.moveCamera(CameraUpdateFactory.newLatLngBounds(builder.build(), 100))
            }
        } else {
            binding.mapView.visibility = View.GONE
        }
    }

    private fun updateUI(data: ActivityLogItemDetail) {
        binding.tvActivityType.text = data.activityType
        binding.tvDate.text = data.logDate
        binding.tvDuration.text = "Duration: ${data.durationMinutes} min"
        binding.tvCalories.text = "Calories: ${data.caloriesBurned} kcal"
        if (data.distanceKm != null && data.distanceKm > 0) {
            binding.tvDistance.visibility = View.VISIBLE
            binding.tvDistance.text = String.format(Locale.US, "Distance: %.2f km", data.distanceKm)
        } else {
            binding.tvDistance.visibility = View.GONE
        }
        when (data.activityType) {
            "Walking" -> {
                binding.walkingDetailsCard.visibility = View.VISIBLE
                binding.tvSteps.text = "Steps: ${data.steps}"
            }
            "Swimming" -> {
                binding.swimmingDetailsCard.visibility = View.VISIBLE
                binding.tvLaps.text = "Laps: ${data.laps}"
                binding.tvPoolLength.text = "Pool Length: ${data.poolLengthM} m"
                binding.tvStroke.text = "Stroke: ${data.strokeType}"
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
        binding.mapView.onDestroy()
        super.onDestroy()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        binding.mapView.onSaveInstanceState(outState)
    }
}