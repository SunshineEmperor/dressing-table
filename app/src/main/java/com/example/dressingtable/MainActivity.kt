package com.example.dressingtable

import android.os.Bundle
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.dressingtable.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        showText("首页")

        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.tab_home -> showText("首页")
                R.id.tab_category -> showText("分类")
                R.id.tab_stats -> showText("统计")
                R.id.tab_settings -> showText("设置")
            }
            true
        }
    }

    private fun showText(title: String) {
        val tv = TextView(this)
        tv.text = title
        tv.textSize = 20f
        tv.gravity = Gravity.CENTER
        tv.layoutParams = FrameLayout.LayoutParams(-1, -1)
        binding.container.removeAllViews()
        binding.container.addView(tv)
    }
}
