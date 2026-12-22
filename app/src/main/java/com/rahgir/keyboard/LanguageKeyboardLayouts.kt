package com.rahgir.keyboard

/**
 * Keyboard profiles are included only when a language has a documented
 * writing system and a language-specific key inventory.
 *
 * Core layouts (Urdu, English, Saraiki, Sindhi, Pashto and Balochi) are
 * implemented in RahgirIME's dedicated legacy rows. This file contains only
 * the additional Pakistan language layouts that have an explicit alphabet.
 *
 * No generic Latin/IPA fallback is exposed as a language keyboard.
 */
object LanguageKeyboardLayouts {
    data class Profile(
        val code: String,
        val name: String,
        val scriptLabel: String,
        val rows: List<String>,
        val extraRows: List<String>,
        val phoneticRows: List<String>,
        val isArabic: Boolean,
        val provisional: Boolean = false
    )

    private val profiles: Map<String, Profile> = listOf(
        // Shahmukhi Punjabi. Only the Shahmukhi letter inventory is shown;
        // IPA, unrelated Latin diacritics and generic Arabic-mark banks are omitted.
        Profile(
            code = "pa",
            name = "Punjabi (Shahmukhi)",
            scriptLabel = "شاہ مکھی",
            rows = listOf(
                "ا آ ب پ ت ٹ ث ج چ ح خ".replace(" ", ""),
                "د ڈ ذ ر ڑ ز ژ س ش ص ض".replace(" ", ""),
                "ط ظ ع غ ف ق ک گ ل م ن ں و ہ ھ ء ی ے".replace(" ", "")
            ),
            extraRows = emptyList(),
            phoneticRows = emptyList(),
            isArabic = true
        ),
        // Brahui Arabic-based orthography: Urdu/Persian-derived letters
        // plus the distinct Brahui letter ڷ.
        Profile(
            code = "brh",
            name = "Brahui",
            scriptLabel = "براہوئی عربی-فارسی رسم الخط",
            rows = listOf(
                "ا آ ب پ ت ٹ ث ج چ ح خ".replace(" ", ""),
                "د ڈ ذ ر ڑ ز ژ س ش ص ض".replace(" ", ""),
                "ط ظ ع غ ف ق ک گ ل ڷ م ن ں و ہ ھ ء ی ے".replace(" ", "")
            ),
            extraRows = emptyList(),
            phoneticRows = emptyList(),
            isArabic = true
        )
    ).associateBy { it.code }

    fun get(code: String): Profile? = profiles[code.lowercase()]

    fun supportedCodes(): Set<String> = profiles.keys

    fun allCharacters(code: String): List<String> {
        val profile = get(code) ?: return emptyList()
        return (profile.rows + profile.extraRows + profile.phoneticRows)
            .flatMap { row -> row.filterNot { it.isWhitespace() }.map { it.toString() } }
            .distinct()
    }
}
