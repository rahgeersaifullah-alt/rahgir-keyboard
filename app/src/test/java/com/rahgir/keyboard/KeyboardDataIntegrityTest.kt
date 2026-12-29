package com.rahgir.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardDataIntegrityTest {
    @Test fun prayerDistrictIdsAndEnglishNamesAreUnique() {
        val cities = PrayerTimesPakistan.cities
        assertTrue("District list must not be empty", cities.isNotEmpty())
        assertEquals(cities.size, cities.map { it.id }.distinct().size)
        assertEquals(cities.size, cities.map { it.nameEn.lowercase() }.distinct().size)
        assertTrue(cities.all { it.id.matches(Regex("pk\\d{3}")) })
    }

    @Test fun prayerDistrictCoordinatesStayWithinPakistanBounds() {
        assertTrue(PrayerTimesPakistan.cities.all { city ->
            city.lat in 23.0..38.0 && city.lon in 60.0..78.0
        })
    }

    @Test fun defaultPrayerDistrictExists() {
        assertNotNull(PrayerTimesPakistan.cities.firstOrNull { it.id == "pk617" })
    }

    @Test fun everyOptionalPakistanLanguageHasUsableAlphabet() {
        val packs = LanguagePacks.all
        assertTrue(packs.isNotEmpty())
        assertEquals(packs.size, packs.map { it.code }.distinct().size)
        assertTrue(packs.all { pack ->
            pack.code.isNotBlank() &&
                pack.nameUr.isNotBlank() &&
                pack.nameEn.isNotBlank() &&
                pack.letters.isNotEmpty() &&
                pack.letters.all { it.isNotBlank() }
        })
        assertFalse(packs.any { it.code in setOf("ur", "sk", "en") })
    }

    @Test fun requiredOptionalPakistanLanguagesAreAvailable() {
        val codes = LanguagePacks.all.map { it.code }.toSet()
        assertTrue(codes.containsAll(setOf("ps", "bal", "sd", "ks")))
    }

    @Test fun multiCharacterSindhiLetterRemainsOneKey() {
        val sindhi = LanguagePacks.find("sd")
        assertNotNull(sindhi)
        assertTrue(sindhi!!.letters.contains("جھ"))
    }
}
