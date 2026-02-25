package com.example.expensemanager.ui.xml

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.graphics.drawable.DrawableCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.expensemanager.databinding.RowBudgetBinding
import com.example.expensemanager.model.BudgetDto

class BudgetsAdapter(
    private val currency: String,
    private var items: List<BudgetDto> = emptyList(),
) : RecyclerView.Adapter<BudgetsAdapter.ViewHolder>() {

    private var visuals: Map<String, Pair<String?, String?>> = emptyMap()

    fun submit(newItems: List<BudgetDto>) {
        items = newItems
        notifyDataSetChanged()
    }

    fun updateVisuals(newVisuals: Map<String, Pair<String?, String?>>) {
        visuals = newVisuals
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = RowBudgetBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        val title = item.category ?: "Overall"
        val spent = item.spent ?: 0.0
        val percent = if (item.amountLimit > 0.0) ((spent / item.amountLimit) * 100.0).coerceIn(0.0, 999.0) else 0.0
        holder.binding.budgetTitle.text = title
        holder.binding.budgetLimit.text = money(item.amountLimit, currency)
        holder.binding.budgetSpent.text = "${money(spent, currency)} of ${money(item.amountLimit, currency)}"
        holder.binding.budgetPercent.text = "${"%.2f".format(percent)} %"
        holder.binding.budgetProgress.progress = percent.toInt().coerceIn(0, 100)

        val visual = visuals[title]
        holder.binding.budgetIcon.setImageResource(iconResForKey(visual?.second))
        val tint = runCatching { Color.parseColor(visual?.first ?: "#E74C3C") }.getOrDefault(Color.parseColor("#E74C3C"))
        DrawableCompat.setTint(holder.binding.budgetIcon.background, tint)
    }

    override fun getItemCount(): Int = items.size

    class ViewHolder(val binding: RowBudgetBinding) : RecyclerView.ViewHolder(binding.root)
}
