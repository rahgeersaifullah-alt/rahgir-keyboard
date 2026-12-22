package com.rahgir.keyboard

import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator

// وائبریشن کے چار انداز اور چار درجے
object Haptics {
    // style: 0 صاف ٹک، 1 دہری ٹک، 2 گہری گونج، 3 نرم لہر | level: 0 بند، 1 ہلکی، 2 درمیانی، 3 تیز
    fun play(v: Vibrator?, style: Int, level: Int) {
        if (v == null || level == 0) return
        val scale = when (level) { 1 -> 0.3f; 2 -> 0.6f; else -> 1f }
        fun a(x: Int) = (x * scale).toInt().coerceIn(1, 255)
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                val e = when (style) {
                    1 -> VibrationEffect.createWaveform(longArrayOf(0, 10, 45, 10), intArrayOf(0, a(255), 0, a(255)), -1)
                    2 -> VibrationEffect.createOneShot(40L, a(120))
                    3 -> VibrationEffect.createWaveform(longArrayOf(0, 8, 8, 14, 8, 22), intArrayOf(0, a(60), 0, a(140), 0, a(255)), -1)
                    else -> VibrationEffect.createOneShot(14L, a(255))
                }
                v.vibrate(e)
            } else {
                when (style) {
                    1 -> v.vibrate(longArrayOf(0, 10, 45, 10), -1)
                    2 -> v.vibrate(40L)
                    3 -> v.vibrate(longArrayOf(0, 8, 8, 14, 8, 22), -1)
                    else -> v.vibrate(14L)
                }
            }
        } catch (e: Exception) {}
    }
}
