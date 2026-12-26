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
}
