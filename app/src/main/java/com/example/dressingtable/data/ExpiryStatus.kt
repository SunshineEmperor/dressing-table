package com.example.dressingtable.data

import java.time.LocalDate
import java.time.temporal.ChronoUnit

object ExpiryStatus {

    enum class Level { NONE, FAR, MONTH, WEEK, DAY, EXPIRED }

    data class Result(val level: Level, val text: String, val daysLeft: Long?)

    private val COLOR_NONE = 0xFF000000.toInt()
    val COLOR_EXPIRED = 0xFFD93025.toInt()
    val COLOR_DAY = 0xFFC5221F.toInt()
    val COLOR_WEEK = 0xFFE8710A.toInt()
    val COLOR_MONTH = 0xFFB06000.toInt()

    fun of(expiryDate: String?): Result {
        if (expiryDate.isNullOrBlank()) return Result(Level.NONE, "", null)

        val target = try {
            LocalDate.parse(expiryDate)
        } catch (e: Exception) {
            return Result(Level.NONE, "", null)
        }

        val today = LocalDate.now()
        val days = ChronoUnit.DAYS.between(today, target)

        return when {
            days < 0 ->
                Result(Level.EXPIRED, "已过期 ${-days} 天", days)

            days == 0L ->
                Result(Level.DAY, "今天到期", days)

            days <= 7 ->
                Result(Level.DAY, "$days 天后到期", days)

            days <= 30 -> {
                val weeks = (days / 7.0).toInt().coerceAtLeast(1)
                Result(Level.WEEK, "$weeks 周后到期", days)
            }

            else -> {
                val months = (target.year - today.year) * 12 + (target.monthValue - today.monthValue)
                if (months in 1..6) {
                    Result(Level.MONTH, "保质期不足 $months 个月", days)
                } else {
                    Result(Level.FAR, "", days)
                }
            }
        }
    }
}
