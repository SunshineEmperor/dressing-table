package com.example.dressingtable

import kotlinx.coroutines.flow.first
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.dressingtable.data.AppDatabase
import com.example.dressingtable.data.Category
import com.example.dressingtable.data.ExpiryStatus
import com.example.dressingtable.databinding.FragmentProductListBinding
import kotlinx.coroutines.launch

class ProductListFragment : Fragment() {

    private var _binding: FragmentProductListBinding? = null
    private val binding get() = _binding!!

    private lateinit var db: AppDatabase
    private var adapter: ProductAdapter? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProductListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        db = AppDatabase.get(requireContext())

        adapter = ProductAdapter(emptyList(), emptyMap()) { product ->
            // 详情页下一批做，先占位
            com.google.android.material.snackbar.Snackbar.make(
                binding.root, "点击了：${product.name}", 1500
            ).show()
        }

        binding.productRecycler.layoutManager = LinearLayoutManager(requireContext())
        binding.productRecycler.adapter = adapter

        lifecycleScope.launch {
            db.productDao().getAll().collect { products ->
                val catMap = mutableMapOf<Long, Category>()
                db.categoryDao().getAll().first().forEach { catMap[it.id] = it }

                val sorted = products.sortedBy { p ->
                    val days = ExpiryStatus.of(p.expiryDate).daysLeft
                    if (days == null) Long.MAX_VALUE else days
                }

                adapter?.update(sorted, catMap)

                val expired = sorted.count {
                    ExpiryStatus.of(it.expiryDate).level == ExpiryStatus.Level.EXPIRED
                }
                val warning = sorted.count {
                    val l = ExpiryStatus.of(it.expiryDate).level
                    l == ExpiryStatus.Level.DAY ||
                        l == ExpiryStatus.Level.WEEK ||
                        l == ExpiryStatus.Level.MONTH
                }

                binding.summaryText.text = buildString {
                    append("共 ${sorted.size} 项")
                    if (expired > 0) append("  ·  已过期 $expired 项")
                    if (warning > 0) append("  ·  需关注 $warning 项")
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
