package com.rahgir.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar

class CalculatorSuiteTest {
    @Test fun ageCalculation() {
        val birth = Calendar.getInstance().apply { set(2000, Calendar.JANUARY, 1, 12, 0, 0) }
        val today = Calendar.getInstance().apply { set(2020, Calendar.JANUARY, 1, 12, 0, 0) }
        val age = CalculatorSuite.age(birth, today)
        assertNotNull(age)
        assertEquals(20, age!!.years)
        assertEquals(0, age.months)
        assertEquals(0, age.days)
    }

    @Test fun ageHandlesMonthEndsAndLeapDay() {
        val jan31 = Calendar.getInstance().apply { set(2021, Calendar.JANUARY, 31, 12, 0, 0) }
        val feb28 = Calendar.getInstance().apply { set(2021, Calendar.FEBRUARY, 28, 12, 0, 0) }
        val monthAge = CalculatorSuite.age(jan31, feb28)!!
        assertEquals(0, monthAge.years)
        assertEquals(1, monthAge.months)
        assertEquals(0, monthAge.days)

        val leapBirth = Calendar.getInstance().apply { set(2000, Calendar.FEBRUARY, 29, 12, 0, 0) }
        val nonLeapBirthday = Calendar.getInstance().apply { set(2021, Calendar.FEBRUARY, 28, 12, 0, 0) }
        val leapAge = CalculatorSuite.age(leapBirth, nonLeapBirthday)!!
        assertEquals(21, leapAge.years)
        assertEquals(0, leapAge.months)
        assertEquals(0, leapAge.days)
    }

    @Test fun futureBirthDateIsRejected() {
        val birth = Calendar.getInstance().apply { set(2030, 0, 1) }
        val today = Calendar.getInstance().apply { set(2020, 0, 1) }
        assertNull(CalculatorSuite.age(birth, today))
    }

    @Test fun landUnitsConvertCorrectly() {
        val oneKanal = CalculatorSuite.land(1.0, 2)!!
        assertEquals(20.0, oneKanal.marlas, 0.000001)
        assertEquals(5445.0, oneKanal.squareFeet, 0.000001)
        assertEquals(8.0, CalculatorSuite.land(1.0, 3)!!.kanals, 0.000001)
    }

    @Test fun areaConverterSupportsMetricAndLocalUnits() {
        assertEquals(10.7639104167, CalculatorSuite.convertArea(1.0, 1, 0)!!, 0.000001)
        assertEquals(9.0, CalculatorSuite.convertArea(1.0, 2, 0)!!, 0.000001)
        assertEquals(8.0, CalculatorSuite.convertArea(1.0, 5, 4)!!, 0.000001)
        assertNull(CalculatorSuite.convertArea(-1.0, 0, 1))
    }

    @Test fun localizedDigitsAreAccepted() {
        assertEquals(1234.5, CalculatorSuite.number("۱۲۳۴٫۵")!!, 0.000001)
        assertEquals(1234.5, CalculatorSuite.number("١٬٢٣٤٫٥")!!, 0.000001)
    }

    @Test fun percentageAndInstallmentCalculations() {
        val result = CalculatorSuite.finance(1000.0, 10.0, 5)!!
        assertEquals(100.0, result.percentage, 0.000001)
        assertEquals(1100.0, result.increasedTotal, 0.000001)
        assertEquals(900.0, result.discountedTotal, 0.000001)
        assertEquals(220.0, result.installment, 0.000001)
        assertNull(CalculatorSuite.finance(1000.0, 10.0, 0))
    }
}
