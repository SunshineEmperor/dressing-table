package com.example.dressingtable

import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.fragment.app.Fragment

class PlaceholderFragment(private val title: String) : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val tv = TextView(requireContext())
        tv.text = title
        tv.textSize = 20f
        tv.gravity = Gravity.CENTER
        tv.layoutParams = FrameLayout.LayoutParams(-1, -1)
        return tv
    }
}
