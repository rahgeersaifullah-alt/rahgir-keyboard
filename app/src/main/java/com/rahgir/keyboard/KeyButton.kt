package com.rahgir.keyboard

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.widget.Button

// چابی: حرف درمیان میں بڑا رہتا ہے؛ متبادل حرف کا چھوٹا اشارہ اوپر کے کونے میں الگ بنتا ہے
class KeyButton(ctx: Context) : Button(ctx) {
    var keyHint: String? = null
    var keyHintColor: Int = Color.GRAY
    private val hp = Paint(Paint.ANTI_ALIAS_FLAG)
    var centerInk = false
    private val tb = android.graphics.Rect()
    override fun onDraw(canvas: Canvas) {
        val hint0 = keyHint
        val d0 = resources.displayMetrics.density
        val sym0 = hint0 != null && hint0.any { it.code in 0x0610..0x061A || it.code in 0x064B..0x065F || it.code in 0xFDF0..0xFDFF }
        val hsz = if (sym0) 14f else 11f
        // اشارے کی اپنی الگ پٹی اوپر؛ حرف اس کے نیچے بچی جگہ کے بیچ میں، تاکہ دونوں آپس میں نہ ملیں
        val strip = if (hint0 != null) (hsz + 3f) * d0 else 0f
        if (centerInk && text.isNotEmpty()) {
            // حرف خود بنا کر بیچ میں: اس کی اصل شکل ناپتے ہیں، اور چابی سے بڑا ہو تو چھوٹا کرتے ہیں تاکہ کہیں سے کٹے نہیں
            val s = text.toString()
            val p = paint
            val oldSize = p.textSize
            val oldAlign = p.textAlign
            p.color = currentTextColor
            p.textAlign = Paint.Align.LEFT
            p.getTextBounds(s, 0, s.length, tb)
            val dn = resources.displayMetrics.density
            val maxH = height - strip - 6f * dn
            val maxW = width - 6f * dn
            var k = 1f
            if (tb.height() > maxH) k = Math.min(k, maxH / tb.height())
            if (tb.width() > maxW) k = Math.min(k, maxW / tb.width())
            if (k < 1f) { p.textSize = oldSize * k; p.getTextBounds(s, 0, s.length, tb) }
            canvas.drawText(s, width / 2f - (tb.left + tb.right) / 2f, strip + (height - strip) / 2f - (tb.top + tb.bottom) / 2f, p)
            p.textSize = oldSize
            p.textAlign = oldAlign
        } else super.onDraw(canvas)
        val h = hint0 ?: return
        hp.textSize = hsz * d0
        hp.color = keyHintColor
        canvas.drawText(h, width - hp.measureText(h) - 4f * d0, (hsz + 1f) * d0, hp)
    }
}
