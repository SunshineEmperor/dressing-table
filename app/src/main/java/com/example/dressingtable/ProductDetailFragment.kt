package com.example.dressingtable

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.example.dressingtable.data.Product
import com.example.dressingtable.databinding.FragmentProductDetailBinding
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class ProductDetailFragment : Fragment() {

    private var _binding: FragmentProductDetailBinding? = null
    private val binding get() = _binding!!

    private var productId: Long = -1L
    private var selectedExpiryDate: Date? = null
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.CHINA)

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProductDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        productId = arguments?.getLong("productId", -1L) ?: -1L

        if (productId != -1L) {
            loadProduct(productId)
        }

        binding.etExpiryDate.setOnClickListener { showDatePicker() }
        binding.btnSave.setOnClickListener { saveProduct() }
        binding.btnDelete.setOnClickListener { confirmDelete() }
    }

    private fun loadProduct(id: Long) {
        viewLifecycleOwner.lifecycleScope.launch {
            // TODO: 从 Room DAO 获取产品数据
            // val product = dao.getProductById(id)
            // fillUI(product)
        }
    }

    private fun fillUI(product: Product) {
        binding.etProductName.setText(product.name)
        binding.etBrand.setText(product.brand)
        binding.etCategory.setText(product.category)
        binding.etNote.setText(product.note)

        selectedExpiryDate = product.expiryDate
        binding.etExpiryDate.setText(dateFormat.format(product.expiryDate))

        updateStatusTag(product.expiryDate)

        product.imagePath?.let { path ->
            Glide.with(this).load(path).into(binding.ivProductImage)
        }
    }

    private fun updateStatusTag(expiryDate: Date) {
        val now = Date()
        val diffDays = ((expiryDate.time - now.time) / (1000 * 60 * 60 * 24)).toInt()

        when {
            diffDays < 0 -> {
                binding.tvStatusTag.text = "已过期"
                binding.tvStatusTag.setTextColor(resources.getColor(android.R.color.white, null))
                binding.tvStatusTag.setBackgroundColor(resources.getColor(android.R.color.holo_red_dark, null))
            }
            diffDays <= 7 -> {
                binding.tvStatusTag.text = "即将过期（${diffDays}天）"
                binding.tvStatusTag.setTextColor(resources.getColor(android.R.color.white, null))
                binding.tvStatusTag.setBackgroundColor(resources.getColor(android.R.color.holo_orange_dark, null))
            }
            else -> {
                binding.tvStatusTag.text = "正常"
                binding.tvStatusTag.setTextColor(resources.getColor(android.R.color.white, null))
                binding.tvStatusTag.setBackgroundColor(resources.getColor(android.R.color.holo_green_dark, null))
            }
        }
    }

    private fun showDatePicker() {
        val calendar = Calendar.getInstance()
        selectedExpiryDate?.let { calendar.time = it }

        DatePickerDialog(
            requireContext(),
            { _, year, month, day ->
                calendar.set(year, month, day)
                selectedExpiryDate = calendar.time
                binding.etExpiryDate.setText(dateFormat.format(calendar.time))
                updateStatusTag(calendar.time)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun saveProduct() {
        val name = binding.etProductName.text.toString().trim()
        if (name.isEmpty()) {
            Toast.makeText(context, "产品名称不能为空", Toast.LENGTH_SHORT).show()
            return
        }
        if (selectedExpiryDate == null) {
            Toast.makeText(context, "请选择保质期", Toast.LENGTH_SHORT).show()
            return
        }

        viewLifecycleOwner.lifecycleScope.launch {
            val product = Product(
                id = if (productId != -1L) productId else 0,
                name = name,
                brand = binding.etBrand.text.toString().trim(),
                category = binding.etCategory.text.toString().trim(),
                expiryDate = selectedExpiryDate!!,
                note = binding.etNote.text.toString().trim(),
                imagePath = null
            )
            // TODO: 调用 DAO 插入或更新
            // dao.insertOrUpdate(product)
            Toast.makeText(context, "保存成功", Toast.LENGTH_SHORT).show()
            parentFragmentManager.popBackStack()
        }
    }

    private fun confirmDelete() {
        AlertDialog.Builder(requireContext())
            .setTitle("确认删除")
            .setMessage("确定要删除这个产品吗？此操作不可恢复。")
            .setPositiveButton("删除") { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    // TODO: 调用 DAO 删除
                    // dao.deleteById(productId)
                    Toast.makeText(context, "已删除", Toast.LENGTH_SHORT).show()
                    parentFragmentManager.popBackStack()
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
