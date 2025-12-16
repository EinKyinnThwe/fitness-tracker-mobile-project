package com.example.fitnessproject.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.fitnessproject.R
import com.example.fitnessproject.databinding.ItemActivityLogBinding
import com.example.fitnessproject.network.ActivityLogItem
import java.text.SimpleDateFormat
import java.util.Locale

class ActivityHistoryAdapter(
    private var items: List<ActivityLogItem>,
    private val onViewDetailClick: (Int, String) -> Unit
) : RecyclerView.Adapter<ActivityHistoryAdapter.HistoryViewHolder> () {
    inner class HistoryViewHolder(val binding: ItemActivityLogBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: ActivityLogItem) {
            binding.tvActivityType.text = item.activityType
            binding.tvDate.text = formatDisplayDate(item.logDate)
            val stats = mutableListOf("Duration: ${item.durationMinutes} min")
            item.distanceKm?.let {
                if (it > 0) {
                    stats.add(String.format("Distance: %.2f km", it))
                }
            }
            item.steps?.let {
                if (it > 0) {
                    stats.add("Steps: $it")
                }
            }
            binding.tvStats.text = stats.joinToString("  |  ")
            val iconResources = when(item.activityType) {
                "Walking" -> R.drawable.baseline_directions_walk_24
                "Running" -> R.drawable.baseline_directions_run_24
                "Cycling" -> R.drawable.baseline_directions_bike_24
                "Swimming" -> R.drawable.baseline_water_24
                else -> R.drawable.baseline_person_24
            }
            binding.tvActivityIcon.setImageResource(iconResources)
            binding.btnViewDetail.setOnClickListener {
                onViewDetailClick(item.logId, item.activityType)
            }
        }
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ActivityHistoryAdapter.HistoryViewHolder {
        val binding = ItemActivityLogBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return HistoryViewHolder(binding)
    }

    override fun onBindViewHolder(
        holder: ActivityHistoryAdapter.HistoryViewHolder,
        position: Int
    ) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int {
        return items.size
    }

    // CORRECT
    private fun formatDisplayDate(dateString: String): String {
        return try {
            val dbFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
            val displayFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
            val date = dbFormat.parse(dateString)
            date?.let {
                displayFormat.format(it)
            } ?: dateString
        } catch (e: Exception) {
            dateString
        }
    }
}