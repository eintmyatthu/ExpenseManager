package com.example.expensemanager.ui.xml

import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.expensemanager.databinding.RowSelectionItemBinding

data class SelectionItem(
    val id: Long,
    val name: String,
    val subtitle: String = "",
    val colorHex: String? = null,
    val iconKey: String? = null,
)

class SelectionAdapter(
    private var selectedId: Long? = null,
    private var items: List<SelectionItem> = emptyList(),
    private val onClick: (SelectionItem) -> Unit,
) : RecyclerView.Adapter<SelectionAdapter.ViewHolder>() {

    private val palette: List<String> = listOf("#EF4444", "#EC4899", "#9333EA", "#6366F1", "#3B82F6", "#06B6D4", "#16A34A")

    fun submit(newItems: List<SelectionItem>, newSelectedId: Long?) {
        items = newItems
        selectedId = newSelectedId
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = RowSelectionItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.binding.selectionName.text = item.name
        holder.binding.selectionSub.text = item.subtitle
        holder.binding.selectionSub.visibility = if (item.subtitle.isBlank()) android.view.View.GONE else android.view.View.VISIBLE
        holder.binding.selectionCheck.visibility = if (item.id == selectedId) android.view.View.VISIBLE else android.view.View.GONE

        val dot = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            val fallback = Color.parseColor(palette[position % palette.size])
            setColor(runCatching { Color.parseColor(item.colorHex) }.getOrDefault(fallback))
        }
        holder.binding.selectionDot.background = dot
        holder.binding.selectionDot.setImageResource(iconResForKey(item.iconKey))
        holder.binding.selectionDot.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN)
        holder.itemView.setOnClickListener { onClick(item) }
    }

    override fun getItemCount(): Int = items.size

    class ViewHolder(val binding: RowSelectionItemBinding) : RecyclerView.ViewHolder(binding.root)
}
