package com.example.dressingtable

import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.dressingtable.databinding.ActivityMainBinding
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.util.Date

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        installCrashHandler()
        showLastCrashIfAny()

        if (savedInstanceState == null) {
            switchFragment(ProductListFragment())
        }

        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.tab_home -> switchFragment(ProductListFragment())
                R.id.tab_category -> switchFragment(CategoryFragment())
                R.id.tab_stats -> switchFragment(AddProductFragment())
                R.id.tab_settings -> switchFragment(PlaceholderFragment("设置"))
            }
            true
        }
    }

    private fun crashFile(): File = File(filesDir, "last_crash.txt")

    /** 崩溃时把堆栈写入文件，然后交回系统默认处理（照常闪退） */
    private fun installCrashHandler() {
        val default = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val sw = StringWriter()
                throwable.printStackTrace(PrintWriter(sw))
                crashFile().writeText(
                    "时间：${Date()}\n线程：${thread.name}\n\n$sw"
                )
            } catch (_: Exception) {
            }
            default?.uncaughtException(thread, throwable)
        }
    }

       /** 下次启动时把上次的崩溃堆栈弹出来，支持一键复制 */
    private fun showLastCrashIfAny() {
        val f = crashFile()
        if (!f.exists()) return
        val text = try { f.readText() } catch (e: Exception) { return }

        AlertDialog.Builder(this)
            .setTitle("上次崩溃日志")
            .setMessage(text)
            .setPositiveButton("复制") { _, _ ->
                val cm = getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                    as android.content.ClipboardManager
                cm.setPrimaryClip(android.content.ClipData.newPlainText("crash", text))
                android.widget.Toast.makeText(this, "已复制到剪贴板", android.widget.Toast.LENGTH_SHORT).show()
                f.delete()
            }
            .setNegativeButton("关闭") { _, _ -> f.delete() }
            .setNeutralButton("留着", null)
            .show()
    }


    private fun switchFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.container, fragment)
            .commit()
    }
}
