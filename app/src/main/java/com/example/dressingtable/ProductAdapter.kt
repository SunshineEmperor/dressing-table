package com.example.dressingtable

import android.view.View
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.dressingtable.data.Category
import com.example.dressingtable.data.ExpiryStatus
import com.example.dressingtable.data.Product
import com.example.dressingtable.databinding.ItemProductBinding

class ProductAdapter(
    private var items: List<Product>,
    private var categories: Map<Long, Category>,
    private val onClick: (Product) -> Unit
) : RecyclerView.Adapter<ProductAdapter.VH>() {

    inner class VH(val binding: ItemProductBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemProductBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return VH(binding)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        val category = categories[item.categoryId]
        val b = holder.binding

        b.textName.text = item.name

        val brandText = buildString {
            if (item.brand.isNotBlank()) append(item.brand)
            if (category != null) {
                if (isNotEmpty()) append(" · ")
                append(category.name)
            }
        }
        b.textBrand.text = brandText
        b.textBrand.visibility = if (brandText.isEmpty()) View.GONE else View.VISIBLE

        val specText = buildString {
            append("${item.quantity} ${category?.unit ?: "件"}")
            if (item.specAmount > 0) {
                val unit = category?.unit ?: "单位"
                append("  ·  每$unit ${trimNumber(item.specAmount)}")
            }
            if (item.price > 0) {
                append("  ·  ¥${trimNumber(item.price)}")
            }
        }
        b.textSpec.text = specText

        val status = ExpiryStatus.of(item.expiryDate)
        if (status.text.isEmpty()) {
            b.textExpiry.visibility = View.GONE
        } else {
            b.textExpiry.visibility = View.VISIBLE
            b.textExpiry.text = status.text
            b.textExpiry.setTextColor(statusColor(status.level))
            val bg = GradientDrawable()
            bg.cornerRadius = 8f
            bg.setColor(tintColor(statusColor(status.level)))
            b.textExpiry.background = bg
        }

        b.root.setOnClickListener { onClick(item) }
    }

    private fun statusColor(level: ExpiryStatus.Level): Int = when (level) {
        ExpiryStatus.Level.EXPIRED -> ExpiryStatus.COLOR_EXPIRED
        ExpiryStatus.Level.DAY -> ExpiryStatus.COLOR_DAY
        ExpiryStatus.Level.WEEK -> ExpiryStatus.COLOR_WEEK
        ExpiryStatus.Level.MONTH -> ExpiryStatus.COLOR_MONTH
        else -> Color.GRAY
    }

    private fun tintColor(color: Int): Int {
        return Color.argb(30, Color.red(color), Color.green(color), Color.blue(color))
    }

    private fun trimNumber(d: Double): String {
        return if (d == d.toLong().toDouble()) d.toLong().toString() else "%.1f".format(d)
    }

    fun update(newItems: List<Product>, newCategories: Map<Long, Category>) {
        items = newItems
        categories = newCategories
        notifyDataSetChanged()
    }
}
