package com.example.fitnessproject

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.fitnessproject.api.ApiClient
import com.example.fitnessproject.databinding.FragmentGoalsBinding
import com.example.fitnessproject.network.UpdateGoalRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.lang.Exception
import java.text.DecimalFormat
import java.util.Calendar

class GoalsFragment : Fragment() {
    private var _binding: FragmentGoalsBinding? = null
    private val binding get() = _binding!!
    private lateinit var sessionManager: SessionManager

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = FragmentGoalsBinding.inflate(inflater, container, false)
        sessionManager = SessionManager(requireContext())
        return binding.root
    }

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        isGranted: Boolean ->
        if (isGranted) {
            scheduleDailyReminder()
            Toast.makeText(context, "Daily reminders enabled!", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Notifications permission denied!", Toast.LENGTH_LONG).show()
            binding.switchDailyReminder.isChecked = false
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val preferences = requireActivity().getSharedPreferences("GoalPrefs", Context.MODE_PRIVATE)
        binding.switchDailyReminder.isChecked = preferences.getBoolean("reminder_enabled", false)

        binding.switchDailyReminder.setOnCheckedChangeListener {
            _, isChecked ->
            if (isChecked) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                cancelDailyReminder()
                Toast.makeText(context, "Daily reminders disabled!", Toast.LENGTH_LONG).show()
            }
            preferences.edit().putBoolean("reminder_enabled", isChecked).apply()
        }
        binding.btnEditStepsGoal.setOnClickListener {
            showEditGoalDialog("daily_steps", "Enter New Step Goal!", binding.stepsProgressBar.max)
        }
        binding.btnEditRunningGoal.setOnClickListener {
            showEditGoalDialog("weekly_running_distance", "Enter New Running Goal (km)!", binding.runningProgressBar.max)
        }
        binding.btnEditCyclingGoal.setOnClickListener {
            showEditGoalDialog("monthly_cycling_distance", "Enter New Cycling Goal (km)!", binding.cyclingProgressBar.max)
        }
        binding.btnEditSwimmingGoal.setOnClickListener {
            showEditGoalDialog("monthly_swimming_duration", "Enter New Swimming Goal (min)!", binding.swimmingProgressBar.max)
        }
        fetchGoalSummary()
    }

    private fun fetchGoalSummary() {
        val userId = sessionManager.getUserId()
        if (userId == -1) {
            return
        }
        lifecycleScope.launch {
            try {
                val response = ApiClient.instance.getAllGoalSummary(userId)
                if (response.isSuccessful && response.body()?.status == true) {
                    val summary = response.body()
                    withContext(Dispatchers.Main) {
                        summary?.goals?.let {
                                goal ->
                            summary.progress?.let {
                                    progress ->
                                binding.stepsProgressBar.max = goal.dailyStepsGoal
                                binding.stepsProgressBar.progress = progress.dailyStepsProgress
                                binding.tvStepsProgress.text = "${progress.dailyStepsProgress} / ${goal.dailyStepsGoal} Steps"

                                binding.runningProgressBar.max = goal.weeklyRunningGoal.toInt()
                                binding.runningProgressBar.progress = progress.weeklyRunningProgress.toInt()
                                val decimalFormat = DecimalFormat("#.#")
                                binding.tvRunningProgress.text = "${decimalFormat.format(progress.weeklyRunningProgress)} / ${goal.weeklyRunningGoal} km"

                                binding.cyclingProgressBar.max = goal.monthlyCyclingGoal.toInt()
                                binding.cyclingProgressBar.progress = progress.monthlyCyclingProgress.toInt()
                                binding.tvCyclingProgress.text = "${decimalFormat.format(progress.monthlyCyclingProgress)} / ${goal.monthlyCyclingGoal} km"

                                binding.swimmingProgressBar.max = goal.monthlySwimmingGoal
                                binding.swimmingProgressBar.progress = progress.monthlySwimmingProgress
                                binding.tvSwimmingProgress.text = "${progress.monthlySwimmingProgress} / ${goal.monthlySwimmingGoal} min"
                            }
                        }
                    }
                } else {
                    Toast.makeText(context, "Failed to load Goals!", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Log.e("GoalsFragment", "Error in Goals Fragment!", e)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun showEditGoalDialog(goalType: String, title: String, currentValue: Int) {
        val editText = EditText(requireContext()).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(currentValue.toString())
        }
        AlertDialog.Builder(requireContext())
            .setTitle(title)
            .setView(editText)
            .setPositiveButton("Save") {
                _, _ ->
                val newValue = editText.text.toString().toFloatOrNull()
                if (newValue != null && newValue > 0) {
                    saveNewGoal(goalType, newValue)
                } else {
                    Toast.makeText(context, "Please Enter a valid Number!", Toast.LENGTH_LONG).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun saveNewGoal(goalType: String, goalValue: Float) {
        val userId = sessionManager.getUserId()
        if (userId == -1) {
            return
        }
        lifecycleScope.launch {
            try {
                val request = UpdateGoalRequest(
                    user_id = userId,
                    goal_type = goalType,
                    goal_vlaue = goalValue
                )
                val response = ApiClient.instance.updateGoal(request)
                if (response.isSuccessful && response.body()?.status == true) {
                    Toast.makeText(context, "Goal Updated!", Toast.LENGTH_LONG).show()
                    fetchGoalSummary()
                } else {
                    Toast.makeText(context, "Failed to updated goals!", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Log.e("GoalsFragment", "Error in Goal Fragment of Save New Goal!", e)
            }
        }
    }

    private fun scheduleDailyReminder() {
        val alarmManager = requireActivity().getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(requireContext(), GoalReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(requireContext(), 0, intent, PendingIntent.FLAG_IMMUTABLE)
        val calendar: Calendar = Calendar.getInstance().apply {
            timeInMillis = System.currentTimeMillis()
            set(Calendar.HOUR_OF_DAY, 20)
            set(Calendar.MINUTE, 0)
        }
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            calendar.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pendingIntent
        )
    }

    private fun cancelDailyReminder() {
        val alarmManager = requireActivity().getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(requireContext(), GoalReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(requireContext(), 0, intent, PendingIntent.FLAG_IMMUTABLE)
        alarmManager.cancel(pendingIntent)
    }
}