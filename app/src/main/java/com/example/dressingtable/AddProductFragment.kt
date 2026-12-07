package com.example.dressingtable

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.example.dressingtable.databinding.FragmentAddProductBinding

class AddProductFragment : Fragment() {

    private var _binding: FragmentAddProductBinding? = null
    private val binding get() = _binding!!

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

        binding.btnPhoto.setOnClickListener {
            Toast.makeText(requireContext(), "拍照功能下一步做", Toast.LENGTH_SHORT).show()
        }

        binding.btnSave.setOnClickListener {
            val brand = binding.etBrand.text.toString()
            val name = binding.etName.text.toString()
            val volume = binding.etVolume.text.toString()
            val price = binding.etPrice.text.toString()

            val msg = "品牌：$brand\n名称：$name\n净含量：$volume\n单价：$price"
            Toast.makeText(requireContext(), msg, Toast.LENGTH_LONG).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
