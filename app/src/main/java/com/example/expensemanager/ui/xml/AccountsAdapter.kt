package com.example.expensemanager.ui.xml

import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.expensemanager.databinding.RowAccountFullBinding
import com.example.expensemanager.model.AccountDto

class AccountsAdapter(
    private val onClick: (AccountDto) -> Unit,
    private var items: List<AccountDto> = emptyList(),
) : RecyclerView.Adapter<AccountsAdapter.ViewHolder>() {

    fun submit(newItems: List<AccountDto>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = RowAccountFullBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.binding.fullAccountName.text = item.name
        holder.binding.fullAccountBalance.text = money(item.currentBalance ?: item.openingBalance, item.currency)
        holder.binding.fullAccountSub.text = if (item.type == "CREDIT_CARD") {
            money(item.openingBalance, item.currency)
        } else {
            ""
        }
        holder.binding.fullAccountSub.visibility = if (item.type == "CREDIT_CARD") View.VISIBLE else View.GONE

        val resolvedColor = runCatching { Color.parseColor(item.color ?: "#4CAF50") }
            .getOrDefault(Color.parseColor("#4CAF50"))
        val circle = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(resolvedColor)
        }
        holder.binding.fullAccountIconWrap.background = circle
        holder.binding.fullAccountIcon.setImageResource(iconResForKey(item.icon))
        holder.binding.fullAccountIcon.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN)

        holder.binding.root.setOnClickListener { onClick(item) }
    }

    override fun getItemCount(): Int = items.size

    class ViewHolder(val binding: RowAccountFullBinding) : RecyclerView.ViewHolder(binding.root)
}
