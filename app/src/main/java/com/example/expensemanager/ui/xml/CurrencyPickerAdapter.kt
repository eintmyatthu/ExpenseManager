package com.example.expensemanager.ui.xml

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.expensemanager.databinding.RowCurrencyItemBinding

data class CurrencyOption(
    val country: String,
    val code: String,
    val symbol: String,
    val name: String,
)

class CurrencyPickerAdapter(
    private val onClick: (CurrencyOption) -> Unit,
) : RecyclerView.Adapter<CurrencyPickerAdapter.ViewHolder>() {
    private var items: List<CurrencyOption> = emptyList()

    fun submit(newItems: List<CurrencyOption>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = RowCurrencyItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.binding.currencyCodeBadge.text = item.code.take(2)
        holder.binding.currencyCountry.text = item.country
        holder.binding.currencyMeta.text = "${item.symbol}  •  ${item.name}"
        holder.binding.root.setOnClickListener { onClick(item) }
    }

    override fun getItemCount(): Int = items.size

    class ViewHolder(val binding: RowCurrencyItemBinding) : RecyclerView.ViewHolder(binding.root)
}
