package com.example.dressingtable

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Filter
import android.widget.Filterable
import androidx.recyclerview.widget.RecyclerView
import com.example.dressingtable.data.Category
import com.example.dressingtable.data.ExpiryStatus
import com.example.dressingtable.data.Product
import com.example.dressingtable.databinding.ItemProductBinding

class ProductAdapter(
    private val onClick: (Product) -> Unit
) : RecyclerView.Adapter<ProductAdapter.VH>(), Filterable {

    private var allItems: List<Product> = emptyList()
    private var displayItems: List<Product> = emptyList()
    private var categories: Map<Long, Category> = emptyMap()

    // 筛选状态
    enum class FilterType { ALL, EXPIRING, EXPIRED }
    var currentFilter: FilterType = FilterType.ALL
        set(value) {
            field = value
            filter.filter("")
        }

    inner class VH(val binding: ItemProductBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemProductBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return VH(binding)
    }

    override fun getItemCount(): Int = displayItems.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = displayItems[position]
        val category = categories[item.categoryId]
        val b = holder.binding

        b.textName.text = item.name
        b.textBrand.text = item.brand.ifBlank { category?.name ?: "" }

        val status = ExpiryStatus.of(item.expiryDate)
        if (status.text.isEmpty()) {
            b.textExpiry.visibility = View.GONE
        } else {
            b.textExpiry.visibility = View.VISIBLE
            b.textExpiry.text = status.text
            b.textExpiry.setTextColor(statusColor(status.level))
            val bg = GradientDrawable()
            bg.cornerRadius = 6f
            bg.setColor(tintColor(statusColor(status.level)))
            b.textExpiry.background = bg
        }

        b.root.setOnClickListener { onClick(item) }
    }

    override fun getFilter(): Filter = object : Filter() {
        override fun performFiltering(constraint: CharSequence?): FilterResults {
            val filtered = when (currentFilter) {
                FilterType.EXPIRED -> allItems.filter {
                    ExpiryStatus.of(it.expiryDate).level == ExpiryStatus.Level.EXPIRED
                }
                FilterType.EXPIRING -> allItems.filter {
                    val l = ExpiryStatus.of(it.expiryDate).level
                    l == ExpiryStatus.Level.DAY ||
                        l == ExpiryStatus.Level.WEEK ||
                        l == ExpiryStatus.Level.MONTH
                }
                FilterType.ALL -> {
                    val keyword = constraint?.toString()?.lowercase() ?: ""
                    if (keyword.isBlank()) {
                        allItems
                    } else {
                        allItems.filter {
                            it.name.lowercase().contains(keyword) ||
                                it.brand.lowercase().contains(keyword)
                        }
                    }
                }
            }
            return FilterResults().apply { values = filtered; count = filtered.size }
        }

        @Suppress("UNCHECKED_CAST")
        override fun publishResults(constraint: CharSequence?, results: FilterResults?) {
            displayItems = (results?.values as? List<Product>) ?: emptyList()
            notifyDataSetChanged()
        }
    }

    fun updateData(newItems: List<Product>, newCategories: Map<Long, Category>) {
        allItems = newItems.sortedBy { p ->
            val days = ExpiryStatus.of(p.expiryDate).daysLeft
            if (days == null) Long.MAX_VALUE else days
        }
        categories = newCategories
        filter.filter("")
    }

    private fun statusColor(level: ExpiryStatus.Level): Int = when (level) {
        ExpiryStatus.Level.EXPIRED -> ExpiryStatus.COLOR_EXPIRED
        ExpiryStatus.Level.DAY -> ExpiryStatus.COLOR_DAY
        ExpiryStatus.Level.WEEK -> ExpiryStatus.COLOR_WEEK
        ExpiryStatus.Level.MONTH -> ExpiryStatus.COLOR_MONTH
        else -> Color.GRAY
    }

    private fun tintColor(color: Int): Int =
        Color.argb(30, Color.red(color), Color.green(color), Color.blue(color))
}
