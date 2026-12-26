package com.rahgir.keyboard

import java.util.Calendar

/** اضافی کیلکولیٹرز کے خالص حساب؛ کی بورڈ کی دوسری خصوصیات سے الگ۔ */
object CalculatorSuite {
    data class Age(val years: Int, val months: Int, val days: Int)
    data class Land(val squareFeet: Double, val marlas: Double, val kanals: Double, val acres: Double)

    // پنجاب میں رائج 272.25 مربع فٹ فی مرلہ؛ مقامی پیمائش مختلف ہو سکتی ہے۔
    private const val SQFT_PER_MARLA = 272.25
    private const val SQFT_PER_KANAL = SQFT_PER_MARLA * 20.0
    private const val SQFT_PER_ACRE = 43560.0

    fun age(birth: Calendar, today: Calendar): Age? {
        val b = (birth.clone() as Calendar).apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
        val t = (today.clone() as Calendar).apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
        if (b.after(t)) return null
        var years = t.get(Calendar.YEAR) - b.get(Calendar.YEAR)
        var months = t.get(Calendar.MONTH) - b.get(Calendar.MONTH)
        var days = t.get(Calendar.DAY_OF_MONTH) - b.get(Calendar.DAY_OF_MONTH)
        if (days < 0) {
            months--
            val previousMonth = (t.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
            days += previousMonth.getActualMaximum(Calendar.DAY_OF_MONTH)
        }
        if (months < 0) { years--; months += 12 }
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
        return Land(sqft, sqft / SQFT_PER_MARLA, sqft / SQFT_PER_KANAL, sqft / SQFT_PER_ACRE)
    }

    // مربع فٹ، مربع میٹر، مربع گز، مرلہ، کنال، ایکڑ
    private val squareFeetPerUnit = doubleArrayOf(1.0, 10.7639104167, 9.0, SQFT_PER_MARLA, SQFT_PER_KANAL, SQFT_PER_ACRE)
    fun convertArea(value: Double, from: Int, to: Int): Double? {
        if (!value.isFinite() || value < 0 || from !in squareFeetPerUnit.indices || to !in squareFeetPerUnit.indices) return null
        return value * squareFeetPerUnit[from] / squareFeetPerUnit[to]
    }
}
