package com.rahgir.keyboard
import android.content.SharedPreferences
object Dict {
    private const val WORDS = "dict_words_v1"
    private const val PAIRS = "dict_pairs_v1"
    private fun words(p: SharedPreferences) = p.getStringSet(WORDS, emptySet())?.toMutableSet() ?: mutableSetOf()
    private fun pairs(p: SharedPreferences) = p.getString(PAIRS, "")?.split("\u0001")?.filter { it.contains("\u0002") }?.toMutableList() ?: mutableListOf()
    fun add(p: SharedPreferences, word: String) {
        val w = word.trim()
        if (w.length < 2 || w.length > 40) return
        val s = words(p); s.remove(w); s.add(w)
        p.edit().putStringSet(WORDS, s.toList().takeLast(2000).toSet()).apply()
    }
    fun addPair(p: SharedPreferences, previous: String, word: String) {
        val a = previous.trim(); val b = word.trim()
        if (a.length < 2 || b.length < 2) return
        val item = a + "\u0002" + b
        val s = pairs(p); s.remove(item); s.add(item)
        p.edit().putString(PAIRS, s.takeLast(1500).joinToString("\u0001")).apply()
    }
    fun suggest(p: SharedPreferences, prefix: String, english: Boolean): List<String> =
        words(p).filter { it.startsWith(prefix.trim(), ignoreCase = english) && it.length > prefix.trim().length }.take(6)
    fun next(p: SharedPreferences, previous: String): List<String> =
        pairs(p).mapNotNull { item -> val a = item.split("\u0002", limit = 2); if (a.size == 2 && a[0] == previous.trim()) a[1] else null }.distinct().take(6)
    fun clear(p: SharedPreferences) { p.edit().remove(WORDS).remove(PAIRS).apply() }
}
