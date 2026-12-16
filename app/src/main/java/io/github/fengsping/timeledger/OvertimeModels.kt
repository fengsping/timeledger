package io.github.fengsping.timeledger

import java.util.Calendar
import java.util.UUID

/** 工作时段类型：工作日 / 休息日 / 法定节假日（倍数在设置中可自定义） */
enum class OvertimeType {
    WEEKDAY,
    WEEKEND,
    HOLIDAY;

    companion object {
        fun fromName(name: String): OvertimeType =
            entries.firstOrNull { it.name == name } ?: WEEKDAY
    }
}

/** 一条工作记录，时间为当天 0 点起的分钟数；也可只填总时长（durationMinute） */
data class OvertimeRecord(
    val id: String = UUID.randomUUID().toString(),
    val date: String,                  // yyyy-MM-dd
    val startMinute: Int = 0,          // 0..1439；仅填时长模式时为 0
    val endMinute: Int = 0,            // 0..1439；仅填时长模式时为 0
    val type: OvertimeType,
    val note: String = "",
    val durationMinute: Int? = null,   // 直接填写时长模式（分钟）；null 表示按开始/结束时间计算
) {
    fun hours(): Double = (durationMinute ?: (endMinute - startMinute)) / 60.0

    /** 关闭工资计算时始终返回 0 */
    fun pay(cfg: RateConfig): Double =
        if (cfg.enablePayCalc) hours() * cfg.hourlyRate * cfg.multiplier(type) else 0.0

    /** 仅按开始/结束时间显示的区间（时长模式请用 Strings.hours 显示） */
    fun timeRange(): String = "${fmt(startMinute)} - ${fmt(endMinute)}"

    companion object {
        fun fmt(m: Int): String = String.format("%02d:%02d", m / 60, m % 60)
    }
}

/** 设置：工资计算开关、直接时薪、可自定义的倍数、是否使用倍数 */
data class RateConfig(
    val enablePayCalc: Boolean = true,
    val useMultiplier: Boolean = true,
    val hourlyRate: Double = 0.0,
    val weekdayMultiplier: Double = 1.5,
    val weekendMultiplier: Double = 2.0,
    val holidayMultiplier: Double = 3.0,
) {
    /** 不使用倍数时，所有工作均按正常时薪（×1）计算 */
    fun multiplier(type: OvertimeType): Double =
        if (!useMultiplier) 1.0
        else when (type) {
            OvertimeType.WEEKDAY -> weekdayMultiplier
            OvertimeType.WEEKEND -> weekendMultiplier
            OvertimeType.HOLIDAY -> holidayMultiplier
        }
}

/** 数字显示：去掉多余的 .0（1.5 → 1.5，2.0 → 2） */
fun fmtNum(v: Double): String =
    if (v == v.toLong().toDouble()) v.toLong().toString() else v.toString()

object DateUtil {
    /** 法定节假日（2025、2026 年，国务院公布安排；其余年份可在记录中手动改类型） */
    private val holidaySet = setOf(
        // 2025
        "2025-01-01",
        "2025-01-29", "2025-01-30", "2025-01-31",
        "2025-04-04", "2025-05-01", "2025-05-31",
        "2025-10-01", "2025-10-02", "2025-10-03", "2025-10-06",
        // 2026
        "2026-01-01",
        "2026-02-17", "2026-02-18", "2026-02-19",
        "2026-04-05", "2026-05-01", "2026-06-19",
        "2026-09-25", "2026-10-01", "2026-10-02", "2026-10-03",
    )

    fun today(): Calendar = Calendar.getInstance()

    fun isoOf(y: Int, m: Int, d: Int): String = String.format("%04d-%02d-%02d", y, m, d)

    fun isoOf(c: Calendar): String =
        isoOf(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))

    fun parseIso(iso: String): IntArray {
        val p = iso.split("-")
        return intArrayOf(p[0].toInt(), p[1].toInt(), p[2].toInt())
    }

    fun monthLength(y: Int, m: Int): Int {
        val c = Calendar.getInstance()
        c.clear()
        c.set(y, m - 1, 1)
        return c.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    /** Calendar.DAY_OF_WEEK：1=周日 … 7=周六 */
    fun weekdayOf(y: Int, m: Int, d: Int): Int {
        val c = Calendar.getInstance()
        c.clear()
        c.set(y, m - 1, d)
        return c.get(Calendar.DAY_OF_WEEK)
    }

    /** 每月 1 号在“周日开头”的周网格中的列偏移（0..6） */
    fun firstOffset(y: Int, m: Int): Int = weekdayOf(y, m, 1) - 1

    fun isWeekend(y: Int, m: Int, d: Int): Boolean {
        val w = weekdayOf(y, m, d)
        return w == Calendar.SATURDAY || w == Calendar.SUNDAY
    }

    fun autoType(y: Int, m: Int, d: Int): OvertimeType {
        val iso = isoOf(y, m, d)
        return when {
            iso in holidaySet -> OvertimeType.HOLIDAY
            isWeekend(y, m, d) -> OvertimeType.WEEKEND
            else -> OvertimeType.WEEKDAY
        }
    }
}
