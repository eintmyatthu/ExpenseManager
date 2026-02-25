package com.example.expensemanager.ui.xml

import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.expensemanager.databinding.RowCategoryManageBinding
import com.example.expensemanager.model.CategoryDto

class CategoryManageAdapter(
    private var items: List<CategoryDto> = emptyList(),
    private val onClick: (CategoryDto) -> Unit = {},
    private val onDelete: (CategoryDto) -> Unit = {},
) : RecyclerView.Adapter<CategoryManageAdapter.ViewHolder>() {

    fun submit(newItems: List<CategoryDto>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = RowCategoryManageBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.binding.manageCategoryName.text = item.name

        val color = runCatching { Color.parseColor(item.color ?: defaultCategoryColor(position)) }
            .getOrElse { Color.parseColor(defaultCategoryColor(position)) }

        val bg = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(color)
        }
        holder.binding.manageCategoryIcon.background = bg
        holder.binding.manageCategoryIcon.setImageResource(iconResForKey(item.icon))
        holder.binding.manageCategoryIcon.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN)
        holder.itemView.setOnClickListener { onClick(item) }
        holder.binding.manageCategoryDelete.setOnClickListener { onDelete(item) }
    }

    override fun getItemCount(): Int = items.size

    class ViewHolder(val binding: RowCategoryManageBinding) : RecyclerView.ViewHolder(binding.root)
}
