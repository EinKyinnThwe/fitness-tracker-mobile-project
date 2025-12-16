package com.example.fitnessproject

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.GridLayoutManager
import com.example.fitnessproject.activity.CyclingActivity
import com.example.fitnessproject.activity.RunningActivity
import com.example.fitnessproject.activity.SwimmingActivity
import com.example.fitnessproject.activity.WalkingActivity
import com.example.fitnessproject.adapter.ActivityAdapter
import com.example.fitnessproject.databinding.FragmentHomeBinding
import com.example.fitnessproject.network.ActivityItem

class HomeFragment : Fragment() {
    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)

        // Get username passed from home activity
        val username = arguments?.getString("USERNAME_KEY")
        binding.welcomeTvMessage.text = "Welcome, $username!"

        // Set up 4 activities
        setUpRecyclerView()

        return binding.root
    }

    private fun setUpRecyclerView() {
        // Create the list of five activities
        val activities = listOf(
            ActivityItem("Walking", R.drawable.baseline_directions_walk_24),
            ActivityItem("Running", R.drawable.baseline_directions_run_24),
            ActivityItem("Cycling", R.drawable.baseline_directions_bike_24),
            ActivityItem("Swimming", R.drawable.baseline_water_24),
        )
        val adapter = ActivityAdapter(activities) {
            selectedActivity ->
            val intent = when (selectedActivity.name) {
                "Walking" -> {
                    Intent(requireActivity(), WalkingActivity::class.java)
                }
                "Running" -> {
                    Intent(requireActivity(), RunningActivity::class.java)
                }
                "Cycling" -> {
                    Intent(requireActivity(), CyclingActivity::class.java)
                }
                "Swimming" -> {
                    Intent(requireActivity(), SwimmingActivity::class.java)
                }
                else -> null
            }
            intent?.let {
                startActivity(it)
            }
        }
        binding.ActivitiesTv.layoutManager = GridLayoutManager(requireContext(), 1)
        binding.ActivitiesTv.adapter = adapter
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}