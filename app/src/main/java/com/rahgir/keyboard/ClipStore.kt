package com.rahgir.keyboard

import android.content.SharedPreferences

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
        if (!migrated) p.edit().putBoolean("clip_enabled_migrated_v1", true).putBoolean("clip_on", true).apply()
        val parts = p.getString("clips2", "")?.split("\u0001") ?: emptyList()
        val oldLast = p.getInt("clip_last", -1)
        val oldNext = p.getInt("clip_next", 0)
        val raw = Array(SLOTS) { i -> parts.getOrNull(i)?.takeIf { it.isNotEmpty() } }
        val ordered = ArrayList<String>()
        if (oldLast in 0 until SLOTS) {
            for (n in 0 until SLOTS) {
                val v = raw[(oldLast - n + SLOTS) % SLOTS]
                if (v != null && v !in ordered) ordered.add(v)
            }
        } else raw.filterNotNull().forEach { if (it !in ordered) ordered.add(it) }
        slots.fill(null)
        ordered.take(SLOTS).forEachIndexed { i, v -> slots[i] = v }
        last = if (ordered.isEmpty()) -1 else 0
        next = minOf(ordered.size, SLOTS - 1)
        // ایک مرتبہ پرانی سرکلر ترتیب کو نئی newest-first ترتیب میں محفوظ کریں۔
        save(p)
    }
    private fun save(p: SharedPreferences) {
        p.edit().putString("clips2", slots.joinToString("\u0001") { it ?: "" })
            .putInt("clip_next", next).putInt("clip_last", last).putBoolean("clip_on", on).apply()
    }
    fun add(p: SharedPreferences, t: String) {
        if (!on || t.isBlank()) return
        val clean = t.trim()
        if (slots[0] == clean) return
        val ordered = slots.filterNotNull().filter { it != clean }
        slots.fill(null)
        slots[0] = clean
        ordered.take(SLOTS - 1).forEachIndexed { i, v -> slots[i + 1] = v }
        last = 0
        next = minOf(slots.count { it != null }, SLOTS - 1)
        save(p)
    }
    fun removeAt(p: SharedPreferences, i: Int) {
        if (i !in 0 until SLOTS) return
        val ordered = slots.filterNotNull().filterIndexed { index, _ -> index != i }
        slots.fill(null)
        ordered.forEachIndexed { index, v -> slots[index] = v }
        last = if (ordered.isEmpty()) -1 else 0
        next = minOf(ordered.size, SLOTS - 1)
        save(p)
    }
    fun clear(p: SharedPreferences) { slots.fill(null); next = 0; last = -1; save(p) }
    fun setOn(p: SharedPreferences, v: Boolean) { on = v; save(p) }
    fun count() = slots.count { it != null }
}
