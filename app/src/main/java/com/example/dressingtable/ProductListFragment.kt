package com.example.dressingtable

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.widget.SearchView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.example.dressingtable.data.AppDatabase
import com.example.dressingtable.data.Category
import com.example.dressingtable.data.ExpiryStatus
import com.example.dressingtable.databinding.FragmentProductListBinding
import kotlinx.coroutines.flow.first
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

        // ★ 修改处：将 Snackbar 替换为跳转到详情页
        adapter = ProductAdapter { product ->
            val bundle = Bundle().apply { putLong("productId", product.id) }
            val detailFragment = ProductDetailFragment().apply { arguments = bundle }
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, detailFragment)
                .addToBackStack(null)
                .commit()
        }

        // ★ 关键改动：3列网格布局
        binding.productRecycler.layoutManager = GridLayoutManager(requireContext(), 3)
        binding.productRecycler.adapter = adapter

        // 搜索
        binding.searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean = true
            override fun onQueryTextChange(newText: String?): Boolean {
                adapter?.filter?.filter(newText ?: "")
                return true
            }
        })

        // 筛选 Chips
        binding.chipAll.setOnCheckedChangeListener { _, checked ->
            if (checked) adapter?.currentFilter = ProductAdapter.FilterType.ALL
        }
        binding.chipExpiring.setOnCheckedChangeListener { _, checked ->
            if (checked) adapter?.currentFilter = ProductAdapter.FilterType.EXPIRING
        }
        binding.chipExpired.setOnCheckedChangeListener { _, checked ->
            if (checked) adapter?.currentFilter = ProductAdapter.FilterType.EXPIRED
        }

        // 加载数据
        lifecycleScope.launch {
            db.productDao().getAll().collect { products ->
                val catMap = mutableMapOf<Long, Category>()
                db.categoryDao().getAll().first().forEach { catMap[it.id] = it }

                adapter?.updateData(products, catMap)

                val expired = products.count {
                    ExpiryStatus.of(it.expiryDate).level == ExpiryStatus.Level.EXPIRED
                }
                val warning = products.count {
                    val l = ExpiryStatus.of(it.expiryDate).level
                    l == ExpiryStatus.Level.DAY ||
                        l == ExpiryStatus.Level.WEEK ||
                        l == ExpiryStatus.Level.MONTH
                }

                binding.summaryText.text = buildString {
                    append("共 ${products.size} 项")
                    if (expired > 0) append(" · 已过期 $expired")
                    if (warning > 0) append(" · 需关注 $warning")
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
