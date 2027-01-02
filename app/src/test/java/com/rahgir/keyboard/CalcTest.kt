package com.rahgir.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalcTest {
    @Test fun arithmeticPrecedence() {
        assertEquals("14", Calc.eval("2+3*4"))
    }

    @Test fun parenthesesAndNegativeValues() {
        assertEquals("-5", Calc.eval("-(2+3)"))
    }

    @Test fun percentAndUnicodeOperators() {
        assertEquals("0.5", Calc.eval("50%"))
        assertEquals("6", Calc.eval("2×3"))
        assertEquals("4", Calc.eval("8÷2"))
    }

    @Test fun localizedDigitsAndDecimalSeparator() {
        assertEquals("1235", Calc.eval("۱۲۳۴٫۵ + ٠٫٥"))
    }

    @Test fun decimalKeyDoesNotCreateInvalidNumbers() {
        assertEquals("12.3", Calc.appendDecimal("12") + "3")
        assertEquals("12.3", Calc.appendDecimal("12.") + "3")
        assertEquals("12+0.5", Calc.appendDecimal("12+") + "5")
        assertEquals("1.2+3.", Calc.appendDecimal("1.2+3"))
        assertEquals("1.2+3.", Calc.appendDecimal("1.2+3."))
        assertEquals("(2+3)", Calc.appendDecimal("(2+3)"))
    }

    @Test fun invalidExpressionsReturnNull() {
        assertNull(Calc.eval(""))
        assertNull(Calc.eval("2+"))
        assertNull(Calc.eval("1/0"))
        assertNull(Calc.eval("(1+2"))
        assertNull(Calc.eval("1+2)"))
        assertNull(Calc.eval("()"))
    }
}
