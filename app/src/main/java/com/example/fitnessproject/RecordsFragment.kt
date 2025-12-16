package com.example.fitnessproject

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.fitnessproject.activity.RecordDetailActivity
import com.example.fitnessproject.adapter.ActivityHistoryAdapter
import com.example.fitnessproject.api.ApiClient
import com.example.fitnessproject.databinding.FragmentRecordsBinding
import kotlinx.coroutines.launch

class RecordsFragment: Fragment() {
    private var _binding: FragmentRecordsBinding? = null
    private val binding get() = _binding!!
    private lateinit var sessionManager: SessionManager
    private var currentFilter = "All"

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = FragmentRecordsBinding.inflate(inflater, container, false)
        sessionManager = SessionManager(requireContext())
        (activity as AppCompatActivity).setSupportActionBar(binding.toolbar)
        setHasOptionsMenu(true)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.tvFilter.setOnClickListener {
            showFilterDialog()
        }
        binding.swipeRefreshLayout.setOnClickListener {
            fetchActivityHistory()
        }
        fetchActivityHistory()
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        inflater.inflate(R.menu.records_menu, menu)
        super.onCreateOptionsMenu(menu, inflater)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.action_refresh) {
            fetchActivityHistory()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun showFilterDialog() {
        val filter = arrayOf("All", "Walking", "Running", "Cycling", "Swimming")
        AlertDialog.Builder(requireContext())
            .setTitle("Filter by Activity")
            .setItems(filter) {
                _, which ->
                currentFilter = filter[which]
                binding.tvFilter.text = "Filter: $currentFilter"
                fetchActivityHistory()
            }
            .show()
    }

    private fun fetchActivityHistory() {
        binding.swipeRefreshLayout.isRefreshing = true
        val userId = sessionManager.getUserId()
        if (userId == -1) {
            binding.swipeRefreshLayout.isRefreshing = false
            Log.e("RecordsFragment", "Fetch failed: User ID is -1.")
            return
        }
        Log.d("RecordsFragment", "Fetching history for user ID: $userId with filter: $currentFilter")

        lifecycleScope.launch {
            try {
                val response = ApiClient.instance.getActivityHistory(userId, currentFilter)
                if (response.isSuccessful && response.body()?.status == true) {
                    val history = response.body()!!.data
                    Log.d("RecordsFragment", "Successfully fetched ${history.size} records.")
                    binding.tvNoRecords.isVisible = history.isEmpty()
                    binding.tvHistory.isVisible = history.isNotEmpty()
                    binding.tvHistory.layoutManager = LinearLayoutManager(requireContext())
                    binding.tvHistory.adapter = ActivityHistoryAdapter(history) {
                        logId, activityType ->
                        val intent = Intent(activity, RecordDetailActivity::class.java)
                        intent.putExtra("LOG_ID", logId)
                        intent.putExtra("ACTIVITY_TYPE", activityType)
                        startActivity(intent)
                    }
                } else {
                    Log.e("RecordsFragment", "API call was not successful. Response: ${response.errorBody()?.string()}")
                    Toast.makeText(context, "Failed to load history.", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e("RecordsFragment", "Exception while fetching history", e)
                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                binding.swipeRefreshLayout.isRefreshing = false
            }
        }
    }
}