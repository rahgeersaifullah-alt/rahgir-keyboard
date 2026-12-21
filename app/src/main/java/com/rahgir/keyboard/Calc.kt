package com.rahgir.keyboard

import java.math.BigDecimal
import java.math.RoundingMode

// سادہ کیلکولیٹر: + − × ÷ % اور قوسین
object Calc {
    private class P(val s: String) {
        var i = 0
        fun peek(): Char = if (i < s.length) s[i] else '\u0000'
        fun parse(): Double { val v = expr(); if (i != s.length) throw Exception("x"); return v }
        fun expr(): Double {
            var v = term()
            while (peek() == '+' || peek() == '-') { val o = s[i++]; val r = term(); v = if (o == '+') v + r else v - r }
            return v
        }
        fun term(): Double {
            var v = atom()
            while (peek() == '*' || peek() == '/') { val o = s[i++]; val r = atom(); v = if (o == '*') v * r else v / r }
            return v
        }
        fun atom(): Double {
            if (peek() == '(') { i++; val v = expr(); if (peek() == ')') i++; return v }
            if (peek() == '-') { i++; return -atom() }
            if (peek() == '+') { i++; return atom() }
            val st = i
            while (i < s.length && (s[i].isDigit() || s[i] == '.')) i++
            if (st == i) throw Exception("n")
            var v = s.substring(st, i).toDouble()
            while (peek() == '%') { i++; v /= 100.0 }
            return v
        }
    }

    // نتیجہ متن کی صورت میں؛ غلط عبارت یا صفر سے تقسیم پر null
    fun eval(raw: String): String? {
        val s = raw.replace('×', '*').replace('÷', '/').replace('−', '-').replace(" ", "")
        if (s.isEmpty()) return null
        return try {
            val v = P(s).parse()
            if (v.isNaN() || v.isInfinite() || Math.abs(v) > 1e15) null
            else BigDecimal(v).setScale(10, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
        } catch (e: Exception) { null }
    }
}
