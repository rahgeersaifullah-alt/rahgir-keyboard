package com.rahgir.keyboard

import java.util.Locale

/**
 * Offline country/language discovery built from the Android ICU locale inventory,
 * with regional languages that are commonly missing from device locale lists.
 * Locale availability is not a census: minority/endangered languages may need
 * a future curated data pack and a dedicated keyboard layout.
 */
object GlobalLanguageCatalog {
    data class Language(val code: String, val name: String, val nativeName: String, val script: String = "")
    data class Country(val code: String, val name: String)

    private val regional = mapOf(
        "PK" to listOf(
            Language("ur", "Urdu", "اردو", "Arab"),
            Language("en", "English", "English", "Latn"),
            Language("skr", "Saraiki", "سرائیکی", "Arab"),
            Language("pa", "Punjabi", "پنجابی", "Arab"),
            Language("sd", "Sindhi", "سنڌي", "Arab"),
            Language("ps", "Pashto", "پښتو", "Arab"),
            Language("bal", "Balochi", "بلوچی", "Arab"),
            Language("brh", "Brahui", "براہوئی", "Arab"),
            Language("ks", "Kashmiri", "کٲشُر", "Arab"),
            Language("hnd", "Hindko", "ہندکو", "Arab"),
            Language("khw", "Khowar", "کھوار", "Arab"),
            Language("scl", "Shina", "شِنا", "Arab"),
            Language("bft", "Balti", "بلتی", "Tibt"),
            Language("wbl", "Wakhi", "وخۍ", "Arab"),
            Language("bsk", "Burushaski", "بروشسکی", "Arab"),
            Language("prs", "Dari", "دری", "Arab"),
            Language("phr", "Pahari-Pothwari", "پہاڑی پوٹھوہاری", "Arab"),
            Language("gju", "Gojri / Gujari", "گوجری", "Arab"),
            Language("hno", "Northern Hindko", "ہندکو", "Arab"),
            Language("trw", "Torwali", "توروالی", "Arab"),
            Language("gwc", "Gawri (Kalami)", "گاوری", "Arab"),
            Language("gwt", "Gawar-Bati", "گوار بتی", "Arab"),
            Language("phl", "Palula", "پالولا", "Arab"),
            Language("kls", "Kalasha", "کالاشہ", ""),
            Language("dml", "Dameli", "دَمیلی", ""),
            Language("dmk", "Domaaki", "ڈوماکی", "Arab"),
            Language("mvy", "Indus Kohistani", "کوہستانی", "Arab"),
            Language("btv", "Bateri", "باتیری", "Arab"),
            Language("clh", "Chilisso", "چلیسو", "Arab"),
            Language("gwf", "Gowro", "گورو", "Arab"),
            Language("ush", "Ushojo", "اوشوجو", "Arab"),
            Language("xka", "Kalkoti", "کالکوٹی", "Arab"),
            Language("shd", "Kundal Shahi", "کنڈل شاہی", "Arab"),
            Language("oru", "Ormuri", "اورمڑی", "Arab"),
            Language("ydg", "Yidgha", "یدغہ", "Arab"),
            Language("bsh", "Kati / Kateviri", "کاتی / کاتیویری", ""),
            Language("xvi", "Komviri / Kamviri", "کامویری", ""),
            Language("bkk", "Brokskat", "بروکسکَٹ", ""),
            Language("bdz", "Badeshi", "بدیشی", ""),
            Language("mki", "Dhatki", "ڈھاٹکی", ""),
            Language("mve", "Marwari", "مارواڑی", ""),
            Language("kvx", "Parkari Koli", "پارکری کولی", "Arab"),
            Language("mym", "Memoni", "میمونی", "Arab"),
            Language("wtm", "Mewati", "میواتی", "Arab"),
            Language("lrk", "Loarki", "لوارکی", ""),
            Language("odk", "Oadki", "اوڈکی", ""),
            Language("gjk", "Kachhi / Kachi", "کچھی", "Arab"),
            Language("nlm", "Mankiyali", "منکیالی", ""),
            Language("aeq", "Aer", "ایر", ""),
            Language("bgq", "Bagri", "باگڑی", ""),
            Language("bhb", "Bhaya", "بھایا", ""),
            Language("doi", "Dogri", "ڈوگری", ""),
            Language("gu", "Gujarati", "گجراتی", "Gujr"),
            Language("srh", "Sarikoli", "سریکولی", ""),
            Language("ssi", "Sansi", "سانسی", ""),
            Language("ug", "Uyghur", "اویغور", "Arab"),
            Language("deh", "Dehwari", "Dehwari", ""),
            Language("ghr", "Ghera", "Ghera", ""),
            Language("gig", "Goaria", "Goaria", ""),
            Language("ggg", "Gurgula", "Gurgula", ""),
            Language("haz", "Hazaragi", "هزارگی", "Arab"),
            Language("jdg", "Jadgali", "جدگالی", "Arab"),
            Language("jnd", "Jandavra", "Jandavra", ""),
            Language("jog", "Jogi", "Jogi", ""),
            Language("kbu", "Kabutra", "Kabutra", ""),
            Language("xhe", "Khetrani", "Khetrani", ""),
            Language("wya", "Koli (Wadiyara)", "Wadiyara Koli", ""),
            Language("lah", "Lahnda", "لہندا", "Arab"),
            Language("lsi", "Lasi", "لاسی", "Arab"),
            Language("sdg", "Savi", "Savi", ""),
            Language("vgr", "Vaghri", "Vaghri", ""),
            Language("wne", "Waneci", "وانیچی", "Arab"),
            Language("wsr", "Waziri", "وزیری", "Arab"),
            Language("plk", "Shina (Kohistani)", "کوہستانی شینا", "Arab"),
            Language("sbn", "Sindhi Bhil", "سندھی بھیل", "Arab"),
            Language("pks", "Pakistan Sign Language", "Pakistan Sign Language", "")
        ),
        "IN" to listOf(
            Language("hi", "Hindi", "हिन्दी", "Deva"),
            Language("en", "English", "English", "Latn"),
            Language("as", "Assamese", "অসমীয়া", "Beng"),
            Language("bn", "Bengali", "বাংলা", "Beng"),
            Language("brx", "Bodo", "बड़ो", "Deva"),
            Language("doi", "Dogri", "डोगरी", "Deva"),
            Language("gu", "Gujarati", "ગુજરાતી", "Gujr"),
            Language("kn", "Kannada", "ಕನ್ನಡ", "Knda"),
            Language("ks", "Kashmiri", "कॉशुर", "Arab"),
            Language("kok", "Konkani", "कोंकणी", "Deva"),
            Language("mai", "Maithili", "मैथिली", "Deva"),
            Language("ml", "Malayalam", "മലയാളം", "Mlym"),
            Language("mni", "Manipuri", "মৈতৈলোন্", "Beng"),
            Language("mr", "Marathi", "मराठी", "Deva"),
            Language("ne", "Nepali", "नेपाली", "Deva"),
            Language("or", "Odia", "ଓଡ଼ିଆ", "Orya"),
            Language("pa", "Punjabi", "ਪੰਜਾਬੀ", "Guru"),
            Language("sa", "Sanskrit", "संस्कृतम्", "Deva"),
            Language("sat", "Santali", "ᱥᱟᱱᱛᱟᱲᱤ", "Olck"),
            Language("sd", "Sindhi", "سنڌي", "Arab"),
            Language("ta", "Tamil", "தமிழ்", "Taml"),
            Language("te", "Telugu", "తెలుగు", "Telu"),
            Language("ur", "Urdu", "اردو", "Arab")
        )
    )

