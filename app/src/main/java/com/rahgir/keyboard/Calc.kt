package com.rahgir.keyboard

import java.math.BigDecimal
import java.math.RoundingMode

// سادہ کیلکولیٹر: + − × ÷ % اور قوسین
object Calc {
    private class P(private val s: String) {
        var i = 0
        private fun peek(): Char = if (i < s.length) s[i] else '\u0000'

        fun parse(): Double {
            val value = expr()
            if (i != s.length) throw IllegalArgumentException("Unexpected character")
            return value
        }

        private fun expr(): Double {
            var value = term()
            while (peek() == '+' || peek() == '-') {
                val op = s[i++]
                val right = term()
                value = if (op == '+') value + right else value - right
            }
            return value
        }

        private fun term(): Double {
            var value = atom()
            while (peek() == '*' || peek() == '/') {
                val op = s[i++]
                val right = atom()
                value = if (op == '*') value * right else value / right
            }
            return value
        }

        private fun atom(): Double {
            if (peek() == '(') {
                i++
                val value = expr()
                if (peek() != ')') throw IllegalArgumentException("Missing closing parenthesis")
                i++
                return value
            }
            if (peek() == '-') { i++; return -atom() }
            if (peek() == '+') { i++; return atom() }

            val start = i
            var decimalSeen = false
            while (i < s.length) {
                val ch = s[i]
                if (ch.isDigit()) i++
                else if (ch == '.' && !decimalSeen) { decimalSeen = true; i++ }
                else break
            }
            if (start == i) throw IllegalArgumentException("Number expected")
            var value = s.substring(start, i).toDouble()
            while (peek() == '%') { i++; value /= 100.0 }
            return value
        }
    }

    /** موجودہ آخری عدد میں صرف ایک اعشاریہ لگاتا ہے؛ نئے عدد کے لیے 0. شروع کرتا ہے۔ */
    fun appendDecimal(raw: String): String {
        if (raw.trimEnd().endsWith(\")\")) return raw
        val lastNumberStart = raw.indexOfLast { it == '+' || it == '-' || it == '×' || it == '÷' || it == '*' || it == '/' || it == '(' || it == ')' || it == '%' } + 1
        val tail = raw.substring(lastNumberStart)
        if (tail.contains('.')) return raw
        return if (tail.isEmpty() || !tail.last().isDigit()) raw + "0." else raw + "."
    }

    /** نتیجہ متن کی صورت میں؛ غلط عبارت، نامکمل قوسین اور صفر سے تقسیم پر null۔ */
    fun eval(raw: String): String? {
        val s = CalculatorSuite.normalizeNumberInput(raw)
            .replace('×', '*').replace('÷', '/').replace('−', '-')
            .replace('﹣', '-').replace('٪', '%')
            .filterNot { it.isWhitespace() }
        if (s.isEmpty()) return null
        return try {
            val value = P(s).parse()
            if (!value.isFinite() || kotlin.math.abs(value) > 1e15) null
            else BigDecimal(value).setScale(10, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
        } catch (_: Exception) { null }
    }
}
