package com.example.expensemanager.ui.xml

import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.graphics.drawable.DrawableCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.expensemanager.databinding.RowBudgetScopeItemBinding

data class BudgetScopeItem(
    val key: String,
    val name: String,
    val amount: String? = null,
    val iconRes: Int,
    val iconColor: String? = null,
)

class BudgetScopeAdapter(
    private val onClick: (BudgetScopeItem) -> Unit,
) : RecyclerView.Adapter<BudgetScopeAdapter.ViewHolder>() {

    private var items: List<BudgetScopeItem> = emptyList()
    private var selectedKey: String? = null

    fun submit(newItems: List<BudgetScopeItem>, selected: String?) {
        items = newItems
        selectedKey = selected
        notifyDataSetChanged()
    }

    fun setSelected(selected: String?) {
        selectedKey = selected
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = RowBudgetScopeItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        val selected = item.key == selectedKey
        holder.binding.scopeName.text = item.name
        holder.binding.scopeAmount.text = item.amount.orEmpty()
        holder.binding.scopeAmount.visibility = if (item.amount.isNullOrBlank()) android.view.View.GONE else android.view.View.VISIBLE
        holder.binding.scopeCheck.visibility = if (selected) android.view.View.VISIBLE else android.view.View.INVISIBLE

        val stroke = if (selected) "#2F6DF6" else "#CFD8E5"
        holder.binding.scopeCard.strokeColor = Color.parseColor(stroke)
        holder.binding.scopeCard.strokeWidth = if (selected) 2 else 1

        item.iconColor?.let {
            val bg = holder.binding.scopeIcon.background
            DrawableCompat.setTint(bg, Color.parseColor(it))
        } ?: run {
            DrawableCompat.setTint(holder.binding.scopeIcon.background, Color.parseColor("#4CAF50"))
        }
        holder.binding.scopeIcon.setImageResource(item.iconRes)
        holder.binding.scopeIcon.imageTintList = ColorStateList.valueOf(Color.WHITE)

        holder.binding.root.setOnClickListener {
            selectedKey = item.key
            onClick(item)
            notifyDataSetChanged()
        }
    }

    override fun getItemCount(): Int = items.size

    class ViewHolder(val binding: RowBudgetScopeItemBinding) : RecyclerView.ViewHolder(binding.root)
}
