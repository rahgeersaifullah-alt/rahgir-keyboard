package com.rahgir.keyboard

import android.Manifest
import android.content.Context
import android.content.ClipData
import android.content.ClipboardManager
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.inputmethod.ExtractedTextRequest
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import java.util.Calendar
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.location.Location
import android.location.LocationManager
import android.location.Geocoder
import java.util.Locale
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File

// کلپ بورڈ ہسٹری: تازہ ترین کاپی نمبر 1، زیادہ سے زیادہ 50؛ نئی کاپی پرانی ترین کو نکال دیتی ہے۔
// صرف آپ کے فون میں محفوظ رہتی ہے، کہیں بھیجی نہیں جاتی۔
object ClipStore {
    const val SLOTS = 50
    val slots = arrayOfNulls<String>(SLOTS)
    var next = 0
    var last = -1
    var on = true

    fun load(p: SharedPreferences) {
        on = p.getBoolean("clip_on", true)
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
            val dn = resources.displayMetrics.density
            val maxW = (width - 8f * dn).coerceAtLeast(1f)
            val maxH = (height - strip - 6f * dn).coerceAtLeast(1f)
            // Measure visible glyph bounds, including dots and diacritics.
            val bounds = android.graphics.Rect()
            p.getTextBounds(s, 0, s.length, bounds)
            val measuredW = p.measureText(s).coerceAtLeast(1f)
            val measuredH = bounds.height().toFloat().coerceAtLeast(1f)
            val scale = minOf(1f, maxW / measuredW, maxH / measuredH)
            if (scale < 1f) p.textSize = oldSize * scale
            p.getTextBounds(s, 0, s.length, bounds)
            p.textAlign = Paint.Align.CENTER
            // Center the painted ink, not the font's abstract line box.
            val centerY = strip + (height - strip) / 2f
            val baseline = centerY - (bounds.top + bounds.bottom) / 2f
            canvas.save()
            canvas.clipRect(3f * dn, strip, width - 3f * dn, height - 2f * dn)
            canvas.drawText(s, width / 2f, baseline, p)
            canvas.restore()
            p.textSize = oldSize
            p.textAlign = oldAlign
        } else super.onDraw(canvas)
        val h = hint0 ?: return
        hp.textSize = hsz * d0
        hp.color = keyHintColor
        canvas.drawText(h, width - hp.measureText(h) - 4f * d0, (hsz + 1f) * d0, hp)
    }
}

class RahgirIME : InputMethodService() {

    private lateinit var root: LinearLayout
    private val h = Handler(Looper.getMainLooper())
    private var lang = "ur"          // active keyboard language
    private var selectedExtraLangs = listOf("sk", "sd", "ps", "bl")
    private var shift = false
    private var mode = 0             // 0 حروف 1 فقرے 2 تلاش 3 ایموجی 4 کلپ بورڈ 5 علامات 6 AI
    private var cat = 0
    private var emojiSel = 1
    private var snd = false
    private var vibStyle = 0
    private var hints = true
    private var honor = true
    private var sq = ""
    private var autoFix = true
    private var autoCap = true
    private var dblSpace = true
    private var hijriOff = 0
    private var calcExpr = ""
    private var lastSpaceAt = 0L
    private var statusDate: TextView? = null
    private var statusWeather: TextView? = null
    private var statusArea: TextView? = null
    private var areaText = "📍 مقام دستیاب نہیں"
    private var weatherText = "🌡 موسم کا ڈیٹا دستیاب نہیں"
    private var lastWeatherFetch = 0L
    @Volatile private var weatherFetchInFlight = false
    private var typingFx = 0
    private var bgBmp: Bitmap? = null
    private var bgStamp = 0L
    private var vibLvl = 1               // 0 بند، 1 ہلکی، 2 درمیانی، 3 تیز
    private var sndType = 0              // 0 بند، 1 نرم، 2 درمیانی، 3 ٹِک
    private var sndVol = 1
    private var flash = true
    private var kr = 10
    private var kg = 0
    private var kb = 1
    private var cnt = true
    private var clk = true
    private var countBadge: TextView? = null
    private var statusCounts: TextView? = null
    private var statusClock: TextView? = null
    private var calY = 0
    private var calM = 0
    private var one = 0                 // ایک ہاتھ کا موڈ: 0 بند، 1 بایاں، 2 دایاں
    private var accent = 0
    private var nast = true
    private var sugBox: LinearLayout? = null
    private var sugScroll: View? = null
    private var titlesWrap: View? = null
    private val sugRun = Runnable { fillSuggestions(); updateCount(); autoCapCheck() }
    private val nastaliq: Typeface? by lazy {
        try { Typeface.createFromAsset(assets, "NotoNastaliqUrdu.ttf") } catch (e: Exception) { null }
    }
    private val arabicNaskh: Typeface? by lazy {
        try { Typeface.createFromAsset(assets, "NotoNaskhArabic.ttf") } catch (e: Exception) { null }
    }
    private var titleIdx = 0
    private var titleView: TextView? = null
    private var titleCol: LinearLayout? = null
    private var subBox: LinearLayout? = null
    private var logoView: ImageView? = null
    private var userBmp: Bitmap? = null
    private var tick = 0
    private var caps = false
    private var lastShift = 0L
    private val titleTexts = listOf("KEYBOARD", "NEWS")
    private var sr: SpeechRecognizer? = null
    private var listening = false
    private val titleTick = object : Runnable {
        override fun run() {
            val col = titleCol ?: return
            val tv = titleView ?: return
            if (!col.isAttachedToWindow) return
            val w = col.width.toFloat().coerceAtLeast(dp(100).toFloat())
            col.animate().translationX(-w).alpha(0f).setDuration(350).withEndAction {
                titleIdx = (titleIdx + 1) % titleTexts.size
                tick++
                tv.text = titleTexts[titleIdx]; fillSub(); setLogoImage()
                col.translationX = w
                col.animate().translationX(0f).alpha(1f).setDuration(350).start()
            }.start()
            h.postDelayed(this, 3000)
        }
    }
    private var page = 0            // اردو/سرائیکی: 0 مرکزی حروف، 1 باقی حروف
    private var popup: PopupWindow? = null
    private var fxPopup: PopupWindow? = null
    private var isPw = false
    private var aiBackup: String? = null
    private var aiResult: String? = null
    private val prefs by lazy { getSharedPreferences("rahgir", MODE_PRIVATE) }

    private var dark = true
    private var expanded = false
    private var kh = 44
    private var vib = true
    private var cBg = 0; private var cKey = 0; private var cAlt = 0; private var cFg = 0
    private var cAcc = 0; private var cAccFg = 0; private var cSar = 0
    private var cStroke = 0; private var cGold = 0; private var cBar = 0

    private val ur = listOf("قوعرتےءیہپ", "اسدفگحجکل", "زشچطبنمںھ", "ٹڈڑثذضظغخص")
    private val sarExtra = "ٻڄڳݙڱݨ"
    // الگ مقامی حروفی قطاریں؛ سندھی، پشتو، بلوچی اور فارسی کے بنیادی/رائج حروف۔
    private val sdRows = listOf("قوعرتےءيپٻ", "اسدفگھڄچڪک", "زڙشڇٽٺٿڊڏڻ")
    private val psRows = listOf("قوعرتېۍيپټ", "اسدفګحجکل", "زړښڅځډړڼ")
    private val blRows = listOf("قوعرتےءیپچ", "اسدفگھژکگ", "زڑشٹڈںھ")
    private val faRows = listOf("ضصثقفغعهخح", "شسیبلاتنمک", "ظطزرذدپوژ")
    private val arRows = listOf("ضصثقفغعهخح", "شسيبلاتنمك", "ظطزرذدوج")
    private val hiRows = listOf("अआइईउऊऋएऐओऔ", "कखगघङचछजझञ", "टठडढणतथदधन")
    // دوسرے صفحے پر وہ اضافی حروف جو بنیادی تین قطاروں میں نہیں سما سکے۔
    private val sdExtraRows = listOf("ڀٿٺثڃجھڇخڌڏ", "ڍذڙصضطظعغڱب", "لمنڻوهءيؤئح")
    private val psExtraRows = listOf("بپتثجځڅحخدذ", "زژږسښشفغقکګ", "منڼوهءيېۍ")
    private val blExtraRows = listOf("بپتثجحخدذڑ", "زژسشصضطظعغ", "فقلمنںوہءی")
    private val faExtraRows = listOf("آأإؤئءةۀ", "گچپژکی", "يى")
    private val arExtraRows = listOf("ءأإآةىئؤ", "لاﻻًٌٍَُِّْٰ", "ـ٠١٢٣٤٥٦٧٨٩")
    private val hiExtraRows = listOf("पफबभमयरलवश", "षसहक़ख़ग़ज़ड़ढ़", "क्षत्रज्ञश्रऌॠॡंःँ़ािीुूृेैोौ")
    private val en = listOf("qwertyuiop", "asdfghjkl", "zxcvbnm")
    private val urDigits = "۱۲۳۴۵۶۷۸۹۰"
    private val urAlt = mapOf(
        'ا' to "آأإ", 'ی' to "يئۓ", 'ے' to "ۓ", 'ہ' to "ۃۂھ", 'و' to "ؤ", 'ک' to "ك",
        'ن' to "ں", 'ر' to "\u0613\u0612ڑ", 'ص' to "\uFDFA\u0610", 'ع' to "\u0611", 'ت' to "ٹۃ", 'د' to "ڈ", 'ز' to "ژ", 'گ' to "ڳ", 'ب' to "ٻ", 'ج' to "ڄ"
    )
    private val enAlt = mapOf(
        'a' to "àáâä", 'e' to "èéêë", 'i' to "ìíî", 'o' to "òóôö", 'u' to "ùúûü",
        's' to "ß", 'c' to "ç", 'n' to "ñ"
    )
    private fun e(s: String) = s.trim().split(" ").filter { it.isNotEmpty() }
    private fun flagOf(cc: String) =
        String(Character.toChars(0x1F1E6 + (cc[0] - 'A'))) + String(Character.toChars(0x1F1E6 + (cc[1] - 'A')))
    private val flagCodes = ("PK SA AE QA KW OM BH YE JO LB SY IQ IR TR EG LY TN DZ MA SD SO AF BD IN LK NP MV BT MM ID MY BN SG TH VN PH CN JP KR GB US CA AU NZ DE FR IT ES PT NL BE CH AT SE NO DK FI IE RU UA PL GR BR AR MX ZA NG KE " +
        "AD AG AI AL AM AO AR AS AW AX AZ BA BB BF BG BI BJ BL BM BO BQ BS BW BY BZ CC CD CF CG CI CK CL CM CO CR CU CV CW CX CY CZ DJ DM DO EC EE EH ER ET FJ FK FM FO GA GD GE GF GG GH GI GL GM GN GP GQ GS GT GU GW GY HK HN HR HT HU IL IM IO IS JE JM KG KH KI KM KN KP KY KZ LA LC LI LR LS LT LU LV MC MD ME MF MG MH MK ML MN MO MP MQ MR MS MT MU MW MZ NA NC NE NF NI NR NU PA PE PF PG PM PN PR PS PW PY RE RO RS RW SB SC SH SI SJ SK SL SM SN SR SS ST SV SX SZ TC TD TG TJ TK TL TM TO TT TV TW TZ UG UY UZ VA VC VE VG VI VU WF WS YT ZM ZW").split(" ").distinct()
    private val emojiCats: List<Pair<String, List<String>>> by lazy {
        listOf(
            "😊" to e("😀 😃 😄 😁 😆 😅 😂 🤣 🥲 ☺️ 😊 😇 🙂 🙃 😉 😌 😍 🥰 😘 😗 😙 😚 😋 😛 😝 😜 🤪 🤨 🧐 🤓 😎 🥸 🤩 🥳 😏 😒 😞 😔 😟 😕 🙁 ☹️ 😣 😖 😫 😩 🥺 😢 😭 😤 😠 😡 🤬 🤯 😳 🥵 🥶 😱 😨 😰 😥 😓 🤗 🤔 🤭 🤫 🤥 😶 😐 😑 😬 🙄 😯 😦 😧 😮 😲 🥱 😴 🤤 😪 😵 🤐 🥴 🤢 🤮 🤧 😷 🤒 🤕 🤑 🤠 😈 👿 🤡 💩 👻 💀 ☠️ 👽 🤖 🎃"),
            "👍" to e("👍 👎 👊 ✊ 🤛 🤜 👏 🙌 👐 🤲 🤝 🙏 ✌️ 🤞 🤟 🤘 👌 🤌 🤏 👈 👉 👆 👇 ☝️ ✋ 🤚 🖐️ 🖖 👋 🤙 💪 ✍️ 🤳 💅 👀 👂 👃 👄 🧠 👶 👦 👧 👨 👩 🧔 👴 👵 👮 👷 💂 🤵 👰 🤰 🙋 🙆 🙅 🤷 🤦 💁"),
            "🌙" to e("🤲 🕌 🕋 📿 🌙 ☪️ ⭐ 🌟 ✨ 🌹 🌺 🌸 💐 🌷 🕊️ 🤍 ❤️ 🧡 💛 💚 💙 💜 🖤 🤎 💔 ❣️ 💕 💞 💓 💗 💖 💘 💝 💟 ♥️"),
            "🎉" to e("🎉 🎊 🎈 🎁 🎂 🍰 🥳 🎆 🎇 🧨 🏆 🥇 🥈 🥉 🏅 🎖️ 🎯 🎵 🎶 🎤 🎧 📣 📢 🔔 🎬 🎮 ⚽ 🏏 🏀 🏈 🎾"),
            "🐶" to e("🐶 🐱 🐭 🐹 🐰 🦊 🐻 🐼 🐨 🐯 🦁 🐮 🐷 🐸 🐵 🐔 🐧 🐦 🐤 🦆 🦅 🦉 🦇 🐺 🐴 🦄 🐝 🦋 🐌 🐞 🐢 🐍 🐙 🐬 🐳 🐟 🐠 🐘 🐪 🐫 🦒 🐑 🐐 🐓 🌳 🌴 🌵 🍀 🍁 🌾"),
            "🍕" to e("☕ 🍵 🥛 🍽️ 🍛 🍚 🍲 🍜 🍕 🍔 🍟 🌭 🥪 🌮 🍗 🍖 🍎 🍌 🍇 🍉 🍊 🍓 🥭 🍍 🍑 🍒 🥕 🌽 🍞 🧀 🥚 🍫 🍬 🍩 🍪 🥤 🍯 🥜"),
            "🚗" to e("🚗 🚕 🚌 🚑 🚓 🚒 🛵 🚲 🚂 ✈️ 🚀 🚢 ⛽ 🏠 🏢 🏥 🏫 🏞️ 🌅 🌄 🌇 🌆 🌃 ⛰️ 🏖️ 🌍 🌎 🌏"),
            "📱" to e("📞 📱 💻 🖥️ 📷 📹 📺 📻 ⏰ ⌚ 📅 📆 📰 📚 📖 ✏️ 📝 📌 📍 📎 ✂️ 🔑 🔒 🔓 💡 🔋 💰 💳 🧾 📦 ✉️"),
            "❗" to e("✅ ❌ ⚠️ ❗ ❓ ✔️ ➕ ➖ ➡️ ⬅️ ⬆️ ⬇️ 🔴 🟢 🔵 🟡 ⚪ ⚫ 💯 🔥 ⚡ 💥 💫 ☀️ 🌤️ ☁️ 🌧️ ⛈️ ❄️ 🌈 ☔"),
            "🏳️" to flagCodes.map { flagOf(it) }
        )
    }

