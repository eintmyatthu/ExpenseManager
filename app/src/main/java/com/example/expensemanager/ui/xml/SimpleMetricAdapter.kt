package com.example.expensemanager.ui.xml

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.expensemanager.databinding.RowSimpleMetricBinding

class SimpleMetricAdapter(
    private var rows: List<Pair<String, String>> = emptyList(),
) : RecyclerView.Adapter<SimpleMetricAdapter.ViewHolder>() {

    fun submit(newRows: List<Pair<String, String>>) {
        rows = newRows
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = RowSimpleMetricBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val row = rows[position]
        holder.binding.leftText.text = row.first
        holder.binding.rightText.text = row.second
    }

    override fun getItemCount(): Int = rows.size

    class ViewHolder(val binding: RowSimpleMetricBinding) : RecyclerView.ViewHolder(binding.root)
}
