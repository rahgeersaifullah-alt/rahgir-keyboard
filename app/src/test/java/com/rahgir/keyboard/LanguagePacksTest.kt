package com.rahgir.keyboard

import org.junit.Assert.*
import org.junit.Test

class LanguagePacksTest {
    @Test fun optionalPacksHaveUniqueCodesAndUsableAlphabets() {
        val packs = LanguagePacks.all
        assertTrue("Expected optional Pakistani language packs", packs.size >= 7)
        assertEquals(packs.size, packs.map { it.code }.distinct().size)
        packs.forEach { pack ->
            assertTrue(pack.code.isNotBlank())
            assertTrue(pack.nameUr.isNotBlank())
            assertTrue(pack.nameEn.isNotBlank())
            assertTrue(pack.letters.isNotEmpty())
            assertTrue(pack.letters.none { it.isBlank() })
            assertEquals(pack.letters.size, pack.letters.distinct().size)
        }
    }

    @Test fun requestedCoreLanguagePacksRemainPresent() {
        listOf("sd", "ps", "bal", "ks").forEach { assertNotNull(LanguagePacks.find(it)) }
    }

    @Test fun multiCharacterSindhiLetterRemainsOneKey() {
        assertTrue(LanguagePacks.find("sd")!!.letters.contains("جھ"))
    }
}
