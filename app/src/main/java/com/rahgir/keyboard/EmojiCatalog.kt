package com.rahgir.keyboard

import android.content.Context

/**
 * Unicode 17.0 emoji keyboard catalog.
 * Reads the official Unicode emoji-test.txt asset and exposes fully-qualified
 * emoji sequences grouped by Unicode categories, plus Rahgeer text-sticker tiles.
 */
internal object EmojiCatalog {
    data class Category(val name: String, val symbols: List<String>)

    @Volatile private var cached: List<Category>? = null

    fun load(context: Context): List<Category> {
        cached?.let { return it }
        synchronized(this) {
            cached?.let { return it }
            val groups = linkedMapOf<String, LinkedHashSet<String>>()
            var currentGroup = "Smileys & Emotion"
            context.assets.open("emoji-test.txt").bufferedReader(Charsets.UTF_8).useLines { lines ->
                lines.forEach { line ->
                    if (line.startsWith("# group: ")) {
                        currentGroup = line.substringAfter("# group: ").trim()
                        groups.getOrPut(currentGroup) { linkedSetOf() }
                    } else if (line.contains("; fully-qualified")) {
                        val codePoints = line.substringBefore(';').trim()
                        if (codePoints.isNotEmpty()) {
                            val emoji = buildString {
                                codePoints.split(' ').forEach { hex ->
                                    append(String(Character.toChars(hex.toInt(16))))
                                }
                            }
                            groups.getOrPut(currentGroup) { linkedSetOf() }.add(emoji)
                        }
                    }
                }
            }
            val rawFlags = groups["Flags"].orEmpty().toList()
            val allCountryCodes = """AD AE AF AG AI AL AM AO AQ AR AS AT AU AW AX AZ BA BB BD BE BF BG BH BI BJ BL BM BN BO BQ BR BS BT BV BW BY BZ CA CC CD CF CG CH CI CK CL CM CN CO CR CU CV CW CX CY CZ DE DJ DK DM DO DZ EC EE EG EH ER ES ET FI FJ FK FM FO FR GA GB GD GE GF GG GH GI GL GM GN GP GQ GR GS GT GU GW GY HK HM HN HR HT HU ID IE IL IM IN IO IQ IR IS IT JE JM JO JP KE KG KH KI KM KN KP KR KW KY KZ LA LB LC LI LK LR LS LT LU LV LY MA MC MD ME MF MG MH MK ML MM MN MO MP MQ MR MS MT MU MV MW MX MY MZ NA NC NE NF NG NI NL NO NP NR NU NZ OM PA PE PF PG PH PK PL PM PN PR PS PT PW PY QA RE RO RS RU RW SA SB SC SD SE SG SH SI SJ SK SL SM SN SO SR SS ST SV SX SY SZ TC TD TF TG TH TJ TK TL TM TN TO TR TT TV TW TZ UA UG UM US UY UZ VA VC VE VG VI VN VU WF WS YE YT ZA ZM ZW""".split(" ").toSet()
            val islamicCodes = """AF AL DZ AZ BH BD BJ BN BF CM TD KM CI DJ EG GA GM GN GW GY ID IR IQ JO KZ KW KG LB LY MY MV ML MR MA MZ NE NG OM PK PS QA SA SN SL SO SD SR SY TJ TG TN TR TM UG AE UZ YE""".split(" ").toSet()
            fun flagFor(code: String): String = buildString {
                code.uppercase(java.util.Locale.ROOT).forEach { ch ->
                    append(String(Character.toChars(0x1F1E6 + (ch - 'A'))))
                }
            }
            fun regionalCode(flag: String): String? {
                if (flag.codePointCount(0, flag.length) != 2) return null
                val first = Character.codePointAt(flag, 0)
                val second = Character.codePointAt(flag, Character.charCount(first))
                if (first !in 0x1F1E6..0x1F1FF || second !in 0x1F1E6..0x1F1FF) return null
                return charArrayOf((first - 0x1F1E6 + 65).toChar(), (second - 0x1F1E6 + 65).toChar()).concatToString()
            }
            val completeFlags = (rawFlags + allCountryCodes.map(::flagFor)).distinct()
            val islamicFlags = completeFlags.filter { regionalCode(it) in islamicCodes }
                .sortedBy { regionalCode(it) }
            val otherFlags = completeFlags.filterNot { regionalCode(it) in islamicCodes }
                .sortedBy { regionalCode(it) ?: it }
            val result = groups.mapNotNull { (name, symbols) ->
                if (symbols.isEmpty() || name == "Flags") null else Category(name, symbols.toList())
            }.toMutableList().apply {
                add(Category("Flags - Islamic countries", islamicFlags))
                add(Category("Flags - Other countries", otherFlags))
                add(Category("Rahgeer", listOf(
                // Greetings & Islamic occasions
                "🌙✨ عید مبارک", "🌙🕌 رمضان مبارک", "🕌🤲 جمعہ مبارک",
                "🕯️🌙 شبِ قدر مبارک", "🌟🕌 شبِ معراج مبارک", "🕋🤍 اللہ اکبر",
                "📖✨ قرآنِ پاک", "🤲🌸 دعاؤں میں یاد رکھیں", "☪️💚 السلام علیکم",
                "🌅🌸 صبح بخیر", "🌙⭐ شب بخیر", "🕌💚 وعلیکم السلام",
                // Love, friendship & relationships
                "❤️🌹 محبت", "💞🥰 بے پناہ محبت", "💘💐 دل سے محبت",
                "💔🥀 دل ٹوٹ گیا", "💕🤗 پیار بھری جھپی", "💑🌹 ہمیشہ ساتھ",
                "🤝💚 سچی دوستی", "👬🌟 دوست زندہ باد", "💐🌷 پھولوں کا تحفہ",
                "💍❤️ شادی مبارک", "👰🤵💖 نیا سفر مبارک",
                // Feelings, dislike & reactions
                "😊🌸 خوشی", "😂🤣 بہت ہنسی آئی", "🥰💗 بہت اچھے",
                "😢💔 اداسی", "😭🥀 بہت دکھ ہوا", "😡🔥 سخت ناراضی",
                "👎😒 پسند نہیں آیا", "🚫❌ ہرگز نہیں", "🤢🙅 نامنظور",
                "😔🙏 معذرت خواہ ہوں", "🙏💚 مجھے معاف کر دیں",
                "😮👏 حیرت انگیز", "🤔💭 سوچنے کی بات", "😎✨ زبردست",
                // Congratulations & celebrations
                "🎉🎊 بہت بہت مبارک", "🏆🥇 شاندار کامیابی", "🎓📚 تعلیم مبارک",
                "🎂🎉 سالگرہ مبارک", "🎁🎀 تحفہ قبول کریں", "💐🌹 مبارکباد",
                "🏡🔑 نیا گھر مبارک", "🚗🎉 نئی گاڑی مبارک", "👶🍼 ننھے مہمان کی آمد مبارک",
                "💼📈 نئی کامیابی مبارک", "🌟👏 آپ پر فخر ہے",
                // Support, prayer, sympathy & encouragement
                "🤲✨ اللہ آپ کو کامیاب کرے", "💚🌿 اللہ خوش رکھے",
                "🕊️🤍 امن و محبت", "🌹🙏 شکریہ", "🤗💐 بہت نوازش",
                "🫶💚 آپ کا ساتھ قیمتی ہے", "💪🔥 ہمت نہ ہاریں",
                "🌈☀️ اچھا وقت ضرور آئے گا", "🖤🥀 تعزیت و ہمدردی",
                "🤲🕯️ اللہ مرحوم کی مغفرت فرمائے", "❤️‍🩹🌷 جلد صحت یاب ہوں",
                // Pakistan & Rahgeer identity
                "🇵🇰💚 پاکستان زندہ باد", "☪️🇵🇰 سبز ہلالی پرچم",
                "⚔️💚 اسلام زندہ باد", "⚔️⭐ راہگیر زندہ باد",
                "📰✍️ حق اور سچ کی آواز", "🎤🗞️ صحافت زندہ باد",
                "🌹🇵🇰 پاکستان ہمارا فخر", "🤝💚 اتحاد و اتفاق"
            )))
            }
            cached = result
            return result
        }
    }
}
