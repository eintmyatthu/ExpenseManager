package com.example.expensemanager.ui.xml

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.expensemanager.databinding.RowCategoryBinding
import com.example.expensemanager.model.CategoryDto

class CategoryListAdapter(
    private var rows: List<CategoryDto> = emptyList(),
) : RecyclerView.Adapter<CategoryListAdapter.ViewHolder>() {

    fun submit(newRows: List<CategoryDto>) {
        rows = newRows
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = RowCategoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = rows[position]
        holder.binding.categoryName.text = item.name
        holder.binding.categoryKind.text = item.kind
    }

    override fun getItemCount(): Int = rows.size

    class ViewHolder(val binding: RowCategoryBinding) : RecyclerView.ViewHolder(binding.root)
}
