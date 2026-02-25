package com.example.expensemanager.ui.xml

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.expensemanager.databinding.ItemColorChoiceBinding

class ColorChoiceAdapter(
    private val colors: List<String>,
    private val onClick: (String) -> Unit,
) : RecyclerView.Adapter<ColorChoiceAdapter.ViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemColorChoiceBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val hex = colors[position]
        val drawable = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.parseColor(hex))
        }
        holder.binding.colorChoiceCircle.background = drawable
        holder.itemView.setOnClickListener { onClick(hex) }
    }

    override fun getItemCount(): Int = colors.size

    class ViewHolder(val binding: ItemColorChoiceBinding) : RecyclerView.ViewHolder(binding.root)
}
