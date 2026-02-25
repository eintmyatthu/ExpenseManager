package com.example.expensemanager.ui.xml

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.expensemanager.databinding.RowHomeAccountBinding
import com.example.expensemanager.model.AccountDto

class HomeAccountAdapter(
    private val displayCurrency: String,
    private var items: List<AccountDto> = emptyList(),
    private val onClick: ((AccountDto) -> Unit)? = null,
) : RecyclerView.Adapter<HomeAccountAdapter.ViewHolder>() {

    fun submit(newItems: List<AccountDto>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = RowHomeAccountBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.binding.accountName.text = item.name
        holder.binding.accountBalance.text = money(item.currentBalance ?: item.openingBalance, displayCurrency)
        holder.binding.accountSub.text = if (item.type.equals("CREDIT_CARD", true)) {
            "Available limit ${money(item.openingBalance, displayCurrency)}"
        } else {
            item.type.replace('_', ' ')
        }
        holder.itemView.setOnClickListener { onClick?.invoke(item) }
    }

    override fun getItemCount(): Int = items.size

    class ViewHolder(val binding: RowHomeAccountBinding) : RecyclerView.ViewHolder(binding.root)
}
