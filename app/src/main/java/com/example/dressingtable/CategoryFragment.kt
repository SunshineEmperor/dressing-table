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
                val item = getItem(position)
                val typeText = if (item!!.trackingType == 0) "状态" else "数量"
                val shelfText = if (item.trackingType == 0 && item.shelfLifeDays > 0) {
                    " | 开封${item.shelfLifeDays}天"
                } else ""
                view.findViewById<TextView>(android.R.id.text1).text =
                    "${item.name}（${item.unit}·${typeText}${shelfText}）"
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

        lifecycleScope.launch {
            db.categoryDao().getAll().collect { list ->
                adapter?.clear()
                adapter?.addAll(list)
                binding.emptyText.visibility =
                    if (list.isEmpty()) View.VISIBLE else View.GONE
            }
        }
    }

    private fun showAddDialog() {
        val dialogBinding = DialogAddCategoryBinding.inflate(layoutInflater)

        // 根据管理模式切换「开封保质期」输入框的显隐
        fun updateShelfLifeVisibility() {
            val isStatus = dialogBinding.rbStatus.isChecked
            dialogBinding.layoutShelfLife.visibility =
                if (isStatus) View.VISIBLE else View.GONE
        }
        updateShelfLifeVisibility()
        dialogBinding.rgTrackingType.setOnCheckedChangeListener { _, _ ->
            updateShelfLifeVisibility()
        }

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
                    val trackingType = if (dialogBinding.rbStatus.isChecked) 0 else 1
                    val shelfLifeText = dialogBinding.editShelfLife.text.toString().trim()
                    val shelfLifeDays = shelfLifeText.toIntOrNull() ?: 0

                    if (name.isEmpty()) {
                        dialogBinding.editCategoryName.error = "名称不能为空"
                        return@setOnClickListener
                    }
                    if (unit.isEmpty()) {
                        dialogBinding.editDefaultUnit.error = "单位不能为空"
                        return@setOnClickListener
                    }

                    lifecycleScope.launch {
                        db.categoryDao().insert(
                            Category(
                                name = name,
                                unit = unit,
                                trackingType = trackingType,
                                shelfLifeDays = shelfLifeDays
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
        _binding = null
    }
}
