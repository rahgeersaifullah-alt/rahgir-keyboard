package com.rahgir.keyboard

import java.util.Calendar

/** اضافی کیلکولیٹرز کے خالص حساب؛ کی بورڈ کی دوسری خصوصیات سے الگ۔ */
object CalculatorSuite {
    data class Age(val years: Int, val months: Int, val days: Int)
    data class Land(val squareFeet: Double, val marlas: Double, val kanals: Double, val acres: Double)
    data class Finance(val percentage: Double, val increasedTotal: Double, val discountedTotal: Double, val installment: Double)

    // پنجاب میں رائج 272.25 مربع فٹ فی مرلہ؛ مقامی پیمائش مختلف ہو سکتی ہے۔
    private const val SQFT_PER_MARLA = 272.25
    private const val SQFT_PER_KANAL = SQFT_PER_MARLA * 20.0
    private const val SQFT_PER_ACRE = 43560.0

    /** اردو/عربی ہندسوں، عربی اعشاریہ اور ہزار کے جداکار کو قابلِ حساب عدد میں بدلتا ہے۔ */
    fun normalizeNumberInput(raw: String): String {
        val out = StringBuilder(raw.length)
        raw.trim().forEach { ch ->
            when (ch) {
                in '\u0660'..'\u0669' -> out.append(('0'.code + (ch.code - '\u0660'.code)).toChar())
                in '\u06F0'..'\u06F9' -> out.append(('0'.code + (ch.code - '\u06F0'.code)).toChar())
                '\u066B', '٫' -> out.append('.')
                '\u066C', ',', '٬', ' ', '\u00A0' -> Unit
                else -> out.append(ch)
            }
        }
        return out.toString()
    }

    fun number(raw: String): Double? =
        normalizeNumberInput(raw).toDoubleOrNull()?.takeIf { it.isFinite() }

    private fun atNoon(source: Calendar): Calendar =
        (source.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 12); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }

    /** مہینے بدلتے وقت 29/30/31 تاریخ کو اگلے مہینے کی آخری درست تاریخ پر رکھتا ہے۔ */
    private fun addMonthsClamped(source: Calendar, months: Int): Calendar {
        val result = atNoon(source)
        val day = result.get(Calendar.DAY_OF_MONTH)
        result.set(Calendar.DAY_OF_MONTH, 1)
        result.add(Calendar.MONTH, months)
        result.set(Calendar.DAY_OF_MONTH, minOf(day, result.getActualMaximum(Calendar.DAY_OF_MONTH)))
        return result
    }

    fun age(birth: Calendar, today: Calendar): Age? {
        val b = atNoon(birth)
        val t = atNoon(today)
        if (b.after(t)) return null

        var years = t.get(Calendar.YEAR) - b.get(Calendar.YEAR)
        var anniversary = addMonthsClamped(b, years * 12)
        while (anniversary.after(t)) {
            years--
            anniversary = addMonthsClamped(b, years * 12)
        }

        var months = 0
        while (months < 11) {
            val next = addMonthsClamped(anniversary, months + 1)
            if (next.after(t)) break
            months++
        }

        val cursor = addMonthsClamped(anniversary, months)
        var days = 0
        while (cursor.before(t)) {
            cursor.add(Calendar.DAY_OF_MONTH, 1)
            days++
        }
        return Age(years, months, days)
    }

    fun land(value: Double, unit: Int): Land? {
        if (!value.isFinite() || value < 0 || unit !in 0..3) return null
        val sqft = when (unit) {
            0 -> value
            1 -> value * SQFT_PER_MARLA
            2 -> value * SQFT_PER_KANAL
            else -> value * SQFT_PER_ACRE
        }
        if (!sqft.isFinite()) return null
        return Land(sqft, sqft / SQFT_PER_MARLA, sqft / SQFT_PER_KANAL, sqft / SQFT_PER_ACRE)
    }

    // مربع فٹ، مربع میٹر، مربع گز، مرلہ، کنال، ایکڑ
    private val squareFeetPerUnit = doubleArrayOf(1.0, 10.7639104167, 9.0, SQFT_PER_MARLA, SQFT_PER_KANAL, SQFT_PER_ACRE)
    fun convertArea(value: Double, from: Int, to: Int): Double? {
        if (!value.isFinite() || value < 0 || from !in squareFeetPerUnit.indices || to !in squareFeetPerUnit.indices) return null
        val result = value * squareFeetPerUnit[from] / squareFeetPerUnit[to]
        return result.takeIf { it.isFinite() }
    }

    fun finance(amount: Double, rate: Double, installments: Int): Finance? {
        if (!amount.isFinite() || !rate.isFinite() || amount < 0 || rate < 0 || installments !in 1..1200) return null
        val percentage = amount * rate / 100.0
        val increased = amount + percentage
        val discounted = amount - percentage
        if (!percentage.isFinite() || !increased.isFinite() || !discounted.isFinite()) return null
        return Finance(percentage, increased, discounted, increased / installments)
    }
}
