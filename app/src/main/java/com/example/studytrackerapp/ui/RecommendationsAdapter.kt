package com.example.studytrackerapp.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.studytrackerapp.data.StudyRecommendation
import com.example.studytrackerapp.databinding.ItemRecommendationBinding

class RecommendationsAdapter : RecyclerView.Adapter<RecommendationsAdapter.VH>() {

    private val items = mutableListOf<StudyRecommendation>()

    fun submit(list: List<StudyRecommendation>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    inner class VH(val b: ItemRecommendationBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemRecommendationBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        holder.b.tvRecommendationTitle.text = item.title
        holder.b.tvRecommendationMessage.text = item.message
    }

    override fun getItemCount() = items.size
}
