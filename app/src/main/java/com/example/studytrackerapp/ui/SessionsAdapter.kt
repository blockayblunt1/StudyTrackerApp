package com.example.studytrackerapp.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.studytrackerapp.data.SessionItemUi
import com.example.studytrackerapp.databinding.ItemSessionBinding

class SessionsAdapter : RecyclerView.Adapter<SessionsAdapter.VH>() {

    private val items = mutableListOf<SessionItemUi>()

    fun submit(list: List<SessionItemUi>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    inner class VH(val b: ItemSessionBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemSessionBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        holder.b.tvSubject.text = item.subjectName
        holder.b.tvDate.text = item.dateDisplay
        holder.b.tvDuration.text = item.durationDisplay
        holder.b.ratingFocus.rating = item.focusLevel.toFloat()

        Glide.with(holder.b.imgSubject)
            .load(item.subjectIconUrl)
            .placeholder(android.R.drawable.ic_menu_info_details)
            .error(android.R.drawable.ic_menu_help)
            .into(holder.b.imgSubject)
    }

    override fun getItemCount() = items.size
}
