package com.rahgir.keyboard

import org.junit.Assert.*
import org.junit.Test

class PrayerTimesPakistanTest {
    @Test fun districtIdsAndCoordinatesAreValid() {
        val cities = PrayerTimesPakistan.cities
        assertTrue(cities.isNotEmpty())
        assertEquals(cities.size, cities.map { it.id }.distinct().size)
        cities.forEach { city ->
            assertTrue(city.nameUr.isNotBlank())
            assertTrue(city.nameEn.isNotBlank())
            assertTrue(city.provinceUr.isNotBlank())
            assertTrue(city.lat in -90.0..90.0)
            assertTrue(city.lon in -180.0..180.0)
        }
    }

    @Test fun defaultLahoreDistrictRemainsAvailable() {
        val lahore = PrayerTimesPakistan.cities.firstOrNull { it.id == "pk617" }
        assertNotNull(lahore)
        assertEquals("لاہور", lahore!!.nameUr)
        assertEquals("پنجاب", lahore.provinceUr)
    }

    @Test fun everyDistrictBelongsToAListedProvince() {
        val provinces = PrayerTimesPakistan.provinces.toSet()
        assertTrue(provinces.isNotEmpty())
        PrayerTimesPakistan.cities.forEach { assertTrue("${it.nameEn}: ${it.provinceUr}", it.provinceUr in provinces) }
    }
}
