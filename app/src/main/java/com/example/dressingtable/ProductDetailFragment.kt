package com.example.dressingtable

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.dressingtable.data.AppDatabase
import com.example.dressingtable.data.Category
import com.example.dressingtable.data.Product
import com.example.dressingtable.databinding.FragmentProductDetailBinding
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class ProductDetailFragment : Fragment() {

    private var _binding: FragmentProductDetailBinding? = null
    private val binding get() = _binding!!

    private var productId: Long = -1L
    private var selectedExpiryDate: String? = null
    private var selectedProductionDate: String? = null
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.CHINA)

    private var categoryList: List<Category> = emptyList()
    private var selectedCategoryId: Long = -1L

    private val db by lazy { AppDatabase.get(requireContext()) }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProductDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        productId = arguments?.getLong("productId", -1L) ?: -1L

        setupCategorySpinner()
        setupDatePickers()
        setupButtons()

        if (productId != -1L) {
            loadProduct(productId)
        }
    }

    private fun setupCategorySpinner() {
        viewLifecycleOwner.lifecycleScope.launch {
            db.categoryDao().getAll().collect { categories ->
                categoryList = categories
                val names = categories.map { it.name }
                val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, names)
                binding.spinnerCategory.setAdapter(adapter)

                // 编辑模式下恢复已选分类
                if (selectedCategoryId != -1L) {
                    val index = categories.indexOfFirst { it.id == selectedCategoryId }
                    if (index >= 0) {
                        binding.spinnerCategory.setText(categories[index].name, false)
                    }
                }
            }
        }

        binding.spinnerCategory.setOnItemClickListener { _, _, position, _ ->
            selectedCategoryId = categoryList[position].id
        }
    }

    private fun setupDatePickers() {
        binding.etExpiryDate.setOnClickListener {
            showDatePicker(selectedExpiryDate) { dateStr ->
                selectedExpiryDate = dateStr
                binding.etExpiryDate.setText(dateStr)
                updateStatusTag(dateStr)
            }
        }

        binding.etProductionDate.setOnClickListener {
            showDatePicker(selectedProductionDate) { dateStr ->
                selectedProductionDate = dateStr
                binding.etProductionDate.setText(dateStr)
            }
        }
    }

    private fun setupButtons() {
        binding.btnSave.setOnClickListener { saveProduct() }
        binding.btnDelete.setOnClickListener { confirmDelete() }
    }

    private fun loadProduct(id: Long) {
        viewLifecycleOwner.lifecycleScope.launch {
            val product = db.productDao().getById(id) ?: return@launch
            fillUI(product)
        }
    }

    private fun fillUI(product: Product) {
        binding.etProductName.setText(product.name)
        binding.etBrand.setText(product.brand)
        binding.etQuantity.setText(product.quantity.toString())
        binding.etSpecAmount.setText(product.specAmount.toString())
        binding.etPrice.setText(product.price.toString())
        binding.etNote.setText(product.note)

        selectedCategoryId = product.categoryId
        // 分类名称会在 collect 回调中自动回填

        selectedProductionDate = product.productionDate
        binding.etProductionDate.setText(product.productionDate)

        selectedExpiryDate = product.expiryDate
        binding.etExpiryDate.setText(product.expiryDate)
        updateStatusTag(product.expiryDate)

        if (product.photoPath.isNotBlank()) {
            binding.ivProductImage.setImageURI(android.net.Uri.parse(product.photoPath))
        }
    }

    private fun updateStatusTag(expiryDateStr: String) {
        val expiryDate = try {
            dateFormat.parse(expiryDateStr) ?: return
        } catch (e: Exception) {
            return
        }

        val now = Date()
        val diffDays = ((expiryDate.time - now.time) / (1000L * 60 * 60 * 24)).toInt()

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

    private fun showDatePicker(currentDateStr: String?, onPicked: (String) -> Unit) {
        val calendar = Calendar.getInstance()
        currentDateStr?.let {
            try {
                dateFormat.parse(it)?.let { date -> calendar.time = date }
            } catch (_: Exception) {}
        }

        DatePickerDialog(
            requireContext(),
            { _, year, month, day ->
                calendar.set(year, month, day)
                onPicked(dateFormat.format(calendar.time))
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
        if (selectedCategoryId == -1L) {
            Toast.makeText(context, "请选择分类", Toast.LENGTH_SHORT).show()
            return
        }
        if (selectedExpiryDate.isNullOrEmpty()) {
            Toast.makeText(context, "请选择保质期", Toast.LENGTH_SHORT).show()
            return
        }

        viewLifecycleOwner.lifecycleScope.launch {
            val product = Product(
                id = if (productId != -1L) productId else 0,
                categoryId = selectedCategoryId,
                brand = binding.etBrand.text.toString().trim(),
                name = name,
                quantity = binding.etQuantity.text.toString().toIntOrNull() ?: 0,
                specAmount = binding.etSpecAmount.text.toString().toDoubleOrNull() ?: 0.0,
                note = binding.etNote.text.toString().trim(),
                price = binding.etPrice.text.toString().toDoubleOrNull() ?: 0.0,
                expiryDate = selectedExpiryDate!!,
                productionDate = selectedProductionDate ?: "",
                shelfLifeMonths = 0,
                expiryInputType = 0,
                photoPath = "",
                createdAt = System.currentTimeMillis()
            )

            if (productId != -1L) {
                db.productDao().update(product)
            } else {
                db.productDao().insert(product)
            }

            Toast.makeText(context, "保存成功", Toast.LENGTH_SHORT).show()
            parentFragmentManager.popBackStack()
        }
    }

    private fun confirmDelete() {
        if (productId == -1L) return

        AlertDialog.Builder(requireContext())
            .setTitle("确认删除")
            .setMessage("确定要删除这个产品吗？此操作不可恢复。")
            .setPositiveButton("删除") { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    val product = db.productDao().getById(productId) ?: return@launch
                    db.productDao().delete(product)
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
