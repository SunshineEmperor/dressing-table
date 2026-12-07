package com.example.dressingtable

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.dressingtable.data.AppDatabase
import com.example.dressingtable.data.Category
import com.example.dressingtable.data.ExpiryCalculator
import com.example.dressingtable.data.Product
import com.example.dressingtable.databinding.FragmentAddProductBinding
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class AddProductFragment : Fragment() {

    private var _binding: FragmentAddProductBinding? = null
    private val binding get() = _binding!!

    private lateinit var db: AppDatabase
    private var categories: List<Category> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAddProductBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        db = AppDatabase.get(requireContext())

        setupCategorySpinner()
        setupExpiryModeToggle()
        binding.btnSave.setOnClickListener { save() }
    }

    private fun setupCategorySpinner() {
        lifecycleScope.launch {
            db.categoryDao().getAll().collect { list ->
                categories = list
                val names = list.map { it.name }
                val adapter = ArrayAdapter(
                    requireContext(),
                    android.R.layout.simple_spinner_item,
                    names
                )
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                binding.spinnerCategory.adapter = adapter

                updateSpecLabel()

                binding.spinnerCategory.onItemSelectedListener =
                    object : AdapterView.OnItemSelectedListener {
                        override fun onItemSelected(
                            parent: AdapterView<*>?, view: View?, position: Int, id: Long
                        ) {
                            updateSpecLabel()
                        }

                        override fun onNothingSelected(parent: AdapterView<*>?) {}
                    }
            }
        }
    }

    private fun updateSpecLabel() {
        val category = selectedCategory()
        binding.labelSpec.text = if (category == null) {
            "规格（每单位数量，可不填）"
        } else {
            "规格（每${category.unit}数量，可不填）"
        }
    }

    private fun selectedCategory(): Category? {
        val pos = binding.spinnerCategory.selectedItemPosition
        return if (pos >= 0 && pos < categories.size) categories[pos] else null
    }

    private fun setupExpiryModeToggle() {
        binding.radioGroupExpiry.setOnCheckedChangeListener { _, checkedId ->
            if (checkedId == R.id.radioDirect) {
                binding.layoutDirect.visibility = View.VISIBLE
                binding.layoutProduction.visibility = View.GONE
            } else {
                binding.layoutDirect.visibility = View.GONE
                binding.layoutProduction.visibility = View.VISIBLE
            }
        }
    }

    private fun save() {
        val category = selectedCategory()
        if (category == null) {
            showError("请先在「分类」页创建一个分类")
            return
        }

        val name = binding.editName.text.toString().trim()
        if (name.isEmpty()) {
            binding.editName.error = "产品名称不能为空"
            return
        }
        binding.editName.error = null

        val quantity = binding.editQuantity.text.toString().trim().toIntOrNull()
        if (quantity == null || quantity <= 0) {
            binding.editQuantity.error = "数量需大于 0"
            return
        }
        binding.editQuantity.error = null

        val specAmount = binding.editSpec.text.toString().trim()
            .toDoubleOrNull() ?: 0.0

        val price = binding.editPrice.text.toString().trim()
            .toDoubleOrNull() ?: 0.0

        val isDirect = binding.radioGroupExpiry.checkedRadioButtonId == R.id.radioDirect

        var expiryDate = ""
        var productionDate = ""
        var shelfLifeMonths = 0
        val inputType: Int

        if (isDirect) {
            inputType = 1
            val raw = binding.editExpiryDirect.text.toString().trim()
            if (raw.isNotEmpty()) {
                val parsed = ExpiryCalculator.parseExpiryInput(raw)
                if (parsed == null) {
                    binding.editExpiryDirect.error = "格式不对，用 2027-05 或 2027-05-31"
                    return
                }
                expiryDate = parsed
            }
        } else {
            inputType = 2
            productionDate = binding.editProductionDate.text.toString().trim()
            shelfLifeMonths = binding.editShelfLife.text.toString().trim().toIntOrNull() ?: 0

            if (productionDate.isNotEmpty()) {
                if (shelfLifeMonths <= 0) {
                    binding.editShelfLife.error = "请填写保质期月数"
                    return
                }
                val parsed = ExpiryCalculator.calcFromProduction(productionDate, shelfLifeMonths)
                if (parsed == null) {
                    binding.editProductionDate.error = "日期格式不对，用 2025-01-15"
                    return
                }
                expiryDate = parsed
            }
        }

        val product = Product(
            categoryId = category.id,
            brand = binding.editBrand.text.toString().trim(),
            name = name,
            quantity = quantity,
            specAmount = specAmount,
            note = binding.editNote.text.toString().trim(),
            price = price,
            expiryDate = expiryDate,
            productionDate = productionDate,
            shelfLifeMonths = shelfLifeMonths,
            expiryInputType = inputType,
            photoPath = "",
            createdAt = System.currentTimeMillis()
        )

        lifecycleScope.launch {
            db.productDao().insert(product)
            clearForm()
            val expiryText = if (expiryDate.isEmpty()) "未填" else expiryDate
            Snackbar.make(binding.root, "已保存：$name（到期 $expiryText）", Snackbar.LENGTH_LONG)
                .show()
        }
    }

    private fun clearForm() {
        binding.editBrand.setText("")
        binding.editName.setText("")
        binding.editQuantity.setText("1")
        binding.editSpec.setText("")
        binding.editPrice.setText("")
        binding.editNote.setText("")
        binding.editExpiryDirect.setText("")
        binding.editProductionDate.setText("")
        binding.editShelfLife.setText("")
        binding.radioGroupExpiry.check(R.id.radioDirect)
    }

    private fun showError(msg: String) {
        Snackbar.make(binding.root, msg, Snackbar.LENGTH_LONG).show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
