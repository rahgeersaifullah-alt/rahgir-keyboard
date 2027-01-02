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
import java.util.Locale
import android.icu.text.SimpleDateFormat as IcuDateFormat
import android.icu.util.ULocale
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
import org.json.JSONObject
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import android.text.Editable
import android.text.TextWatcher
import android.text.InputType
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.BaseAdapter
import android.widget.GridView
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File

class RahgirIME : InputMethodService() {

    private lateinit var root: LinearLayout
    private val h = Handler(Looper.getMainLooper())
    private var lang = "ur"          // ur | sk | en
    private var shift = false
    private var mode = 0             // 0 حروف 1 فقرے 2 تلاش 3 ایموجی 4 کلپ بورڈ 5 علامات 6 AI
    private var cat = 0
    private var emojiSel = 1
    private var emojiCategory = 0
    private var emojiStripOpen = false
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
    private var calcTab = 0
    private var calcDob = Calendar.getInstance().apply { set(2000, 0, 1) }
    private var landUnit = 0
    private var areaFrom = 0
    private var areaTo = 1
    private var landInputValue = ""
    private var areaInputValue = ""
    private var activeCalcInput: EditText? = null
    private var calcLandValue = ""
    private var calcAreaValue = ""
    private var calcFinanceAmount = ""
    private var calcFinancePercent = ""
    private var calcFinanceCount = ""
    private var lastSpaceAt = 0L
    private var statusDate: TextView? = null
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
    private var calendarTicker: TextView? = null
    private var prayerDateOffset = 0
    private fun prayerFiqh(): String = prefs.getString("prayer_fiqh", "hanafi")?.takeIf { it == "jafari" } ?: "hanafi"
    private var prayerBusy = false
    private var prayerResult: JSONObject? = null
    private var prayerError = ""
    private var prayerRequestKey = ""
    @Volatile private var weatherDisplay = ""
    @Volatile private var weatherBusy = false
    @Volatile private var weatherLastAttempt = 0L
    private var calendarMonthBusy = false
    private var calendarMonthData: JSONArray? = null
    private var calendarMonthError = ""
    private var calendarMonthRequestKey = ""
    private var calSelectedDay = 0
    private var one = 0                 // ایک ہاتھ کا موڈ: 0 بند، 1 بایاں، 2 دایاں
    private var accent = 0
    private var nast = true
    private var updateToolView: View? = null
    private var sugBox: LinearLayout? = null
    private var sugScroll: View? = null
    private var titlesWrap: View? = null
    private val sugRun = Runnable { fillSuggestions(); updateCount(); autoCapCheck() }
    private val nastaliq: Typeface? by lazy {
        try { Typeface.createFromAsset(assets, "NotoNastaliqUrdu.ttf") } catch (e: Exception) { null }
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
    private var isPw = false
    private var aiBackup: String? = null
    private var aiResult: String? = null
    private val prefs by lazy { getSharedPreferences("rahgir", MODE_PRIVATE) }

    private var dark = true
    private var themeIndex = 0
    private var expanded = false
    private var kh = 44
    private var vib = true
    private var cBg = 0; private var cKey = 0; private var cAlt = 0; private var cFg = 0
    private var cAcc = 0; private var cAccFg = 0; private var cSar = 0
    private var cStroke = 0; private var cGold = 0; private var cBar = 0

    private val ur = listOf("قوعرتےءیہپ", "اسدفگحجکل", "زشچطبنمںھ", "ٹڈڑثذضظغخص")
    private val sarExtra = "ٻڄڳݙڱݨ"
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
        themeIndex = prefs.getInt("theme_index", if (prefs.getBoolean("dark", true)) 0 else 1).coerceIn(0, 6)
        dark = themeIndex in setOf(0, 2, 3, 4, 5)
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
        // سات الگ تھیم؛ ہر تھیم کا رنگی نظام ایک ہی جگہ سے کنٹرول ہوتا ہے۔
        val palettes = listOf(
            listOf("#0A1220", "#1A2437", "#141D2E", "#0F1828", "#2B3A55", "#F2F5FA", "#E8C46A", "#16A34A", "#15803D", "#F0A15C"),
            listOf("#E8EDF3", "#FFFFFF", "#D5DEE8", "#F6F8FB", "#C5D0DD", "#0F172A", "#8A5F00", "#16A34A", "#15803D", "#B4540A"),
            listOf("#071B2B", "#10334A", "#0C293D", "#092438", "#24516B", "#EAF7FF", "#8ED8F5", "#0EA5E9", "#0284C7", "#67D5C5"),
            listOf("#09251D", "#153B2E", "#102F25", "#0D2C22", "#2B5A45", "#ECFDF5", "#B7E4C7", "#22C55E", "#15803D", "#F0B37E"),
            listOf("#211533", "#34234A", "#2B1D3D", "#281B38", "#59416F", "#F7F0FF", "#E9C7FF", "#A855F7", "#7E22CE", "#F0A15C"),
            listOf("#2A1720", "#422432", "#351D29", "#301A25", "#674052", "#FFF1F5", "#FFC7D8", "#EC4899", "#BE185D", "#F7B267"),
            listOf("#FFF4E5", "#FFFFFF", "#F4DFC3", "#FFF8EF", "#E8C9A0", "#3B2818", "#9A5B16", "#F59E0B", "#D97706", "#B45309")
        )
        val colors = palettes[themeIndex]
        cBg = p(colors[0]); cKey = p(colors[1]); cAlt = p(colors[2]); cBar = p(colors[3])
        cStroke = p(colors[4]); cFg = p(colors[5]); cGold = p(colors[6])
        val accs = listOf("#16A34A" to "#15803D", "#3B82F6" to "#1D4ED8", "#A855F7" to "#7E22CE", "#EF4444" to "#B91C1C")
        cAcc = p(if (themeIndex == 0 || themeIndex == 1) accs[accent.coerceIn(0, 3)].let { if (dark) it.first else it.second } else colors[7])
        cAccFg = p("#FFFFFF")
        cSar = p(colors[9])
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
    private fun keyShape(c: Int): android.graphics.drawable.Drawable {
        // Raised 3D key: dark lower rim + softly highlighted upper face.
        val base = GradientDrawable().apply {
            setColor(blend(c, Color.BLACK, 0.48f))
            cornerRadius = dp(kr + 2).toFloat()
        }
        val face = GradientDrawable().apply {
            if (kg == 1) {
                setColors(intArrayOf(blend(c, Color.WHITE, 0.22f), blend(c, Color.BLACK, 0.04f)))
                setOrientation(GradientDrawable.Orientation.TOP_BOTTOM)
            } else setColor(c)
            cornerRadius = dp(kr).toFloat()
            setStroke(dp(if (kb > 0) kb else 1), if (kb > 0) cStroke else blend(c, Color.WHITE, 0.30f))
        }
        return android.graphics.drawable.LayerDrawable(arrayOf(base, face)).apply {
            setLayerInset(1, 0, 0, 0, dp(4))
        }
    }

    private fun btn(label: String, w: Float = 1f, bg: Int = cKey, fg: Int = cFg,
                    alts: String? = null, onClick: () -> Unit): Button = KeyButton(this).apply {
        text = label; textSize = 22f; isAllCaps = false
        gravity = Gravity.CENTER
        includeFontPadding = false
        minHeight = 0; minimumHeight = 0
        setTextColor(fg); background = keyShape(bg)
        elevation = dp(6).toFloat(); translationZ = 0f; stateListAnimator = null
        // Keep key bounds and position identical in pressed and released states.
        scaleX = 1f; scaleY = 1f; translationY = 0f
        if (hints && alts != null && alts.isNotEmpty()) {
            keyHint = (if (alts[0].isHighSurrogate() && alts.length > 1) alts.substring(0, 2) else alts.substring(0, 1)).let { if (isMark(it[0])) "\u0640" + it else it }
            keyHintColor = cGold
        }
        minWidth = 0; minimumWidth = 0; setPadding(0, 0, 0, 0)
        layoutParams = LinearLayout.LayoutParams(0, dp(kh), w).apply { setMargins(dp(2), dp(2), dp(2), dp(2)) }
        setOnClickListener {
            feedback(it)
            onClick()
        }
        if (alts != null) setOnLongClickListener { showAlts(it, alts); true }
        if (flash) setOnTouchListener { v, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { v.background = keyShape(cAcc); (v as Button).setTextColor(cAccFg) }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { v.background = keyShape(bg); (v as Button).setTextColor(fg) }
            }
            false
        }
    }

    private fun row(views: List<View>) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        layoutDirection = View.LAYOUT_DIRECTION_LTR
        clipChildren = false
        clipToPadding = false
        // Fixed row geometry: keys keep their allocated bounds when pressed/selected.
        views.forEach { child ->
            child.scaleX = 1f
            child.scaleY = 1f
            child.translationX = 0f
            child.translationY = 0f
            addView(child)
        }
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
    private fun refreshSug() { h.removeCallbacks(sugRun); h.post(sugRun) }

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
        // Update notices belong only in the app's Updates screen.
        // Keep the keyboard suggestion row reserved for actual word suggestions.
        val show = sug.isNotEmpty()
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
        EditorInfo.IME_ACTION_SEND -> "بھیجیں"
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

    private fun cycleLang() {
        val extra = prefs.getString("extra_lang", "").orEmpty()
        val order = listOf("ur", "sk", "en") + listOfNotNull(extra.takeIf { it.isNotBlank() })
        val i = order.indexOf(lang).let { if (it < 0) 0 else it }
        lang = order[(i + 1) % order.size]
        prefs.edit().putString("keyboard_lang", lang).apply()
        shift = false; caps = false; page = 0; mode = 0; render()
    }

    // Optional Pakistani language packs are separate from the original three layouts.
    private fun languagePicker() {
        try {
            val wrap = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(8), dp(14), dp(4))
            }
            val search = EditText(this).apply {
                hint = "زبان تلاش کریں / Search language"
                isSingleLine = true
            }
            val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            val scroll = ScrollView(this).apply { addView(list) }
            val dialog = android.app.AlertDialog.Builder(this)
                .setTitle("پاکستانی زبانیں / Optional languages")
                .setView(wrap)
                .setNegativeButton("بند کریں / Close", null)
                .create()

