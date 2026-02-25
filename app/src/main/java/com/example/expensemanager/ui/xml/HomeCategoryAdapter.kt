package com.example.expensemanager.ui.xml

import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.expensemanager.databinding.RowHomeCategoryBinding

class HomeCategoryAdapter(
    private val currency: String,
    private var items: List<Pair<String, Double>> = emptyList(),
) : RecyclerView.Adapter<HomeCategoryAdapter.ViewHolder>() {

    private var visuals: Map<String, Pair<String?, String?>> = emptyMap()

    fun submit(newItems: List<Pair<String, Double>>) {
        items = newItems
        notifyDataSetChanged()
    }

    fun updateVisuals(newVisuals: Map<String, Pair<String?, String?>>) {
        visuals = newVisuals
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = RowHomeCategoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.binding.categoryName.text = item.first
        holder.binding.categoryAmount.text = money(item.second, currency)

        val visual = visuals[item.first]
        val colorHex = visual?.first ?: defaultCategoryColor(position)
        val iconKey = visual?.second

        val drawable = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(runCatching { Color.parseColor(colorHex) }.getOrDefault(Color.parseColor(defaultCategoryColor(position))))
        }
        holder.binding.categoryDot.background = drawable
        holder.binding.categoryDot.setImageResource(iconResForKey(iconKey))
        holder.binding.categoryDot.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN)
    }

    override fun getItemCount(): Int = items.size

    class ViewHolder(val binding: RowHomeCategoryBinding) : RecyclerView.ViewHolder(binding.root)
}
