package com.example.fitnessproject.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.fitnessproject.databinding.ItemActivityBinding
import com.example.fitnessproject.network.ActivityItem

class ActivityAdapter (
    private val activities: List<ActivityItem>,
    private val onItemClick: (ActivityItem) -> Unit
) : RecyclerView.Adapter<ActivityAdapter.ActivityViewHolder>(){
    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ActivityViewHolder {
        val binding = ItemActivityBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ActivityViewHolder(binding)
    }

    override fun onBindViewHolder(
        holder: ActivityViewHolder,
        position: Int
    ) {
        holder.bind(activities[position])
    }

    override fun getItemCount(): Int {
        return activities.size
    }

    inner class ActivityViewHolder(val binding: ItemActivityBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(activityItem: ActivityItem) {
            binding.activityName.text = activityItem.name
            binding.activityIcon.setImageResource(activityItem.iconResId)
            itemView.setOnClickListener {
                onItemClick(activityItem)
            }
        }
    }
}