            fun fill(query: String) {
                list.removeAllViews()
                val q = query.trim()
                val selected = prefs.getString("extra_lang", "").orEmpty()
                val base = listOf(
                    LanguagePack("ur", "اردو", "Urdu", emptyList()),
                    LanguagePack("sk", "سرائیکی", "Saraiki", emptyList()),
                    LanguagePack("en", "English", "English", emptyList())
                )
                val entries = base + LanguagePacks.all
                entries.filter { pack ->
                    q.isBlank() || pack.nameUr.contains(q, true) || pack.nameEn.contains(q, true)
                }.forEach { pack ->
                    val isBase = pack.code == "ur" || pack.code == "sk" || pack.code == "en"
                    val isChosen = if (isBase) lang == pack.code else selected == pack.code
                    val label = if (isBase) {
                        (if (isChosen) "✓  " else "") + pack.nameUr + " · " + pack.nameEn + "  (بنیادی)"
                    } else {
                        (if (isChosen) "✓  " else "+  ") + pack.nameUr + " · " + pack.nameEn +
                            if (isChosen) "  (چوتھی زبان)" else "  (شامل کریں)"
                    }
                    val b = Button(this).apply {
                        text = label
                        isAllCaps = false
                        setTextColor(cFg)
                        background = keyShape(if (isChosen) cAcc else cKey)
                        setOnClickListener {
                            if (isBase) {
                                lang = pack.code
                            } else {
                                prefs.edit().putString("extra_lang", pack.code).apply()
                                lang = pack.code
                            }
                            prefs.edit().putString("keyboard_lang", lang).apply()
                            shift = false; caps = false; page = 0; mode = 0
                            dialog.dismiss()
                            render()
                        }
                    }
                    list.addView(b, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(46)).apply {
                        setMargins(0, dp(2), 0, dp(2))
                    })
                }
                if (list.childCount == 0) list.addView(note("کوئی زبان نہیں ملی۔ / No language found."))
                val currentExtra = LanguagePacks.find(selected)
                if (currentExtra != null && (q.isBlank() || currentExtra.nameUr.contains(q, true) || currentExtra.nameEn.contains(q, true))) {
                    val remove = Button(this).apply {
                        text = "چوتھی زبان ہٹائیں: ${currentExtra.nameUr}  ×"
                        isAllCaps = false
                        setTextColor(cFg)
                        background = keyShape(cAlt)
                        setOnClickListener {
                            prefs.edit().remove("extra_lang").apply()
                            if (lang == currentExtra.code) lang = "ur"
                            prefs.edit().putString("keyboard_lang", lang).apply()
                            dialog.dismiss()
                            render()
                        }
                    }
                    list.addView(remove, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(44)))
                }
            }
            wrap.addView(search)
            wrap.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(300)))
            dialog.setOnShowListener { fill(search.text?.toString().orEmpty()) }
            dialog.show()
            search.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { fill(s?.toString().orEmpty()) }
                override fun afterTextChanged(s: Editable?) {}
            })
        } catch (e: Exception) {
            android.util.Log.e("RahgirIME", "Language picker failed", e)
            toast("زبانوں کی فہرست کھولنے میں مسئلہ؛ موجودہ زبان برقرار ہے۔")
        }
    }

    private fun toggle(m: Int) { mode = if (mode == m) 0 else m; render() }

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
        stateListAnimator = null; elevation = dp(6).toFloat(); translationZ = 0f
        scaleX = 1f; scaleY = 1f; translationY = 0f
        val rep = object : Runnable { override fun run() { del(); h.postDelayed(this, 60) } }
        setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    feedback(this); del(); h.postDelayed(rep, 400)
                    if (flash) { background = keyShape(cAcc); setTextColor(cAccFg); scaleX = 1f; scaleY = 1f; translationY = 0f; elevation = dp(6).toFloat() }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    h.removeCallbacks(rep)
                    if (flash) { background = keyShape(cAlt); setTextColor(cFg); scaleX = 1f; scaleY = 1f; translationY = 0f; elevation = dp(6).toFloat() }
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
        if (BuildConfig.PLAY_STORE_DISTRIBUTION) {
            prefs.edit().putBoolean("upd_available", false).apply()
            h.post { refreshUpdateTool() }
            return
        }
        val now = System.currentTimeMillis()
        if (now - prefs.getLong("upd_checked", 0L) < 1L * 3600L * 1000L) return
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
                    val assets = j.optJSONArray("assets")
                    var apkAvailable = false
                    if (assets != null) {
                        for (index in 0 until assets.length()) {
                            if (assets.optJSONObject(index)?.optString("name") == "rahgeer-keyboard-direct.apk") {
                                apkAvailable = true
                                break
                            }
                        }
                    }
                    val available = apkAvailable && remote > installedCode()
                    prefs.edit().putInt("upd_remote", remote).putBoolean("upd_available", available).apply()
                    h.post {
                        refreshUpdateTool()
                        fillSuggestions()
                    }
                }
            } catch (e: Exception) {}
        }.start()
    }

    private fun refreshUpdateTool() {
        val v = updateToolView ?: return
        val available = prefs.getBoolean("upd_available", false)
        v.background = keyShape(if (available) Color.parseColor("#16A34A") else cAlt)
        (v as? LinearLayout)?.let { box ->
            for (i in 0 until box.childCount) {
                (box.getChildAt(i) as? TextView)?.setTextColor(if (available) Color.WHITE else cFg)
            }
        }
    }

    private fun openSettings() {
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    // ---------- الگ پینل ماڈیولز ----------
    private fun panelButton(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label; isAllCaps = false; textSize = 14f
            setOnClickListener { action() }
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(42)).apply { setMargins(dp(3), dp(3), dp(3), dp(3)) }
        }
    private fun panelTitle(title: String) { root.addView(note(title)) }

    private fun renderSearch() {
        panelTitle("تلاش — الفاظ اور تجاویز")
        val q = sq.trim()
        val matches = (Words.ur + Words.sk + Words.en).filter { q.isNotEmpty() && it.contains(q, true) }.distinct().take(24)
        if (q.isEmpty()) root.addView(note("حروف سے تلاش لکھیں۔"))
        matches.forEach { word -> root.addView(panelButton(word) { currentInputConnection?.commitText(word, 1); sq = ""; mode = 0; render() }) }
        root.addView(panelButton("تلاش صاف کریں") { sq = ""; render() })
        root.addView(panelButton("کی بورڈ پر واپس") { mode = 0; sq = ""; render() })
    }

    // فوری ایموجیز کی پٹی؛ تمام اہم زمروں سے منتخب ایموجیز اوپر دکھتے ہیں۔
    // مکمل فہرست الگ گرڈ میں دستیاب رہتی ہے۔
    private fun renderEmojiStrip() {
        val categories = try { EmojiCatalog.load(this) } catch (_: Exception) { emptyList() }
        if (categories.isEmpty()) {
            root.addView(note("ایموجی فہرست دستیاب نہیں۔"))
            return
        }
        val quickSymbols = categories
            .filterNot { it.name == "Rahgeer" }
            .flatMap { category -> category.symbols.take(6) }
            .distinct()
            .take(64)
        val strip = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = shape(cBar, cStroke, 10)
            setPadding(dp(3), dp(2), dp(3), dp(2))
        }
        strip.addView(row(listOf(
            note("فوری ایموجیز"),
            smallBtn("تمام ایموجیز", 1f, 32, cAcc, cAccFg, 11f) {
                emojiStripOpen = false; mode = 3; render()
            }
        )))
        val symbolsScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(46))
            addView(LinearLayout(this@RahgirIME).apply {
                orientation = LinearLayout.HORIZONTAL
                quickSymbols.forEach { symbol ->
                    addView(Button(this@RahgirIME).apply {
                        text = symbol; textSize = 23f; isAllCaps = false
                        minWidth = dp(40); minimumWidth = dp(40)
                        minHeight = dp(42); minimumHeight = dp(42)
                        setPadding(0, 0, 0, 0); setTextColor(cFg)
                        background = shape(cKey, cStroke, 8)
                        setOnClickListener {
                            currentInputConnection?.commitText(symbol, 1)
                            refreshSug()
                        }
                    }, LinearLayout.LayoutParams(dp(42), dp(42)).apply {
                        setMargins(dp(1), 0, dp(1), 0)
                    })
                }
            })
        }
        strip.addView(symbolsScroll)
        root.addView(strip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            setMargins(0, dp(2), 0, dp(3))
        })
    }

    private fun renderEmoji() {
        panelTitle("ایموجی — تمام کیٹیگریز")
        val categories = try {
            EmojiCatalog.load(this)
        } catch (e: Exception) {
            root.addView(note("ایموجی فہرست لوڈ نہیں ہو سکی۔"))
            root.addView(panelButton("واپس") { mode = 0; render() })
            return
        }
        if (categories.isEmpty()) {
            root.addView(note("ایموجی فہرست خالی ہے۔"))
            root.addView(panelButton("واپس") { mode = 0; render() })
            return
        }
        emojiCategory = emojiCategory.coerceIn(0, categories.lastIndex)
        fun categoryLabel(name: String): String = when (name) {
            "Smileys & Emotion" -> "😊 مسکراہٹیں"
            "People & Body" -> "👋 لوگ"
            "Animals & Nature" -> "🐾 جانور"
            "Food & Drink" -> "🍎 کھانا"
            "Travel & Places" -> "🚗 سفر"
            "Activities" -> "⚽ کھیل"
            "Objects" -> "💡 اشیاء"
            "Symbols" -> "❤️ علامات"
            "Flags - Islamic countries" -> "☪️ اسلامی ممالک"
            "Flags - Other countries" -> "🌍 دیگر ممالک"
            "Rahgeer" -> "🌙 راہگیر خصوصی"
            else -> name
        }
        val chips = ArrayList<Button>(categories.size)
        val selectedInfo = note("")
        val grid = GridView(this).apply {
            numColumns = 8
            columnWidth = dp(40)
            stretchMode = GridView.STRETCH_COLUMN_WIDTH
            horizontalSpacing = dp(2)
            verticalSpacing = dp(2)
            isVerticalScrollBarEnabled = true
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        var selected = categories[emojiCategory]
        val adapter = object : BaseAdapter() {
            override fun getCount(): Int = selected.symbols.size
            override fun getItem(position: Int): String = selected.symbols[position]
            override fun getItemId(position: Int): Long = position.toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val button = (convertView as? Button) ?: Button(this@RahgirIME).apply {
                    isAllCaps = false
                    minWidth = 0; minimumWidth = 0; minHeight = 0; minimumHeight = 0
                    setPadding(0, 0, 0, 0)
                    setTextColor(cFg)
                    background = shape(cKey, cStroke, 8)
                    gravity = Gravity.CENTER
                }
                val emoji = getItem(position)
                button.text = emoji
                button.tag = emoji
                button.textSize = if (selected.name == "Rahgeer") 22f else 22f
                if (selected.name == "Rahgeer") button.background = shape(cKey, cGold, 16)
                button.setOnClickListener {
                    val value = it.tag as? String ?: return@setOnClickListener
                    currentInputConnection?.commitText(value, 1)
                    refreshSug()
                }
                return button
            }
        }
        grid.adapter = adapter
        fun showCategory(index: Int) {
            emojiCategory = index
            selected = categories[index]
            selectedInfo.text = "${categoryLabel(selected.name)}  •  ${selected.symbols.size}"
            grid.numColumns = if (selected.name == "Rahgeer") 1 else 8
            chips.forEachIndexed { i, button ->
                val active = i == index
                button.setTextColor(if (active) cAccFg else cFg)
                button.background = shape(if (active) cAcc else cKey, cStroke, 16)
            }
            adapter.notifyDataSetChanged()
            grid.setSelection(0)
        }
        val categoryStrip = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(42))
            addView(LinearLayout(this@RahgirIME).apply {
                orientation = LinearLayout.HORIZONTAL
                categories.forEachIndexed { index, category ->
                    val button = chip(categoryLabel(category.name), if (index == emojiCategory) cAcc else cKey,
                        if (index == emojiCategory) cAccFg else cFg) {
                        if (index != emojiCategory) showCategory(index)
                    }
                    chips.add(button)
                    addView(button)
                }
            })
        }
        root.addView(categoryStrip)
        root.addView(selectedInfo)
        root.addView(grid)
        showCategory(emojiCategory)
        root.addView(panelButton("واپس") { mode = 0; render() })
    }

    private fun renderClip() {
        panelTitle("کلپ بورڈ — تازہ ترین پہلے")
        ClipStore.load(prefs)
        ClipStore.slots.forEachIndexed { index, value ->
            if (value != null) root.addView(panelButton("${index + 1}. $value") {
                currentInputConnection?.commitText(value, 1)
            }.apply { setOnLongClickListener { ClipStore.removeAt(prefs, index); render(); true } })
        }
        root.addView(panelButton("فہرست صاف کریں") { ClipStore.clear(prefs); render() })
        root.addView(row(listOf(
            smallBtn("کی بورڈ", 1.2f, 36, cAlt, cFg, 10f) { mode = 0; render() },
            smallBtn("بھیجیں", 1.2f, 36, Color.rgb(190, 35, 45), Color.WHITE, 10f) { doAction() },
            smallBtn("↵", 0.8f, 36, cAcc, cAccFg, 13f) { enter() },
            smallBtn("واپس", 1.1f, 36, cAlt, cFg, 10f) { mode = 0; render() }
        )))
    }

    private fun renderAi() {
        panelTitle("AI تحریری مدد — اختیاری")
        val result = aiResult
        if (!result.isNullOrBlank()) {
            root.addView(note(result))
            root.addView(panelButton("نتیجہ لکھیں") { currentInputConnection?.commitText(result, 1); aiResult = null; mode = 0; render() })
        } else {
            root.addView(note("منتخب متن یا کرسر سے پہلے لکھا ہوا متن استعمال ہوگا۔ AI صرف آپ کی اجازت اور API کلید کے ساتھ چلے گا۔"))
            listOf("تحریر بہتر کریں" to "Improve the wording while preserving meaning.", "مختصر کریں" to "Make the text concise.", "اردو میں ترجمہ" to "Translate the text into Urdu.").forEach { (label, instruction) ->
                root.addView(panelButton(label) {
                    val key = prefs.getString("ai_key", "").orEmpty()
                    val selected = currentInputConnection?.getSelectedText(0)?.toString().orEmpty()
                    val input = if (selected.isNotBlank()) selected else currentInputConnection?.getTextBeforeCursor(500, 0)?.toString().orEmpty()
                    if (!prefs.getBoolean("ai_on", false) || key.isBlank() || input.isBlank()) toast("AI اجازت، API کلید اور متن درکار ہیں")
                    else { toast("AI کام کر رہا ہے…"); AiHelper.run(key, instruction, input) { answer, error -> aiResult = answer ?: error ?: "جواب نہیں ملا"; render() } }
                })
            }
        }
        root.addView(panelButton("واپس") { aiResult = null; mode = 0; render() })
    }

    // ---------- ڈرائنگ ----------
    private fun render() {
        popup?.dismiss()
        h.removeCallbacks(titleTick)
        titleView = null; titleCol = null; subBox = null; logoView = null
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
        // اوپر کی پٹی: لوگو + (بدلتا نام یا لفظ تجاویز) + اردو / English / سرائیکی کے تین بٹن
        root.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            addView(logo())
            addView(FrameLayout(this@RahgirIME).apply {
                addView(titlesView(), FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER_VERTICAL))
                addView(chipsScroll(), FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER_VERTICAL))
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            listOf("اردو" to "ur", "English" to "en", "سرائیکی" to "sk").forEach { (n, c) ->
                addView(pill(n, lang == c) {
                    lang = c; prefs.edit().putString("keyboard_lang", c).apply()
                    shift = false; caps = false; page = 0; mode = 0; render()
                })
            }
            LanguagePacks.find(prefs.getString("extra_lang", "").orEmpty())?.let { extra ->
                addView(pill(extra.nameUr, lang == extra.code) {
                    lang = extra.code; prefs.edit().putString("keyboard_lang", lang).apply()
                    shift = false; caps = false; page = 0; mode = 0; render()
                })
            }
        })
        if (expanded) root.addView(toolbar())
        if (expanded) root.addView(statusRow())
        if (mode == 0 && emojiStripOpen) renderEmojiStrip()
        when (mode) {
            0 -> renderKeys(); 1 -> renderPhrases(); 2 -> renderSearch()
            3 -> renderEmoji(); 4 -> renderClip(); 5 -> renderSym(); 7 -> renderMarks(); 8 -> renderCalendar(); 9 -> renderCalc(); 10 -> renderCalendarList(); 11 -> renderPrayerTimes(); else -> renderAi()
        }
        // انٹر/سینڈ کا ایک بڑا اضافی بار نہیں؛ ہر متعلقہ موڈ کا ایکشن نیچے چھوٹے کلید کی صورت میں ہے۔
    }

    // زبان کے تین چھوٹے بٹن (جگہ کم لیتے ہیں تاکہ نام پورا نظر آئے)
    private fun pill(t: String, on: Boolean, onClick: () -> Unit) = Button(this).apply {
        text = t; textSize = 11f; isAllCaps = false; minWidth = 0; minimumWidth = 0; minHeight = 0; minimumHeight = 0
        setPadding(dp(5), 0, dp(5), 0)
        setTextColor(if (on) cAccFg else cFg)
        background = keyShape(if (on) cAcc else cKey)
        elevation = dp(4).toFloat(); translationZ = dp(1).toFloat()
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(30)).apply { setMargins(dp(1), 0, dp(1), 0) }
        setOnClickListener { onClick() }
    }

    // اپنی تصویر ہو تو وہ دکھتی ہے، اور ہر چوتھی تبدیلی پر راہگیر کا لوگو آ جاتا ہے
    private fun setLogoImage() {
        val v = logoView ?: return
        val u = if (tick % 4 != 3) userBmp else null
        v.scaleType = if (u != null) ImageView.ScaleType.CENTER_CROP else ImageView.ScaleType.FIT_CENTER
        if (u != null) v.setImageBitmap(u) else v.setImageResource(R.drawable.rahgeer_keyboard_logo)
    }

    // لوگو پر ٹیپ کرنے سے اوپر کے سارے اختیارات کھلتے اور بند ہوتے ہیں
    private fun logo(): View {
        val img = ImageView(this).apply {
            userBmp = try { BitmapFactory.decodeFile(File(filesDir, "user_logo.jpg").path) } catch (e: Exception) { null }
            logoView = this
            scaleType = ImageView.ScaleType.FIT_CENTER
            background = GradientDrawable().apply { setShape(GradientDrawable.RECTANGLE); cornerRadius = dp(11).toFloat(); setColor(Color.TRANSPARENT); setStroke(dp(1), cGold) }
            elevation = dp(6).toFloat()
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
            addView(img, FrameLayout.LayoutParams(dp(54), dp(50)).apply { setMargins(dp(2), dp(2), dp(2), dp(4)) })
            addView(badge, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM or Gravity.END))
            layoutParams = LinearLayout.LayoutParams(dp(58), dp(54)).apply { setMargins(0, 0, dp(3), 0) }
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
                text = "RAHGEER KEYBOARD"; textSize = 14f; setTypeface(null, Typeface.BOLD); setTextColor(cGold); maxLines = 1; letterSpacing = 0.035f; setShadowLayer(dp(3).toFloat(), 0f, dp(2).toFloat(), Color.BLACK)
            })
            val tv = TextView(this@RahgirIME).apply {
                text = titleTexts[titleIdx]; textSize = 11f; setTypeface(null, Typeface.BOLD); setShadowLayer(dp(2).toFloat(), 0f, dp(1).toFloat(), Color.BLACK)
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
        val updateAlert = label == "اپ ڈیٹ" && prefs.getBoolean("upd_available", false)
        background = keyShape(if (updateAlert) Color.parseColor("#16A34A") else if (on) blend(cKey, cGold, 0.18f) else cAlt)
        if (label == "اپ ڈیٹ") updateToolView = this
        elevation = dp(3).toFloat(); translationZ = dp(1).toFloat()
        addView(TextView(this@RahgirIME).apply { text = icon; textSize = 18f; gravity = Gravity.CENTER; setTextColor(if (updateAlert) Color.WHITE else cFg) })
        addView(TextView(this@RahgirIME).apply {
            text = label; textSize = 10f; gravity = Gravity.CENTER; maxLines = 1
            setTextColor(if (updateAlert) Color.WHITE else if (on) cGold else cFg)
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

    // صارف اپنی پسند کے سات رنگین تھیمز میں سے انتخاب کر سکتا ہے۔
    private fun showThemePicker() {
        val names = arrayOf("مڈنائٹ ڈارک", "کلاسک وائٹ", "اوشن بلیو", "فاریسٹ گرین", "رائل پرپل", "روز پنک", "سن رائز")
        android.app.AlertDialog.Builder(this)
            .setTitle("کی بورڈ تھیم منتخب کریں")
            .setSingleChoiceItems(names, themeIndex) { dialog, which ->
                themeIndex = which
                prefs.edit().putInt("theme_index", which).putBoolean("dark", which != 1 && which != 6).apply()
                loadPrefs()
                render()
                dialog.dismiss()
            }
            .setNegativeButton("بند کریں", null)
            .show()
    }

    // بٹنوں کی پٹی دائیں بائیں سرکتی ہے
    private fun toolbar(): View = HorizontalScrollView(this).apply {
        isHorizontalScrollBarEnabled = false
        background = shape(cBar, cStroke, 12)
        addView(row(listOf(
            tool("🌐", "زبان تبدیل") { languagePicker() },
            tool("✨", "AI مدد", mode == 6) { toggle(6) },
            tool("📝", "جملے", mode == 1 || mode == 2) { toggle(1) },
            tool("😊", "ایموجی", emojiStripOpen) { emojiStripOpen = !emojiStripOpen; mode = 0; render() },
            tool("📋", "کلپ بورڈ", mode == 4) { toggle(4) },
            tool(if (listening) "⏹" else "🎤", if (listening) "رکیں" else "مائیک", listening) { startVoice() },
            tool("📅", "کیلنڈر", mode == 8 || mode == 10) {
                if (mode == 8 || mode == 10) mode = 0
                else { calToday(); calendarMonthRequestKey = ""; mode = 8 }
                render()
            },
            tool("🕌", "نماز", mode == 11) { mode = if (mode == 11) 0 else 11; prayerDateOffset = 0; loadPrayerTimes(); render() },
            tool("🧮", "کیلکولیٹر", mode == 9) { toggle(9) },
            tool("↶", "واپس") { ctrlKey(KeyEvent.KEYCODE_Z, false) },
            tool("↷", "آگے") { ctrlKey(KeyEvent.KEYCODE_Z, true) },
            tool("🎨", "تھیم") { showThemePicker() },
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
    private fun allPhrases() = Phrases.categories.flatMap { it.second } + mine()

    // ---------- حروف ----------
    private fun letter(c: Char): Button {
        val ch = if (shift) c.uppercaseChar() else c
        return btn("$ch", alts = altOf(c)) { put("$ch"); if (shift && !caps) { shift = false; render() } }
    }
    private fun uletter(c: Char) = btn("$c", alts = altOf(c)) { put("$c") }.also {
        nastaliq?.let { font -> it.typeface = font }
        it.textSize = 21f
        it.includeFontPadding = false
        (it as? KeyButton)?.centerInk = true
    }

    private fun renderKeys() {
        val optionalPack = LanguagePacks.find(lang)
        if (optionalPack != null) {
            val letters = optionalPack.letters
            letters.chunked(10).forEachIndexed { index, group ->
                val keys = group.map { glyph ->
                    btn(glyph, 1f, cKey, cFg) { put(glyph) }.apply {
                        textSize = if (glyph.length > 1) 17f else 21f
                        includeFontPadding = false
                        if (hasUrdu(glyph)) nastaliq?.let { typeface = it }
                        (this as? KeyButton)?.centerInk = true
                    }
                }
                root.addView(row(if (index == 0) keys + backBtn(1.05f) else keys))
            }
            root.addView(row(listOf(
                btn("؟", 1f, cAlt) { put("؟") },
                btn("،", 1f, cAlt) { put("،") },
                btn("۔", 1f, cAlt) { put("۔") },
                btn("َ", 1f, cAlt) { put("َ") },
                btn("ِ", 1f, cAlt) { put("ِ") },
                btn("ُ", 1f, cAlt) { put("ُ") },
                btn("ء", 1f, cAlt) { put("ء") },
                btn("➤", 1.2f, Color.rgb(190, 35, 45), Color.WHITE) { doAction() },
                btn("↵", 1.1f, cAcc, cAccFg) { enter() }
            )))
        } else if (lang == "en") {
            root.addView(row(en[0].map { letter(it) } + backBtn(1.05f)))
            root.addView(row(en[1].map { letter(it) }))
            root.addView(row(listOf(btn(if (caps) "⇪" else "⇧", 1.4f, if (caps) cGold else if (shift) cAcc else cAlt, if (caps) cBg else if (shift) cAccFg else cFg) { shiftTap() }) +
                en[2].map { letter(it) } + btn("↵", 1.05f, cAcc, cAccFg) { enter() }))
        } else {
            val pg = btn("⇆", 1.2f, if (page == 1) cAcc else cAlt, if (page == 1) cAccFg else cFg) { page = 1 - page; render() }.apply { setOnLongClickListener { marksTab = 0; mode = 7; render(); true } }
            if (page == 0) {
                if (honor) {
                    val signs = listOf("\uFDFA" to "صلی اللہ علیہ وسلم", "\u0611" to "علیہ السلام", "\u0613" to "رضی اللہ تعالیٰ عنہ",
                        "\u0612" to "رحمۃ اللہ علیہ", "\uFDFB" to "جل جلالہ", "\uFDF2" to "اللہ")
                    root.addView(row(signs.map { (sg, full) ->
                        smallBtn(if (isMark(sg[0])) "\u0640" + sg else sg, 1f, 40, cAlt, cGold, 24f) { put(sg) }.apply {
                            setOnLongClickListener { put(full); true }
                        }
                    } + smallBtn("اعراب", 1.5f, 40, cAlt, cFg, 14f) { marksTab = 0; mode = 7; render() }))
                }
                root.addView(row(ur[0].map { uletter(it) } + backBtn(1.0f)))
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
                    btn("↵", 1.0f, cAcc, cAccFg) { enter() }))
            }
        }
        val comma = if (lang == "en") "," else "،"
        val dot = if (lang == "en") "." else "۔"
        root.addView(row(listOfNotNull(
            btn("123", 1.4f, cAlt) { mode = 5; render() }.apply { textSize = 14f },
            btn(if (actionCode() == EditorInfo.IME_ACTION_SEND) "➤ SEND" else actionLabel(actionCode()) ?: "➤ SEND",
                 1.35f, Color.rgb(190, 35, 45), Color.WHITE) { doAction() }.apply {
                 textSize = 12f; maxLines = 1; includeFontPadding = false
              },
            if (lang != "en") btn("\uFDFA", 1f, cAlt, cGold) { put("\uFDFA") }.apply {
                textSize = 18f; setOnLongClickListener { put("صلی اللہ علیہ وسلم"); true }
            } else null,
            btn("😊", 0.85f, if (emojiStripOpen) cAcc else cAlt, if (emojiStripOpen) cAccFg else cFg) {
                emojiStripOpen = !emojiStripOpen; render()
            }.apply { textSize = 18f; contentDescription = "ایموجی کھولیں" },
            btn(comma, 0.9f, cAlt) { put(comma) },
            btn("اردو • English • سرائیکی", 3.25f, cAlt) { spaceTap() }.apply {
                textSize = 9.5f; maxLines = 1; includeFontPadding = false
                setOnLongClickListener { languagePicker(); true }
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
            btn("ABC", 1.3f, cAlt) { mode = 0; render() },
            btn(" ", 3.8f, cAlt) { put(" ") },
            backBtn(1.2f),
            btn("➤ SEND", 1.5f, Color.rgb(190, 35, 45), Color.WHITE) { doAction() }.apply { textSize = 11f },
            btn("↵", 1.2f, cAcc, cAccFg) { enter() }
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

    private val clockRun = object : Runnable {
        override fun run() {
            val b = statusClock ?: return
            if (!b.isAttachedToWindow) return
            updateStatus()
            h.postDelayed(this, 15000)
        }
    }
     private fun seasonText(): String {
         return when (Calendar.getInstance().get(Calendar.MONTH)) {
             2, 3, 4 -> "بہار"
             5, 6, 7 -> "گرمی"
             8, 9 -> "خزاں"
             else -> "سردی"
         }
     }

     private fun fetchWeatherIfNeeded() {
         if (!prefs.getBoolean("show_weather", false)) return
         val city = prefs.getString("weather_city", "")?.trim().orEmpty()
         if (city.length < 2) { weatherDisplay = " · شہر منتخب کریں"; return }
         val now = System.currentTimeMillis()
         if (weatherBusy || (now - weatherLastAttempt < 30 * 60 * 1000L && weatherDisplay.isNotEmpty())) return
         weatherBusy = true
         weatherLastAttempt = now
         Thread {
             var result = ""
             try {
                 val q = java.net.URLEncoder.encode(city, "UTF-8")
                 val geo = (URL("https://geocoding-api.open-meteo.com/v1/search?name=" + q + "&count=1&language=ur&format=json").openConnection() as HttpURLConnection).apply {
                     connectTimeout = 8000; readTimeout = 8000; requestMethod = "GET"
                 }
                 val geoJson = JSONObject(geo.inputStream.bufferedReader().use { it.readText() })
                 geo.disconnect()
                 val place = geoJson.optJSONArray("results")?.optJSONObject(0)
                 if (place == null) throw IllegalArgumentException("شہر نہیں ملا")
                 val lat = place.getDouble("latitude")
                 val lon = place.getDouble("longitude")
                 val placeName = place.optString("name", city)
                 val wx = (URL("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,weather_code&timezone=auto").openConnection() as HttpURLConnection).apply {
                     connectTimeout = 8000; readTimeout = 8000; requestMethod = "GET"
                 }
                 val wxJson = JSONObject(wx.inputStream.bufferedReader().use { it.readText() })
                 wx.disconnect()
                 val current = wxJson.getJSONObject("current")
                 val temp = current.getDouble("temperature_2m")
                 val code = current.getInt("weather_code")
                 val desc = when (code) {
                     0 -> "صاف"; 1, 2 -> "جزوی ابر"; 3 -> "ابر آلود"
                     45, 48 -> "دھند"; 51, 53, 55, 56, 57 -> "بوندا باندی"
                     61, 63, 65, 66, 67 -> "بارش"; 71, 73, 75, 77 -> "برف"
                     80, 81, 82 -> "بارش کے چھینٹے"; 85, 86 -> "برف باری"
                     95, 96, 99 -> "گرج چمک"; else -> "موسم دستیاب"
                 }
                 result = " · " + placeName + ": " + desc + " " + String.format(java.util.Locale.US, "%.1f", temp) + "°C"
             } catch (e: Exception) {
                 result = " · موسم دستیاب نہیں"
             }
             weatherDisplay = result
             weatherBusy = false
             h.post { if (statusClock != null && prefs.getBoolean("show_weather", false)) { updateStatus(); updateCount() } }
         }.start()
     }

     private fun updateStatus() {
         statusClock?.text = daysUr[Calendar.getInstance().get(Calendar.DAY_OF_WEEK) - 1] + "   ·   🕐 " + clockText()
        statusDate?.text = fullDates()
        calendarTicker?.apply {
             text = "عیسوی: " + dateStripGregorian() + "  ·  ہجری: " + hijriText(Calendar.getInstance()) + "  ·  بکرمی: " + bikramiText(Calendar.getInstance()) + "  　　▾"
             visibility = if (prefs.getBoolean("show_extra_calendar", false)) View.VISIBLE else View.GONE
         }
    }

    // پوری تحریر کے کل الفاظ اور حروف (کرسر سے پہلے اور بعد کا سارا متن)
    private fun updateCount() {
        val badge = countBadge
        if (isPw) { badge?.visibility = View.GONE; statusCounts?.text = ""; return }
          val ic = currentInputConnection
          val all = ic?.getTextBeforeCursor(50000, 0)?.toString().orEmpty() + ic?.getTextAfterCursor(50000, 0)?.toString().orEmpty()
          val words = all.split(Regex("\\s+")).count { it.isNotEmpty() }
          badge?.visibility = View.GONE
          val paragraphs = all.split(Regex("\\n+")).count { it.isNotBlank() }
          val sentences = if (all.isBlank()) 0 else all.split(Regex("[.!?؟۔؛]+|\\n+")).count { it.isNotBlank() }
          // ترتیب: حروف، الفاظ، پیراگراف، جملے
          val countText = if (cnt) "حروف: " + all.length + " · الفاظ: " + words + " · پیرا: " + paragraphs + " · جملے: " + sentences else ""
          val seasonTextLine = if (prefs.getBoolean("show_season", true)) "موسم: " + seasonText() else ""
          fetchWeatherIfNeeded()
          val weatherEnabled = prefs.getBoolean("show_weather", true)
          val liveWeatherLine = if (weatherEnabled) {
              if (weatherDisplay.isNotBlank()) "درجۂ حرارت: " + weatherDisplay.trim().removePrefix("·").trim()
              else "درجۂ حرارت: شہر منتخب کریں"
          } else ""
          statusCounts?.text = listOf(countText, seasonTextLine, liveWeatherLine).filter { it.isNotBlank() }.joinToString("      ·      ")
    }

    private fun statusRow(): View = LinearLayout(this).apply {
        // مستقل تاریخ کی پٹی: گھڑی/الفاظ کی قطار سے الگ، ہمیشہ نظر آئے۔
        orientation = LinearLayout.VERTICAL
        setPadding(dp(6), dp(2), dp(6), dp(2))
        val open = View.OnClickListener { feedback(it); calY = 0; mode = 10; render() }

        val top = LinearLayout(this@RahgirIME).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
        }
        val a = TextView(this@RahgirIME).apply {
            textSize = 10f; setTextColor(cFg); maxLines = 1
            if (!cnt) visibility = View.INVISIBLE
        }
        val b = TextView(this@RahgirIME).apply {
            textSize = 10f; setTextColor(cGold); maxLines = 1; gravity = Gravity.END
            if (!clk) visibility = View.INVISIBLE
            setOnClickListener(open)
        }
        statusCounts = a; statusClock = b
         top.addView(a, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
             marginEnd = dp(12)
         })
         top.addView(b, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
             marginStart = dp(8)
         })
        addView(top, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val d = TextView(this@RahgirIME).apply {
            textSize = 9.5f
            setTextColor(cGold)
            maxLines = 1
            isSingleLine = true
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            ellipsize = android.text.TextUtils.TruncateAt.END
            setPadding(dp(3), dp(2), dp(3), dp(2))
            setOnClickListener(open)
            contentDescription = "عیسوی، ہجری اور بکرمی تاریخ"
        }
        statusDate = d
        addView(d, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val ticker = TextView(this@RahgirIME).apply {
            textSize = 8.5f; setTextColor(cGold); gravity = Gravity.CENTER
            maxLines = 1; isSingleLine = true; ellipsize = android.text.TextUtils.TruncateAt.MARQUEE
            marqueeRepeatLimit = -1; isSelected = true
            setPadding(dp(4), dp(1), dp(4), dp(1))
            background = shape(cBar, cStroke, 5)
            setOnClickListener(open)
        }
        calendarTicker = ticker
        addView(ticker, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(18)).apply {
            setMargins(dp(2), dp(1), dp(2), dp(1))
        })
         ticker.visibility = if (prefs.getBoolean("show_extra_calendar", false)) View.VISIBLE else View.GONE
        d.visibility = View.VISIBLE
        updateStatus(); updateCount()
        h.removeCallbacks(clockRun); h.postDelayed(clockRun, 15000)
    }

    // ---------- نماز کے اوقات: الگ اور خودمختار پینل ----------
    private fun prayerCity(): PrayerCity {
        val saved = prefs.getString("prayer_city", "pk617") ?: "pk617"
        return PrayerTimesPakistan.cities.firstOrNull { it.id == saved }
            ?: PrayerTimesPakistan.cities.firstOrNull { it.nameEn.equals(saved.replace("-", " "), ignoreCase = true) }
            ?: PrayerTimesPakistan.cities.firstOrNull { it.id == "pk617" }
            ?: PrayerTimesPakistan.cities.first()
    }

    private fun prayerDate(): Calendar = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, prayerDateOffset) }

    private fun loadPrayerTimes(force: Boolean = false) {
        val city = prayerCity()
        val date = prayerDate()
        val fiqh = prayerFiqh()
        val key = city.id + "|" + fiqh + "|" + java.text.SimpleDateFormat("dd-MM-yyyy", Locale.US).format(date.time)
        if (!force && key == prayerRequestKey && (prayerBusy || prayerResult != null)) return
        prayerRequestKey = key
        prayerBusy = true
        prayerError = ""
        prayerResult = null
        Thread {
            try {
                val data = PrayerTimesPakistan.fetch(city, date.time, fiqh)
                val nextDay = Calendar.getInstance().apply { time = date.time; add(Calendar.DAY_OF_YEAR, 1) }
                val nextData = PrayerTimesPakistan.fetch(city, nextDay.time, fiqh)
                data.put("NextFajr", nextData.optJSONObject("timings")?.optString("Fajr").orEmpty())
                h.post {
                    if (prayerRequestKey == key) {
                        prayerResult = data
                        prayerBusy = false
                        prayerError = ""
                        if (mode == 11) render()
                    }
                }
            } catch (e: Exception) {
                h.post {
                    if (prayerRequestKey == key) {
                        prayerBusy = false
                        prayerError = e.message ?: "اوقات حاصل نہیں ہوسکے"
                        if (mode == 11) render()
                    }
                }
            }
        }.start()
    }

    private fun renderPrayerTimes() {
        val city = prayerCity()
        val date = prayerDate()
        val dateLabel = java.text.SimpleDateFormat("EEEE، d MMMM yyyy", Locale("ur", "PK")).format(date.time)
        root.addView(row(listOf(
            smallBtn("کی بورڈ", 0.9f, 34, cAlt, cFg, 10f) { mode = 0; render() },
            smallBtn("ضلع: ${city.nameUr}", 2.1f, 34, cKey, cGold, 10f) { showPrayerCityPicker() },
            smallBtn("تاریخ", 0.9f, 34, cAlt, cGold, 10f) { showPrayerDatePicker() },
            smallBtn("آج", 0.7f, 34, cAcc, cAccFg, 10f) { prayerDateOffset = 0; loadPrayerTimes(true); render() }
        )))
        root.addView(note("صوبہ: ${city.provinceUr} • ضلعی مرکز کے مقامی جغرافیائی نقاط پر حساب"))
        val selectedFiqh = prayerFiqh()
        root.addView(chipRow(listOf("فقہ حنفی", "فقہ جعفری"), if (selectedFiqh == "jafari") 1 else 0) { selected ->
            val nextFiqh = if (selected == 1) "jafari" else "hanafi"
            if (nextFiqh != prayerFiqh()) {
                prefs.edit().putString("prayer_fiqh", nextFiqh).apply()
                prayerRequestKey = ""
                loadPrayerTimes(true)
                render()
            }
        })
        root.addView(TextView(this).apply {
            text = dateLabel
            textSize = 12f; setTextColor(cGold); gravity = Gravity.CENTER
            setPadding(dp(4), dp(5), dp(4), dp(3))
            if (nast) nastaliq?.let { typeface = it }
        })
        root.addView(TextView(this).apply {
            text = if (selectedFiqh == "jafari") "فقہ جعفری • اثنا عشری طریقۂ حساب" else "فقہ حنفی • یونیورسٹی آف اسلامک سائنسز کراچی"
            textSize = 9f; setTextColor(cFg); gravity = Gravity.CENTER
        })
        root.addView(row(listOf(
            smallBtn("◀ پچھلا دن", 1f, 32, cAlt, cFg, 10f) { prayerDateOffset--; loadPrayerTimes(true); render() },
            smallBtn("اگلا دن ▶", 1f, 32, cAlt, cFg, 10f) { prayerDateOffset++; loadPrayerTimes(true); render() },
            smallBtn("تازہ کریں", 0.9f, 32, cAlt, cGold, 10f) { loadPrayerTimes(true); render() }
        )))
        val data = prayerResult
        if (prayerBusy) {
            root.addView(note("نماز کے اوقات حاصل کیے جا رہے ہیں…"))
        } else if (data == null) {
            root.addView(note(if (prayerError.isNotBlank()) "اوقات دستیاب نہیں: $prayerError\nانٹرنیٹ کنکشن چیک کرکے دوبارہ کوشش کریں۔" else "نماز کے اوقات لوڈ ہو رہے ہیں۔"))
            root.addView(smallBtn("دوبارہ کوشش کریں", 1f, 38, cAcc, cAccFg, 11f) { loadPrayerTimes(true); render() })
        } else {
            val timings = data.optJSONObject("timings") ?: JSONObject()
            val hijri = data.optJSONObject("date")?.optJSONObject("hijri")
            val hijriLine = hijri?.let { it.optString("day") + " " + it.optJSONObject("month")?.optString("en").orEmpty() + " " + it.optString("year") + "ھ" }.orEmpty()
            root.addView(TextView(this).apply {
                text = "ہجری تاریخ: $hijriLine"
                textSize = 10f; setTextColor(cGold); gravity = Gravity.CENTER
            })
            val fastingFajr = prayerClock(timings.optString("Fajr", "--"))
            val fastingMaghrib = prayerClock(timings.optString("Maghrib", "--"))
            root.addView(note("روزہ • سحری ختم: $fastingFajr   |   افطار: $fastingMaghrib"))
            root.addView(note("سحری کا آخری وقت فجر کا آغاز ہے، اور افطار غروبِ آفتاب/مغرب کے وقت ہے۔"))
            val entries = listOf(
                "فجر" to "Fajr", "طلوعِ آفتاب" to "Sunrise", "ظہر" to "Dhuhr",
                "عصر" to "Asr", "غروبِ آفتاب / مغرب" to "Maghrib", "عشاء" to "Isha"
            )
            val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            entries.forEachIndexed { index, pair ->
                val raw = prayerClock(timings.optString(pair.second, "--"))
                val endTime = when (pair.second) {
                    "Fajr" -> timings.optString("Sunrise", "--")
                    "Dhuhr" -> timings.optString("Asr", "--")
                    "Asr" -> timings.optString("Maghrib", "--")
                    "Maghrib" -> timings.optString("Isha", "--")
                    "Isha" -> data.optString("NextFajr", "--")
                    else -> "--"
                }
                val formattedEndTime = prayerClock(endTime)
                list.addView(row(listOf(
                    TextView(this).apply {
                        text = pair.first + (if (pair.second == "Sunrise") " (نماز نہیں)" else "")
                        textSize = 11f; setTextColor(cFg); gravity = Gravity.CENTER_VERTICAL
                        if (nast) nastaliq?.let { typeface = it }
                        layoutParams = LinearLayout.LayoutParams(0, dp(30), 1.5f)
                    },
                    TextView(this).apply {
                        text = raw; textSize = 13f; setTypeface(null, Typeface.BOLD)
                        setTextColor(if (index == 0) cGold else cAcc); gravity = Gravity.CENTER
                        layoutParams = LinearLayout.LayoutParams(0, dp(30), 1f)
                    },
                    TextView(this).apply {
                        text = if (pair.second == "Sunrise") "فجر ختم" else "اختتام: $formattedEndTime"
                        textSize = 8f; setTextColor(cGold); gravity = Gravity.CENTER_VERTICAL or Gravity.END
                        layoutParams = LinearLayout.LayoutParams(0, dp(30), 1.4f)
                    }
                )))
            }
            root.addView(ScrollView(this).apply { addView(list) },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
            root.addView(note(if (selectedFiqh == "jafari") "اوقات فقہ جعفری کے حساب سے ہیں۔ یہ مسجد کی جماعت کے اوقات نہیں؛ مقامی مسجد کے اعلان کو ترجیح دیں۔" else "اوقات فقہ حنفی کے حساب سے ہیں۔ یہ مسجد کی جماعت کے اوقات نہیں؛ مقامی مسجد کے اعلان کو ترجیح دیں۔"))
        }
    }

    private fun prayerClock(raw: String): String {
        return try {
            val value = raw.trim().substringBefore(" ")
            val parsed = java.text.SimpleDateFormat("HH:mm", Locale.US).parse(value)
            if (parsed == null) raw else java.text.SimpleDateFormat("hh:mm a", Locale.US).format(parsed)
        } catch (_: Exception) { raw }
    }

    private fun showPrayerCityPicker() {
        // ایک ہی ڈائیلاگ میں صوبہ اور ضلع منتخب کریں؛ ڈائیلاگ بند/دوبارہ کھلنے سے IME کے غائب ہونے کا مسئلہ نہیں ہوگا۔
        val provinces = PrayerTimesPakistan.provinces
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(6), dp(12), dp(4))
        }
        val search = EditText(this).apply {
            hint = "ضلع تلاش کریں"
            textSize = 15f
            isSingleLine = true
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        val list = android.widget.ListView(this)
        val back = Button(this).apply { text = "← صوبوں کی فہرست" }
        var selectedProvince: String? = null
        var visibleDistricts: List<PrayerCity> = emptyList()
        val adapter = android.widget.ArrayAdapter<String>(
            this, android.R.layout.simple_list_item_1, mutableListOf()
        )
        list.adapter = adapter

        val dialog = android.app.AlertDialog.Builder(this)
            .setTitle("صوبہ یا علاقہ منتخب کریں")
            .setView(content)
            .setNegativeButton("بند کریں", null)
            .create()

        fun showProvinces() {
            selectedProvince = null
            search.visibility = View.GONE
            back.visibility = View.GONE
            dialog.setTitle("صوبہ یا علاقہ منتخب کریں")
            adapter.clear()
            adapter.addAll(provinces)
            adapter.notifyDataSetChanged()
        }

        fun showDistricts(province: String, query: String = "") {
            selectedProvince = province
            search.visibility = View.VISIBLE
            back.visibility = View.VISIBLE
            dialog.setTitle("$province — ضلع منتخب کریں")
            visibleDistricts = PrayerTimesPakistan.cities
                .filter { it.provinceUr == province }
                .filter { it.nameUr.contains(query, ignoreCase = true) || it.nameEn.contains(query, ignoreCase = true) }
                .sortedBy { it.nameUr }
            adapter.clear()
            adapter.addAll(visibleDistricts.map { "${it.nameUr}  (${it.nameEn})" })
            adapter.notifyDataSetChanged()
        }

        content.addView(back, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(44)
        ))
        content.addView(search, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(48)
        ))
        content.addView(list, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(340)
        ))

        back.setOnClickListener { search.setText(""); showProvinces() }
        list.setOnItemClickListener { _, _, position, _ ->
            val province = selectedProvince
            if (province == null) {
                val chosenProvince = provinces.getOrNull(position) ?: return@setOnItemClickListener
                search.setText("")
                showDistricts(chosenProvince)
            } else {
                val chosen = visibleDistricts.getOrNull(position) ?: return@setOnItemClickListener
                prefs.edit().putString("prayer_city", chosen.id).apply()
                prayerDateOffset = 0
                prayerRequestKey = ""
                prayerResult = null
                prayerError = ""
                dialog.dismiss()
                loadPrayerTimes(true)
                render()
            }
        }
        search.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                selectedProvince?.let { showDistricts(it, s?.toString()?.trim().orEmpty()) }
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
        showProvinces()
        dialog.show()
    }

    private fun showPrayerDatePicker() {
        val selected = prayerDate()
        android.app.DatePickerDialog(this, { _, year, month, day ->
            val chosen = Calendar.getInstance().apply { set(year, month, day, 12, 0, 0); set(Calendar.MILLISECOND, 0) }
            val today = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 12); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
            prayerDateOffset = ((chosen.timeInMillis - today.timeInMillis) / 86400000L).toInt()
            prayerRequestKey = ""
            loadPrayerTimes(true)
            render()
        }, selected.get(Calendar.YEAR), selected.get(Calendar.MONTH), selected.get(Calendar.DAY_OF_MONTH)).show()
    }

    // ---------- کیلنڈر ----------
    private fun calToday() {
        val c = Calendar.getInstance()
        calY = c.get(Calendar.YEAR); calM = c.get(Calendar.MONTH)
        calSelectedDay = c.get(Calendar.DAY_OF_MONTH)
    }

    private fun smallBtn(label: String, w: Float, hDp: Int, bg: Int, fg: Int, size: Float, onClick: () -> Unit) = Button(this).apply {
        text = label; textSize = size; isAllCaps = false; setTextColor(fg); background = keyShape(bg)
        minWidth = 0; minimumWidth = 0; minHeight = 0; minimumHeight = 0; setPadding(0, 0, 0, 0)
        layoutParams = LinearLayout.LayoutParams(0, dp(hDp), w).apply { setMargins(dp(1), dp(1), dp(1), dp(1)) }
        setOnClickListener { feedback(it); onClick() }
    }

    private fun calendarEnglish(): Boolean =
        (prefs.getString("calendar_language", if (lang == "en") "en" else "ur") ?: "ur") == "en"

    private fun renderCalendarList() {
        val now = Calendar.getInstance()
        val cards = listOf(
            Triple("عیسوی کیلنڈر", dateStripGregorian(), "Gregorian calendar"),
            Triple("ہجری کیلنڈر", hijriText(now), "Islamic lunar calendar"),
            Triple("بکرمی کیلنڈر", bikramiText(now), "Punjabi Bikrami calendar")
        )
        root.addView(TextView(this).apply {
            text = "تین بنیادی کیلنڈر"; textSize = 16f; setTextColor(cGold); gravity = Gravity.CENTER
            setPadding(dp(8), dp(10), dp(8), dp(8)); if (nast) nastaliq?.let { typeface = it }
        })
        cards.forEachIndexed { index, item ->
            root.addView(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                setPadding(dp(10), dp(10), dp(10), dp(10))
                background = shape(if (index == 1) cAcc else cKey, cGold, 16); elevation = dp(5).toFloat()
                addView(TextView(this@RahgirIME).apply {
                    text = item.first; textSize = 13f; setTextColor(if (index == 1) cAccFg else cGold)
                    gravity = Gravity.CENTER; if (nast) nastaliq?.let { typeface = it }
                })
                addView(TextView(this@RahgirIME).apply {
                    text = item.second; textSize = 18f; setTextColor(if (index == 1) cAccFg else cFg)
                    gravity = Gravity.CENTER; setPadding(0, dp(5), 0, dp(2))
                    if (nast) nastaliq?.let { typeface = it }
                })
                addView(TextView(this@RahgirIME).apply {
                    text = item.third; textSize = 8f; setTextColor(if (index == 1) cAccFg else cFg); gravity = Gravity.CENTER
                })
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(76)).apply { setMargins(dp(5), dp(4), dp(5), dp(4)) })
        }
        root.addView(note("کیلنڈر میں صرف عیسوی، ہجری اور بکرمی تاریخیں دکھائی جاتی ہیں۔"))
        root.addView(row(listOf(
            smallBtn("واپس کیلنڈر", 1f, 40, cAcc, cAccFg, 12f) { mode = 8; render() },
            smallBtn("کی بورڈ", 1f, 40, cAlt, cFg, 12f) { mode = 0; render() }
        )))
    }

    private fun dateStripGregorian(): String {
        val c = Calendar.getInstance()
        return c.get(Calendar.DAY_OF_MONTH).toString() + " " + monthsUr[c.get(Calendar.MONTH)] + " " + c.get(Calendar.YEAR)
    }

    private fun loadCalendarMonth() {
        val city = prayerCity()
        val fiqh = prayerFiqh()
        val key = city.id + "|" + fiqh + "|" + calY + "-" + (calM + 1)
        if (key == calendarMonthRequestKey && (calendarMonthBusy || calendarMonthData != null || calendarMonthError.isNotBlank())) return
        calendarMonthRequestKey = key; calendarMonthBusy = true; calendarMonthData = null; calendarMonthError = ""
        Thread {
            try {
                val data = PrayerTimesPakistan.fetchMonth(city, calY, calM + 1, fiqh)
                h.post {
                    if (calendarMonthRequestKey == key) {
                        calendarMonthData = data; calendarMonthBusy = false; calendarMonthError = ""
                        if (mode == 8) render()
                    }
                }
            } catch (e: Exception) {
                h.post {
                    if (calendarMonthRequestKey == key) {
                        calendarMonthBusy = false; calendarMonthError = e.message ?: "ماہانہ اوقات حاصل نہیں ہوسکے"
                        if (mode == 8) render()
                    }
                }
            }
        }.start()
    }

    private fun renderCalendar() {
        if (calY == 0) calToday()
        loadCalendarMonth()
        val english = calendarEnglish()
        val months = if (english) listOf("January","February","March","April","May","June","July","August","September","October","November","December") else monthsUr
        val dayNames = if (english) listOf("Sun","Mon","Tue","Wed","Thu","Fri","Sat") else daysUr
        val now = Calendar.getInstance()
        val first = Calendar.getInstance().apply { set(calY, calM, 1, 12, 0, 0) }
        val offset = first.get(Calendar.DAY_OF_WEEK) - 1
        val days = first.getActualMaximum(Calendar.DAY_OF_MONTH)
        val isThisMonth = now.get(Calendar.YEAR) == calY && now.get(Calendar.MONTH) == calM
        if (calSelectedDay !in 1..days) calSelectedDay = if (isThisMonth) now.get(Calendar.DAY_OF_MONTH) else 1
        root.addView(TextView(this).apply {
            text = "عیسوی • ہجری • بکرمی"; textSize = 12f; setTextColor(cGold); gravity = Gravity.CENTER
            setPadding(dp(3), dp(4), dp(3), dp(3))
        })
        root.addView(row(listOf(
            smallBtn("کی بورڈ", 0.9f, 36, cAlt, cFg, 10f) { mode = 0; render() },
            smallBtn("تین تاریخیں", 1.1f, 36, cAlt, cGold, 10f) { mode = 10; render() },
            smallBtn("◀", 0.55f, 36, cAlt, cFg, 15f) { calM--; if (calM < 0) { calM = 11; calY-- }; calSelectedDay = 1; calendarMonthRequestKey = ""; render() },
            smallBtn(months[calM] + " " + calY, 1.8f, 36, cKey, cGold, 10f) { calToday(); calSelectedDay = Calendar.getInstance().get(Calendar.DAY_OF_MONTH); calendarMonthRequestKey = ""; render() },
            smallBtn("▶", 0.55f, 36, cAlt, cFg, 15f) { calM++; if (calM > 11) { calM = 0; calY++ }; calSelectedDay = 1; calendarMonthRequestKey = ""; render() },
            smallBtn("آج", 0.65f, 36, cAcc, cAccFg, 10f) { calToday(); calSelectedDay = Calendar.getInstance().get(Calendar.DAY_OF_MONTH); calendarMonthRequestKey = ""; render() }
        )))
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(row(dayNames.map { d ->
            TextView(this).apply {
                text = d; textSize = 8.5f; gravity = Gravity.CENTER; setTextColor(cGold); maxLines = 1
                layoutParams = LinearLayout.LayoutParams(0, dp(22), 1f)
            }
        }))
        val weeks = (offset + days + 6) / 7
        for (w in 0 until weeks) content.addView(row((0 until 7).map { col ->
            val day = w * 7 + col - offset + 1
            if (day !in 1..days) TextView(this).apply { layoutParams = LinearLayout.LayoutParams(0, dp(53), 1f) }
            else {
                val dateCal = Calendar.getInstance().apply { set(calY, calM, day, 12, 0, 0) }
                val hijriDay = calendarMonthData?.optJSONObject(day - 1)?.optJSONObject("date")?.optJSONObject("hijri")?.optString("day").orEmpty()
                val bikramiDay = bikramiText(dateCal).substringBefore(" ")
                LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(dp(1), dp(3), dp(1), dp(2))
                    background = shape(if (day == calSelectedDay) cAcc else if (isThisMonth && day == now.get(Calendar.DAY_OF_MONTH)) cAlt else cKey, if (day == calSelectedDay) cGold else cStroke, 8)
                    elevation = dp(if (day == calSelectedDay) 5 else 2).toFloat()
                    addView(TextView(this@RahgirIME).apply {
                        text = day.toString(); textSize = 12f; setTypeface(null, Typeface.BOLD)
                        setTextColor(if (day == calSelectedDay) cAccFg else cFg); gravity = Gravity.CENTER
                    })
                    addView(TextView(this@RahgirIME).apply {
                        text = if (hijriDay.isNotBlank()) hijriDay + "ھ" else "—"; textSize = 7f
                        setTextColor(if (day == calSelectedDay) cAccFg else cGold); gravity = Gravity.CENTER
                    })
                    addView(TextView(this@RahgirIME).apply {
                        text = bikramiDay + "ب"; textSize = 7f; setTextColor(if (day == calSelectedDay) cAccFg else cFg); gravity = Gravity.CENTER
                    })
                    layoutParams = LinearLayout.LayoutParams(0, dp(53), 1f).apply { setMargins(dp(1), dp(1), dp(1), dp(1)) }
                    setOnClickListener { calSelectedDay = day; render() }
                }
            }
        }))
        content.addView(TextView(this).apply {
            text = "منتخب تاریخ: " + calSelectedDay + " " + months[calM] + " " + calY
            textSize = 11f; setTextColor(cGold); gravity = Gravity.CENTER; setPadding(dp(3), dp(8), dp(3), dp(4))
        })
        val selected = calendarMonthData?.optJSONObject(calSelectedDay - 1)
        val timings = selected?.optJSONObject("timings")
        if (calendarMonthBusy) content.addView(note("اس مہینے کا نماز اور روزہ کیلنڈر حاصل کیا جا رہا ہے…"))
        else if (timings == null) {
            content.addView(note(if (calendarMonthError.isNotBlank()) "ماہانہ اوقات دستیاب نہیں: $calendarMonthError" else "ماہانہ اوقات لوڈ ہو رہے ہیں۔"))
            if (calendarMonthError.isNotBlank()) content.addView(panelButton("ماہانہ معلومات دوبارہ حاصل کریں") {
                calendarMonthRequestKey = ""; calendarMonthData = null; calendarMonthError = ""
                loadCalendarMonth(); render()
            })
        }
        else {
            val hijri = selected?.optJSONObject("date")?.optJSONObject("hijri")
            val hijriDate = hijri?.let { it.optString("day") + " " + it.optJSONObject("month")?.optString("en").orEmpty() + " " + it.optString("year") + "ھ" }.orEmpty()
            content.addView(note("ہجری: $hijriDate  •  بکرمی: " + bikramiText(Calendar.getInstance().apply { set(calY, calM, calSelectedDay, 12, 0, 0) })))
            val items = listOf("سحری کا اختتام / فجر" to "Fajr", "طلوعِ آفتاب" to "Sunrise", "ظہر" to "Dhuhr", "عصر" to "Asr", "غروبِ آفتاب / افطار" to "Maghrib", "عشاء" to "Isha")
            items.chunked(2).forEach { pair ->
                content.addView(row(pair.map { item ->
                    val time = prayerClock(timings.optString(item.second, "--"))
                    LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(dp(4), dp(6), dp(4), dp(6))
                        background = shape(cKey, cGold, 11); elevation = dp(4).toFloat()
                        addView(TextView(this@RahgirIME).apply {
                            text = item.first; textSize = 9f; setTextColor(cGold); gravity = Gravity.CENTER
                            if (nast) nastaliq?.let { typeface = it }
                        })
                        addView(TextView(this@RahgirIME).apply {
                            text = time; textSize = 14f; setTypeface(null, Typeface.BOLD); setTextColor(cFg)
                            gravity = Gravity.CENTER; setPadding(0, dp(3), 0, 0)
                        })
                        layoutParams = LinearLayout.LayoutParams(0, dp(54), 1f).apply { setMargins(dp(2), dp(2), dp(2), dp(2)) }
                    }
                }))
            }
            content.addView(note("اوقات ضلع " + prayerCity().nameUr + " کے ضلعی مرکز کے نقاط اور منتخب فقہ کے مطابق ہیں۔"))
        }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
    }

    // ---------- کیلکولیٹر: الگ ذیلی ماڈیولز ----------
    private fun renderCalc() {
        // کیلکولیٹر کے تمام ذیلی حصے اپنی اسکرول ہونے والی جگہ میں رہیں تاکہ
        // چھوٹی اسکرین پر ان پٹ، نتیجہ اور کاپی/چیٹ کے بٹن کٹ نہ جائیں۔
        val mainRoot = root
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root = content
        try {
            root.addView(chipRow(listOf("عام", "عمر", "زمین", "رقبہ", "فیصد/قسط"), calcTab) { selected ->
                calcTab = selected
                render()
            })
            when (calcTab) {
                0 -> renderBasicCalc()
                1 -> renderAgeCalc()
                2 -> renderLandCalc()
                3 -> renderAreaCalc()
                else -> renderFinanceCalc()
            }
        } finally {
            root = mainRoot
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(content)
        }
        mainRoot.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))
    }

    private fun renderAgeCalc() {
        val now = Calendar.getInstance()
        val age = CalculatorSuite.age(calcDob, now)
        val dateLabel = java.text.SimpleDateFormat("dd MMMM yyyy", Locale("ur")).format(calcDob.time)
        val resultText = if (age == null) "" else "عمر: ${age.years} سال، ${age.months} ماہ، ${age.days} دن"
        root.addView(note("تاریخِ پیدائش منتخب کریں؛ عمر مکمل سال، ماہ اور دن میں خود حساب ہوگی۔"))
        root.addView(panelButton("تاریخِ پیدائش: $dateLabel") {
            android.app.DatePickerDialog(this, { _, year, month, day ->
                calcDob = Calendar.getInstance().apply { set(year, month, day, 12, 0, 0) }
                render()
            }, calcDob.get(Calendar.YEAR), calcDob.get(Calendar.MONTH), calcDob.get(Calendar.DAY_OF_MONTH)).apply {
                datePicker.maxDate = System.currentTimeMillis()
            }.show()
        })
        root.addView(note(if (resultText.isBlank()) "درست تاریخِ پیدائش منتخب کریں۔" else resultText))
        root.addView(calcTransferRow { resultText })
        root.addView(panelButton("آج کی تاریخ پر دوبارہ حساب") { render() })
    }

    private fun renderLandCalc() {
        val input = EditText(this).apply {
            hint = "زمین کی مقدار لکھیں"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL or InputType.TYPE_NUMBER_FLAG_SIGNED
            setTextColor(cFg); setHintTextColor(cGold); textSize = 17f
            showSoftInputOnFocus = false
            setPadding(dp(12), dp(8), dp(12), dp(8)); background = shape(cKey, cStroke, 10)
            setText(landInputValue)
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { landInputValue = s?.toString().orEmpty() }
                override fun afterTextChanged(s: Editable?) {}
            })
            setOnFocusChangeListener { _, focused -> if (focused) activeCalcInput = this }
            setOnClickListener { requestFocus(); activeCalcInput = this }
        }
        rememberCalcInput(input, calcLandValue) { calcLandValue = it }
        val resultBox = note("حساب کا نتیجہ یہاں ظاہر ہوگا۔")
        var resultText = ""
        root.addView(note("پاکستانی عام پیمائش: 1 کنال = 20 مرلہ، 1 ایکڑ = 8 کنال۔ یہاں 1 مرلہ = 272.25 مربع فٹ رکھا گیا ہے۔"))
        root.addView(input, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)))
        root.addView(smallBtn("کلپ بورڈ سے مقدار پیسٹ کریں", 1f, 34, cAlt, cFg, 11f) { pasteCalcInput(input) })
        root.addView(calcNumberPad(listOf(input)))
        root.addView(chipRow(listOf("مربع فٹ", "مرلہ", "کنال", "ایکڑ"), landUnit) { landUnit = it; render() })
        root.addView(panelButton("زمین کا حساب کریں") {
            val value = CalculatorSuite.number(input.text.toString())
            val result = value?.let { CalculatorSuite.land(it, landUnit) }
            if (result == null) {
                resultText = ""; resultBox.text = "درست مقدار درج کریں۔"
                toast("درست مقدار درج کریں")
            } else {
                resultText = "زمین کا حساب\nمربع فٹ: ${fmtCalc(result.squareFeet)}\nمرلہ: ${fmtCalc(result.marlas)}\nکنال: ${fmtCalc(result.kanals)}\nایکڑ: ${fmtCalc(result.acres)}"
                resultBox.text = resultText
            }
        })
        root.addView(resultBox)
        root.addView(calcTransferRow { resultText })
    }

    private fun renderAreaCalc() {
        root.addView(note("رقبے کی مقدار درج کریں اور مطلوبہ پیمائش منتخب کریں۔"))
        val input = EditText(this).apply {
            hint = "رقبہ"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL or InputType.TYPE_NUMBER_FLAG_SIGNED
            setTextColor(cFg); setHintTextColor(cGold); textSize = 17f
            setPadding(dp(12), dp(8), dp(12), dp(8)); background = shape(cKey, cStroke, 10)
            setText(areaInputValue)
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { areaInputValue = s?.toString().orEmpty() }
                override fun afterTextChanged(s: Editable?) {}
            })
        }
        rememberCalcInput(input, calcAreaValue) { calcAreaValue = it }
        val units = listOf("مربع فٹ", "مربع میٹر", "مربع گز", "مرلہ", "کنال", "ایکڑ")
        val resultBox = note("تبدیلی کا نتیجہ یہاں ظاہر ہوگا۔")
        var resultText = ""
        root.addView(input, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)))
        root.addView(smallBtn("کلپ بورڈ سے مقدار پیسٹ کریں", 1f, 34, cAlt, cFg, 11f) { pasteCalcInput(input) })
        root.addView(calcNumberPad(listOf(input)))
        root.addView(note("کس پیمائش سے؟"))
        root.addView(chipRow(units, areaFrom) { areaFrom = it; render() })
        root.addView(note("کس پیمائش میں تبدیل کریں؟"))
        root.addView(chipRow(units, areaTo) { areaTo = it; render() })
        root.addView(panelButton("تبدیل کریں") {
            val value = CalculatorSuite.number(input.text.toString())
            val output = value?.let { CalculatorSuite.convertArea(it, areaFrom, areaTo) }
            if (output == null) {
                resultText = ""; resultBox.text = "درست مقدار درج کریں۔"; toast("درست مقدار درج کریں")
            } else {
                resultText = "رقبے کی تبدیلی: ${fmtCalc(value!!)} ${units[areaFrom]} = ${fmtCalc(output)} ${units[areaTo]}"
                resultBox.text = resultText
            }
        })
        root.addView(resultBox)
        root.addView(calcTransferRow { resultText })
    }

    private fun renderFinanceCalc() {
        fun numberField(hintText: String, initial: String, save: (String) -> Unit): EditText = EditText(this).apply {
            hint = hintText
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL or InputType.TYPE_NUMBER_FLAG_SIGNED
            setTextColor(cFg); setHintTextColor(cGold); textSize = 16f
            showSoftInputOnFocus = false
            setPadding(dp(12), dp(8), dp(12), dp(8)); background = shape(cKey, cStroke, 10)
            setOnFocusChangeListener { _, focused -> if (focused) activeCalcInput = this }
            setOnClickListener { requestFocus(); activeCalcInput = this }
        }.also { rememberCalcInput(it, initial, save) }
        val amount = numberField("اصل رقم", calcFinanceAmount) { calcFinanceAmount = it }
        val percent = numberField("فیصد", calcFinancePercent) { calcFinancePercent = it }
        val count = numberField("قسطوں کی تعداد (مثلاً 12)", calcFinanceCount) { calcFinanceCount = it }
        val resultBox = note("فیصد اور قسط کا نتیجہ یہاں ظاہر ہوگا۔")
        var resultText = ""
        root.addView(note("اصل رقم، فیصد اور قسطوں کی تعداد درج کریں۔ اضافہ، رعایت اور فی قسط رقم الگ دکھائی جائے گی۔"))
        listOf(amount to "رقم پیسٹ کریں", percent to "فیصد پیسٹ کریں", count to "قسطوں کی تعداد پیسٹ کریں").forEach { (field, label) ->
            root.addView(field, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(44)))
            root.addView(smallBtn("کلپ بورڈ سے $label", 1f, 30, cAlt, cFg, 10f) { pasteCalcInput(field) })
        }
        root.addView(calcNumberPad(listOf(amount, percent, count)))
        root.addView(panelButton("فیصد اور قسط کا حساب کریں") {
            val a = CalculatorSuite.number(amount.text.toString())
            val p = CalculatorSuite.number(percent.text.toString())
            val countValue = CalculatorSuite.number(count.text.toString())
            val n = countValue?.takeIf { it % 1.0 == 0.0 && it in 1.0..1200.0 }?.toInt()
            val result = if (a != null && p != null && n != null) CalculatorSuite.finance(a, p, n) else null
            if (result == null) {
                resultText = ""; resultBox.text = "درست رقم، فیصد اور قسطوں کی تعداد درج کریں۔"
                toast("درست رقم، فیصد اور قسطوں کی تعداد درج کریں")
            } else {
                resultText = "اصل رقم: ${fmtCalc(a!!)}\nفیصدی رقم: ${fmtCalc(result.percentage)}\nاضافے کے بعد کل: ${fmtCalc(result.increasedTotal)}\nرعایت کے بعد کل: ${fmtCalc(result.discountedTotal)}\nاضافے کے بعد فی قسط: ${fmtCalc(result.installment)}"
                resultBox.text = resultText
            }
        })
        root.addView(resultBox)
        root.addView(calcTransferRow { resultText })
    }

    private fun fmtCalc(value: Double): String =
        java.math.BigDecimal(value).setScale(4, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

    private fun readCalcClipboard(): String? = try {
        val manager = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        manager.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)?.toString()?.trim()
            ?.takeIf { it.isNotEmpty() }
    } catch (_: Exception) { null }

    private fun rememberCalcInput(input: EditText, initial: String, onChanged: (String) -> Unit) {
        input.setText(initial)
        input.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                onChanged(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })
    }

    private fun pasteCalcInput(input: EditText) {
        val text = readCalcClipboard()
        if (text.isNullOrBlank()) { toast("کلپ بورڈ خالی ہے"); return }
        input.setText(text)
        input.setSelection(input.text.length)
        toast("کلپ بورڈ کا متن پیسٹ ہوگیا")
    }

    // اپنے کیلکولیٹر کا عددی پیڈ؛ IME اپنے ہی EditText کے لیے دوسری کی بورڈ ونڈو نہیں کھولتا۔
    private fun calcNumberPad(fields: List<EditText>): View {
        if (activeCalcInput == null || fields.none { it === activeCalcInput }) activeCalcInput = fields.firstOrNull()
        val keys = listOf(
            listOf("7", "8", "9", "⌫"),
            listOf("4", "5", "6", "C"),
            listOf("1", "2", "3", "−"),
            listOf("0", ".", "پیسٹ")
        )
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            keys.forEach { line ->
                addView(row(line.map { key ->
                    smallBtn(key, 1f, 36, if (key == "C" || key == "⌫") cAlt else cKey,
                        cFg, if (key == "پیسٹ") 10f else 16f) {
                        val target = activeCalcInput?.takeIf { fields.contains(it) } ?: fields.firstOrNull()
                        if (target == null) return@smallBtn
                        activeCalcInput = target
                        val old = target.text.toString()
                        val next = when (key) {
                            "C" -> ""
                            "⌫" -> old.dropLast(1)
                            "." -> if (old.contains('.')) old else old + "."
                            "−" -> if (old.startsWith("-")) old.drop(1) else "-$old"
                            "پیسٹ" -> readCalcClipboard() ?: old
                            else -> old + key
                        }
                        target.setText(next)
                        target.setSelection(target.text.length)
                        target.requestFocus()
                    }
                }))
            }
        }
    }

    private fun copyCalcText(text: String) {
        val manager = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        manager.setPrimaryClip(ClipData.newPlainText("RAHGEER CALCULATION", text))
        toast("حساب کلپ بورڈ میں کاپی ہوگیا")
    }

    private fun sendCalcText(text: String) {
        val connection = currentInputConnection
        if (connection == null) toast("پہلے چیٹ یا ٹیکسٹ باکس منتخب کریں")
        else {
            connection.commitText(text, 1)
            toast("حساب چیٹ میں منتقل ہوگیا")
        }
    }

    private fun calcTransferRow(textProvider: () -> String): View = row(listOf(
        smallBtn("📋 کاپی کریں", 1f, 36, cAlt, cFg, 11f) {
            val text = textProvider()
            if (text.isBlank()) toast("پہلے حساب کریں") else copyCalcText(text)
        },
        smallBtn("چیٹ میں لکھیں", 1f, 36, cAcc, cAccFg, 11f) {
            val text = textProvider()
            if (text.isBlank()) toast("پہلے حساب کریں") else sendCalcText(text)
        }
    ))

    private fun renderBasicCalc() {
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
        fun add(c: String) = key(c) { calcExpr = if (c == ".") Calc.appendDecimal(calcExpr) else calcExpr + c; render() }
        fun op(c: String) = key(c, cAlt, cFg) { calcExpr += c; render() }
        root.addView(smallBtn("کلپ بورڈ سے حساب پیسٹ کریں", 1f, 34, cAlt, cFg, 11f) {
            val pasted = readCalcClipboard()
            if (pasted.isNullOrBlank()) toast("کلپ بورڈ خالی ہے")
            else { calcExpr = pasted; render() }
        })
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
        root.addView(calcTransferRow { if (result == null) "" else "$calcExpr = $result" })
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
        text = t; isAllCaps = false; textSize = 11.5f; minHeight = 0; minimumHeight = 0
        setPadding(dp(8), dp(3), dp(8), dp(3)); gravity = Gravity.START or Gravity.CENTER_VERTICAL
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
        root.addView(row(bottom ?: listOf(btn("ABC", 1.2f, cAlt) { mode = 0; render() },
            btn("➤ SEND", 1.4f, Color.rgb(190, 35, 45), Color.WHITE) { doAction() }.apply { textSize = 11f },
            backBtn(1f), btn("↵", 1.2f, cAcc, cAccFg) { enter() })))
    }

    private fun note(t: String) = TextView(this).apply {
        text = t; setTextColor(cFg); textSize = 14f; layoutDirection = View.LAYOUT_DIRECTION_RTL
        setPadding(dp(8), dp(6), dp(8), dp(6))
    }

    // ---------- فقرے ----------
    private fun renderPhrases() {
        // ہر منتخب کی بورڈ زبان کے لیے اسی زبان کے فقرے دکھائیں۔
        val localized: List<Pair<String, List<String>>> = when (lang) {
            "en" -> listOf(
                "Condolences" to listOf(
                    "Please accept my heartfelt condolences. May you and your family find strength and comfort.",
                    "I am deeply sorry for your loss. You are in my thoughts and prayers.",
                    "May the memories of your loved one bring you comfort and peace."
                ),
                "Get well soon" to listOf(
                    "Wishing you a speedy recovery and better health. Please take good care of yourself.",
                    "I hope each new day brings you strength, comfort, and healing.",
                    "Sending warm wishes for your quick recovery. May you feel better soon."
                ),
                "Congratulations" to listOf(
                    "Many congratulations on your wonderful achievement. Wishing you continued success.",
                    "May this new chapter bring happiness, growth, and countless opportunities.",
                    "Heartfelt congratulations to you and your family. Best wishes for the future."
                ),
                "Encouragement" to listOf(
                    "Keep going. Every small step brings you closer to your goal.",
                    "Difficult times do not last forever. Stay patient and keep believing in yourself.",
                    "Your effort matters. Learn from today and move forward with confidence."
                ),
                "Daily messages" to listOf(
                    "Good morning! May your day be peaceful, productive, and full of blessings.",
                    "Thank you for your kindness and support. I truly appreciate it.",
                    "Please forgive me if my words or actions caused any inconvenience."
                ),
                "Business" to listOf(
                    "Wishing you honesty, growth, and success in your business.",
                    "Thank you for your trust. We value your time and continued support.",
                    "May your hard work lead to lasting success and new opportunities."
                )
            )
            "sk" -> listOf(
                "تعزیت" to listOf(
                    "تہاݙے پیارے دے وچھوڑے دا ٻݙا افسوس اے۔ اللہ پاک تہاݙے خاندان کوں صبر تے حوصلہ ݙیوے۔",
                    "اللہ پاک مرحوم دی مغفرت فرمائے تے انہاں دے درجات بلند کرے۔ اس دکھ دی گھڑی وچ اساں تہاݙے نال آں۔",
                    "اللہ کریم تہاݙے دل کوں سکون عطا فرمائے تے ایہہ صدمہ برداشت کرݨ دی ہمت ݙیوے۔"
                ),
                "عیادت" to listOf(
                    "اللہ پاک تہاکوں جلد صحت کاملہ عطا فرمائے۔ اساں تہاݙی صحت یابی کیتے دعاگو ہاں۔",
                    "رب کریم ہر تکلیف دور کرے تے تہاݙے وجود کوں صحت تے سکون نال بھر ݙیوے۔",
                    "اپݨا خیال رکھو، اللہ پاک جلد تندرستی عطا فرمائے۔"
                ),
                "مبارکباد" to listOf(
                    "تہاکوں ایہہ خوشی دی گھڑی بہت بہت مبارک ہووے۔ اللہ پاک ایندے وچ برکت پاوے۔",
                    "تہاݙی کامیابی تے دلوں مبارکباد۔ رب کریم ایں توں ودھ کامیابیاں عطا فرمائے۔",
                    "اللہ پاک تہاݙے نویں سفر کوں خیر، خوشی تے کامیابی دا ذریعہ بݨاوے۔"
                ),
                "حوصلہ افزائی" to listOf(
                    "حوصلہ رکھو، مشکل ویلا ہمیشہ کائنی رہندا۔ اللہ پاک آسانی پیدا فرمائے۔",
                    "محنت جاری رکھو، رب کریم دی رحمت نال کامیابی ضرور ملسی۔",
                    "مایوس نہ تھیوو، ہر آزمائش دے نال آسانی وی آندی اے۔"
                ),
                "روزمرہ" to listOf(
                    "السلام علیکم، تہاݙا حال چال ٹھیک اے؟ اللہ پاک خوش رکھے۔",
                    "تہاݙی مہربانی دا بہت شکریہ، اللہ پاک تہاکوں جزائے خیر ݙیوے۔",
                    "جے میݙی ڳالھ نال تہاݙا دل دکھیا ہووے تاں معاف کر ݙیو۔"
                ),
                "کاروبار" to listOf(
                    "اللہ پاک تہاݙے کاروبار وچ حلال رزق تے ڈھیر برکت عطا فرمائے۔",
                    "تہاݙے اعتماد دا شکریہ، اساں تہاݙی خدمت کیتے حاضر ہاں۔",
                    "رب کریم تہاݙی محنت قبول کرے تے کاروبار وچ ترقی عطا فرمائے۔"
                )
            )
            else -> Phrases.categories
        }
        val cats = localized + ("⭐ پسندیدہ" to favorites()) + ("✍️ میرے فقرے" to mine())
        if (cat >= cats.size) cat = 0
        root.addView(chipRow(listOf("🔍 تلاش") + cats.map { it.first }, cat + 1) { i ->
            if (i == 0) { mode = 2; sq = "" } else { cat = i - 1; mode = 1 }
            render()
        })
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val favIndex = localized.size
        val isFav = cat == favIndex
        val isMine = cat == cats.size - 1
        val visiblePhrases = cats[cat].second
        root.addView(row(listOf(
            smallBtn("🎲 اتفاقی جملہ", 0.52f, 36, cAlt, cFg, 11f) {
                val pool = if (visiblePhrases.isNotEmpty()) visiblePhrases else allPhrases()
                pool.randomOrNull()?.let { put(it) }
            },
            smallBtn("⭐ پسندیدہ: ${favorites().size}", 0.48f, 36, cGold, cBg, 11f) {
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
        val phraseBgs = listOf(0xFF203A56.toInt(), 0xFF294536.toInt(), 0xFF4A354F.toInt(), 0xFF4A4430.toInt(), 0xFF28464A.toInt(), 0xFF49383A.toInt())
        visiblePhrases.forEachIndexed { index, ph ->
            val phraseBg = if (isFav || isMine) phraseBgs[index % phraseBgs.size] else phraseBgs[index % phraseBgs.size]
            list.addView(phraseBtn(ph, phraseBg, 0xFFF5F5F5.toInt()) { put(ph) }.apply {
                textSize = 11.5f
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
            })
        }
        addList(list)
    }
    // Close RahgirIME class (previous commit missed this final brace).
    }
