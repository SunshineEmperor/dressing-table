package com.example.dressingtable.data

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

object ExpiryCalculator {

    private val DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    private val MONTH_FMT = DateTimeFormatter.ofPattern("yyyy-MM")

    /**
     * 解析用户输入的到期日。
     * 支持 "yyyy-MM-dd" 和 "yyyy-MM" 两种格式。
     * 只给到月份时，返回该月最后一天。
     * 解析失败返回 null。
     */
    fun parseExpiryInput(input: String): String? {
        val text = input.trim()
        if (text.isEmpty()) return null

        return try {
            when {
                text.matches(Regex("\\d{4}-\\d{1,2}-\\d{1,2}")) -> {
                    LocalDate.parse(text, DATE_FMT).format(DATE_FMT)
                }
                text.matches(Regex("\\d{4}-\\d{1,2}")) -> {
                    val ym = YearMonth.parse(text, MONTH_FMT)
                    ym.atEndOfMonth().format(DATE_FMT)
                }
                else -> null
            }
        } catch (e: Exception) {
            null
        }
    }

    /**
     * 生产日期 + 保质期月数 → 到期日。
     * 任一参数无效返回 null。
     */
    fun calcFromProduction(productionDate: String, shelfLifeMonths: Int): String? {
        if (shelfLifeMonths <= 0) return null
        return try {
            val start = LocalDate.parse(productionDate.trim(), DATE_FMT)
            start.plusMonths(shelfLifeMonths.toLong()).format(DATE_FMT)
        } catch (e: Exception) {
            null
        }
    }

    /** 今天的日期字符串 */
    fun today(): String = LocalDate.now().format(DATE_FMT)
}