    fun countries(locale: Locale = Locale.getDefault()): List<Country> =
        Locale.getISOCountries().mapNotNull { code ->
            val name = Locale("", code).getDisplayCountry(locale).takeIf { it.isNotBlank() } ?: code
            Country(code, name)
        }.sortedBy { it.name.lowercase(locale) }

    fun languages(countryCode: String? = null, locale: Locale = Locale.getDefault()): List<Language> {
        val country = countryCode?.uppercase(Locale.ROOT)
        val found = LinkedHashMap<String, Language>()
        Locale.getAvailableLocales().forEach { loc ->
            if (loc.language.isBlank()) return@forEach
            if (country != null && !loc.country.equals(country, true)) return@forEach
            val code = loc.language.lowercase(Locale.ROOT)
            val script = if (android.os.Build.VERSION.SDK_INT >= 21) loc.script else ""
            val name = loc.getDisplayLanguage(locale).ifBlank { code }
            val native = loc.getDisplayLanguage(loc).ifBlank { name }
            if (!found.containsKey(code)) found[code] = Language(code, name, native, script)
        }
        if (country != null) {
            regional[country].orEmpty().forEach { found[it.code] = it }
        } else {
            regional.values.flatten().forEach { if (!found.containsKey(it.code)) found[it.code] = it }
        }
        return found.values.sortedWith(compareBy<Language> { it.name.lowercase(locale) }.thenBy { it.code })
    }

    fun countryName(code: String, locale: Locale = Locale.getDefault()): String =
        Locale("", code).getDisplayCountry(locale).ifBlank { code }

    fun supportedKeyboardCode(code: String): String? {
        val key = code.lowercase(Locale.ROOT)
        return when (key) {
            "ur", "en", "sd", "ps", "fa", "ar", "hi" -> key
            "skr" -> "sk"
            "bal" -> "bl"
            "hno" -> "hnd"
            "drl" -> "prs"
            else -> key.takeIf { LanguageKeyboardLayouts.get(it) != null }
        }
    }
}
