package com.rahgir.keyboard

import android.content.Context

/**
 * Unicode 17.0 emoji keyboard catalog.
 * Reads the official Unicode emoji-test.txt asset and exposes only fully-qualified
 * RGI emoji sequences, grouped by the Unicode top-level categories.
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
            val result = groups.mapNotNull { (name, symbols) ->
                if (symbols.isEmpty()) null else Category(name, symbols.toList())
            } + Category("Rahgeer", listOf(
                "🌙✨ عید مبارک",
                "🌙🕌 رمضان مبارک",
                "🕌🤲 جمعہ مبارک",
                "📖✨ قرآنِ پاک",
                "🌹💐 محبت",
                "💐🌷 پھولوں کا تحفہ",
                "🎂🎉 سالگرہ مبارک",
                "💍❤️ شادی مبارک",
                "🎁🎊 مبارک ہو",
                "🇵🇰💚 پاکستان زندہ باد",
                "☪️🇵🇰 سبز ہلالی پرچم",
                "⚔️💚 اسلام زندہ باد",
                "⚔️⭐ راہگیر زندہ باد",
                "🕋🤍 اللہ اکبر",
                "🤲🌸 دعاؤں میں یاد رکھیں",
                "🕯️🌙 شبِ قدر مبارک",
                "🌟🕌 شبِ معراج مبارک",
                "🕊️💚 امن و محبت"
            ))
            cached = result
            return result
        }
    }
}
