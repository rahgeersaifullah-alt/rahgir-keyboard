package com.rahgir.keyboard

import android.content.SharedPreferences
import org.json.JSONArray

// کلپ بورڈ ہسٹری: تازہ ترین کاپی نمبر 1، زیادہ سے زیادہ 50؛ نئی کاپی پرانی ترین کو نکال دیتی ہے۔
// صرف آپ کے فون میں محفوظ رہتی ہے، کہیں بھیجی نہیں جاتی۔
object ClipStore {
    const val SLOTS = 50
    val slots = arrayOfNulls<String>(SLOTS)
    var next = 0
    var last = -1
    var on = false

    fun load(p: SharedPreferences) {
        // پہلے سے نصب شدہ صارفین کے لیے کلپ بورڈ ایک بار خود فعال کریں؛
        // اس کے بعد صارف کی اپنی آن/آف ترتیب برقرار رہے گی۔
        val migrated = p.getBoolean("clip_enabled_migrated_v1", false)
        on = if (migrated) p.getBoolean("clip_on", true) else true
        if (!migrated) {
            p.edit().putBoolean("clip_enabled_migrated_v1", true).putBoolean("clip_on", true).apply()
        }

        // نیا JSON فارمیٹ separator والے متن کو بھی محفوظ رکھتا ہے۔
        // پرانے clips2 ریکارڈ پہلی مرتبہ پڑھ کر نئے فارمیٹ میں منتقل ہوتے ہیں۔
        val savedJson = p.getString("clips3", null)
        val ordered = if (!savedJson.isNullOrBlank()) {
            runCatching {
                val json = JSONArray(savedJson)
                buildList {
                    for (i in 0 until minOf(json.length(), SLOTS)) {
                        val value = json.optString(i).takeIf { it.isNotEmpty() } ?: continue
                        if (value !in this) add(value)
                    }
                }
            }.getOrElse { readLegacy(p) }
        } else {
            readLegacy(p)
        }

        slots.fill(null)
        ordered.take(SLOTS).forEachIndexed { i, value -> slots[i] = value }
        last = if (ordered.isEmpty()) -1 else 0
        next = minOf(ordered.size, SLOTS - 1)
        save(p)
    }

    private fun readLegacy(p: SharedPreferences): List<String> {
        val parts = p.getString("clips2", "")?.split("\u0001") ?: emptyList()
        val oldLast = p.getInt("clip_last", -1)
        val raw = Array(SLOTS) { i -> parts.getOrNull(i)?.takeIf { it.isNotEmpty() } }
        val ordered = ArrayList<String>()
        if (oldLast in 0 until SLOTS) {
            for (n in 0 until SLOTS) {
                val value = raw[(oldLast - n + SLOTS) % SLOTS]
                if (value != null && value !in ordered) ordered.add(value)
            }
        } else {
            raw.filterNotNull().forEach { if (it !in ordered) ordered.add(it) }
        }
        return ordered
    }

    private fun save(p: SharedPreferences) {
        val json = JSONArray()
        slots.filterNotNull().forEach { json.put(it) }
        p.edit().putString("clips3", json.toString())
            .putInt("clip_next", next).putInt("clip_last", last)
            .putBoolean("clip_on", on).apply()
    }

    fun add(p: SharedPreferences, t: String) {
        if (!on || t.isBlank()) return
        val clean = t.trim()
        if (slots[0] == clean) return
        val ordered = slots.filterNotNull().filter { it != clean }
        slots.fill(null)
        slots[0] = clean
        ordered.take(SLOTS - 1).forEachIndexed { i, value -> slots[i + 1] = value }
        last = 0
        next = minOf(slots.count { it != null }, SLOTS - 1)
        save(p)
    }

    fun removeAt(p: SharedPreferences, i: Int) {
        if (i !in 0 until SLOTS) return
        val ordered = slots.filterNotNull().filterIndexed { index, _ -> index != i }
        slots.fill(null)
        ordered.forEachIndexed { index, value -> slots[index] = value }
        last = if (ordered.isEmpty()) -1 else 0
        next = minOf(ordered.size, SLOTS - 1)
        save(p)
    }

    fun clear(p: SharedPreferences) {
        slots.fill(null)
        next = 0
        last = -1
        save(p)
    }

    fun setOn(p: SharedPreferences, value: Boolean) {
        on = value
        save(p)
    }

    fun count() = slots.count { it != null }
}
