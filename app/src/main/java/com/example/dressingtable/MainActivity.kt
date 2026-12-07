package com.example.dressingtable

import android.app.Activity
import android.os.Bundle
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val tv = TextView(this)
        tv.text = "梳妆台\n流水线跑通了！"
        tv.textSize = 24f
        tv.setPadding(60, 120, 60, 0)
        setContentView(tv)
    }
}