    private fun p(s: String) = Color.parseColor(s)
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun toast(t: String) = Toast.makeText(this, t, Toast.LENGTH_SHORT).show()
    private fun fitTitle(tv: TextView, availPx: Int) {
        if (availPx <= 0) return
        val raw = tv.text.toString().replace("\n", " ")
        val key = "$availPx|$raw"
        if (tv.tag == key) return
        tv.text = raw; tv.maxLines = 1
        var sz = 12f
        tv.textSize = sz
        while (sz > 8f && tv.paint.measureText(raw) > availPx - dp(2)) { sz -= 0.5f; tv.textSize = sz }
        // پھر بھی نہ سمائے تو دو سطروں میں: RAHGEER / KEYBOARD
        if (tv.paint.measureText(raw) > availPx - dp(2)) { tv.text = raw.replaceFirst(" ", "\n"); tv.maxLines = 2; tv.textSize = 9f }
        tv.tag = key
    }
    private fun hasUrdu(t: String) = t.any { it.code in 0x0600..0x06FF }
    // نستعلیق حرف کو چابی کے عین بیچ میں لاتا ہے (حرف کی اصل شکل ناپ کر)
    private fun centerInk(tv: TextView) {
        return
    }
    private fun centerInkOld(tv: TextView) {
        if (!(nast && nastaliq != null)) return
        val txt = tv.text.toString()
        if (txt.isEmpty()) return
        val r = Rect()
        tv.paint.getTextBounds(txt, 0, txt.length, r)
        val fm = tv.paint.fontMetrics
        val delta = -(fm.ascent + fm.descent) / 2f + (r.top + r.bottom) / 2f
        val pad = Math.min(Math.abs(delta) * 2f, dp(16).toFloat()).toInt()
        if (delta > 0) tv.setPadding(tv.paddingLeft, 0, tv.paddingRight, pad)
        else tv.setPadding(tv.paddingLeft, pad, tv.paddingRight, 0)
    }

    private fun nq(tv: TextView, size: Float): TextView {
        val f = if (nast) nastaliq else null
        if (f != null) { tv.typeface = f; tv.textSize = size; tv.includeFontPadding = false }
        return tv
    }
    private val vibrator: Vibrator? by lazy { try { getSystemService(VIBRATOR_SERVICE) as Vibrator } catch (e: Exception) { null } }
    private var clickTrack: AudioTrack? = null
    private var clickKey = ""

