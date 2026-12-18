package com.example.dressingtable

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.dressingtable.data.AppDatabase
import com.example.dressingtable.data.Category
import com.example.dressingtable.data.UnitSpec
import com.example.dressingtable.databinding.DialogAddCategoryBinding
import com.example.dressingtable.databinding.FragmentCategoryBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class CategoryFragment : Fragment() {

    private var _binding: FragmentCategoryBinding? = null
    private val binding get() = _binding!!

    private lateinit var db: AppDatabase
    private var adapter: ArrayAdapter<Category>? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCategoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        db = AppDatabase.get(requireContext())

        adapter = object : ArrayAdapter<Category>(
            requireContext(),
            android.R.layout.simple_list_item_1,
            mutableListOf()
        ) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val view = super.getView(position, convertView, parent)
                val item = getItem(position)!!
                val typeText = if (item.trackingType == 0) "状态" else "数量"
                val shelfText = if (item.trackingType == 0 && item.openShelfLifeDays > 0) {
                    " | 开封${item.openShelfLifeDays}天"
                } else ""
                val subText = if (item.trackingType == 1 && item.subUnit.isNotBlank()) {
                    " | 每${item.unit}计${item.subUnit}"
                } else ""
                view.findViewById<TextView>(android.R.id.text1).text =
                    "${item.name}（${item.unit}·${typeText}${shelfText}${subText}）"
                return view
            }
        }

        binding.categoryList.adapter = adapter

        binding.btnAddCategory.setOnClickListener { showAddDialog() }

        binding.categoryList.setOnItemLongClickListener { _, _, position, _ ->
            val item = adapter?.getItem(position) ?: return@setOnItemLongClickListener true
            confirmDelete(item)
            true
        }

                viewLifecycleOwner.lifecycleScope.launch {
            db.categoryDao().getAll().collect { list ->
                val b = _binding ?: return@collect
                adapter?.clear()
                adapter?.addAll(list)
                b.emptyText.visibility =
                    if (list.isEmpty()) View.VISIBLE else View.GONE
            }
        }
    }

    private fun showAddDialog() {
        val dialogBinding = DialogAddCategoryBinding.inflate(layoutInflater)

        val unitOptions = arrayOf(
            "支", "片", "瓶", "袋", "盒", "管", "块", "颗", "枚",
            "ml", "g", "次", "套"
        )

        // 购买单位：点击弹菜单
        dialogBinding.editDefaultUnit.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("选择购买单位")
                .setItems(unitOptions) { _, which ->
                    dialogBinding.editDefaultUnit.setText(unitOptions[which])
                    // 购买单位变了，子单位可能不再合法，清空重选
                    dialogBinding.editSubUnit.setText("")
                }
                .show()
        }

        // 子单位：根据购买单位给出候选
        dialogBinding.editSubUnit.setOnClickListener {
            val purchaseUnit = dialogBinding.editDefaultUnit.text.toString().trim()
            if (purchaseUnit.isEmpty()) {
                dialogBinding.editDefaultUnit.error = "请先选择购买单位"
                return@setOnClickListener
            }
            val candidates = UnitSpec.specUnitsFor(purchaseUnit)
            if (candidates.isEmpty()) {
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle("无需子单位")
                    .setMessage("「$purchaseUnit」本身即计数单位，不需要再细分子单位。")
                    .setPositiveButton("知道了", null)
                    .show()
                return@setOnClickListener
            }
            val options = (candidates + "无（不细分）").toTypedArray()
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("每 1 $purchaseUnit 按什么计数？")
                .setItems(options) { _, which ->
                    val picked = if (which == options.lastIndex) "" else options[which]
                    dialogBinding.editSubUnit.setText(picked)
                }
                .show()
        }

        // 按管理模式切换两个专属区块
        fun updateModeVisibility() {
            val isStatus = dialogBinding.rbStatus.isChecked
            dialogBinding.layoutShelfLife.visibility =
                if (isStatus) View.VISIBLE else View.GONE
            dialogBinding.layoutSubUnit.visibility =
                if (isStatus) View.GONE else View.VISIBLE
            dialogBinding.textSubUnitHint.visibility =
                if (isStatus) View.GONE else View.VISIBLE
        }
        updateModeVisibility()
        dialogBinding.rgTrackingType.setOnCheckedChangeListener { _, _ -> updateModeVisibility() }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("新建分类")
            .setView(dialogBinding.root)
            .setPositiveButton("保存", null)
            .setNegativeButton("取消", null)
            .show()
            .apply {
                getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                    val name = dialogBinding.editCategoryName.text.toString().trim()
                    val unit = dialogBinding.editDefaultUnit.text.toString().trim()
                    val isStatus = dialogBinding.rbStatus.isChecked
                    val trackingType = if (isStatus) 0 else 1
                    val openShelfLifeDays = if (isStatus) {
                        dialogBinding.editShelfLife.text.toString().trim().toIntOrNull() ?: 0
                    } else 0
                    val subUnit = if (isStatus) "" else {
                        dialogBinding.editSubUnit.text.toString().trim()
                    }

                    if (name.isEmpty()) {
                        dialogBinding.editCategoryName.error = "名称不能为空"
                        return@setOnClickListener
                    }
                    if (unit.isEmpty()) {
                        dialogBinding.editDefaultUnit.error = "请选择单位"
                        return@setOnClickListener
                    }

                    lifecycleScope.launch {
                        db.categoryDao().insert(
                            Category(
                                name = name,
                                unit = unit,
                                trackingType = trackingType,
                                openShelfLifeDays = openShelfLifeDays,
                                subUnit = subUnit
                            )
                        )
                        dismiss()
                    }
                }
            }
    }

    private fun confirmDelete(item: Category) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("删除分类")
            .setMessage("删除「${item.name}」会同时删除该分类下的所有产品，确定吗？")
            .setPositiveButton("删除") { _, _ ->
                lifecycleScope.launch {
                    db.categoryDao().delete(item)
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }

      override fun onDestroyView() {
        super.onDestroyView()
        binding.categoryList.adapter = null
        adapter = null
        _binding = null
    }
