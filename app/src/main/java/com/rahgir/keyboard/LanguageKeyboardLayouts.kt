package com.rahgir.keyboard

/**
 * Offline keyboard profiles for Pakistan's regional languages.
 *
 * "Community" profiles use published Unicode orthographies where available.
 * Where a community has no single agreed orthography, the profile deliberately
 * exposes a Latin/IPA writing layer and is marked provisional instead of
 * claiming that an invented alphabet is authoritative.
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

    private const val ARABIC_BASE_1 = "قوعرتےءیہپ"
    private const val ARABIC_BASE_2 = "اسدفگحجکل"
    private const val ARABIC_BASE_3 = "زشچطبنمںھ"
    private const val ARABIC_BASE_4 = "ٹڈڑثذضظغخص"
    private const val LATIN_1 = "qwertyuiop"
    private const val LATIN_2 = "asdfghjkl"
    private const val LATIN_3 = "zxcvbnm"
    private const val IPA = "ɑɐɒæɓʙβɔɕçɗɖðəɘɚɛɜɞɟɠɡɢɣɤɥɦɧɨɪʝɭɬɮɯɰɱɲɳŋɴɵɸɹɺɻɽɾɿʀʁʂʃʄʈʉʊʋⱱʌʍχʎʏʐʑʒʔʕʡʢ"
    private const val ARABIC_MARKS = "ًٌٍَُِّْٰٖٜٟٓٔٗ٘ٙٚٛٝٞ"
    private fun phoneticRows(extra: String = ""): List<String> =
        (IPA + ARABIC_MARKS + extra).chunked(9)

    private fun arabic(code: String, name: String, extra: String, provisional: Boolean = false) = Profile(
        code, name, if (provisional) "عربی بنیاد + مقامی/صوتی اضافے (عبوری)" else "عربی/فارسی رسم الخط",
        listOf(ARABIC_BASE_1, ARABIC_BASE_2, ARABIC_BASE_3),
        (ARABIC_BASE_4 + extra).chunked(10),
        phoneticRows(), true, provisional
    )

    private fun latin(code: String, name: String, provisional: Boolean = true) = Profile(
        code, name, "Latin + IPA صوتی حروف (عبوری)",
        listOf(LATIN_1, LATIN_2, LATIN_3),
        listOf("áàâäãåāăąǎ", "æǽɓčćċçďđéèê", "ëēĕėęěɡǧğģíìî"),
        phoneticRows("ïīĭįıĺľłńňñóòôöõōŏőøœŕřśšşťţŧúùûüūŭůűųýÿžźżɐɒʌʑʒʔʕʡʢ"),
        false, provisional
    )

    private val profiles: Map<String, Profile> = listOf(
        // FLI's 32-language northern Pakistan target list; established scripts
        // are used where documented, and provisional profiles are explicit.
        Profile("bft", "Balti", "عربی/فارسی؛ تبتی متبادل", listOf(ARABIC_BASE_1, ARABIC_BASE_2, ARABIC_BASE_3), listOf("ڃڇݜڗژݜཀཁག", "ངཅཆཇཉཏཐདན", "པཕབམཙཚཛཝཞ"), phoneticRows("ཟའཡརལཤསཧཨིེོུགྲགླགས"), false, false),
        arabic("btv", "Bateri", "ټډړږښګڼېۍݜݯݮݱݰ", true),
        latin("bkk", "Brokskat"),
        arabic("bsk", "Burushaski", "ڎڞݣݳݴݵݶݷݸݹݺݻݼݽ", false),
        arabic("clh", "Chilisso", "ټډړږښګڼېۍݜݯݮݱݰ", true),
        latin("dml", "Dameli"),
        arabic("dmk", "Domaaki", "ڎڞݣݳݴݵݶݷݸݹݺݻݼݽ", true),
        arabic("gwt", "Gawar-Bati", "ټډړږښګڼېۍݜݯݮݱݰ", true),
        arabic("gwc", "Gawri / Kalami", "ݜݯݮݱݰښݽݾݿ", true),
        arabic("gju", "Gojri / Gujari", "ٻڄݙݨڱڳڴھ", true),
        arabic("gwf", "Gowro", "ټډړږښګڼېۍݜݯݮݱݰ", true),
        arabic("hnd", "Hindko", "ٹڈڑھڳڱݜݯݮ", true),
        arabic("mvy", "Indus Kohistani", "ݜݯݮݱݰݲٲٳٴٵٶٷٸ", true),
        latin("kls", "Kalasha"),
        arabic("xka", "Kalkoti", "ݜݯݮݱݰښݽݾݿ", true),
        latin("xvi", "Komviri / Kamviri"),
        arabic("ks", "Kashmiri", "ٲأإآۍےھژڱڳ", true),
        arabic("shd", "Kundal Shahi", "ݜݯݮݱݰښݽݾݿ", true),
        arabic("khw", "Khowar", "ݾݿښݱݯݮݰڅځٹڈڑھ", false),
        latin("nlm", "Mankiyali"),
        arabic("prs", "Madaklashti Dari", "آأإؤئءةۀگچپژکی", false),
        arabic("phr", "Pahari-Pothwari", "ٹڈڑھڳڱٻڄݙݨ", true),
        arabic("oru", "Ormuri", "ټډړږښګڼېۍ", true),
        arabic("ps", "Pashto", "ټڅځډړږښګڼېۀۍ", false),
        arabic("phl", "Palula", "ݜݯݮݱݰښݽݾݿ", true),
        arabic("trw", "Torwali", "ݜڙڇٲښݫݲ", false),
        arabic("sk", "Saraiki", "ٻڄݙݨڱڳھ", false),
        arabic("wbl", "Wakhi", "ӕӧүұғқҳҷӣӯ", true),
        arabic("scl", "Shina", "ݜݯݮݱݰښݽݾݿ", true),
        arabic("ydg", "Yadgha", "ӕӧүұғқҳҷӣӯ", false),
        arabic("ush", "Ushojo", "ݜݯݮݱݰښݽݾݿ", true),
        // Additional documented Pakistan languages; Latin/IPA is explicitly provisional pending community orthography review.
        latin("aeq", "Aer"),
        latin("bgq", "Bagri"),
        latin("bhb", "Bhaya"),
        latin("doi", "Dogri"),
        latin("gu", "Gujarati"),
        latin("srh", "Sarikoli"),
        latin("ssi", "Sansi"),
        latin("ug", "Uyghur"),
        // Additional Pakistan languages found in published country inventories.
        // These use a clearly provisional Latin/IPA layer until a community-approved orthography is confirmed.
        latin("deh", "Dehwari"),
        latin("ghr", "Ghera"),
        latin("gig", "Goaria"),
        latin("ggg", "Gurgula"),
        latin("haz", "Hazaragi"),
        latin("jdg", "Jadgali"),
        latin("jnd", "Jandavra"),
        latin("jog", "Jogi"),
        latin("kbu", "Kabutra"),
        latin("xhe", "Khetrani"),
        latin("wya", "Koli (Wadiyara)"),
        latin("lah", "Lahnda"),
        latin("lsi", "Lasi"),
        latin("sdg", "Savi"),
        latin("vgr", "Vaghri"),
        latin("wne", "Waneci"),
        latin("wsr", "Waziri"),
        latin("plk", "Shina (Kohistani)"),
        latin("sbn", "Sindhi Bhil"),
        // Other Pakistan regional languages in the country catalogue.
        arabic("pa", "Punjabi (Shahmukhi)", "ٹڈڑھٻڄݙݨڱڳ", true),
        arabic("brh", "Brahui", "ٹڈڑھڴݜݯݮ", true),
        arabic("mki", "Dhatki", "ٻڀٿٺٽڄڃڇڌڏڍڙڱڳھ", true),
        arabic("mve", "Marwari", "ٻڀٿٺٽڄڃڇڌڏڍڙڱڳھ", true),
        arabic("kvx", "Parkari Koli", "ٻڀٿٺٽڄڃڇڌڏڍڙڱڳھ", true),
        arabic("mym", "Memoni", "ٻڀٿٺٽڄڃڇڌڏڍڙڱڳھ", true),
        arabic("wtm", "Mewati", "ٹڈڑھٻڄݙݨ", true),
        arabic("lrk", "Loarki", "ٻڀٿٺٽڄڃڇڌڏڍڙڱڳھ", true),
        arabic("odk", "Oadki", "ٻڀٿٺٽڄڃڇڌڏڍڙڱڳھ", true),
        arabic("gjk", "Kachhi / Kachi", "ٻڀٿٺٽڄڃڇڌڏڍڙڱڳھ", true),
        // FLI's 32-list uses both Kateviri and Komviri; retain aliases too.
        latin("bsh", "Kateviri"),
        latin("bdz", "Badeshi")
    ).associateBy { it.code }

    fun get(code: String): Profile? = profiles[code.lowercase()]

    fun supportedCodes(): Set<String> = profiles.keys

    fun allCharacters(code: String): List<String> {
        val p = get(code) ?: return emptyList()
        return (p.rows + p.extraRows + p.phoneticRows).flatMap { row -> row.map { it.toString() } }.distinct()
    }
}
