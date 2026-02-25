package com.example.expensemanager.ui.xml

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.expensemanager.databinding.ItemIconChoiceBinding

class IconChoiceAdapter(
    private val items: List<String>,
    private val onClick: (String) -> Unit,
) : RecyclerView.Adapter<IconChoiceAdapter.ViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemIconChoiceBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val key = items[position]
        holder.binding.iconChoiceImage.setImageResource(iconResForKey(key))
        holder.itemView.setOnClickListener { onClick(key) }
    }

    override fun getItemCount(): Int = items.size

    class ViewHolder(val binding: ItemIconChoiceBinding) : RecyclerView.ViewHolder(binding.root)
}
