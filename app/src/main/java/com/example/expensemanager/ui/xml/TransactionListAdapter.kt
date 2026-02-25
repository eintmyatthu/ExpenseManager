package com.example.expensemanager.ui.xml

import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.expensemanager.databinding.RowTransactionBinding
import com.example.expensemanager.model.TransactionDto

class TransactionListAdapter(
    private val currency: String,
    private val onClick: (TransactionDto) -> Unit,
    private val onDelete: (TransactionDto) -> Unit = {},
    private var rows: List<TransactionDto> = emptyList(),
) : RecyclerView.Adapter<TransactionListAdapter.ViewHolder>() {

    private var categoryVisuals: Map<String, Pair<String?, String?>> = emptyMap()

    fun submit(newRows: List<TransactionDto>) {
        rows = newRows
        notifyDataSetChanged()
    }

    fun updateCategoryVisuals(newVisuals: Map<String, Pair<String?, String?>>) {
        categoryVisuals = newVisuals
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = RowTransactionBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = rows[position]
        holder.binding.txCategory.text = item.category
        holder.binding.txSubtitle.text = "${item.date}${if (!item.note.isNullOrBlank()) "  •  ${item.note}" else ""}"

        val sign = if (item.type == "INCOME") "+" else "-"
        holder.binding.txAmount.text = "$sign${money(item.amount, currency)}"
        holder.binding.txAmount.setTextColor(if (item.type == "INCOME") Color.parseColor("#16A34A") else Color.parseColor("#EF4444"))

        val visual = categoryVisuals[item.category]
        val fallbackColor = when (item.type) {
            "INCOME" -> "#16A34A"
            "TRANSFER" -> "#14B8A6"
            else -> "#EF4444"
        }
        val colorHex = visual?.first ?: fallbackColor
        holder.binding.txCategoryIcon.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(runCatching { Color.parseColor(colorHex) }.getOrDefault(Color.parseColor(fallbackColor)))
        }
        holder.binding.txCategoryIcon.setImageResource(iconResForKey(if (item.type == "TRANSFER") "transfer" else visual?.second))
        holder.binding.txCategoryIcon.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN)

        holder.itemView.setOnClickListener { onClick(item) }
        holder.binding.txDelete.setOnClickListener { onDelete(item) }
    }

    override fun getItemCount(): Int = rows.size

    class ViewHolder(val binding: RowTransactionBinding) : RecyclerView.ViewHolder(binding.root)
}