    // اپنی چھوٹی سی ٹِک کی آواز بناتا ہے (فون کی "ٹچ ساؤنڈ" سیٹنگ پر منحصر نہیں)
    private fun ensureClick() {
        val key = "$sndType-$sndVol"
        if (clickKey == key) return
        clickKey = key
        try { clickTrack?.release() } catch (e: Exception) {}
        clickTrack = null
        if (sndType == 0) return
        try {
            val freq = when (sndType) { 1 -> 700; 2 -> 1600; else -> 2600 }
            val ms = when (sndType) { 1 -> 22; 2 -> 14; else -> 8 }
            val vol = when (sndVol) { 0 -> 0.25f; 1 -> 0.55f; else -> 1f }
            val sr = 22050
            val n = sr * ms / 1000
            val buf = ShortArray(n) { i ->
                (Math.sin(2.0 * Math.PI * freq * i / sr) * Math.exp(-i.toDouble() / (n / 3.0)) * vol * 30000).toInt().toShort()
            }
            val t = AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sr).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(n * 2).setTransferMode(AudioTrack.MODE_STATIC).build()
            t.write(buf, 0, n)
            clickTrack = t
        } catch (e: Exception) { clickTrack = null }
    }

    private fun playClick() {
        if (sndType == 0) return
        ensureClick()
        val t = clickTrack ?: return
        try { t.stop(); t.reloadStaticData(); t.play() } catch (e: Exception) {}
    }

    private fun buzz() { Haptics.play(vibrator, vibStyle, vibLvl) }

    private fun feedback(v: View) { buzz(); playClick() }

    private fun loadPrefs() {
        dark = prefs.getBoolean("dark", true)
        kh = prefs.getInt("kh", 44)
        vib = prefs.getBoolean("vib", true)
        vibStyle = prefs.getInt("vibStyle", 0)
        hints = prefs.getBoolean("hints", true)
        ClipStore.on = prefs.getBoolean("clip_on", true)
        honor = prefs.getBoolean("honor", false)
        autoFix = prefs.getBoolean("autoFix", true)
        autoCap = prefs.getBoolean("autoCap", true)
        dblSpace = prefs.getBoolean("dblSpace", true)
        hijriOff = prefs.getInt("hijriOff", 0)
        snd = prefs.getBoolean("snd", false)
        vibLvl = if (prefs.contains("vibLvl")) prefs.getInt("vibLvl", 1) else if (vib) 1 else 0
        sndType = prefs.getInt("sndType", if (snd) 2 else 0)
        sndVol = prefs.getInt("sndVol", 1)
        flash = prefs.getBoolean("flash", true)
        kr = listOf(4, 10, 18)[prefs.getInt("krI", 1).coerceIn(0, 2)]
        kg = prefs.getInt("kgI", 0)
        kb = prefs.getInt("kbI", 1).coerceIn(0, 2)
        cnt = prefs.getBoolean("cnt", true)
        clk = prefs.getBoolean("clk", true)
        one = prefs.getInt("one", 0)
        accent = prefs.getInt("accent", 0)
        nast = prefs.getBoolean("nast", true)
        lang = prefs.getString("keyboard_lang", lang) ?: lang
        if (lang !in listOf("ur", "en", "sk", "sd", "ps", "bl", "fa", "ar", "hi")) lang = "ur"
        typingFx = prefs.getInt("typing_fx", 0).coerceIn(0, 4)
        val accs = listOf("#16A34A" to "#15803D", "#3B82F6" to "#1D4ED8", "#A855F7" to "#7E22CE", "#EF4444" to "#B91C1C")
        cBg = p(if (dark) "#0A1220" else "#E8EDF3")
        cKey = p(if (dark) "#1A2437" else "#FFFFFF")
        cAlt = p(if (dark) "#141D2E" else "#D5DEE8")
        cBar = p(if (dark) "#0F1828" else "#F6F8FB")
        cStroke = p(if (dark) "#2B3A55" else "#C5D0DD")
        cFg = p(if (dark) "#F2F5FA" else "#0F172A")
        cGold = p(if (dark) "#E8C46A" else "#8A5F00")
        cAcc = p(accs[accent.coerceIn(0, 3)].let { if (dark) it.first else it.second })
        cAccFg = p("#FFFFFF")
        cSar = p(if (dark) "#F0A15C" else "#B4540A")
    }

    private fun shape(c: Int, s: Int = cStroke, r: Int = 10) = GradientDrawable().apply {
        setColor(c); cornerRadius = dp(r).toFloat(); setStroke(dp(1), s)
    }

    override fun onCreate() {
        super.onCreate()
        ClipStore.load(prefs)
        val cm = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        cm.addPrimaryClipChangedListener { captureClip() }
    }

    override fun onDestroy() {
        h.removeCallbacks(clockRun)
        try { fxPopup?.dismiss() } catch (e: Exception) {}
        fxPopup = null
        try { clickTrack?.release() } catch (e: Exception) {}
        sr?.destroy()
        super.onDestroy()
    }

    // جو بھی کاپی ہو اسے فہرست میں خود بخود شامل کرتا ہے
    private fun captureClip() {
        if (!ClipStore.on || isPw) return
        try {
            val cm = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
            val t = cm.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString()?.trim()
            if (!t.isNullOrEmpty() && t.length < 100000) ClipStore.add(prefs, t)
        } catch (e: Exception) {}
    }

    override fun onCreateInputView(): View {
        loadPrefs()
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(4), dp(4), dp(4), dp(4))
        }
        render()
        return root
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        checkUpdateBg()
        val t = info?.inputType ?: 0
        val cls = t and InputType.TYPE_MASK_CLASS
        val v = t and InputType.TYPE_MASK_VARIATION
        isPw = (cls == InputType.TYPE_CLASS_TEXT && (v == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                v == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD || v == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD)) ||
                (cls == InputType.TYPE_CLASS_NUMBER && v == InputType.TYPE_NUMBER_VARIATION_PASSWORD)
        captureClip()
        if (::root.isInitialized) { loadPrefs(); render() }
    }

    // ---------- بنیادی بٹن ----------
    private fun blend(a: Int, b: Int, t: Float): Int = Color.rgb(
        (Color.red(a) + (Color.red(b) - Color.red(a)) * t).toInt(),
        (Color.green(a) + (Color.green(b) - Color.green(a)) * t).toInt(),
        (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t).toInt())

    // کلید کی شکل: کنارے، سادہ یا گریڈینٹ، لکیر (ایپ کی ترتیبات سے)
    private fun keyShape(c: Int): GradientDrawable {
        val g = GradientDrawable()
        if (kg == 1) { g.setColors(intArrayOf(blend(c, Color.WHITE, 0.16f), c)); g.setOrientation(GradientDrawable.Orientation.TOP_BOTTOM) }
        else g.setColor(c)
        g.cornerRadius = dp(kr).toFloat()
        if (kb > 0) g.setStroke(dp(kb), cStroke)
        return g
    }

    private fun btn(label: String, w: Float = 1f, bg: Int = cKey, fg: Int = cFg,
                    alts: String? = null, onClick: () -> Unit): Button = KeyButton(this).apply {
        text = label; textSize = 22f; isAllCaps = false
        if (lang == "ar") arabicNaskh?.let { typeface = it }
        setTextColor(fg); background = keyShape(bg)
        if (hints && alts != null && alts.isNotEmpty()) {
            keyHint = (if (alts[0].isHighSurrogate() && alts.length > 1) alts.substring(0, 2) else alts.substring(0, 1)).let { if (isMark(it[0])) "\u0640" + it else it }
            keyHintColor = cGold
        }
        minWidth = 0; minimumWidth = 0; setPadding(0, 0, 0, 0)
        layoutParams = LinearLayout.LayoutParams(0, dp(kh), w).apply { setMargins(dp(2), dp(2), dp(2), dp(2)) }
        setOnClickListener {
            feedback(it)
            showTypingEffect(it)
            onClick()
        }
        if (alts != null) setOnLongClickListener { showAlts(it, alts); true }
        if (flash) setOnTouchListener { v, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    v.background = keyShape(blend(cAcc, Color.WHITE, 0.18f)); (v as Button).setTextColor(cAccFg)
                    v.animate().scaleX(0.96f).scaleY(0.96f).setDuration(65).start()
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.background = keyShape(bg); (v as Button).setTextColor(fg)
                    v.animate().scaleX(1f).scaleY(1f).setDuration(110).start()
                }
            }
            false
        }
    }

    private fun showTypingEffect(anchor: View) {
        if (typingFx !in 1..4 || !::root.isInitialized || !anchor.isAttachedToWindow) return
        val glyph = when (typingFx) { 1 -> "❤️ 💕"; 2 -> "🔥"; 3 -> "✨ ⭐"; else -> "🫧 💫" }
        try {
            fxPopup?.dismiss()
            val label = TextView(this).apply {
                text = glyph; textSize = 22f; gravity = Gravity.CENTER
                setShadowLayer(dp(5).toFloat(), 0f, dp(2).toFloat(), Color.BLACK)
            }
            val win = PopupWindow(label, dp(76), dp(42), false).apply {
                isClippingEnabled = false
                setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            }
            val pos = IntArray(2); anchor.getLocationOnScreen(pos)
            win.showAtLocation(root, Gravity.TOP or Gravity.LEFT,
                (pos[0] + anchor.width / 2 - dp(38)).coerceAtLeast(0),
                (pos[1] - dp(36)).coerceAtLeast(0))
            fxPopup = win
            label.alpha = 0.15f; label.scaleX = 0.55f; label.scaleY = 0.55f
            label.animate().alpha(1f).scaleX(1.15f).scaleY(1.15f).translationY(-dp(22).toFloat())
                .setDuration(180).withEndAction {
                    label.animate().alpha(0f).translationY(-dp(42).toFloat()).setDuration(360)
                        .withEndAction { if (fxPopup === win) fxPopup = null; win.dismiss() }.start()
                }.start()
        } catch (e: Exception) {}
    }

    private fun row(views: List<View>) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        layoutDirection = View.LAYOUT_DIRECTION_LTR
        views.forEach { addView(it) }
    }

    private fun chip(t: String, bg: Int = cKey, fg: Int = cFg, onClick: () -> Unit) = Button(this).apply {
        text = t; textSize = 14f; isAllCaps = false; setTextColor(fg); background = shape(bg, cStroke, 16)
        minWidth = 0; minimumWidth = 0; setPadding(dp(12), 0, dp(12), 0)
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(36)).apply { setMargins(dp(2), dp(1), dp(2), dp(1)) }
        setOnClickListener { onClick() }
        if (hasUrdu(t)) nq(this, 14f)
    }

    // ---------- ان پٹ ----------
    private fun searching() = mode == 2 || (mode == 3 && emojiSel == emojiCats.size + 1)
    private fun norm(s: String) = s.filter { !isMark(it) }

    private fun put(t: String) {
        if (searching()) { sq += t; render(); return }
        currentInputConnection?.commitText(t, 1); refreshSug()
    }
    private fun refreshSug() { h.removeCallbacks(sugRun); h.postDelayed(sugRun, 40) }

    // لکھے جا رہے لفظ کو ذاتی لغت میں یاد رکھتا ہے (پاس ورڈ خانوں میں نہیں)
    private fun learnWord() {
        if (isPw || !prefs.getBoolean("learn", true)) return
        val b = currentInputConnection?.getTextBeforeCursor(40, 0)?.toString() ?: return
        val w = b.takeLastWhile { it.isLetter() }
        if (w.length < 2) return
        Dict.add(prefs, w)
        val prev = b.dropLast(w.length).trimEnd().takeLastWhile { it.isLetter() }
        if (prev.length >= 2) Dict.addPair(prefs, prev, w)
    }

    private fun currentPrefix(): String =
        currentInputConnection?.getTextBeforeCursor(30, 0)?.toString().orEmpty().takeLastWhile { it.isLetter() }

    private fun suggestionsFor(prefix: String): List<String> {
        if (prefix.isEmpty() || isPw) return emptyList()
        val en = lang == "en"
        val mineW = Dict.suggest(prefs, prefix, en)
        val built = (if (en) Words.en else if (lang == "sk") Words.sk + Words.ur else Words.ur).filter { it.length > prefix.length && it.startsWith(prefix, en) }
        return (mineW + built).distinct().take(6)
    }

    private fun pickWord(pre: String, w: String) {
        val ic = currentInputConnection
        val b = ic?.getTextBeforeCursor(40, 0)?.toString().orEmpty()
        val prev = b.dropLast(pre.length).trimEnd().takeLastWhile { it.isLetter() }
        ic?.deleteSurroundingText(pre.length, 0)
        put("$w ")
        if (!isPw && prefs.getBoolean("learn", true)) {
            Dict.add(prefs, w)
            if (prev.length >= 2) Dict.addPair(prefs, prev, w)
        }
    }

    // لفظ مکمل ہونے کے بعد (سپیس کے بعد) اگلے ممکنہ الفاظ
    private fun nextWords(): List<String> {
        if (mode != 0 || isPw) return emptyList()
        val b = currentInputConnection?.getTextBeforeCursor(40, 0)?.toString().orEmpty()
        if (b.isEmpty() || b.last().isLetter()) return emptyList()
        val prev = b.trimEnd().takeLastWhile { it.isLetter() }
        if (prev.length < 2) return emptyList()
        return (Dict.next(prefs, prev) + (Words.next[prev] ?: emptyList())).distinct().take(6)
    }

    // اوپر کی پٹی: لفظ کی تجاویز، اور اگر کچھ نہ لکھا ہو تو فوری فقرے
    private fun fillSuggestions() {
        val box = sugBox ?: return
        if (!box.isAttachedToWindow && box.childCount > 0) return
        box.removeAllViews()
        val pre = if (mode == 0) currentPrefix() else ""
        val sug = if (pre.isEmpty()) nextWords() else suggestionsFor(pre)
        sug.forEach { w -> box.addView(chip(w) { pickWord(pre, w) }) }
        var show = sug.isNotEmpty()
        if (!show && mode == 0 && !isPw && prefs.getInt("upd_remote", 0) > installedCode()) {
            box.addView(chip("⬆️ نیا ورژن موجود — اپ ڈیٹ", cAcc, cAccFg) { openUpdate() })
            show = true
        }
        sugScroll?.visibility = if (show) View.VISIBLE else View.GONE
        titlesWrap?.visibility = if (show) View.INVISIBLE else View.VISIBLE
    }
    // چنے ہوئے متن کو بھی مٹاتا ہے (سب چنیں / کاپی کے بعد)
    private fun del() {
        if (searching()) { sq = sq.dropLast(1); render(); return }
        val ic = currentInputConnection ?: return
        if (!ic.getSelectedText(0).isNullOrEmpty()) ic.commitText("", 1)
        else if (!ic.deleteSurroundingTextInCodePoints(1, 0)) ic.deleteSurroundingText(1, 0)
        refreshSug()
    }
    // نئی سطر: ہمیشہ نیچے کی سطر بناتا ہے (بھیجنا نہیں)
    private fun enter() {
        if (searching()) { if (mode == 2) mode = 1 else emojiSel = 1; sq = ""; render(); return }
        learnWord(); put("\n")
    }

    // ایپ کا اپنا عمل (بھیجیں / تلاش / جائیں…) الگ بٹن سے
    private fun actionCode(): Int {
        val io = currentInputEditorInfo?.imeOptions ?: 0
        return if ((io and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0) 0 else (io and EditorInfo.IME_MASK_ACTION)
    }
    private fun actionLabel(a: Int): String? = when (a) {
        EditorInfo.IME_ACTION_SEND -> "➤"
        EditorInfo.IME_ACTION_SEARCH -> "🔍"
        EditorInfo.IME_ACTION_GO -> "➜"
        EditorInfo.IME_ACTION_NEXT -> "⇥"
        EditorInfo.IME_ACTION_DONE -> "✓"
        EditorInfo.IME_ACTION_PREVIOUS -> "⇤"
        else -> null
    }
    private fun doAction() {
        learnWord()
        val ic = currentInputConnection ?: return
        if (!ic.performEditorAction(actionCode())) sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
    }

    // ⇧: پہلی بار = اگلا حرف بڑا؛ دوسری بار = ⇪ سب بڑے (لاک)؛ تیسری بار = واپس چھوٹے
    private fun shiftTap() {
        when {
            caps -> { caps = false; shift = false }
            shift -> caps = true
            else -> shift = true
        }
        render()
    }

    private val supportedLangs = listOf("ur", "en", "sk", "sd", "ps", "bl", "fa", "ar", "hi")
    private fun cycleLang() {
        val i = supportedLangs.indexOf(lang).let { if (it < 0) 0 else it }
        lang = supportedLangs[(i + 1) % supportedLangs.size]
        shift = false; caps = false; page = 0; mode = 0; render()
    }
    private fun toggle(m: Int) { mode = if (mode == m) 0 else m; render() }

    private fun languageName(code: String) = when (code) {
        "ur" -> "اردو"; "en" -> "English"; "sk" -> "سرائیکی"; "sd" -> "سنڌي"
        "ps" -> "پښتو"; "bl" -> "بلوچی"; "fa" -> "فارسی"; "ar" -> "العربية"; "hi" -> "हिन्दी"; else -> code
    }

    private fun showLanguagePicker(anchor: View) {
        popup?.dismiss()
        var countryCode: String? = null
        var showCountries = true
        val shell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(10), dp(10), dp(10))
            setBackgroundColor(cAlt)
        }
        val title = TextView(this).apply {
            text = "🌍  ملک اور زبان منتخب کریں"
            textSize = 15f; setTextColor(cGold); gravity = Gravity.CENTER
            setPadding(dp(4), dp(5), dp(4), dp(10))
        }
        shell.addView(title)
        val search = android.widget.EditText(this).apply {
            hint = "ملک یا زبان تلاش کریں  ·  Search"
            textSize = 14f; setSingleLine(true)
            setTextColor(cFg); setHintTextColor(cFg)
            setPadding(dp(12), dp(9), dp(12), dp(9))
            background = shape(cKey, cStroke, 12)
        }
        shell.addView(search, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(46)))
        var refreshList: (String) -> Unit = { }
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val countryButton = Button(this).apply {
            text = "🌐 ممالک"; isAllCaps = false; textSize = 11f
            setTextColor(cFg); background = shape(cKey)
            setOnClickListener { countryCode = null; showCountries = true; search.setText(""); refreshList(search.text.toString()) }
        }
        val allButton = Button(this).apply {
            text = "تمام زبانیں"; isAllCaps = false; textSize = 11f
            setTextColor(cFg); background = shape(cKey)
            setOnClickListener { countryCode = null; showCountries = false; search.setText(""); refreshList(search.text.toString()) }
        }
        actions.addView(countryButton, LinearLayout.LayoutParams(0, dp(40), 1f))
        actions.addView(allButton, LinearLayout.LayoutParams(0, dp(40), 1f))
        shell.addView(actions)
        val chosenCountry = TextView(this).apply {
            textSize = 12f; setTextColor(cGold); setPadding(dp(4), dp(5), dp(4), dp(5))
        }
        shell.addView(chosenCountry)
        val scroll = ScrollView(this)
        val items = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(items)
        shell.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(260)))
        val pw = PopupWindow(shell, dp(300), dp(410), true)
        pw.setBackgroundDrawable(ColorDrawable(cAlt))
        pw.isOutsideTouchable = true
        pw.elevation = dp(14).toFloat()

        fun addItem(label: String, detail: String = "", enabled: Boolean = true, click: () -> Unit) {
            items.addView(Button(this).apply {
                text = if (detail.isBlank()) label else "$label\n$detail"
                textSize = 13f; isAllCaps = false; gravity = Gravity.CENTER_VERTICAL
                setTextColor(if (enabled) cFg else Color.GRAY)
                background = shape(cKey, cStroke, 10)
                alpha = if (enabled) 1f else 0.65f
                minHeight = dp(46); setPadding(dp(12), dp(5), dp(12), dp(5))
                isEnabled = enabled
                setOnClickListener { click() }
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                setMargins(0, dp(2), 0, dp(2))
            })
        }
        refreshList = { query ->
            items.removeAllViews()
            if (showCountries) {
                chosenCountry.text = "تمام ممالک  ·  All countries"
                GlobalLanguageCatalog.countries().filter {
                    query.isBlank() || it.name.contains(query, true) || it.code.contains(query, true)
                }.take(250).forEach { country ->
                    addItem("🇺🇳  ${country.name}", country.code) {
                        countryCode = country.code; showCountries = false
                        search.setText(""); chosenCountry.text = "ملک: ${country.name}  ·  منتخب زبان"
                        refreshList(search.text.toString())
                    }
                }
            } else {
                val cc = countryCode
                chosenCountry.text = if (cc == null) "تمام دستیاب زبانیں  ·  All languages"
                    else "ملک: ${GlobalLanguageCatalog.countryName(cc)}"
                GlobalLanguageCatalog.languages(cc).filter {
                    query.isBlank() || it.name.contains(query, true) || it.nativeName.contains(query, true) || it.code.contains(query, true)
                }.take(300).forEach { item ->
                    val keyboardCode = GlobalLanguageCatalog.supportedKeyboardCode(item.code)
                    val supported = keyboardCode != null
                    val status = if (supported) "کی بورڈ دستیاب ✓" else "لے آؤٹ ابھی شامل نہیں"
                    addItem("${item.nativeName}  ·  ${item.name}", "${item.code}  •  $status", supported) {
                        lang = keyboardCode!!
                        prefs.edit().putString("keyboard_lang", lang).apply()
                        shift = false; caps = false; page = 0; mode = 0
                        pw.dismiss(); render()
                    }
                }
            }
        }
        search.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { refreshList(s?.toString().orEmpty()) }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
        refreshList(search.text.toString())
        pw.showAsDropDown(anchor, -dp(250), -(anchor.height + dp(410)))
        popup = pw
    }

    private fun altOf(c: Char): String? {
        if (lang == "en") { val a = enAlt[c] ?: return null; return if (shift) a.uppercase() else a }
        return urAlt[c]
    }

    private fun showMenu(anchor: View, items: List<Pair<String, () -> Unit>>) {
        popup?.dismiss()
        val lay = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }
        val pw = PopupWindow(lay, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        items.forEach { (n, f) ->
            lay.addView(Button(this).apply {
                text = n; textSize = 13f; isAllCaps = false; setTextColor(cFg); background = shape(cKey)
                minWidth = 0; minimumWidth = 0; setPadding(dp(10), 0, dp(10), 0)
                setOnClickListener { pw.dismiss(); f() }
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(44)).apply { setMargins(dp(2), dp(2), dp(2), dp(2)) })
        }
        pw.setBackgroundDrawable(ColorDrawable(cAlt))
        pw.isOutsideTouchable = true
        pw.showAsDropDown(anchor, 0, -(anchor.height + dp(52)))
        popup = pw
    }

    private fun showAlts(anchor: View, alts: String) {
        popup?.dismiss()
        val lay = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutDirection = View.LAYOUT_DIRECTION_LTR }
        val pw = PopupWindow(lay, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        alts.forEach { ch ->
            lay.addView(Button(this).apply {
                text = if (isMark(ch)) "\u0640$ch" else "$ch"; textSize = 20f; isAllCaps = false; if (lang != "en") nq(this, 18f)
                setTextColor(cFg); background = shape(cKey)
                minWidth = 0; minimumWidth = 0; setPadding(0, 0, 0, 0)
                setOnClickListener { put("$ch"); pw.dismiss() }
            }, LinearLayout.LayoutParams(dp(44), dp(48)).apply { setMargins(dp(2), dp(2), dp(2), dp(2)) })
        }
        pw.setBackgroundDrawable(ColorDrawable(cAlt))
        pw.isOutsideTouchable = true
        pw.showAsDropDown(anchor, 0, -(anchor.height + dp(56)))
        popup = pw
    }

    private fun backBtn(w: Float) = btn("⌫", w, cAlt) {}.apply {
        val rep = object : Runnable { override fun run() { del(); h.postDelayed(this, 60) } }
        setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    feedback(this); del(); h.postDelayed(rep, 400)
                    if (flash) { background = keyShape(cAcc); setTextColor(cAccFg) }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    h.removeCallbacks(rep)
                    if (flash) { background = keyShape(cAlt); setTextColor(cFg) }
                }
            }
            true
        }
    }

    // آواز سے ٹائپنگ: کی بورڈ کے اندر ہی (بغیر ڈائیلاگ) سنتا اور لکھتا ہے
    private fun startVoice() {
        if (listening) { sr?.stopListening(); return }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            toast("مائیک کی اجازت دیں")
            startActivity(Intent(this, VoiceActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) { toast("اس فون پر آواز پہچاننے کی سروس موجود نہیں"); return }
        if (lang == "sk") toast("سرائیکی کی آواز پہچان دستیاب نہیں، اردو استعمال ہو رہی ہے")
        sr?.destroy()
        val r = SpeechRecognizer.createSpeechRecognizer(this)
        r.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(p: Bundle?) { toast("بولیے…") }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(v: Float) {}
            override fun onBufferReceived(b: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onEvent(t: Int, p: Bundle?) {}
            override fun onPartialResults(b: Bundle?) {
                val t = b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (t != null) currentInputConnection?.setComposingText(t, 1)
            }
            override fun onResults(b: Bundle?) {
                val t = b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (t != null) currentInputConnection?.commitText("$t ", 1)
                listening = false; render()
            }
            override fun onError(e: Int) {
                currentInputConnection?.finishComposingText()
                listening = false; render()
                toast(when (e) {
                    6, 7 -> "آواز سمجھ نہیں آئی، دوبارہ کوشش کریں"
                    1, 2, 4 -> "انٹرنیٹ چاہیے یا آواز کی سروس میں مسئلہ ہے"
                    9 -> "مائیک کی اجازت نہیں"
                    else -> "مائیک کی خرابی ($e)"
                })
            }
        })
        sr = r
        r.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (lang == "en") "en-US" else "ur-PK")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        })
        listening = true; render()
    }

    private fun doCopy(cut: Boolean) {
        val ic = currentInputConnection ?: return
        val sel = ic.getSelectedText(0)?.toString()
        if (sel.isNullOrEmpty()) { toast("پہلے متن چنیں (سب چنیں دبائیں)"); return }
        val cm = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("rahgir", sel))
        if (!isPw) ClipStore.add(prefs, sel)
        if (cut) ic.commitText("", 1)
        toast(if (cut) "کٹ ہو گیا" else "کاپی ہو گیا")
        render()
    }

    private fun doPaste() {
        val cm = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        val t = cm.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString()
        if (t.isNullOrEmpty()) toast("کلپ بورڈ خالی ہے") else put(t)
    }

    private fun selectAllText() {
        val ic = currentInputConnection ?: return
        val et = ic.getExtractedText(ExtractedTextRequest(), 0)
        if (et?.text != null) ic.setSelection(0, et.text.length)
        else ic.performContextMenuAction(android.R.id.selectAll)
    }

    private fun installedCode(): Int = try {
        val pi = packageManager.getPackageInfo(packageName, 0)
        @Suppress("DEPRECATION")
        if (android.os.Build.VERSION.SDK_INT >= 28) pi.longVersionCode.toInt() else pi.versionCode
    } catch (e: Exception) { 0 }

    // اپ کا اپ ڈیٹ صفحہ کھولتا ہے اور خود نیا ورژن ڈھونڈ کر انسٹال شروع کرتا ہے
    private fun openUpdate() {
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra("autoupdate", true))
    }

    // دن میں دو بار نیا ورژن دیکھتا ہے؛ ملے تو اوپر کی پٹی میں اپ ڈیٹ کا بٹن آ جاتا ہے
    private fun checkUpdateBg() {
        val now = System.currentTimeMillis()
        if (now - prefs.getLong("upd_checked", 0L) < 12L * 3600L * 1000L) return
        prefs.edit().putLong("upd_checked", now).apply()
        Thread {
            try {
                val c = java.net.URL("https://api.github.com/repos/rahgeersaifullah-alt/rahgir-keyboard/releases/latest").openConnection() as java.net.HttpURLConnection
                c.setRequestProperty("Accept", "application/vnd.github+json")
                c.setRequestProperty("User-Agent", "RahgirKeyboard")
                c.connectTimeout = 10000; c.readTimeout = 15000
                if (c.responseCode == 200) {
                    val j = org.json.JSONObject(c.inputStream.bufferedReader().use { it.readText() })
                    val remote = j.getString("tag_name").trimStart('v').toIntOrNull() ?: 0
                    prefs.edit().putInt("upd_remote", remote).apply()
                    h.post { fillSuggestions() }
                }
            } catch (e: Exception) {}
        }.start()
    }

    private fun openSettings() {
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    // ---------- ڈرائنگ ----------
    private fun render() {
        popup?.dismiss()
        h.removeCallbacks(titleTick)
        titleView = null; titleCol = null; subBox = null; logoView = null
        statusWeather = null; statusArea = null
        root.removeAllViews()
        root.setBackgroundColor(cBg)
        try {
            val bgf = File(filesDir, "kb_bg.jpg")
            if (bgf.exists()) {
                if (bgBmp == null || bgStamp != bgf.lastModified()) { bgBmp = BitmapFactory.decodeFile(bgf.path); bgStamp = bgf.lastModified() }
                bgBmp?.let { b ->
                    root.background = android.graphics.drawable.LayerDrawable(arrayOf(
                        android.graphics.drawable.BitmapDrawable(resources, b),
                        ColorDrawable((cBg and 0x00FFFFFF) or (0xCC shl 24))))
                }
            } else bgBmp = null
        } catch (e: Exception) {}
        val extra = if (one == 0) 0 else (resources.displayMetrics.widthPixels * 0.2f).toInt()
        root.setPadding(dp(4) + (if (one == 2) extra else 0), dp(4), dp(4) + (if (one == 1) extra else 0), dp(4))
        // اوپر کی پٹی: لوگو + عنوان + تین مستقل زبانیں؛ باقی زبانیں الگ مینو میں
        root.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            addView(logo())
            addView(FrameLayout(this@RahgirIME).apply {
                addView(titlesView(), FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER_VERTICAL))
                addView(chipsScroll(), FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER_VERTICAL))
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            val languageScroll = HorizontalScrollView(this@RahgirIME).apply {
                isHorizontalScrollBarEnabled = false
                addView(LinearLayout(this@RahgirIME).apply {
                    orientation = LinearLayout.HORIZONTAL
                    listOf("ur", "en", "sk").forEach { code ->
                        addView(pill(languageName(code), lang == code) { lang = code; prefs.edit().putString("keyboard_lang", lang).apply(); shift = false; caps = false; page = 0; mode = 0; render() })
                    }
                    addView(pill("🌍", false) { showLanguagePicker(root) })
                })
            }
            addView(languageScroll)
        })
        if (expanded) root.addView(toolbar())
        if (expanded && (clk || cnt || prefs.getBoolean("weather_on", true))) root.addView(statusRow())
        when (mode) {
            0 -> renderKeys(); 1 -> renderPhrases(); 2 -> renderSearch()
            3 -> renderEmoji(); 4 -> renderClip(); 5 -> renderSym(); 7 -> renderMarks(); 8 -> renderCalendar(); 9 -> renderCalc(); else -> renderAi()
        }
        // چھوٹا مستقل ایکشن بٹن: ایپ کے Send/Search/Done عمل کے مطابق علامت، دائیں کنارے پر۔
        root.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            val symbol = actionLabel(actionCode()) ?: "↵"
            addView(btn(symbol, 1f, cAcc, cAccFg) { doAction() }.apply {
                textSize = 19f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                contentDescription = when (actionCode()) {
                    EditorInfo.IME_ACTION_SEND -> "Send"
                    EditorInfo.IME_ACTION_SEARCH -> "Search"
                    EditorInfo.IME_ACTION_GO -> "Go"
                    EditorInfo.IME_ACTION_NEXT -> "Next"
                    EditorInfo.IME_ACTION_DONE -> "Done"
                    else -> "Enter"
                }
                layoutParams = LinearLayout.LayoutParams(dp(42), dp(36)).apply {
                    setMargins(dp(2), dp(2), dp(2), dp(2))
                }
            })
        })
    }

    // زبان کے تین چھوٹے بٹن (جگہ کم لیتے ہیں تاکہ نام پورا نظر آئے)
    private fun pill(t: String, on: Boolean, onClick: () -> Unit) = Button(this).apply {
        text = t; textSize = 11.5f; isAllCaps = false; minWidth = 0; minimumWidth = 0; minHeight = 0; minimumHeight = 0
        setTypeface(typeface, android.graphics.Typeface.BOLD)
        setPadding(dp(7), 0, dp(7), 0)
        setTextColor(if (on) cAccFg else cFg)
        background = shape(if (on) cAcc else cKey, if (on) cAcc else cStroke, 16)
        elevation = dp(if (on) 2 else 0).toFloat()
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(32)).apply { setMargins(dp(2), 0, dp(2), 0) }
        setOnClickListener { onClick() }
    }

    // اپنی تصویر ہو تو وہ دکھتی ہے، اور ہر چوتھی تبدیلی پر راہگیر کا لوگو آ جاتا ہے
    private fun setLogoImage() {
        val v = logoView ?: return
        val u = if (tick % 4 != 3) userBmp else null
        v.scaleType = if (u != null) ImageView.ScaleType.CENTER_CROP else ImageView.ScaleType.FIT_CENTER
        if (u != null) v.setImageBitmap(u) else v.setImageResource(R.drawable.app_icon)
    }

    // لوگو پر ٹیپ کرنے سے اوپر کے سارے اختیارات کھلتے اور بند ہوتے ہیں
    private fun logo(): View {
        val img = ImageView(this).apply {
            userBmp = try { BitmapFactory.decodeFile(File(filesDir, "user_logo.jpg").path) } catch (e: Exception) { null }
            logoView = this
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = GradientDrawable().apply { setShape(GradientDrawable.RECTANGLE); cornerRadius = dp(9).toFloat(); setColor(Color.TRANSPARENT) }
            clipToOutline = true
            contentDescription = "راہگیر"
            setOnClickListener { feedback(it); expanded = !expanded; render() }
            setLogoImage()
        }
        // لوگو کے کونے پر چھوٹا نشان: اب تک لکھے گئے کل الفاظ
        val badge = TextView(this).apply {
            textSize = 9f; setTypeface(null, Typeface.BOLD); setTextColor(Color.BLACK); gravity = Gravity.CENTER
            background = GradientDrawable().apply { setShape(GradientDrawable.RECTANGLE); cornerRadius = dp(8).toFloat(); setColor(cGold) }
            setPadding(dp(3), 0, dp(3), 0); minWidth = dp(16); minHeight = dp(16); visibility = View.GONE
        }
        countBadge = badge
        h.post { updateCount() }
        return FrameLayout(this).apply {
            addView(img, FrameLayout.LayoutParams(dp(42), dp(42)).apply { setMargins(dp(2), dp(2), dp(2), dp(2)) })
            addView(badge, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM or Gravity.END))
            layoutParams = LinearLayout.LayoutParams(dp(46), dp(42)).apply { setMargins(0, 0, dp(2), 0) }
        }
    }

    // سوشل میڈیا کے رنگوں والے سادہ بلبلے (سرکاری لوگو نہیں)
    private fun bubble(label: String, bg: Int, stroke: Int = Color.TRANSPARENT, grad: IntArray? = null) = TextView(this).apply {
        text = label; textSize = 11f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
        background = GradientDrawable().apply {
            setShape(GradientDrawable.OVAL)
            if (grad != null) { setColors(grad); setOrientation(GradientDrawable.Orientation.TL_BR) } else setColor(bg)
            if (stroke != Color.TRANSPARENT) setStroke(dp(1), stroke)
        }
        layoutParams = LinearLayout.LayoutParams(dp(18), dp(18)).apply { setMargins(0, 0, dp(3), 0) }
    }

    // نام کے نیچے کی سطر: کی بورڈ پر "سچے پاکستانی بنیے 🇵🇰"، نیوز پر سوشل میڈیا کے بلبلے
    private fun fillSub() {
        val box = subBox ?: return
        box.removeAllViews()
        if (titleIdx == 0) {
            box.addView(TextView(this).apply { text = "سچے پاکستانی بنیے 🇵🇰"; textSize = 11f; setTextColor(cGold); maxLines = 1 })
        } else {
            listOf(
                bubble("f", p("#1877F2")),
                bubble("◎", 0, grad = intArrayOf(p("#F58529"), p("#DD2A7B"), p("#8134AF"))),
                bubble("♪", p("#111111"), p("#25F4EE")),
                bubble("▶", p("#FF0000")),
                bubble("✆", p("#25D366"))
            ).forEachIndexed { i, b ->
                b.scaleX = 0f; b.scaleY = 0f
                box.addView(b)
                b.animate().scaleX(1f).scaleY(1f).setStartDelay(60L * i).setDuration(220).start()
            }
        }
    }

    // نام اور اس کے نیچے کی سطر ساتھ ساتھ بائیں سرکتے ہیں، اور لوگو کے پیچھے سے گزرتے ہیں (ڈبے سے باہر نہیں دِکھتے)
    private fun titlesView(): View {
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(TextView(this@RahgirIME).apply {
                text = "RAHGEER"; textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(cGold); maxLines = 1
            })
            val tv = TextView(this@RahgirIME).apply {
                text = titleTexts[titleIdx]; textSize = 11f; setTypeface(null, Typeface.BOLD)
                setTextColor(cGold); maxLines = 1; letterSpacing = 0.12f
            }
            titleView = tv
            val sb = LinearLayout(this@RahgirIME).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_LTR
            }
            subBox = sb
            addView(tv)
            addView(sb, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(20)))
        }
        titleCol = col
        val wrap = FrameLayout(this).apply {
            clipChildren = true
            addView(col, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        titlesWrap = wrap
        fillSub()
        h.postDelayed(titleTick, 3000)
        return wrap
    }

    private fun chipsScroll(): View = HorizontalScrollView(this).apply {
        isHorizontalScrollBarEnabled = false
        val box = LinearLayout(this@RahgirIME).apply { orientation = LinearLayout.HORIZONTAL }
        sugBox = box
        sugScroll = this
        addView(box)
        fillSuggestions()
    }

    private fun tool(icon: String, label: String, on: Boolean = false, onClick: () -> Unit) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
        layoutParams = LinearLayout.LayoutParams(dp(54), dp(50))
        if (on) background = shape(cKey, cGold, 8)
        addView(TextView(this@RahgirIME).apply { text = icon; textSize = 18f; gravity = Gravity.CENTER; setTextColor(cFg) })
        addView(TextView(this@RahgirIME).apply {
            text = label; textSize = 10f; gravity = Gravity.CENTER; maxLines = 1
            setTextColor(if (on) cGold else cFg)
            if (hasUrdu(label)) nq(this, 10f)
        })
        setOnClickListener {
            feedback(it)
            onClick()
        }
    }

    private fun ctrlKey(code: Int, withShift: Boolean) {
        val ic = currentInputConnection ?: return
        val now = android.os.SystemClock.uptimeMillis()
        val meta = KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON or (if (withShift) KeyEvent.META_SHIFT_ON else 0)
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, code, 0, meta))
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, code, 0, meta))
    }

    // بٹنوں کی پٹی دائیں بائیں سرکتی ہے
    private fun toolbar(): View = HorizontalScrollView(this).apply {
        isHorizontalScrollBarEnabled = false
        background = shape(cBar, cStroke, 12)
        addView(row(listOf(
            tool("🌐", "زبان تبدیل") { cycleLang() },
            tool("✨", "AI مدد", mode == 6) { toggle(6) },
            tool("📝", "جملے", mode == 1 || mode == 2) { toggle(1) },
            tool("😊", "ایموجی", mode == 3) { toggle(3) },
            tool("📋", "کلپ بورڈ", mode == 4) { toggle(4) },
            tool(if (listening) "⏹" else "🎤", if (listening) "رکیں" else "مائیک", listening) { startVoice() },
            tool("📅", "کیلنڈر", mode == 8) { calY = 0; toggle(8) },
            tool("🧮", "کیلکولیٹر", mode == 9) { toggle(9) },
            tool("↶", "واپس") { ctrlKey(KeyEvent.KEYCODE_Z, false) },
            tool("↷", "آگے") { ctrlKey(KeyEvent.KEYCODE_Z, true) },
            tool(if (dark) "☀️" else "🌙", "تھیم") { prefs.edit().putBoolean("dark", !dark).apply(); loadPrefs(); render() },
        tool("⬆️", "اپ ڈیٹ") { openUpdate() },
        tool("⚙️", "سیٹنگز") { openSettings() }
        )))
    }

    private fun mine(): MutableList<String> {
        val s = prefs.getString("mine2", null)
        if (s != null) return s.split("\u0001").filter { it.isNotEmpty() }.toMutableList()
        return (prefs.getStringSet("mine", emptySet()) ?: emptySet()).toMutableList()
    }
    private fun saveMine(l: List<String>) = prefs.edit().putString("mine2", l.distinct().joinToString("\u0001")).apply()
    private fun favorites(): MutableList<String> =
        (prefs.getStringSet("favorite_phrases", emptySet()) ?: emptySet()).toMutableList()
    private fun saveFavorites(l: List<String>) =
        prefs.edit().putStringSet("favorite_phrases", LinkedHashSet(l.distinct())).apply()
    private fun copyPhrase(t: String) {
        val cm = getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        cm.setPrimaryClip(android.content.ClipData.newPlainText("RAHGEER KEYBOARD", t))
        android.widget.Toast.makeText(this, "جملہ کاپی ہوگیا", android.widget.Toast.LENGTH_SHORT).show()
    }
    private fun sharePhrase(t: String) {
        try {
            val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                type = "text/plain"; putExtra(android.content.Intent.EXTRA_TEXT, t)
            }
            startActivity(android.content.Intent.createChooser(intent, "جملہ شیئر کریں"))
        } catch (_: Exception) {
            android.widget.Toast.makeText(this, "شیئر نہیں ہو سکا", android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    private fun phraseCategories(): List<Pair<String, List<String>>> =
        if (lang == "ps") listOf(
            "مبارکي" to listOf("ستاسو د بریا مبارکي وایو، الله دې تل بریالي لره۔", "د واده مبارکي، الله دې ستاسو ژوند له خوښیو ډک کړي۔", "د نوي کور مبارکي، الله دې برکت پکې واچوي۔"),
            "روغتیا" to listOf("الله دې ژر بشپړه روغتیا درکړي۔", "ستاسو د روغتیا لپاره دعا کوو، الله دې هره ستونزه اسانه کړي۔", "الله دې ناروغي لرې او روغتیا درپه برخه کړي۔"),
            "مننه" to listOf("ستاسو له مینې او مرستې څخه ډېره مننه۔", "ستاسو مهرباني به هېره نه کړو، الله دې اجر درکړي۔", "ستاسو هڅې او ښه اخلاق د ستاینې وړ دي۔"),
            "تعزیت" to listOf("إنا لله وإنا إليه راجعون۔ الله دې مرحوم وبخښي او کورنۍ ته صبر ورکړي۔", "په دې غم کې ستاسو شریک یو، الله دې جنت الفردوس ور په برخه کړي۔", "الله دې تاسو او کورنۍ ته حوصله او صبر درکړي۔")
        ) else if (lang == "bl") listOf(
            "مبارکباد" to listOf("شما را مبارک باد، اللہ تعالیٰ شما را ہمیشہ کامیاب بداریت۔", "شادی مبارک، اللہ تعالیٰ شما را خوش و آباد بداریت۔", "نوکیں گھر مبارک، اللہ تعالیٰ برکت بدات۔"),
            "سلامتی" to listOf("اللہ تعالیٰ شما را زوت صحت و تندرستی بدات۔", "شما ءِ صحت ءِ واستا دعا کنان، اللہ ہر تکلیف آسان بکنت۔", "اللہ تعالیٰ شما را شفا کامل بدات۔"),
            "تشکر" to listOf("شما ءِ محبت و مدد ءَ دِل ءَ تشکر کنان۔", "شما ءِ مہربانی ءَ اللہ بہترین اجر بدات۔", "شما ءِ محنت و نیک اخلاق قابلِ تعریف انت۔"),
            "تعزیت" to listOf("إنا لله وإنا إليه راجعون۔ اللہ مرحوم ءَ ببخشیت و خاندان ءَ صبر بدات۔", "ما شما ءِ غم ءَ شریک انت۔ اللہ مرحوم ءَ جنت نصیب بکنت۔", "اللہ شما ءَ ہمت و صبر بدات۔")
        ) else if (lang == "fa") listOf(
            "تبریک" to listOf("موفقیت شما را صمیمانه تبریک می‌گویم؛ همیشه پیروز و سربلند باشید۔", "پیوندتان مبارک؛ خداوند زندگی‌تان را سرشار از عشق و آرامش کند۔", "خانهٔ نو مبارک؛ امیدوارم پر از خیر و برکت باشد۔"),
            "سلامتی" to listOf("برای شما آرزوی سلامتی و بهبودی کامل دارم۔", "امیدوارم خداوند هرچه زودتر سلامتی را به شما بازگرداند۔", "از شنیدن بیماری شما ناراحت شدم؛ برایتان شفای عاجل آرزو می‌کنم۔"),
            "سپاسگزاری" to listOf("از محبت و همراهی صمیمانهٔ شما بسیار سپاسگزارم۔", "از کمک ارزشمند شما ممنونم؛ خداوند به شما پاداش نیک دهد۔", "اخلاق خوب و تلاش شما شایستهٔ قدردانی است۔"),
            "تسلیت" to listOf("إنا لله وإنا إليه راجعون۔ خداوند آن مرحوم را بیامرزد و به خانواده صبر عطا کند۔", "در این غم خود را شریک شما می‌دانیم؛ یادشان گرامی باد۔", "برای شما و خانواده‌تان صبر و آرامش آرزو می‌کنم۔")
        ) else if (lang == "sd") listOf(
            "تعزيت" to listOf(
                "إِنَّا لِلَّٰهِ وَإِنَّا إِلَيْهِ رَاجِعُونَ۔ الله پاڪ مرحوم جي مغفرت فرمائي ۽ وارثن کي صبر عطا فرمائي۔",
                "توهان جي ڏک ۾ برابر جا شريڪ آهيون۔ الله پاڪ مرحوم کي جنت الفردوس ۾ جاءِ عطا فرمائي۔",
                "الله پاڪ اوهان جي خاندان کي هن ڏک جي گهڙي ۾ همت ۽ صبر عطا فرمائي۔",
                "هن ڏکئي وقت ۾ اسان جون دليون اوهان سان گڏ آهن۔ الله پاڪ اوهان کي صبرِ جميل ۽ مرحوم کي پنهنجي رحمت ۾ جاءِ عطا فرمائي۔",
                "مرحوم جون سٺيون يادون هميشه دلين ۾ زنده رهنديون۔ رب پاڪ سندن درجات بلند فرمائي۔",
                "الله پاڪ اوهان جي گهر وارن کي حوصلو، همت ۽ دل جو سڪون عطا فرمائي۔",
                "اسان کي اوهان جي نقصان جو تمام گهڻو ڏک آهي۔ دعا آهي ته الله پاڪ هن آزمائش کي آسان فرمائي۔",
                "رب ڪريم مرحوم جي قبر کي نور سان ڀري ۽ کين جنت الفردوس ۾ اعليٰ مقام عطا فرمائي۔"
            ),
            "عيادت" to listOf(
                "الله پاڪ اوهان کي جلد مڪمل صحتيابي عطا فرمائي۔",
                "توهان جي طبيعت ٻڌي ڏک ٿيو، دعا آهي ته رب ڪريم اوهان کي صحت ۽ عافيت ڏئي۔",
                "الله پاڪ هر تڪليف آسان ڪري ۽ اوهان کي جلد تندرست فرمائي۔",
                "اوهان جي جلد صحتيابي لاءِ دل سان دعاگو آهيون۔ پنهنجو خيال رکو ۽ همت نه هاريو۔",
                "رب پاڪ اوهان جي هر تڪليف دور ڪري، جسم کي طاقت ۽ دل کي سڪون عطا فرمائي۔",
                "الله جي رحمت سان اميد آهي ته اوهان جلد صحتياب ٿي معمول واري زندگي ڏانهن موٽي ايندا۔",
                "اوهان جي بيماريءَ جي خبر ٻڌي افسوس ٿيو۔ الله پاڪ اوهان کي شفا ڪامله عطا فرمائي۔",
                "دعا آهي ته هيءَ تڪليف اوهان لاءِ اجر ۽ ڀلائي جو سبب بڻجي ۽ جلد عافيت نصيب ٿئي۔"
            ),
            "تعريف ۽ ٿورا" to listOf(
                "اوهان جي محبت، خلوص ۽ سهڪار لاءِ دل جي گهراين سان مهرباني۔",
                "اوهان جو اخلاق ۽ محنت واقعي ساراهه جوڳو آهي۔",
                "الله پاڪ اوهان کي هن نيڪي جو بهترين اجر عطا فرمائي۔",
                "اوهان جي وقت، توجهه ۽ سهڪار لاءِ دل سان ٿورائتا آهيون۔",
                "اوهان جي سٺي سوچ ۽ بهترين رويي اسان جو دل کٽي ورتو آهي۔",
                "اوهان جهڙن مخلص ماڻهن جو ساٿ وڏي نعمت آهي۔ سدائين خوش رهو۔",
                "اوهان جي مدد اسان لاءِ تمام قيمتي آهي۔ رب پاڪ اوهان کي ان جو ڀلو بدلو ڏئي۔",
                "اوهان جي محنت ۽ ذميواريءَ سان ڪم ڪرڻ جي عادت واقعي قابلِ تعريف آهي۔"
            ),
            "شادي جون مبارڪون" to listOf(
                "نئين جوڙي کي شادي جون لک لک مبارڪون، الله پاڪ سندن زندگي خوشين سان ڀري۔",
                "الله پاڪ هن رشتي ۾ محبت، سڪون ۽ برڪت عطا فرمائي۔",
                "ٻنهي خاندانن کي هن خوشي جي موقعي تي دل جي گهراين سان مبارڪون۔",
                "دعا آهي ته اوهان جو نئون سفر محبت، اعتماد ۽ خوشين سان ڀرپور هجي۔",
                "الله پاڪ ٻنهي کي هڪ ٻئي لاءِ راحت ۽ خوشيءَ جو سبب بڻائي۔",
                "رب پاڪ هن نئين گهر کي رحمت، برڪت ۽ نيڪ اولاد سان آباد رکي۔",
                "اوهان جي ازدواجي زندگي لاءِ نيڪ تمنائون؛ هر ڏينهن خوشين ۽ محبتن سان ڀرپور هجي۔",
                "هيءَ خوشي اوهان جي خاندانن لاءِ هميشه اتحاد ۽ محبت جو سبب بڻجي۔"
            ),
            "حج ۽ عمرو" to listOf(
                "حج ۽ عمري جي سعادت حاصل ڪرڻ تي لک لک مبارڪون۔",
                "الله پاڪ اوهان جو حج ۽ عبادتون قبول فرمائي۔",
                "حرمين شريفين جي حاضري نصيب ٿيڻ تي مبارڪون، دعائن ۾ ياد رکجو۔",
                "الله پاڪ اوهان جي سفر کي آسان، عبادت کي مقبول ۽ واپسي کي خير سان فرمائي۔",
                "اها وڏي سعادت نصيب ٿيڻ تي دل جي گهراين سان مبارڪون۔ رب پاڪ ٻيهر به حاضري نصيب ڪري۔",
                "دعا آهي ته اوهان جو حج حجِ مبرور ۽ ڪوششون بارگاهه ۾ قبول ٿين۔",
                "الله پاڪ اوهان کي هن مبارڪ سفر جون برڪتون زندگيءَ ۾ قائم رکڻ جي توفيق ڏئي۔",
                "اسان کي به پنهنجي پاڪ دعائن ۾ ياد رکجو؛ اوهان جي حاضريءَ لاءِ تمام گهڻيون مبارڪون۔"
            ),
            "ڪاروبار ۽ روزگار" to listOf(
                "الله پاڪ اوهان جي ڪاروبار ۾ حلال رزق ۽ برڪت عطا فرمائي۔",
                "اوهان جي محنت ۽ ڪاروباري ڪاميابي لاءِ نيڪ تمنائون۔",
                "الله پاڪ روزگار جا نوان ۽ آسان رستا کولي۔",
                "اوهان جي نئين ڪاروبار جي شروعات مبارڪ هجي؛ رب پاڪ ان کي ترقي ۽ برڪت عطا فرمائي۔",
                "الله پاڪ اوهان جي محنت کي ڪامياب ڪري ۽ هر جائز ڪم ۾ آساني پيدا فرمائي۔",
                "اوهان جو ڪاروبار ماڻهن لاءِ روزگار ۽ سهولت جو ذريعو بڻجي، اهڙي دعا آهي۔",
                "رزقِ حلال، سچائي ۽ امانتداريءَ سان اوهان کي وڏي ڪاميابي نصيب ٿئي۔",
                "رب ڪريم نقصان کان بچائي، گراهڪن جو اعتماد وڌائي ۽ آمدنيءَ ۾ برڪت ڏئي۔"
            ),
            "همت ۽ حوصلو" to listOf(
                "همت نه هاريو، الله جي رحمت کان ڪڏهن به مايوس نه ٿيو۔",
                "ڏکيا وقت به گذري ويندا آهن، صبر ۽ حوصلو رکو۔",
                "الله پاڪ اوهان لاءِ آسانيون ۽ ڪاميابيون پيدا فرمائي۔",
                "هر مشڪل کان پوءِ آساني آهي؛ يقين، محنت ۽ دعا جو دامن نه ڇڏيو۔",
                "اوهان اڪيلا نه آهيو، اسان جون نيڪ تمنائون ۽ دعائون اوهان سان گڏ آهن۔",
                "ننڍڙا قدم به وڏي منزل تائين پهچائيندا آهن؛ ثابت قدم رهو۔",
                "رب پاڪ اوهان جي دل مضبوط ڪري ۽ پريشانين کي خوشين ۾ بدلائي۔",
                "اڄ جي آزمائش سڀاڻي اوهان جي طاقت ۽ تجربي جو سبب بڻجي سگهي ٿي۔"
            ),
            "دعوتون ۽ تقريبون" to listOf(
                "اوهان جي آمد اسان لاءِ عزت ۽ خوشي جو سبب ٿيندي۔",
                "هن خوبصورت تقريب ۾ شرڪت جي دعوت قبول ڪرڻ لاءِ مهرباني۔",
                "الله پاڪ اوهان جي پروگرام کي ڪامياب ۽ بابرڪت فرمائي۔",
                "اوهان کي هن خوشيءَ جي موقعي تي دل سان دعوت ڏجي ٿي؛ ضرور تشريف آڻجو۔",
                "اوهان جي شرڪت سان تقريب جي رونق ۾ اضافو ٿيندو۔",
                "انتظام ڪندڙ سڀني دوستن کي ڪامياب پروگرام تي مبارڪون۔",
                "الله پاڪ هن گڏجاڻي کي محبت، خير ۽ ڀلائيءَ جو سبب بڻائي۔",
                "اوهان جي ميزباني ۽ محبت ڀري دعوت لاءِ تمام گهڻي مهرباني۔"
            )
        ) else Phrases.categories

    private fun allPhrases() = phraseCategories().flatMap { it.second } + mine()

    // ---------- حروف ----------
    private fun letter(c: Char): Button {
        val ch = if (shift) c.uppercaseChar() else c
        return btn("$ch", alts = altOf(c)) { put("$ch"); if (shift && !caps) { shift = false; render() } }
    }
    private fun uletter(c: Char) = btn("$c", alts = altOf(c)) { put("$c") }.also { if (lang != "hi") nq(it, 21f) else it.textSize = 20f; (it as? KeyButton)?.centerInk = true }

    private fun renderKeys() {
        if (lang == "en") {
            root.addView(row(en[0].map { letter(it) } + backBtn(1.4f)))
            root.addView(row(en[1].map { letter(it) }))
            root.addView(row(listOf(btn(if (caps) "⇪" else "⇧", 1.4f, if (caps) cGold else if (shift) cAcc else cAlt, if (caps) cBg else if (shift) cAccFg else cFg) { shiftTap() }) +
                en[2].map { letter(it) } + btn("↵", 1.4f, cAcc, cAccFg) { enter() }))
        } else {
            val pg = btn("⇆", 1.2f, if (page == 1) cAcc else cAlt, if (page == 1) cAccFg else cFg) { page = 1 - page; render() }.apply { setOnLongClickListener { marksTab = 0; mode = 7; render(); true } }
            val localeRows = when (lang) {
                "sd" -> sdRows
                "ps" -> psRows
                "bl" -> blRows
                "fa" -> faRows
                "ar" -> arRows
                "hi" -> hiRows
                else -> null
            }
            if (localeRows != null) {
                if (page == 0) {
                    root.addView(row(localeRows[0].map { uletter(it) } + backBtn(1.2f)))
                    root.addView(row(localeRows[1].map { uletter(it) }))
                    root.addView(row(listOf(pg) + localeRows[2].map { uletter(it) } + btn("↵", 1.4f, cAcc, cAccFg) { enter() }))
                } else {
                    val extraRows = when (lang) {
                        "sd" -> sdExtraRows
                        "ps" -> psExtraRows
                        "bl" -> blExtraRows
                        "fa" -> faExtraRows
                        "ar" -> arExtraRows
                        "hi" -> hiExtraRows
                        else -> emptyList()
                    }
                    root.addView(row(extraRows[0].map { uletter(it) } + backBtn(1.2f)))
                    root.addView(row(extraRows[1].map { uletter(it) }))
                    root.addView(row(listOf(pg) + extraRows[2].map { uletter(it) } +
                        btn("اعراب", 1.4f, cAlt) { marksTab = 0; mode = 7; render() }.apply { textSize = 12f }))
                }
            } else if (page == 0) {
                if (honor) {
                    val signs = listOf("\uFDFA" to "صلی اللہ علیہ وسلم", "\u0611" to "علیہ السلام", "\u0613" to "رضی اللہ تعالیٰ عنہ",
                        "\u0612" to "رحمۃ اللہ علیہ", "\uFDFB" to "جل جلالہ", "\uFDF2" to "اللہ")
                    root.addView(row(signs.map { (sg, full) ->
                        smallBtn(if (isMark(sg[0])) "\u0640" + sg else sg, 1f, 40, cAlt, cGold, 24f) { put(sg) }.apply {
                            setOnLongClickListener { put(full); true }
                        }
                    } + smallBtn("اعراب", 1.5f, 40, cAlt, cFg, 14f) { marksTab = 0; mode = 7; render() }))
                }
                root.addView(row(ur[0].map { uletter(it) } + backBtn(1.2f)))
                root.addView(row(ur[1].map { uletter(it) }))
                root.addView(row(listOf(pg) + ur[2].map { uletter(it) } + btn("↵", 1.4f, cAcc, cAccFg) { enter() }))
                if (lang == "sk") root.addView(row(sarExtra.map { c ->
                    btn("$c", 1f, cKey, cSar) { put("$c") }.apply {
                        nq(this, 17f); (this as? KeyButton)?.centerInk = true
                        layoutParams = LinearLayout.LayoutParams(0, dp(kh * 3 / 4), 1f).apply { setMargins(dp(2), dp(1), dp(2), dp(1)) }
                    }
                }))
            } else {
                root.addView(row(ur[3].map { uletter(it) } + backBtn(1.2f)))
                root.addView(row("آئۓۃؤأ۔؟؛".map { uletter(it) }))
                root.addView(row(listOf(pg) + listOf("،", "٪", "\uFDFA", "\u0613", "\u0612", "\u0611", "\uFDF2").map { markKey(it) } +
                    btn("اعراب", 1.7f, cAlt) { marksTab = 0; mode = 7; render() }.apply { textSize = 13f } +
                    btn("↵", 1.3f, cAcc, cAccFg) { enter() }))
            }
        }
        val comma = if (lang == "en") "," else "،"
        val dot = if (lang == "en") "." else "۔"
        root.addView(row(listOfNotNull(
            btn("123", 1.4f, cAlt) { mode = 5; render() }.apply { textSize = 14f },
            btn("😊", 1f, cAlt) { mode = 3; render() },
            btn("📋", 1f, cAlt) { pasteNewest() }.apply { setOnLongClickListener { mode = 4; render(); true } },
            if (lang != "en") btn("\uFDFA", 1f, cAlt, cGold) { put("\uFDFA") }.apply {
                textSize = 18f; setOnLongClickListener { put("صلی اللہ علیہ وسلم"); true }
            } else null,
            btn(comma, 1f, cAlt) { put(comma) },
            btn(languageName(lang), 3.8f, cAlt) { spaceTap() }.apply {
                textSize = 10.5f; maxLines = 1; setOnLongClickListener { cycleLang(); true }
            },
            btn(dot, 1f, cAlt) { put(dot) },
            btn(if (listening) "⏹" else "🎤", 1f, if (listening) cAcc else cAlt, if (listening) cAccFg else cFg) { startVoice() },
            btn("⌨", 1f, cAlt) { requestHideSelf(0) }.apply {
                setOnLongClickListener { one = (one + 1) % 3; prefs.edit().putInt("one", one).apply(); render(); true }
            }
        )))
    }

    private fun renderSym() {
        val digits = if (lang == "en") "1234567890" else urDigits
        root.addView(row(digits.map { c -> btn("$c") { put("$c") } }))
        listOf("@#$%&*-+()", if (lang == "en") "!?:;\"'/_=<>" else "۔،؟!؛:\"'/_=").forEach { s ->
            root.addView(row(s.map { c -> btn("$c", 1f, cAlt) { put("$c") } }))
        }
        root.addView(row(listOf(
            btn("◀", 1f, cAlt) { sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_LEFT) },
            btn("▲", 1f, cAlt) { sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_UP) },
            btn("▼", 1f, cAlt) { sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_DOWN) },
            btn("▶", 1f, cAlt) { sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_RIGHT) },
            btn("⇤", 1f, cAlt) { sendDownUpKeyEvents(KeyEvent.KEYCODE_MOVE_HOME) },
            btn("⇥", 1f, cAlt) { sendDownUpKeyEvents(KeyEvent.KEYCODE_MOVE_END) },
            btn("⌫ لفظ", 1.7f, cAlt) { delWord() }.apply { textSize = 13f }
        )))
        root.addView(row(listOf(
            btn("ABC", 1.6f, cAlt) { mode = 0; render() },
            btn(" ", 5f, cAlt) { put(" ") },
            backBtn(1.5f),
            btn("↵", 1.5f, cAcc, cAccFg) { enter() }
        )))
    }

    private fun applyFix() {
        val ic = currentInputConnection ?: return
        val b = ic.getTextBeforeCursor(40, 0)?.toString() ?: return
        val w = b.takeLastWhile { it.isLetter() }
        if (w.isEmpty()) return
        val en = lang == "en"
        val fx = (if (en) Words.fixEn[w.lowercase()] else Words.fixUr[w]) ?: return
        val out = if (en && w != "i" && w[0].isUpperCase()) fx.replaceFirstChar { it.uppercase() } else fx
        ic.deleteSurroundingText(w.length, 0)
        ic.commitText(out, 1)
    }

    // سپیس: خود درستی، لفظ یاد رکھنا، اور دو بار سپیس پر نقطہ
    private fun spaceTap() {
        if (searching()) { sq += " "; render(); return }
        val ic = currentInputConnection ?: return
        val now = System.currentTimeMillis()
        val b = ic.getTextBeforeCursor(3, 0)?.toString().orEmpty()
        if (dblSpace && !isPw && now - lastSpaceAt < 450 && b.length >= 2 && b.last() == ' ' && b[b.length - 2].isLetterOrDigit()) {
            ic.deleteSurroundingText(1, 0)
            put(if (lang == "en") ". " else "۔ ")
            lastSpaceAt = 0L
            return
        }
        if (autoFix && !isPw) applyFix()
        learnWord()
        put(" ")
        lastSpaceAt = now
    }

    // انگریزی میں جملے کے شروع پر خود بڑا حرف
    private fun autoCapCheck() {
        if (!autoCap || lang != "en" || mode != 0 || isPw || caps || shift) return
        val b = currentInputConnection?.getTextBeforeCursor(5, 0)?.toString() ?: return
        val t = b.trimEnd()
        val atStart = b.isEmpty() || b.endsWith("\n") || (b.endsWith(" ") && t.isNotEmpty() && (t.last() == '.' || t.last() == '!' || t.last() == '?'))
        if (atStart) { shift = true; render() }
    }

    private fun delWord() {
        val ic = currentInputConnection ?: return
        val b = ic.getTextBeforeCursor(60, 0)?.toString().orEmpty()
        if (b.isEmpty()) return
        val t = b.trimEnd()
        val n = (b.length - t.length) + t.takeLastWhile { !it.isWhitespace() }.length
        ic.deleteSurroundingText(maxOf(n, 1), 0)
        refreshSug()
    }

    // ---------- اعراب اور اسلامی علامات ----------
    private var marksTab = 0
    private fun isMark(c: Char) = c.code in 0x0610..0x061A || c.code in 0x064B..0x065F || c.code == 0x0670 || c.code in 0x06D6..0x06DC
    private fun markKey(m: String): Button {
        val lab = if (m.length == 1 && isMark(m[0])) "\u0640" + m else m
        return btn(lab, 1f, cAlt) { put(m) }.apply { textSize = 18f }
    }

    private fun renderMarks() {
        root.addView(chipRow(listOf("اعراب", "علامات اور دعائیہ کلمات"), marksTab) { i -> marksTab = i; render() })
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_LTR }
        if (marksTab == 0) {
            // زبر، زیر، پیش، تنوین، شد، جزم، کھڑی زبر/زیر، الٹا پیش، مد، ہمزہ، غنہ اور قرآنی وقف کی علامات
            list.addView(row(listOf("\u064E", "\u0650", "\u064F", "\u064B", "\u064D", "\u064C", "\u0651", "\u0652", "\u0670", "\u0656", "\u0657").map { markKey(it) }))
            list.addView(row(listOf("\u0653", "\u0654", "\u0655", "\u0658", "\u06D6", "\u06D7", "\u06D8", "\u06D9", "\u06DA", "\u06DB", "\u0640").map { markKey(it) }))
            list.addView(note("حرف لکھنے کے فوراً بعد نشان دبائیں تو وہ اسی حرف پر لگتا ہے۔ (زبر، زیر، پیش، دو زبر، دو زیر، دو پیش، شد، جزم، کھڑی زبر، کھڑا زیر، الٹا پیش، مد، ہمزہ، غنہ، وقف کی علامات)"))
        } else {
            list.addView(row(listOf("\uFDFA", "\u0610", "\u0613", "\u0612", "\u0611", "\uFDF2", "\uFDFB").map { markKey(it) }))
            listOf("صلی اللہ علیہ وسلم", "صلی اللہ علیہ وآلہ وسلم", "رضی اللہ تعالیٰ عنہ", "رضی اللہ تعالیٰ عنہا",
                "رضی اللہ تعالیٰ عنہم", "رضی اللہ عنہما", "رحمۃ اللہ علیہ", "رحمہ اللہ تعالیٰ", "علیہ السلام", "علیہا السلام",
                "علیہم السلام", "جل جلالہ", "عز وجل", "سبحانہ و تعالیٰ", "تبارک و تعالیٰ")
                .forEach { ph -> list.addView(phraseBtn(ph) { put(ph) }) }
        }
        addList(list)
    }

    // ---------- گھڑی، تاریخ، گنتی ----------
    private val monthsUr = listOf("جنوری", "فروری", "مارچ", "اپریل", "مئی", "جون", "جولائی", "اگست", "ستمبر", "اکتوبر", "نومبر", "دسمبر")
    private val daysUr = listOf("اتوار", "پیر", "منگل", "بدھ", "جمعرات", "جمعہ", "ہفتہ")
    private val hijriUr = listOf("محرم", "صفر", "ربیع الاول", "ربیع الثانی", "جمادی الاول", "جمادی الثانی", "رجب", "شعبان", "رمضان", "شوال", "ذیقعد", "ذوالحجہ")

    private fun clockText(): String =
        android.text.format.DateFormat.format(if (android.text.format.DateFormat.is24HourFormat(this)) "HH:mm" else "hh:mm a", Calendar.getInstance()).toString()

    private fun dateText(): String {
        val c = Calendar.getInstance()
        return daysUr[c.get(Calendar.DAY_OF_WEEK) - 1] + " " + c.get(Calendar.DAY_OF_MONTH) + " " + monthsUr[c.get(Calendar.MONTH)]
    }

    // اسلامی تاریخ (ام القریٰ حساب + آپ کا چنا ہوا فرق؛ پاکستان میں چاند کی رویت سے ایک دن کا فرق ہو سکتا ہے)
    private fun hijriText(c: Calendar): String = try {
        val hc = android.icu.util.IslamicCalendar()
        try { hc.calculationType = android.icu.util.IslamicCalendar.CalculationType.ISLAMIC_UMALQURA } catch (e: Exception) {}
        hc.timeInMillis = c.timeInMillis
        if (hijriOff != 0) hc.add(android.icu.util.Calendar.DATE, hijriOff)
        hc.get(android.icu.util.Calendar.DAY_OF_MONTH).toString() + " " + hijriUr[hc.get(android.icu.util.Calendar.MONTH)] +
            " " + hc.get(android.icu.util.Calendar.YEAR) + "ھ"
    } catch (e: Exception) { "" }

    // بکرمی (دیسی) تاریخ: تخمینی، مہینے کا آغاز ایک دن آگے پیچھے ہو سکتا ہے
    private val bikramiMonths = listOf("چیت", "ویساکھ", "جیٹھ", "ہاڑ", "ساون", "بھادوں", "اسوج", "کتک", "منگھر", "پوہ", "ماگھ", "پھاگن")
    private val bikramiStart = listOf(2 to 14, 3 to 14, 4 to 15, 5 to 15, 6 to 16, 7 to 16, 8 to 16, 9 to 16, 10 to 15, 11 to 15, 0 to 14, 1 to 13)
    private fun bikramiText(c: Calendar): String = try {
        val y = c.get(Calendar.YEAR)
        var bestMs = Long.MIN_VALUE
        var bi = 0
        for (yy in (y - 1)..y) for ((i, st) in bikramiStart.withIndex()) {
            val s = Calendar.getInstance().apply { set(yy, st.first, st.second, 0, 0, 0) }
            if (s.timeInMillis <= c.timeInMillis && s.timeInMillis > bestMs) { bestMs = s.timeInMillis; bi = i }
        }
        val days = ((c.timeInMillis - bestMs) / 86400000L).toInt() + 1
        val afterNewYear = c.get(Calendar.MONTH) > 2 || (c.get(Calendar.MONTH) == 2 && c.get(Calendar.DAY_OF_MONTH) >= 14)
        days.toString() + " " + bikramiMonths[bi] + " " + (if (afterNewYear) y + 57 else y + 56) + " بکرمی"
    } catch (e: Exception) { "" }

    private fun fullDates(): String {
        val c = Calendar.getInstance()
        return c.get(Calendar.DAY_OF_MONTH).toString() + " " + monthsUr[c.get(Calendar.MONTH)] + " " + c.get(Calendar.YEAR) +
            " عیسوی · " + hijriText(c) + " · " + bikramiText(c)
    }

    private fun seasonName(month: Int): String = when (month) {
        Calendar.FEBRUARY, Calendar.MARCH, Calendar.APRIL -> "بہار"
        Calendar.MAY, Calendar.JUNE, Calendar.JULY, Calendar.AUGUST -> "گرمی"
        Calendar.SEPTEMBER, Calendar.OCTOBER, Calendar.NOVEMBER -> "خزاں"
        else -> "سردی"
    }

    private fun weatherCondition(code: Int): String = when (code) {
        0 -> "صاف"; 1, 2 -> "جزوی ابر"; 3 -> "ابر آلود"
        45, 48 -> "دھند"; in 51..67 -> "بارش"; in 71..77 -> "برف"
        in 80..82 -> "بارش"; in 85..86 -> "برف"; in 95..99 -> "گرج چمک"
        else -> "موسم"
    }

    private fun fetchWeather(force: Boolean = false) {
        if (!prefs.getBoolean("weather_on", true)) {
            weatherText = "🌡 موسم بند ہے"; statusWeather?.text = weatherText; return
        }
        if (weatherFetchInFlight) return
        if (!force && System.currentTimeMillis() - lastWeatherFetch < 5 * 60 * 1000L) return
        lastWeatherFetch = System.currentTimeMillis()
        weatherFetchInFlight = true
        Thread {
            try {
                val lm = getSystemService(Context.LOCATION_SERVICE) as LocationManager
                var loc: Location? = null
                if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                    checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                    for (provider in listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER, LocationManager.PASSIVE_PROVIDER)) {
                        try {
                            val candidate = lm.getLastKnownLocation(provider)
                            if (candidate != null && (loc == null || candidate.time > loc!!.time)) loc = candidate
                        } catch (e: Exception) {}
                    }
                }
                val latitude = loc?.latitude ?: prefs.getString("weather_lat", null)?.toDoubleOrNull()
                val longitude = loc?.longitude ?: prefs.getString("weather_lon", null)?.toDoubleOrNull()
                if (latitude == null || longitude == null) {
                    lastWeatherFetch = 0L
                    h.post { weatherFetchInFlight = false; weatherText = "📍 مقام کی اجازت دیں"; statusWeather?.text = weatherText }
                    return@Thread
                }
                var area = prefs.getString("weather_area", null).orEmpty()
                try {
                    if (Geocoder.isPresent()) {
                        val geocoder = Geocoder(this, Locale("ur", "PK"))
                        @Suppress("DEPRECATION")
                        val addresses = geocoder.getFromLocation(latitude, longitude, 1)
                        val address = addresses?.firstOrNull()
                        val parts = listOf(address?.subLocality, address?.locality, address?.subAdminArea, address?.adminArea)
                            .filterNotNull().map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                        if (parts.isNotEmpty()) area = parts.take(2).joinToString("، ")
                    }
                } catch (e: Exception) {}
                if (area.isBlank()) area = "علاقہ معلوم نہیں"
                val url = URL("https://api.open-meteo.com/v1/forecast?latitude=$latitude&longitude=$longitude&current=temperature_2m,weather_code&timezone=auto")
                val conn = (url.openConnection() as HttpURLConnection).apply { connectTimeout = 8000; readTimeout = 8000; requestMethod = "GET" }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                val current = JSONObject(body).getJSONObject("current")
                val temp = current.getDouble("temperature_2m")
                val code = current.optInt("weather_code", -1)
                val cal = Calendar.getInstance()
                val result = "🌡 ${temp.toInt()}°C · ${weatherCondition(code)} · ${seasonName(cal.get(Calendar.MONTH))}"
                prefs.edit().putString("weather_lat", latitude.toString()).putString("weather_lon", longitude.toString()).putString("weather_area", area).apply()
                h.post { weatherFetchInFlight = false; areaText = "📍 $area"; statusArea?.text = areaText; weatherText = result; statusWeather?.text = result }
            } catch (e: Exception) {
                lastWeatherFetch = 0L
                h.post { weatherFetchInFlight = false; weatherText = "🌐 موسم دستیاب نہیں؛ دوبارہ ٹیپ کریں"; statusWeather?.text = weatherText }
            }
        }.start()
    }

    private val clockRun = object : Runnable {
        override fun run() {
            val b = statusClock ?: return
            if (!b.isAttachedToWindow) return
            updateStatus()
            h.postDelayed(this, 15000)
        }
    }

    private fun updateStatus() {
        statusClock?.text = "🕐 " + clockText() + " · " + daysUr[Calendar.getInstance().get(Calendar.DAY_OF_WEEK) - 1]
        statusDate?.text = fullDates()
        statusWeather?.text = weatherText
        statusArea?.text = areaText
    }

    // پوری تحریر کے کل الفاظ اور حروف (کرسر سے پہلے اور بعد کا سارا متن)
    private fun updateCount() {
        val badge = countBadge
        if (!cnt || isPw) { badge?.visibility = View.GONE; statusCounts?.text = ""; return }
        val ic = currentInputConnection ?: return
        val all = ic.getTextBeforeCursor(50000, 0)?.toString().orEmpty() + ic.getTextAfterCursor(50000, 0)?.toString().orEmpty()
        val words = all.split(Regex("\\s+")).count { it.isNotEmpty() }
        badge?.visibility = View.GONE
        statusCounts?.text = "الفاظ: " + words + " · حروف: " + all.length
    }

    private fun statusRow(): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(6), dp(2), dp(6), dp(2))
        val top = LinearLayout(this@RahgirIME).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
        }
        val open = View.OnClickListener { feedback(it); calY = 0; mode = 8; render() }
        val a = TextView(this@RahgirIME).apply { textSize = 11f; setTextColor(cFg); maxLines = 1; if (!cnt) visibility = View.INVISIBLE }
        val b = TextView(this@RahgirIME).apply {
            textSize = 11f; setTextColor(cGold); maxLines = 1; gravity = Gravity.END
            if (!clk) visibility = View.INVISIBLE
            setOnClickListener(open)
        }
        val d = TextView(this@RahgirIME).apply {
            textSize = 10f; setTextColor(cGold); maxLines = 2; gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            if (!clk && !prefs.getBoolean("weather_on", true)) visibility = View.GONE
            setOnClickListener(open)
        }
        statusCounts = a; statusClock = b; statusDate = d
        top.addView(a, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        top.addView(b, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        addView(top)
        val dateLine = LinearLayout(this@RahgirIME).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            addView(d, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            val weather = TextView(this@RahgirIME).apply {
                textSize = 9.5f; maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END
                setTextColor(Color.parseColor("#0F766E")); gravity = Gravity.CENTER
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                setPadding(dp(7), dp(4), dp(7), dp(4))
                background = GradientDrawable().apply { setColor(Color.parseColor("#D9F5EE")); cornerRadius = dp(10).toFloat(); setStroke(dp(1), Color.parseColor("#8ADBC6")) }
                setOnClickListener { fetchWeather(true); toast("موسم کی تازہ معلومات حاصل کی جا رہی ہیں") }
            }
            statusWeather = weather
            addView(weather, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(dp(4), 0, 0, 0) })
            val areaLine = TextView(this@RahgirIME).apply {
                textSize = 8.5f; maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END
                maxWidth = dp(92); gravity = Gravity.CENTER; layoutDirection = View.LAYOUT_DIRECTION_RTL
                setTextColor(Color.parseColor("#64748B")); setPadding(dp(6), dp(4), dp(6), dp(4))
                background = GradientDrawable().apply { setColor(Color.parseColor("#EEF2F6")); cornerRadius = dp(9).toFloat(); setStroke(dp(1), Color.parseColor("#D7E0E8")) }
                setOnClickListener { fetchWeather(true); toast("مقام اور موسم کی تازہ معلومات حاصل کی جا رہی ہیں") }
            }
            statusArea = areaLine
            addView(areaLine, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(dp(4), 0, 0, 0) })
        }
        addView(dateLine)
        updateStatus(); updateCount(); fetchWeather()
        h.removeCallbacks(clockRun); h.postDelayed(clockRun, 15000)
    }

    // ---------- کیلنڈر ----------
    private fun calToday() { val c = Calendar.getInstance(); calY = c.get(Calendar.YEAR); calM = c.get(Calendar.MONTH) }

    private fun smallBtn(label: String, w: Float, hDp: Int, bg: Int, fg: Int, size: Float, onClick: () -> Unit) = Button(this).apply {
        text = label; textSize = size; isAllCaps = false; setTextColor(fg); background = keyShape(bg)
        minWidth = 0; minimumWidth = 0; minHeight = 0; minimumHeight = 0; setPadding(0, 0, 0, 0)
        layoutParams = LinearLayout.LayoutParams(0, dp(hDp), w).apply { setMargins(dp(1), dp(1), dp(1), dp(1)) }
        setOnClickListener { feedback(it); onClick() }
    }

    private fun renderCalendar() {
        if (calY == 0) calToday()
        val now = Calendar.getInstance()
        val first = Calendar.getInstance().apply { set(calY, calM, 1, 12, 0, 0) }
        val offset = first.get(Calendar.DAY_OF_WEEK) - 1
        val days = first.getActualMaximum(Calendar.DAY_OF_MONTH)
        val isThisMonth = now.get(Calendar.YEAR) == calY && now.get(Calendar.MONTH) == calM
        val title = monthsUr[calM] + " " + calY + (if (isThisMonth) "\n" + hijriText(now) + "\n" + bikramiText(now) else "")
        root.addView(row(listOf(
            smallBtn("ABC", 0.9f, 38, cAlt, cFg, 12f) { mode = 0; render() },
            smallBtn("◀", 0.8f, 38, cAlt, cFg, 16f) { calM--; if (calM < 0) { calM = 11; calY-- }; render() },
            smallBtn(title, 2.6f, if (isThisMonth) 52 else 38, cKey, cGold, 11f) { calToday(); render() },
            smallBtn("▶", 0.8f, 38, cAlt, cFg, 16f) { calM++; if (calM > 11) { calM = 0; calY++ }; render() },
            smallBtn("آج", 0.9f, 38, cAcc, cAccFg, 12f) { calToday(); render() }
        )))
        root.addView(row(daysUr.map { d ->
            TextView(this).apply {
                text = d; textSize = 9f; gravity = Gravity.CENTER; setTextColor(cGold); maxLines = 1
                layoutParams = LinearLayout.LayoutParams(0, dp(16), 1f)
            }
        }))
        val weeks = (offset + days + 6) / 7
        for (w in 0 until weeks) {
            root.addView(row((0 until 7).map { d ->
                val day = w * 7 + d - offset + 1
                if (day in 1..days) {
                    val isToday = isThisMonth && day == now.get(Calendar.DAY_OF_MONTH)
                    smallBtn(day.toString(), 1f, 28, if (isToday) cAcc else cKey, if (isToday) cAccFg else cFg, 13f) {
                        val c = Calendar.getInstance().apply { set(calY, calM, day, 12, 0, 0) }
                        put(daysUr[c.get(Calendar.DAY_OF_WEEK) - 1] + " " + day + " " + monthsUr[calM] + " " + calY)
                        mode = 0; render()
                    }
                } else {
                    TextView(this).apply { layoutParams = LinearLayout.LayoutParams(0, dp(28), 1f) }
                }
            }))
        }
    }

    // ---------- کیلکولیٹر ----------
    private fun renderCalc() {
        val result = Calc.eval(calcExpr)
        root.addView(row(listOf(
            smallBtn("ABC", 0.9f, 44, cAlt, cFg, 12f) { mode = 0; render() },
            TextView(this).apply {
                text = (if (calcExpr.isEmpty()) "0" else calcExpr) + "\n= " + (result ?: "—")
                textSize = 15f; setTextColor(cGold); gravity = Gravity.CENTER_VERTICAL or Gravity.END; maxLines = 2
                setPadding(dp(8), 0, dp(8), 0); background = shape(cBar, cStroke, 8)
                layoutParams = LinearLayout.LayoutParams(0, dp(44), 4f).apply { setMargins(dp(1), dp(1), dp(1), dp(1)) }
            }
        )))
        fun key(l: String, bg: Int = cKey, fg: Int = cFg, act: () -> Unit) = smallBtn(l, 1f, 36, bg, fg, 17f, act)
        fun add(c: String) = key(c) { calcExpr += c; render() }
        fun op(c: String) = key(c, cAlt, cFg) { calcExpr += c; render() }
        root.addView(row(listOf(
            key("C", cAlt, cFg) { calcExpr = ""; render() }, op("("), op(")"),
            key("⌫", cAlt, cFg) { calcExpr = calcExpr.dropLast(1); render() }, op("÷"))))
        root.addView(row(listOf(add("7"), add("8"), add("9"), op("%"), op("×"))))
        root.addView(row(listOf(add("4"), add("5"), add("6"), add("."), op("−"))))
        root.addView(row(listOf(add("1"), add("2"), add("3"), add("0"), op("+"))))
        root.addView(row(listOf(
            key("=", cAcc, cAccFg) { if (result != null) { calcExpr = result; render() } },
            smallBtn("نتیجہ لکھیں", 1.5f, 36, cKey, cFg, 12f) { if (result != null) { put(result); mode = 0; render() } },
            smallBtn("حساب لکھیں", 1.5f, 36, cKey, cFg, 12f) { if (result != null) { put(calcExpr + " = " + result); mode = 0; render() } }
        )))
    }

    // ---------- مشترک پینل ----------
    private fun chipRow(names: List<String>, sel: Int, onPick: (Int) -> Unit) = HorizontalScrollView(this).apply {
        isHorizontalScrollBarEnabled = false
        addView(LinearLayout(this@RahgirIME).apply {
            orientation = LinearLayout.HORIZONTAL
            names.forEachIndexed { i, n -> addView(chip(n, if (i == sel) cAcc else cKey, if (i == sel) cAccFg else cFg) { onPick(i) }) }
        })
    }

    private fun phraseBtn(t: String, bg: Int = cKey, fg: Int = cFg, onClick: () -> Unit) = Button(this).apply {
        text = t; isAllCaps = false; textSize = 11f; minHeight = 0; minimumHeight = 0
        setPadding(dp(6), dp(4), dp(6), dp(4)); gravity = Gravity.START or Gravity.CENTER_VERTICAL
        if (nast) nastaliq?.let { typeface = it }
        setTextColor(fg); background = shape(bg)
        layoutDirection = View.LAYOUT_DIRECTION_RTL
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { setMargins(dp(2), dp(1), dp(2), dp(1)) }
        setOnClickListener {
            feedback(it)
            onClick()
        }
    }

    private fun addList(list: LinearLayout, bottom: List<View>? = null) {
        root.addView(ScrollView(this).apply { addView(list) },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(3 * kh - 24)))
        root.addView(row(bottom ?: listOf(btn("ABC", 1.4f, cAlt) { mode = 0; render() }, backBtn(1f),
            btn("↵", 1.4f, cAcc, cAccFg) { enter() })))
    }

    private fun note(t: String) = TextView(this).apply {
        text = t; setTextColor(cFg); textSize = 14f; layoutDirection = View.LAYOUT_DIRECTION_RTL
        setPadding(dp(8), dp(6), dp(8), dp(6))
    }

    // ---------- فقرے ----------
    private fun renderPhrases() {
        val phraseCats = phraseCategories()
        val cats = phraseCats + ("⭐ پسندیدہ" to favorites()) + ("✍️ میرے فقرے" to mine())
        if (cat >= cats.size) cat = 0
        root.addView(chipRow(listOf("🔍 تلاش") + cats.map { it.first }, cat + 1) { i ->
            if (i == 0) { mode = 2; sq = "" } else { cat = i - 1; mode = 1 }
            render()
        })
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val favIndex = phraseCats.size
        val isFav = cat == favIndex
        val isMine = cat == cats.size - 1
        val visiblePhrases = cats[cat].second
        root.addView(row(listOf(
            smallBtn("🎲 اتفاقی جملہ", 0.52f, 38, cAlt, cFg, 12f) {
                val pool = if (visiblePhrases.isNotEmpty()) visiblePhrases else allPhrases()
                pool.randomOrNull()?.let { put(it) }
            },
            smallBtn("⭐ پسندیدہ: ${favorites().size}", 0.48f, 38, cGold, cBg, 12f) {
                cat = favIndex; mode = 1; render()
            }
        )))
        if (isMine) list.addView(phraseBtn("➕ موجودہ تحریر کو میرے فقروں میں محفوظ کریں", cSar, cAccFg) {
            val t = currentInputConnection?.getTextBeforeCursor(300, 0)?.toString()?.trim().orEmpty()
            if (t.isNotEmpty()) {
                val saved = mine()
                if (t !in saved) saveMine(saved + t)
                android.widget.Toast.makeText(this, "آپ کا جملہ محفوظ ہوگیا", android.widget.Toast.LENGTH_SHORT).show()
                render()
            } else android.widget.Toast.makeText(this, "پہلے ٹیکسٹ باکس میں کچھ لکھیں", android.widget.Toast.LENGTH_SHORT).show()
        })
        if (visiblePhrases.isEmpty()) {
            list.addView(phraseBtn(if (isFav) "ابھی کوئی پسندیدہ جملہ محفوظ نہیں۔ کسی جملے کو دیر تک دباکر ⭐ منتخب کریں۔" else "اس زمرے میں ابھی کوئی جملہ موجود نہیں۔", cBar, cFg) {})
        }
        // ہر جملے کے لیے الگ رنگ؛ دو کالموں کی گرڈ میں تیزی سے پہچان آسان۔
        val tileColors = intArrayOf(
            Color.rgb(38, 58, 78), Color.rgb(67, 48, 72),
            Color.rgb(35, 70, 62), Color.rgb(78, 57, 39),
            Color.rgb(43, 57, 82), Color.rgb(76, 47, 55)
        )
        fun makePhraseTile(index: Int, ph: String): Button =
            phraseBtn(ph, tileColors[index % tileColors.size]) { put(ph) }.apply {
                textSize = 10.5f
                maxLines = 8
                setLineSpacing(dp(1).toFloat(), 1f)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    .apply { setMargins(dp(2), dp(2), dp(2), dp(2)) }
                setOnLongClickListener { v ->
                    val fav = favorites()
                    val options = mutableListOf<Pair<String, () -> Unit>>()
                    options.add("📋 جملہ کاپی کریں" to { copyPhrase(ph) })
                    options.add(if (ph in fav) "★ پسندیدہ سے ہٹائیں" to { saveFavorites(fav - ph); render() }
                        else "☆ پسندیدہ میں محفوظ کریں" to { saveFavorites(fav + ph); render() })
                    options.add("↗ جملہ شیئر کریں" to { sharePhrase(ph) })
                    if (isMine) {
                        options.add("⬆️ اوپر منتقل کریں" to { val l = mine(); val i = l.indexOf(ph); if (i > 0) { l.removeAt(i); l.add(i - 1, ph); saveMine(l); render() } })
                        options.add("✏️ ایڈٹ کریں" to { saveMine(mine() - ph); put(ph); render() })
                        options.add("🗑 حذف کریں" to { saveMine(mine() - ph); render() })
                    }
                    showMenu(v, options)
                    true
                }
            }
        for (index in visiblePhrases.indices step 2) {
            list.addView(LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                addView(makePhraseTile(index, visiblePhrases[index]))
                if (index + 1 < visiblePhrases.size) {
                    addView(makePhraseTile(index + 1, visiblePhrases[index + 1]))
                }
            })
        }
        addList(list)
    }

    private fun searchBar(onClose: () -> Unit) {
        root.addView(row(listOf(
            TextView(this).apply {
                text = "🔍  " + (if (sq.isEmpty()) "یہاں لکھیں…" else sq)
                textSize = 15f; setTextColor(if (sq.isEmpty()) cGold else cFg); layoutDirection = View.LAYOUT_DIRECTION_RTL
                gravity = Gravity.CENTER_VERTICAL; setPadding(dp(10), 0, dp(10), 0); maxLines = 1
                background = shape(cBar, cAcc, 10)
                layoutParams = LinearLayout.LayoutParams(0, dp(38), 1f).apply { setMargins(dp(2), dp(2), dp(2), dp(2)) }
            },
            smallBtn("✕ بند", 0.32f, 38, cAlt, cFg, 12f) { onClose() }
        )))
    }

    // تلاش: اوپر خانہ، اس کے نیچے نتائج، پھر وہی کی بورڈ۔ حروف اسی خانے میں لکھے جاتے ہیں۔
    private fun renderSearch() {
        searchBar { mode = 1; sq = ""; render() }
        val q = norm(sq.trim())
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        if (q.isEmpty()) list.addView(note("نیچے کی بورڈ سے لکھیں؛ جو جملہ مل جائے گا وہ یہاں آ جائے گا۔"))
        else {
            val found = allPhrases().filter { norm(it).contains(q, ignoreCase = true) }.take(40)
            if (found.isEmpty()) list.addView(note("کوئی جملہ نہیں ملا"))
            found.forEach { ph -> list.addView(phraseBtn(ph) { mode = 0; sq = ""; put(ph); render() }) }
        }
        root.addView(ScrollView(this).apply { addView(list) }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(78)))
        renderKeys()
    }

    // ---------- ایموجی ----------
    private fun recentEmoji(): List<String> = prefs.getString("recent_emoji", "").orEmpty().split(" ").filter { it.isNotEmpty() }
    private fun addRecent(e: String) {
        val l = (listOf(e) + recentEmoji().filter { it != e }).take(24)
        prefs.edit().putString("recent_emoji", l.joinToString(" ")).apply()
    }

    private val emojiKw: List<Pair<String, String>> by lazy {
        EmojiKw.data.split("\n").mapNotNull { line ->
            val i = line.indexOf('|')
            if (i <= 0) null else line.substring(0, i) to line.substring(i + 1).lowercase()
        }
    }

    private fun emojiRows(list: LinearLayout, items: List<String>, onPick: (String) -> Unit) {
        items.chunked(8).forEach { r ->
            list.addView(row(r.map { e ->
                Button(this).apply {
                    text = e; textSize = 24f; isAllCaps = false; setBackgroundColor(Color.TRANSPARENT)
                    minWidth = 0; minimumWidth = 0; setPadding(0, 0, 0, 0)
                    layoutParams = LinearLayout.LayoutParams(0, dp(46), 1f)
                    setOnClickListener { onPick(e) }
                }
            }))
        }
    }

    private fun renderEmoji() {
        val cats = listOf("🕘" to recentEmoji()) + emojiCats
        if (emojiSel > cats.size) emojiSel = 1
        if (emojiSel == cats.size) {
            // تلاش: خانہ + نتائج + کی بورڈ
            searchBar { emojiSel = 1; sq = ""; render() }
            val q = norm(sq.trim()).lowercase()
            val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_LTR }
            val items = if (q.isEmpty()) emptyList() else emojiKw.filter { it.second.contains(q) }.map { it.first }.take(48)
            if (q.isEmpty()) list.addView(note("نیچے کی بورڈ سے لکھیں (مثلاً: دل، smile، دعا)۔"))
            else if (items.isEmpty()) list.addView(note("کوئی ایموجی نہیں ملا"))
            emojiRows(list, items) { e -> emojiSel = 1; sq = ""; put(e); addRecent(e); render() }
            root.addView(ScrollView(this).apply { addView(list) }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(78)))
            renderKeys()
            return
        }
        root.addView(chipRow(cats.map { it.first } + "🔍 تلاش", emojiSel) { i -> emojiSel = i; sq = ""; render() })
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_LTR }
        val items = cats[emojiSel].second
        if (items.isEmpty()) list.addView(note("ابھی کوئی حالیہ ایموجی نہیں۔ کوئی ایموجی استعمال کریں تو یہاں آ جائے گا۔"))
        emojiRows(list, items) { e -> put(e); addRecent(e) }
        addList(list)
    }

    // ---------- کلپ بورڈ ----------
    // کاپی کی ہوئی تازہ ترین چیز فوراً چپکا دیتا ہے
    private fun pasteNewest() {
        captureClip()
        val t = if (ClipStore.last >= 0) ClipStore.slots[ClipStore.last] else null
        if (t == null) toast("کلپ بورڈ خالی ہے") else put(t)
    }

    private fun clipTile(num: Int, idx: Int): Button {
        val t = ClipStore.slots[idx] ?: ""
        val prev = t.replace("\n", " ").let { if (it.length > 44) it.take(44) + "…" else it }
        return Button(this).apply {
            text = "$num\n$prev"; textSize = 11f; isAllCaps = false; setTextColor(cFg); background = shape(cKey, if (num == 1) cGold else cStroke)
            minWidth = 0; minimumWidth = 0; minHeight = 0; minimumHeight = 0; setPadding(dp(5), dp(3), dp(5), dp(3))
            gravity = Gravity.START or Gravity.TOP; maxLines = 3; ellipsize = android.text.TextUtils.TruncateAt.END
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            if (nast) nastaliq?.let { typeface = it }
            layoutParams = LinearLayout.LayoutParams(0, dp(60), 1f).apply { setMargins(dp(2), dp(2), dp(2), dp(2)) }
            setOnClickListener { feedback(it); put(t) }
            setOnLongClickListener { ClipStore.removeAt(prefs, idx); render(); true }
        }
    }

    private fun renderClip() {
        captureClip()
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val newest = if (ClipStore.last >= 0) ClipStore.slots[ClipStore.last] else null
        if (newest != null) list.addView(phraseBtn("📋 تازہ ترین چپکائیں:  " + (if (newest.length > 40) newest.take(40) + "…" else newest), cAcc, cAccFg) { put(newest) })
        if (ClipStore.count() == 0) list.addView(note("ابھی کچھ نہیں۔ کہیں سے کچھ کاپی کریں۔"))
        // فہرست ہمیشہ تازہ ترین سے پرانی ترین کی طرف، نمبر 1 سے 50 تک۔
        val order = (0 until ClipStore.SLOTS).filter { ClipStore.slots[it] != null }
        order.withIndex().toList().chunked(3).forEach { rowItems ->
            list.addView(row(rowItems.map { (n, idx) -> clipTile(n + 1, idx) } +
                List(3 - rowItems.size) { View(this).apply { layoutParams = LinearLayout.LayoutParams(0, dp(60), 1f) } }))
        }
        fun small(l: String, w: Float, onClick: () -> Unit) = btn(l, w, cAlt) { onClick() }.apply { textSize = 14f }
        addList(list, listOf(
            btn("ABC", 1.1f, cAlt) { mode = 0; render() }.apply { textSize = 14f },
            small("کاپی", 1f) { doCopy(false) },
            small("کٹ", 0.9f) { doCopy(true) },
            small("پیسٹ", 1f) { doPaste() },
            small("سب چنیں", 1.3f) { selectAllText() },
            backBtn(1f)
        ))
    }

    // ---------- AI مدد ----------
    private fun renderAi() {
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val key = prefs.getString("ai_key", "").orEmpty()
        if (!prefs.getBoolean("ai_on", false) || key.isEmpty()) {
            list.addView(note("AI مدد ابھی بند ہے۔ اسے چلانے کے لیے ایپ کی ترتیبات میں اجازت دیں اور اپنی Anthropic API کلید لکھیں۔ اس کے بغیر کچھ بھی انٹرنیٹ پر نہیں جاتا۔"))
            list.addView(phraseBtn("⚙️ ترتیبات کھولیں", cAcc, cAccFg) { openSettings() })
        } else {
            list.addView(note("پہلے متن لکھیں یا چنیں، پھر نیچے سے کام چنیں۔ (متن Anthropic کو بھیجا جائے گا)"))
            listOf(
                "✍️ املا اور گرامر درست کریں" to "Correct spelling, grammar and punctuation. Keep the meaning and language.",
                "👔 رسمی انداز میں لکھیں" to "Rewrite in a polished, formal professional tone, in the same language.",
                "🌐 انگریزی میں ترجمہ" to "Translate into English.",
                "🌐 اردو میں ترجمہ" to "Translate into Urdu, using Urdu script.",
                "📰 خبر کی صورت میں" to "Rewrite as a concise, neutral news report paragraph in Urdu. Do not add facts that are not in the text.",
                "📏 مختصر کریں" to "Summarize briefly in the same language.",
                "➕ تفصیل بڑھائیں" to "Expand with more detail and better vocabulary, in the same language, without inventing facts."
            ).forEach { (n, ins) -> list.addView(phraseBtn(n) { runAi(key, ins) }) }
            list.addView(phraseBtn("↩ پہلی حالت میں لائیں", cAlt) {
                val a = aiBackup; val r = aiResult
                if (a != null && r != null) {
                    currentInputConnection?.deleteSurroundingText(r.length, 0); put(a)
                    aiBackup = null; aiResult = null
                } else toast("واپس لانے کو کچھ نہیں")
            })
        }
        addList(list)
    }

    private fun runAi(key: String, instruction: String) {
        val ic = currentInputConnection ?: return
        val sel = ic.getSelectedText(0)?.toString()
        val src = if (sel.isNullOrEmpty()) ic.getTextBeforeCursor(600, 0)?.toString().orEmpty() else sel
        val wasSel = !sel.isNullOrEmpty()
        if (src.isBlank()) { toast("پہلے ٹیکسٹ باکس میں کچھ لکھیں"); return }
        toast("AI کام کر رہا ہے…")
        AiHelper.run(key, instruction, src) { res, err ->
            val c = currentInputConnection
            if (res != null && c != null) {
                if (!wasSel) c.deleteSurroundingText(src.length, 0)
                c.commitText(res, 1)
                aiBackup = src; aiResult = res
            } else toast(err ?: "خرابی")
        }
    }
}
