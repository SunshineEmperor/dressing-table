package com.example.dressingtable

import android.app.DatePickerDialog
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
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

class AddProductFragment : Fragment() {

    private var _binding: FragmentAddProductBinding? = null
    private val binding get() = _binding!!

    private lateinit var db: AppDatabase
    private var categories: List<Category> = emptyList()

    private var expiryDateValue: String = ""
    private var productionDateValue: String = ""

    private val dateFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    private val monthFmt = DateTimeFormatter.ofPattern("yyyy-MM")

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
        setupDatePickers()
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
        if (category == null) {
            binding.labelSpec.text = "规格（每单位数量，可不填）"
            binding.tvSpecUnit.text = "单位"
            return
        }

        if (category.subUnit.isNotBlank()) {
            binding.labelSpec.text = "规格（每${category.unit}多少${category.subUnit}，可不填）"
            binding.tvSpecUnit.text = category.subUnit
            binding.tvSpecUnit.setTextColor(0xFF3D3D3D.toInt())
        } else {
            binding.labelSpec.text = "规格（每${category.unit}数量，可不填）"
            binding.tvSpecUnit.text = category.unit
            binding.tvSpecUnit.setTextColor(0xFF8A8A8A.toInt())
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

    private fun setupDatePickers() {
        binding.textExpiryDirect.setOnClickListener {
            pickDate(monthOnly = binding.checkExpiryMonthOnly.isChecked) { value ->
                expiryDateValue = value
                binding.textExpiryDirect.text = value
                binding.textExpiryDirect.setTextColor(0xFF3D3D3D.toInt())
                binding.btnClearExpiry.visibility = View.VISIBLE
            }
        }

        binding.btnClearExpiry.setOnClickListener {
            expiryDateValue = ""
            binding.textExpiryDirect.text = "点击选择到期日"
            binding.textExpiryDirect.setTextColor(0xFFAAAAAA.toInt())
            binding.btnClearExpiry.visibility = View.GONE
        }

        binding.textProductionDate.setOnClickListener {
            pickDate(monthOnly = binding.checkProductionMonthOnly.isChecked) { value ->
                productionDateValue = value
                binding.textProductionDate.text = value
                binding.textProductionDate.setTextColor(0xFF3D3D3D.toInt())
                binding.btnClearProduction.visibility = View.VISIBLE
                updateCalcPreview()
            }
        }

        binding.btnClearProduction.setOnClickListener {
            productionDateValue = ""
            binding.textProductionDate.text = "点击选择生产日期"
            binding.textProductionDate.setTextColor(0xFFAAAAAA.toInt())
            binding.btnClearProduction.visibility = View.GONE
            updateCalcPreview()
        }

        binding.editShelfLife.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                updateCalcPreview()
            }
        })
    }

    private fun pickDate(monthOnly: Boolean, onPicked: (String) -> Unit) {
        val today = LocalDate.now()
        val dialog = DatePickerDialog(
            requireContext(),
            { _, year, month, day ->
                val result = if (monthOnly) {
                    YearMonth.of(year, month + 1).format(monthFmt)
                } else {
                    LocalDate.of(year, month + 1, day).format(dateFmt)
                }
                onPicked(result)
            },
            today.year, today.monthValue - 1, today.dayOfMonth
        )
        dialog.show()
    }

    private fun updateCalcPreview() {
        if (productionDateValue.isEmpty()) {
            binding.textCalcResult.text = "到期日将自动计算"
            return
        }
        val months = binding.editShelfLife.text.toString().trim().toIntOrNull()
        if (months == null || months <= 0) {
            binding.textCalcResult.text = "填写保质期月数后显示到期日"
            return
        }
        val startDate = normalizeToDate(productionDateValue)
        val expiry = ExpiryCalculator.calcFromProduction(startDate, months)
        binding.textCalcResult.text = if (expiry == null) {
            "无法计算，请检查输入"
        } else {
            "预计到期：$expiry"
        }
    }

    private fun normalizeToDate(value: String): String {
        return try {
            if (value.matches(Regex("\\d{4}-\\d{1,2}"))) {
                YearMonth.parse(value, monthFmt).atDay(1).format(dateFmt)
            } else {
                value
            }
        } catch (e: Exception) {
            value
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

        val specAmount = binding.editSpec.text.toString().trim().toDoubleOrNull() ?: 0.0
        val price = binding.editPrice.text.toString().trim().toDoubleOrNull() ?: 0.0

        val isDirect = binding.radioGroupExpiry.checkedRadioButtonId == R.id.radioDirect

        var expiryDate = ""
        var productionDate = ""
        var shelfLifeMonths = 0
        val inputType: Int

        if (isDirect) {
            inputType = 1
            if (expiryDateValue.isNotEmpty()) {
                val parsed = if (expiryDateValue.matches(Regex("\\d{4}-\\d{1,2}"))) {
                    YearMonth.parse(expiryDateValue, monthFmt).atEndOfMonth().format(dateFmt)
                } else {
                    expiryDateValue
                }
                expiryDate = parsed
            }
        } else {
            inputType = 2
            productionDate = productionDateValue
            shelfLifeMonths = binding.editShelfLife.text.toString().trim().toIntOrNull() ?: 0

            if (productionDate.isNotEmpty()) {
                if (shelfLifeMonths <= 0) {
                    binding.editShelfLife.error = "请填写保质期月数"
                    return
                }
                val startDate = normalizeToDate(productionDate)
                val parsed = ExpiryCalculator.calcFromProduction(startDate, shelfLifeMonths)
                if (parsed == null) {
                    showError("无法计算到期日，请检查生产日期和月数")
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
        binding.editShelfLife.setText("")
        binding.checkExpiryMonthOnly.isChecked = false
        binding.checkProductionMonthOnly.isChecked = false
        binding.btnClearExpiry.performClick()
        binding.btnClearProduction.performClick()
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
