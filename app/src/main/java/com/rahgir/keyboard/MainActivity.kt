package com.rahgir.keyboard

import android.app.Activity
import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Vibrator
import android.provider.Settings
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : Activity() {
    private lateinit var prefs: SharedPreferences
    private var ur = true
    private var installRcv: BroadcastReceiver? = null
    private var updUrl: String? = null
    private var updStatus: TextView? = null
    private var updInstall: Button? = null
    private var updBrowser: Button? = null
    private var downloadProgress: android.widget.ProgressBar? = null
    private var autoInstall = false
    private var step1: TextView? = null
    private var step2: TextView? = null
    private var setupProgress: android.widget.ProgressBar? = null
    private var setupProgressLabel: TextView? = null
    private val repo = "rahgeersaifullah-alt/rahgir-keyboard"
    private val INSTALL_ACTION = "com.rahgir.keyboard.INSTALL_RESULT"

    private val BG = Color.parseColor("#EEF2F6")
    private val INK = Color.parseColor("#0F172A")
    private val SUB = Color.parseColor("#475569")
    private val ACC = Color.parseColor("#0F5C63")
    private val GOLD = Color.parseColor("#E8C46A")

    private fun t(u: String, e: String) = if (ur) u else e
    private fun uiTypeface(bold: Boolean = false): Typeface {
        val base = if (ur) {
            try { Typeface.createFromAsset(assets, "NotoNastaliqUrdu.ttf") } catch (e: Exception) { Typeface.DEFAULT }
        } else Typeface.create("sans-serif", Typeface.NORMAL)
        return Typeface.create(base, if (bold) Typeface.BOLD else Typeface.NORMAL)
    }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun say(m: String) = runOnUiThread { Toast.makeText(this, m, Toast.LENGTH_LONG).show() }

    // ---------- چھوٹے ٹکڑے ----------
    private fun rounded(c: Int, r: Int, stroke: String? = null) = GradientDrawable().apply {
        setColor(c); cornerRadius = dp(r).toFloat()
        if (stroke != null) setStroke(dp(1), Color.parseColor(stroke))
    }

    private fun tv(text: String, size: Float, bold: Boolean = false, color: Int = INK) = TextView(this).apply {
        this.text = text; textSize = size; setTextColor(color)
        setTypeface(uiTypeface(bold))
        setPadding(0, 0, 0, dp(6))
    }

    private fun card(title: String, desc: String? = null): LinearLayout {
        val c = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(16), dp(18), dp(14))
            background = rounded(Color.WHITE, 20, "#D8E1EA")
            elevation = dp(2).toFloat()
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { setMargins(0, dp(12), 0, 0) }
        }
        c.addView(tv(title, 17f, true, ACC))
        if (desc != null) c.addView(tv(desc, 12.5f, false, SUB))
        return c
    }

    private fun action(p: LinearLayout, text: String, primary: Boolean = false, onClick: () -> Unit): Button {
        val b = Button(this).apply {
            this.text = text; textSize = 14f; isAllCaps = false
            setTextColor(if (primary) Color.WHITE else ACC)
            background = if (primary) GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(ACC, Color.parseColor("#167B78"))).apply { cornerRadius = dp(15).toFloat() }
                else rounded(Color.parseColor("#E8F2F2"), 15, "#D5E6E4")
            setTypeface(uiTypeface(true))
            letterSpacing = 0.01f
            elevation = dp(if (primary) 3 else 1).toFloat()
            minHeight = 0; minimumHeight = dp(50)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { setMargins(0, dp(3), 0, dp(3)) }
            setOnClickListener { onClick() }
        }
        p.addView(b)
        return b
    }

    private fun sub(p: LinearLayout, text: String) = p.addView(tv(text, 12f, false, SUB))

    private fun switchRow(p: LinearLayout, title: String, hint: String?, key: String, def: Boolean) {
        p.addView(Switch(this).apply {
            text = title; textSize = 15f; setTextColor(INK); isChecked = prefs.getBoolean(key, def)
            setPadding(0, dp(4), 0, dp(2))
            setOnCheckedChangeListener { _, v -> prefs.edit().putBoolean(key, v).apply() }
        })
        if (hint != null) sub(p, hint)
    }

    // چنے ہوئے آپشن کا رنگ نمایاں رہتا ہے
    private fun choiceRow(p: LinearLayout, title: String, hint: String?, key: String, names: List<String>,
                          values: List<Int>, def: Int, onPick: ((Int) -> Unit)? = null) {
        p.addView(tv(title, 14f, true))
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val btns = ArrayList<Button>()
        fun paint() {
            val cur = prefs.getInt(key, def)
            btns.forEachIndexed { i, b ->
                val on = values[i] == cur
                b.background = rounded(if (on) ACC else Color.parseColor("#E6EAEE"), 10)
                b.setTextColor(if (on) Color.WHITE else INK)
            }
        }
        names.forEachIndexed { i, n ->
            val b = Button(this).apply {
                text = n; textSize = 12.5f; isAllCaps = false
                minWidth = 0; minimumWidth = 0; minHeight = 0; minimumHeight = dp(40); setPadding(dp(2), 0, dp(2), 0)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(dp(2), 0, dp(2), 0) }
                setOnClickListener { prefs.edit().putInt(key, values[i]).apply(); paint(); onPick?.invoke(values[i]) }
            }
            btns.add(b); row.addView(b)
        }
        paint()
        p.addView(row)
        if (hint != null) sub(p, hint)
        p.addView(View(this), LinearLayout.LayoutParams(1, dp(6)))
    }

    private fun idx(n: Int) = (0 until n).toList()

    private fun showSetupLanguagePicker() {
        var countryCode: String? = null
        var countryMode = true
        val dialogView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(8))
        }
        val search = EditText(this).apply {
            hint = "ملک یا زبان تلاش کریں / Search country or language"
            isSingleLine = true
        }
        val back = Button(this).apply { text = "← ممالک / Countries"; isAllCaps = false }
        val list = android.widget.ListView(this)
        dialogView.addView(search)
        dialogView.addView(back)
        dialogView.addView(list, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(360)))
        val entries = ArrayList<Pair<String, String>>()
        val adapter = android.widget.ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, ArrayList())
        list.adapter = adapter
        fun refresh(query: String = search.text.toString()) {
            entries.clear(); adapter.clear()
            if (countryMode) {
                GlobalLanguageCatalog.countries().filter {
                    query.isBlank() || it.name.contains(query, true) || it.code.contains(query, true)
                }.take(250).forEach { entries.add(it.name to it.code); adapter.add("🌍 ${it.name}  ·  ${it.code}") }
                back.visibility = View.GONE
            } else {
                back.visibility = View.VISIBLE
                GlobalLanguageCatalog.languages(countryCode).filter {
                    query.isBlank() || it.name.contains(query, true) || it.nativeName.contains(query, true) || it.code.contains(query, true)
                }.take(300).forEach {
                    val ready = GlobalLanguageCatalog.supportedKeyboardCode(it.code) != null
                    val label = "${it.nativeName} · ${it.name}  [${if (ready) "Keyboard ready" else "layout pending"}]"
                    entries.add(label to it.code); adapter.add(label)
                }
            }
        }
        back.setOnClickListener { countryCode = null; countryMode = true; search.setText(""); refresh() }
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { refresh(s?.toString().orEmpty()) }
            override fun afterTextChanged(s: Editable?) {}
        })
        val dialog = android.app.AlertDialog.Builder(this)
            .setTitle("🌐  ملک اور ٹائپنگ زبان منتخب کریں")
            .setView(dialogView)
            .setNegativeButton("بند کریں", null)
            .create()
        list.setOnItemClickListener { _, _, position, _ ->
            val entry = entries.getOrNull(position) ?: return@setOnItemClickListener
            if (countryMode) {
                countryCode = entry.second; countryMode = false; search.setText("")
                refresh()
            } else {
                val code = GlobalLanguageCatalog.supportedKeyboardCode(entry.second)
                if (code == null) {
                    Toast.makeText(this, "اس زبان کا مخصوص کی بورڈ لے آؤٹ ابھی تیار نہیں؛ اسے غلط لے آؤٹ پر نہیں بدلا گیا۔", Toast.LENGTH_LONG).show()
                } else {
                    prefs.edit().putString("keyboard_lang", code).apply()
                    Toast.makeText(this, "ٹائپنگ زبان منتخب ہوگئی: ${entry.first}", Toast.LENGTH_SHORT).show()
                    dialog.dismiss()
                }
            }
        }
        refresh()
        dialog.show()
    }

    // ---------- بنیادی ----------
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("rahgir", MODE_PRIVATE)
        ur = prefs.getString("ui_lang", "ur") == "ur"
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = if (ur) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            setPadding(dp(14), dp(14), dp(14), dp(28))
        }

        // اوپر کی پٹی: لوگو، نام، ایپ کی زبان
        col.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(14))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#091426"), Color.parseColor("#172B45"))).apply { cornerRadius = dp(24).toFloat() }
            elevation = dp(4).toFloat()
            addView(ImageView(this@MainActivity).apply {
                setImageResource(R.drawable.logo); scaleType = ImageView.ScaleType.CENTER_CROP
                background = GradientDrawable().apply { setShape(GradientDrawable.OVAL); setColor(Color.WHITE); setStroke(dp(2), GOLD) }
                clipToOutline = true
            }, LinearLayout.LayoutParams(dp(62), dp(62)).apply { setMargins(dp(2), 0, dp(12), 0) })
            addView(LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                addView(TextView(this@MainActivity).apply { text = "RAHGEER KEYBOARD"; textSize = 18f; setTypeface(Typeface.create("sans-serif", Typeface.BOLD)); setTextColor(GOLD); letterSpacing = 0.025f })
                addView(TextView(this@MainActivity).apply {
                    text = t("ہر زبان، ہر لفظ، ہر احساس۔", "Every language, every word, every feeling."); textSize = 12f; setTypeface(uiTypeface()); setTextColor(Color.parseColor("#C9D6E3"))
                })
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                listOf("اردو" to "ur", "English" to "en").forEach { (n, c) ->
                    addView(Button(this@MainActivity).apply {
                        text = n; textSize = 11f; isAllCaps = false; minWidth = 0; minimumWidth = 0; minHeight = 0; minimumHeight = dp(30)
                        setPadding(dp(8), 0, dp(8), 0)
                        val on = (c == "ur") == ur
                        setTextColor(if (on) Color.BLACK else Color.WHITE)
                        background = rounded(if (on) GOLD else Color.parseColor("#26344D"), 10)
                        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, dp(1), 0, dp(1)) }
                        setOnClickListener { prefs.edit().putString("ui_lang", c).apply(); recreate() }
                    })
                }
            })
        })

        // عالمی زبان منتخب کریں، پھر کی بورڈ فعال کریں
        val languageCard = card(t("🌍 اپنی ٹائپنگ زبان منتخب کریں", "🌍 Choose your typing language"),
            t("پہلے ملک تلاش کریں، پھر اس ملک کی زبان منتخب کریں۔ دستیاب لے آؤٹ ہی فعال ہوگا۔", "Search a country first, then choose a language. Only implemented keyboard layouts can be activated."))
        val currentKeyboardLang = prefs.getString("keyboard_lang", "ur") ?: "ur"
        languageCard.addView(tv("منتخب زبان: $currentKeyboardLang", 13f, true, ACC))
        action(languageCard, t("ملک اور زبان تلاش کریں", "Search country and language"), true) { showSetupLanguagePicker() }
        col.addView(languageCard)

        // ۱) شروع کیسے کریں
        val s = card(t("🚀 شروع کیسے کریں", "🚀 Getting started"),
            t("صرف دو قدم۔ جو قدم مکمل ہو جائے اس کے آگے ✅ آ جاتا ہے۔", "Only two steps. A ✅ appears when a step is done."))
        setupProgressLabel = tv(t("کی بورڈ کی تیاری: 0٪", "Keyboard setup: 0%"), 12.5f, true, ACC)
        s.addView(setupProgressLabel)
        setupProgress = android.widget.ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100; progress = 0
            progressTintList = android.content.res.ColorStateList.valueOf(ACC)
            progressBackgroundTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#E4ECEF"))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(10)).apply { setMargins(0, dp(2), 0, dp(12)) }
        }
        s.addView(setupProgress)
        step1 = tv("", 14f, true); s.addView(step1)
        action(s, t("کی بورڈ چالو کریں (فہرست میں راہگیر آن کریں)", "Turn keyboard on (enable Rahgeer in the list)"), true) {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }
        step2 = tv("", 14f, true); s.addView(step2)
        action(s, t("کی بورڈ منتخب کریں", "Choose the keyboard"), true) {
            (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
        }
        s.addView(tv(t("نیچے خانے میں ٹائپ کر کے آزمائیں:", "Try typing in the box below:"), 13f, false, SUB))
        s.addView(EditText(this).apply {
            hint = t("یہاں آزمائیں", "Try it here"); textSize = 18f; minLines = 3; gravity = Gravity.TOP or Gravity.START
        })
        col.addView(s)

        // ۲) اپ ڈیٹ
        val u = card(t("⬆️ اپ ڈیٹ", "⬆️ Updates"),
            t("نیا ورژن آئے تو یہیں سے انسٹال ہو جاتا ہے؛ کہیں اور جانے کی ضرورت نہیں۔", "When a new version is out, install it right here."))
        updStatus = tv(t("ورژن چیک ہو رہا ہے…", "Checking…"), 14f)
        u.addView(updStatus)
        downloadProgress = android.widget.ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100; progress = 0; visibility = View.GONE
            progressTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#138A45"))
            progressBackgroundTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#DCE7DF"))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(9)).apply {
                setMargins(0, dp(8), 0, dp(10))
            }
        }
        u.addView(downloadProgress)
        updInstall = action(u, t("اپ ڈیٹ ڈاؤن لوڈ اور انسٹال کریں", "Download and install update"), true) { installUpdate() }.apply { visibility = View.GONE }
        updBrowser = action(u, t("براؤزر سے ڈاؤن لوڈ کریں (متبادل)", "Download with browser (alternative)")) {
            updUrl?.let { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(it))) }
        }.apply { visibility = View.GONE }
        action(u, t("نیا ورژن دیکھیں", "Check for update")) { checkUpdate() }
        sub(u, t("اگر انسٹال پر دستخط/ٹکراؤ کی خرابی آئے تو پرانی ایپ ایک بار ہٹا کر انسٹال کریں؛ اس کے بعد اپ ڈیٹ یہیں سے ہوتے رہیں گے۔",
            "If installing fails with a signature/conflict error, uninstall the old app once and install again; after that updates work from here."))
        col.addView(u)

        // ۳) ٹائپنگ کا احساس
        val f = card(t("📳 ٹائپنگ کا احساس", "📳 Typing feel"),
            t("ہر آپشن پر ٹیپ کر کے چنیں؛ چنا ہوا آپشن گہرے رنگ میں نظر آتا ہے۔", "Tap an option to choose it; the chosen one is highlighted."))
        choiceRow(f, t("وائبریشن کی شدت", "Vibration strength"), t("چنتے ہی محسوس ہو جاتی ہے۔", "You feel it right away."), "vibLvl",
            listOf(t("بند", "Off"), t("ہلکی", "Light"), t("درمیانی", "Medium"), t("تیز", "Strong")), idx(4), 1) { testVib() }
        choiceRow(f, t("وائبریشن کا انداز", "Vibration style"), t("چار انداز: جو پسند آئے لگا لیں۔", "Four styles: pick the one you like."), "vibStyle",
            listOf(t("صاف ٹک", "Tick"), t("دہری ٹک", "Double"), t("گہری گونج", "Deep"), t("نرم لہر", "Wave")), idx(4), 0) { testVib() }
        choiceRow(f, t("کلید کی آواز", "Key sound"), null, "sndType",
            listOf(t("بند", "Off"), t("نرم", "Soft"), t("درمیانی", "Medium"), t("ٹِک", "Tick")), idx(4), 0)
        choiceRow(f, t("آواز کی بلندی", "Sound volume"), null, "sndVol",
            listOf(t("کم", "Low"), t("درمیانی", "Medium"), t("زیادہ", "High")), idx(3), 1)
        switchRow(f, t("دبانے پر کلید کا رنگ بدلے", "Key changes colour when pressed"),
            t("پتا چلتا ہے کہ کون سی کلید دب گئی۔", "Shows which key was pressed."), "flash", true)
        switchRow(f, t("موسمی معلومات دکھائیں", "Show live weather"), t("مقام کی اجازت کے بعد علاقے کا نام، آج کا درجہ حرارت، موسم کی کیفیت اور موسمِ بہار/گرمی/خزاں/سردی دکھائے گا۔ مقام بدلنے پر تازہ معلومات کے لیے موسم/علاقے پر ٹیپ کریں۔", "Shows your area name, today's temperature, conditions and season after location permission. Tap the weather/area line to refresh after moving."), "weather_on", true)
        action(f, t("📍 موسم کے لیے مقام کی اجازت دیں", "📍 Allow location for weather")) {
            if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION), 91)
            } else say(t("مقام کی اجازت پہلے سے موجود ہے۔ کی بورڈ دوبارہ کھولیں۔", "Location permission is already available. Reopen the keyboard."))
        }
        choiceRow(f, t("ٹائپنگ اینیمیشن", "Typing animation"), t("ہر بٹن دبانے پر مختصر اثر؛ بند، دل، آگ، چمک یا بلبلے۔", "A short effect on each key: off, hearts, flames, sparkles or bubbles."), "typing_fx",
            listOf(t("بند", "Off"), t("دل ❤️", "Hearts ❤️"), t("آگ 🔥", "Flames 🔥"), t("چمک ✨", "Sparkles ✨"), t("بلبلے 🫧", "Bubbles 🫧")), idx(5), 0)
        col.addView(f)

        // ۴) شکل و صورت
        val l = card(t("🎨 شکل و صورت", "🎨 Look"), t("رنگ، بٹنوں کی شکل، تصویریں اور فونٹ۔", "Colours, key shapes, pictures and font."))
        switchRow(l, t("ڈارک تھیم", "Dark theme"), t("بند کریں تو لائٹ تھیم لگ جاتی ہے۔", "Turn off for the light theme."), "dark", true)
        choiceRow(l, t("نمایاں رنگ", "Accent colour"), t("انٹر کی اور فعال بٹنوں کا رنگ۔", "Colour of the Enter key and active buttons."), "accent",
            listOf(t("سبز", "Green"), t("نیلا", "Blue"), t("جامنی", "Purple"), t("سرخ", "Red")), idx(4), 0)
        choiceRow(l, t("کلیدوں کی اونچائی", "Key height"), null, "kh",
            listOf(t("چھوٹی", "Small"), t("درمیانی", "Medium"), t("بڑی", "Large")), listOf(40, 44, 50), 44)
        choiceRow(l, t("کلید کے کنارے", "Key corners"), null, "krI",
            listOf(t("چوکور", "Square"), t("گول", "Round"), t("بہت گول", "Very round")), idx(3), 1)
        choiceRow(l, t("کلید کا انداز", "Key style"), null, "kgI",
            listOf(t("سادہ", "Flat"), t("گریڈینٹ", "Gradient")), idx(2), 0)
        choiceRow(l, t("کلید کی لکیر", "Key outline"), null, "kbI",
            listOf(t("بغیر", "None"), t("پتلی", "Thin"), t("موٹی", "Thick")), idx(3), 1)
        choiceRow(l, t("ایک ہاتھ کا موڈ", "One-handed mode"), t("کی بورڈ میں ⌨ کو دیر تک دبانے سے بھی بدلتا ہے۔", "Also changes by long-pressing ⌨ on the keyboard."), "one",
            listOf(t("عام", "Off"), t("بایاں", "Left"), t("دایاں", "Right")), idx(3), 0)
        switchRow(l, t("گھڑی اور تاریخ دکھائیں", "Show clock and date"), t("تاریخ پر ٹیپ کریں تو کیلنڈر کھلتا ہے۔", "Tap the date to open the calendar."), "clk", true)
        choiceRow(l, t("ہجری تاریخ میں فرق (دن)", "Hijri date adjustment (days)"),
            t("پاکستان میں چاند کی رویت سے ہجری تاریخ سعودی حساب سے عموماً ایک دن بعد ہوتی ہے؛ فرق نظر آئے تو −1 چنیں۔ عیسوی تاریخ اور وقت فون کی گھڑی سے آتے ہیں، جو انٹرنیٹ سے خود درست ہو جاتی ہے۔",
              "In Pakistan the Hijri date is often one day after the Saudi calculation; choose −1 if it looks ahead. Gregorian date and time come from the phone clock, which syncs with the network."),
            "hijriOff", listOf("−2", "−1", "0", "+1", "+2"), listOf(-2, -1, 0, 1, 2), 0)
        switchRow(l, t("لکھے الفاظ کی گنتی دکھائیں", "Show word counter"), t("پوری تحریر کے کل الفاظ اور حروف۔", "Total words and characters of the whole text."), "cnt", true)
        switchRow(l, t("حروف کے اوپر متبادل حروف کا اشارہ", "Show small variant letter on keys"), t("کسی حرف کو دیر تک دبانے پر آنے والا پہلا متبادل حرف چابی کے اوپر چھوٹا دکھتا ہے۔", "The first long-press variant is shown small above each key."), "hints", true)
        switchRow(l, t("اسلامی علامات کی پٹی (اردو/سرائیکی)", "Honorific signs row (Urdu/Saraiki)"), t("ﷺ ؑ ؓ ؒ ﷻ ﷲ اور اعراب کا بٹن چابیوں کے اوپر۔ علامت کو دیر تک دبائیں تو مکمل کلمہ لکھا جاتا ہے۔", "ﷺ ؑ ؓ ؒ ﷻ ﷲ and the harakat button above the keys. Long-press a sign to type the full phrase."), "honor", false)
        switchRow(l, t("نستعلیق فونٹ", "Nastaliq font"), t("حروف اور فقروں میں اردو نستعلیق۔", "Urdu Nastaliq on keys and phrases."), "nast", true)
        val hasFont = try { assets.open("NotoNastaliqUrdu.ttf").close(); true } catch (e: Exception) { false }
        sub(l, if (hasFont) t("فونٹ: موجود ہے ✓", "Font: installed ✓") else t("فونٹ: موجود نہیں (بلڈ کے وقت ڈاؤن لوڈ نہ ہو سکا)", "Font: not installed (download failed at build time)"))
        l.addView(tv(t("اپنی تصویر (لوگو کی جگہ)", "Your photo (in place of the logo)"), 14f, true))
        sub(l, t("لگائیں تو کی بورڈ کے لوگو کی جگہ دکھے گی، اور کچھ دیر بعد راہگیر کا لوگو بھی آئے گا۔", "It shows in place of the logo; the Rahgeer logo appears now and then."))
        action(l, t("اپنی تصویر چنیں", "Choose your photo")) { pickImage(77) }
        action(l, t("تصویر ہٹائیں (صرف راہگیر کا لوگو)", "Remove photo (Rahgeer logo only)")) { File(filesDir, "user_logo.jpg").delete(); say(t("ہٹا دی گئی", "Removed")) }
        l.addView(tv(t("کی بورڈ کا پس منظر", "Keyboard background"), 14f, true))
        sub(l, t("اپنی تصویر پس منظر میں لگائیں؛ بٹن صاف نظر آتے رہتے ہیں۔", "Put your picture behind the keys; keys stay readable."))
        action(l, t("پس منظر کی تصویر چنیں", "Choose background picture")) { pickImage(78) }
        action(l, t("پس منظر ہٹائیں", "Remove background")) { File(filesDir, "kb_bg.jpg").delete(); say(t("ہٹا دیا گیا", "Removed")) }
        col.addView(l)

        // ۵) ذہین ٹائپنگ
        val w = card(t("🧠 ذہین ٹائپنگ", "🧠 Smart typing"), t("لکھتے وقت لفظ اور اگلے لفظ کی تجاویز۔", "Word and next-word suggestions while you type."))
        switchRow(w, t("لفظ سیکھنا", "Learn my words"), t("آپ کے لکھے الفاظ تجاویز میں آتے ہیں۔ صرف اسی فون میں رہتے ہیں۔", "Words you type appear in suggestions. Kept on this phone only."), "learn", true)
        switchRow(w, t("خود درستی", "Auto-correct"), t("سپیس دبانے پر عام غلط املا درست ہو جاتا ہے (مثلاً انشااللہ ← ان شاء اللہ، teh ← the)۔", "Common misspellings are fixed when you press Space (e.g. teh → the)."), "autoFix", true)
        switchRow(w, t("جملے کے شروع پر خود بڑا حرف (انگریزی)", "Auto-capitalise (English)"), null, "autoCap", true)
        switchRow(w, t("دو بار سپیس = نقطہ", "Double space = full stop"), t("لفظ کے بعد دو بار سپیس دبائیں تو نقطہ اور سپیس لگ جاتی ہے۔", "Press Space twice after a word to get a full stop and a space."), "dblSpace", true)
        w.addView(tv(t("📋 کلپ بورڈ", "📋 Clipboard"), 14f, true))
        w.addView(Switch(this).apply {
            text = t("کاپی کی ہوئی چیزیں یاد رکھنا", "Remember copied items"); textSize = 15f; setTextColor(INK)
            isChecked = prefs.getBoolean("clip_on", true)
            setOnCheckedChangeListener { _, v -> ClipStore.load(prefs); ClipStore.setOn(prefs, v) }
        })
        sub(w, t("تازہ ترین کاپی نمبر 1 پر آتی ہے اور پرانی نیچے؛ ایک قطار میں تین خانے۔ خانے پر ٹیپ: چپکائیں، دیر تک دبائیں: ہٹائیں۔ پچاس بھر جائیں تو سب سے پرانی خود ہٹ کر نئی کی جگہ بنتی ہے۔ کی بورڈ میں 📋 کی دبانے سے تازہ ترین کاپی فوراً چپک جاتی ہے؛ اسے دیر تک دبائیں تو پوری فہرست کھلتی ہے۔ پاس ورڈ کے خانوں کا متن شامل نہیں ہوتا۔",
            "The newest copy is number 1, older ones below; three tiles per row. Tap a tile to paste, long-press to remove. When 50 are full the oldest is dropped. On the keyboard, tap 📋 to paste the newest copy at once; long-press it to open the full list. Password fields are never recorded."))
        action(w, t("کلپ بورڈ کی فہرست صاف کریں", "Clear clipboard list")) { ClipStore.load(prefs); ClipStore.clear(prefs); say(t("صاف ہو گیا", "Cleared")) }
        action(w, t("ذاتی لغت صاف کریں", "Clear my dictionary")) { Dict.clear(prefs); say(t("صاف ہو گیا", "Cleared")) }
        col.addView(w)

        // ۶) AI
        val a = card(t("✨ AI مدد (اختیاری)", "✨ AI help (optional)"),
            t("چالو کرنے پر AI بٹن دبانے کے وقت صرف وہی لکھا ہوا متن آپ کی اپنی API کلید سے Anthropic کو بھیجا جاتا ہے۔ عام ٹائپنگ آف لائن رہتی ہے۔",
              "When on, only the text you select/typed is sent to Anthropic with your own API key, and only when you press the AI button. Normal typing stays offline."))
        switchRow(a, t("AI مدد کی اجازت", "Allow AI help"), null, "ai_on", false)
        a.addView(EditText(this).apply {
            hint = "Anthropic API key"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setText(prefs.getString("ai_key", ""))
            addTextChangedListener(object : TextWatcher {
                override fun afterTextChanged(e: Editable?) { prefs.edit().putString("ai_key", e?.toString()?.trim()).apply() }
                override fun beforeTextChanged(x: CharSequence?, p: Int, q: Int, r: Int) {}
                override fun onTextChanged(x: CharSequence?, p: Int, q: Int, r: Int) {}
            })
        })
        col.addView(a)

        // ۷) استعمال کے مشورے
        val g = card(t("💡 استعمال کے مشورے", "💡 Tips"))
        listOf(
            t("• لوگو دبائیں: اوپر کے بٹن، گھڑی اور الفاظ کی گنتی کھلتے ہیں۔", "• Tap the logo: shows the toolbar, clock and word counter."),
            t("• کسی حرف کو دیر تک دبائیں: اس کی دوسری شکلیں (آ، أ، ۓ…) آتی ہیں۔", "• Long-press a letter: shows its variants."),
            t("• ⇆: اردو/سرائیکی کے باقی حروف۔ اسی صفحے پر ﷺ، ؓ، ؒ اور اعراب کا بٹن ہے۔", "• ⇆: remaining Urdu/Saraiki letters, plus ﷺ ؓ ؒ and the harakat (diacritics) button."),
            t("• انگریزی میں ⇧: ایک بار = ایک بڑا حرف، دو بار = سب بڑے (⇪)، تین بار = بند۔", "• English ⇧: once = one capital, twice = caps lock (⇪), three times = off."),
            t("• ↵ نئی سطر بناتا ہے؛ بھیجنے کا ➤ بٹن الگ ہے۔", "• ↵ adds a new line; the ➤ send button is separate."),
            t("• سپیس کو دیر تک دبائیں: زبان بدل جاتی ہے۔ ⌨ کو دیر تک دبائیں: ایک ہاتھ کا موڈ۔", "• Long-press Space: switch language. Long-press ⌨: one-handed mode."),
            t("• 📋 کلپ بورڈ: 50 تک کاپی کی چیزیں نمبر کے ساتھ؛ ٹیپ سے چپکائیں۔", "• 📋 Clipboard: up to 50 copied items, newest first; tap 📋 on the keys to paste the newest."),
            t("• 📝 جملے: تیار جملے؛ 'میرے فقرے' میں اپنا لکھا محفوظ کریں۔", "• 📝 Phrases: ready sentences; save your own under 'My phrases'."),
            t("• 🧮 کیلکولیٹر اور 📅 کیلنڈر اوپر کی پٹی میں ہیں؛ پٹی کو دائیں بائیں سرکائیں تو باقی بٹن ملتے ہیں۔", "• 🧮 Calculator and 📅 Calendar are on the toolbar; slide the toolbar sideways for more buttons."),
            t("• ↶ ↷ واپس/آگے: جن ایپس میں یہ سہولت ہو وہاں چلتے ہیں۔", "• ↶ ↷ Undo/Redo work in apps that support them."),
            t("• 'میرے فقرے' میں کسی فقرے کو دیر تک دبائیں: اوپر، ایڈٹ یا حذف۔", "• Long-press a phrase in 'My phrases': move up, edit or delete.")
        ).forEach { g.addView(tv(it, 13f, false, INK)) }
        col.addView(g)

        // ۸) پرائیویسی
        val pv = card(t("🔒 پرائیویسی", "🔒 Privacy"))
        pv.addView(tv(t("• عام ٹائپنگ مکمل آف لائن ہے؛ کچھ بھی کہیں نہیں بھیجا جاتا۔\n• پاس ورڈ کے خانوں کا متن نہ سیکھا جاتا ہے نہ کلپ بورڈ میں رکھا جاتا ہے۔\n• ذاتی لغت اور کلپ بورڈ صرف اسی فون میں رہتے ہیں؛ جب چاہیں صاف کریں۔\n• آواز سے ٹائپنگ Android کی آواز پہچاننے کی سروس استعمال کرتی ہے (عموماً گوگل کی، اور وہ انٹرنیٹ مانگ سکتی ہے)۔\n• AI صرف آپ کی اجازت اور کلید کے بعد، اور صرف AI بٹن دبانے پر متن بھیجتا ہے۔",
            "• Normal typing is fully offline; nothing is sent anywhere.\n• Text in password fields is never learned or kept in the clipboard.\n• Your dictionary and clipboard stay on this phone only; clear them any time.\n• Voice typing uses Android's speech service (usually Google's, may need internet).\n• AI sends text only after your permission and key, and only when you press the AI button."), 13f))
        col.addView(pv)

        setContentView(ScrollView(this).apply { setBackgroundColor(BG); addView(col) })

        installRcv = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) {
                when (i.getIntExtra(PackageInstaller.EXTRA_STATUS, -1)) {
                    PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                        @Suppress("DEPRECATION") val x = i.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
                        if (x != null) { x.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(x) }
                    }
                    PackageInstaller.STATUS_SUCCESS -> showInstallSuccess()
                    PackageInstaller.STATUS_FAILURE_ABORTED -> status(t("انسٹال منسوخ کر دیا گیا۔", "Installation cancelled."))
                    else -> {
                        val m = i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: ""
                        val conflict = m.contains("INCOMPATIBLE", true) || m.contains("signature", true) || m.contains("conflict", true)
                        status(if (conflict) t("پرانی ایپ کے دستخط مختلف ہیں۔ پرانی ایپ ایک بار ہٹا کر انسٹال کریں، پھر اپ ڈیٹ یہیں سے چلیں گے۔\n(", "The old app has a different signature. Uninstall the old app once and install again; later updates will work here.\n(") + m + ")"
                               else t("انسٹال نہیں ہو سکا: ", "Install failed: ") + m)
                        runOnUiThread { updBrowser?.visibility = if (updUrl != null) View.VISIBLE else View.GONE }
                    }
                }
            }
        }
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(installRcv, IntentFilter(INSTALL_ACTION), Context.RECEIVER_NOT_EXPORTED)
        else registerReceiver(installRcv, IntentFilter(INSTALL_ACTION))
        autoInstall = intent?.getBooleanExtra("autoupdate", false) == true
        checkUpdate()
    }

    override fun onNewIntent(i: Intent) {
        super.onNewIntent(i); setIntent(i)
        autoInstall = i.getBooleanExtra("autoupdate", false)
        checkUpdate()
    }

    override fun onResume() { super.onResume(); refreshSteps() }

    override fun onDestroy() {
        try { installRcv?.let { unregisterReceiver(it) } } catch (e: Exception) {}
        super.onDestroy()
    }

    private fun refreshSteps() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        val enabled = imm.enabledInputMethodList.any { it.packageName == packageName }
        val cur = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD) ?: ""
        val selected = cur.startsWith("$packageName/")
        step1?.text = (if (enabled) "✓  " else "○  ") + t("قدم ۱: کی بورڈ چالو کریں", "Step 1 · Enable keyboard")
        step2?.text = (if (selected) "✓  " else "○  ") + t("قدم ۲: اسے منتخب کریں", "Step 2 · Select keyboard")
        val pct = (if (enabled) 50 else 0) + (if (selected) 50 else 0)
        setupProgress?.progress = pct
        setupProgressLabel?.text = t("کی بورڈ کی تیاری: $pct٪", "Keyboard setup: $pct%")
    }

    private fun testVib() {
        try {
            val v = getSystemService(VIBRATOR_SERVICE) as Vibrator
            Haptics.play(v, prefs.getInt("vibStyle", 0), maxOf(prefs.getInt("vibLvl", 1), 1))
        } catch (e: Exception) {}
    }

    // ---------- تصویریں ----------
    private fun pickImage(code: Int) {
        startActivityForResult(Intent(Intent.ACTION_GET_CONTENT).setType("image/*"), code)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if ((requestCode != 77 && requestCode != 78) || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        try {
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o) }
            var sample = 1
            while (maxOf(o.outWidth, o.outHeight) / sample > 1400) sample *= 2
            val o2 = BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o2) } ?: throw Exception("no bitmap")
            if (requestCode == 77) {
                val side = minOf(bmp.width, bmp.height)
                val sq = Bitmap.createBitmap(bmp, (bmp.width - side) / 2, (bmp.height - side) / 2, side, side)
                val out = Bitmap.createScaledBitmap(sq, 160, 160, true)
                File(filesDir, "user_logo.jpg").outputStream().use { out.compress(Bitmap.CompressFormat.JPEG, 85, it) }
            } else {
                // کی بورڈ کے تناسب (9:5) میں درمیان سے کاٹتا ہے
                var cw = bmp.width; var ch = cw * 5 / 9
                if (ch > bmp.height) { ch = bmp.height; cw = ch * 9 / 5 }
                val crop = Bitmap.createBitmap(bmp, (bmp.width - cw) / 2, (bmp.height - ch) / 2, cw, ch)
                val out = Bitmap.createScaledBitmap(crop, 720, 400, true)
                File(filesDir, "kb_bg.jpg").outputStream().use { out.compress(Bitmap.CompressFormat.JPEG, 80, it) }
            }
            say(t("تصویر لگ گئی", "Picture set"))
        } catch (e: Exception) {
            say(t("تصویر نہیں لگ سکی", "Could not set the picture"))
        }
    }

    // ---------- اپ ڈیٹ ----------
    private fun status(m: String) = runOnUiThread { updStatus?.text = m }

    // Show a waving-style Pakistan flag celebration inside Rahgeer after a confirmed successful update.
    private fun showInstallSuccess() = runOnUiThread {
        downloadProgress?.visibility = View.GONE
        status(t("اپ ڈیٹ کامیابی سے مکمل ہو گیا ✓", "Update installed successfully ✓"))
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(22), dp(24), dp(20))
            background = rounded(Color.WHITE, 22, "#B8D8C3")
        }
        val flag = TextView(this).apply {
            text = "🇵🇰"
            textSize = 76f
            gravity = Gravity.CENTER
            contentDescription = t("پاکستانی پرچم", "Pakistan flag")
        }
        panel.addView(flag, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(112)))
        val heading = TextView(this).apply {
            text = t("الحمدللہ! اپ ڈیٹ مکمل ہو گئی", "Alhamdulillah! Update complete")
            textSize = 19f; setTypeface(null, Typeface.BOLD); setTextColor(ACC)
            gravity = Gravity.CENTER
        }
        panel.addView(heading)
        val detail = TextView(this).apply {
            text = t("رہگیر کی بورڈ کامیابی سے اپ ڈیٹ ہو گیا ہے۔ پاکستان زندہ باد! 🇵🇰",
                "Rahgeer Keyboard has been updated successfully. Long live Pakistan! 🇵🇰")
            textSize = 14f; setTextColor(SUB); gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, dp(8))
        }
        panel.addView(detail)
        val dialog = android.app.AlertDialog.Builder(this).setView(panel).setCancelable(true).create()
        panel.animate().alpha(1f).setDuration(250).start()
        dialog.show()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        flag.animate().translationY(-dp(9).toFloat()).setDuration(650).withEndAction {
            flag.animate().translationY(0f).setDuration(650).start()
        }.start()
    }

    private fun installedCode(): Int {
        val pi = packageManager.getPackageInfo(packageName, 0)
        @Suppress("DEPRECATION")
        return if (Build.VERSION.SDK_INT >= 28) pi.longVersionCode.toInt() else pi.versionCode
    }

    // GitHub کی تازہ ریلیز دیکھتا ہے
    private fun checkUpdate() {
        status(t("ورژن چیک ہو رہا ہے…", "Checking…"))
        Thread {
            var msg: String
            var url: String? = null
            val mine = try { installedCode() } catch (e: Exception) { 0 }
            try {
                val c = URL("https://api.github.com/repos/$repo/releases/latest").openConnection() as HttpURLConnection
                c.setRequestProperty("Accept", "application/vnd.github+json")
                c.setRequestProperty("User-Agent", "RahgirKeyboard")
                c.connectTimeout = 15000; c.readTimeout = 20000
                val code = c.responseCode
                if (code == 404) throw Exception("NOREL")
                if (code != 200) throw Exception("HTTP $code")
                val j = JSONObject(c.inputStream.bufferedReader().use { it.readText() })
                val remote = j.getString("tag_name").trimStart('v').toIntOrNull() ?: 0
                val assets = j.getJSONArray("assets")
                for (i in 0 until assets.length()) {
                    val a = assets.getJSONObject(i)
                    if (a.getString("name").endsWith(".apk")) { url = a.getString("browser_download_url"); break }
                }
                if (url != null && remote > mine) msg = t("نیا ورژن موجود ہے (آپ کا: $mine ← نیا: $remote)", "New version available (yours: $mine → new: $remote)")
                else { msg = t("آپ کے پاس تازہ ترین ورژن ہے (ورژن $mine)", "You have the latest version (version $mine)"); url = null }
            } catch (e: Exception) {
                url = null
                msg = if (e.message == "NOREL") t("ابھی کوئی ریلیز نہیں (پہلا بلڈ مکمل ہونے دیں)", "No release yet (let the first build finish)")
                      else t("ورژن چیک نہیں ہو سکا (انٹرنیٹ دیکھیں): ", "Could not check (check internet): ") + (e.message ?: "")
            }
            runOnUiThread {
                updStatus?.text = msg; updUrl = url
                updInstall?.visibility = if (url != null) View.VISIBLE else View.GONE
                updBrowser?.visibility = if (url != null) View.VISIBLE else View.GONE
                if (autoInstall && url != null) { autoInstall = false; installUpdate() }
            }
        }.start()
    }

    private fun sameSigner(apk: File): Boolean {
        // Fail closed: if APK metadata or signing certificates cannot be verified, never bypass the check.
        return try {
            val flags = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES
                        else @Suppress("DEPRECATION") PackageManager.GET_SIGNATURES
            val archive = packageManager.getPackageArchiveInfo(apk.path, flags) ?: return false
            if (archive.packageName != packageName) return false
            if (Build.VERSION.SDK_INT >= 28) {
                val incoming = archive.signingInfo?.apkContentsSigners ?: return false
                val installed = packageManager.getPackageInfo(packageName, flags).signingInfo?.apkContentsSigners ?: return false
                incoming.map { it.toCharsString() }.toSet() == installed.map { it.toCharsString() }.toSet()
            } else {
                @Suppress("DEPRECATION")
                val incoming = archive.signatures ?: return false
                @Suppress("DEPRECATION")
                val installed = packageManager.getPackageInfo(packageName, flags).signatures ?: return false
                incoming.map { it.toCharsString() }.toSet() == installed.map { it.toCharsString() }.toSet()
            }
        } catch (e: Exception) { false }
    }

    // پہلے فائل اتارتا ہے، دستخط جانچتا ہے، پھر سسٹم انسٹالر کو دیتا ہے
    private fun installUpdate() {
        val url = updUrl ?: return
        if (Build.VERSION.SDK_INT >= 26 && !packageManager.canRequestPackageInstalls()) {
            say(t("پہلے اس ایپ کو انسٹال کی اجازت دیں، پھر واپس آ کر دوبارہ دبائیں", "First allow this app to install apps, then come back and press again"))
            startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName")))
            return
        }
        status(t("ڈاؤن لوڈ ہو رہا ہے…", "Downloading…"))
        runOnUiThread { downloadProgress?.apply { progress = 0; visibility = View.VISIBLE } }
        Thread {
            try {
                val c = URL(url).openConnection() as HttpURLConnection
                c.connectTimeout = 20000; c.readTimeout = 60000
                if (c.responseCode != 200) throw Exception("HTTP " + c.responseCode)
                val f = File(cacheDir, "update.apk")
                val total = c.contentLengthLong
                c.inputStream.use { ins ->
                    f.outputStream().use { out ->
                        val buffer = ByteArray(16 * 1024)
                        var copied = 0L
                        while (true) {
                            val n = ins.read(buffer)
                            if (n < 0) break
                            out.write(buffer, 0, n)
                            copied += n
                            if (total > 0) {
                                val pct = ((copied * 100) / total).toInt().coerceIn(0, 100)
                                runOnUiThread {
                                    downloadProgress?.progress = pct
                                    updStatus?.text = t("ڈاؤن لوڈ ہو رہا ہے: $pct٪", "Downloading: $pct%")
                                }
                            }
                        }
                    }
                }
                if (f.length() < 500000) throw Exception(t("فائل چھوٹی ہے: ", "file too small: ") + f.length())
                if (!sameSigner(f)) {
                    status(t("نئی ایپ کے دستخط پرانی سے مختلف ہیں، اس لیے اس کے اوپر انسٹال نہیں ہو گی۔ پرانی ایپ ایک بار ہٹا کر انسٹال کریں (یا نیچے براؤزر والا بٹن)، پھر اپ ڈیٹ یہیں سے چلیں گے۔",
                        "The new app is signed differently, so it cannot install over the old one. Uninstall the old app once and install (or use the browser button); later updates will work here."))
                    runOnUiThread { updBrowser?.visibility = View.VISIBLE }
                    return@Thread
                }
                runOnUiThread { downloadProgress?.visibility = View.GONE }
                status(t("اینڈرائیڈ انسٹالر کھل رہا ہے…", "Opening Android installer…"))
                val inst = packageManager.packageInstaller
                val id = inst.createSession(PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL))
                val s = inst.openSession(id)
                f.inputStream().use { ins -> s.openWrite("rahgir.apk", 0, f.length()).use { out -> ins.copyTo(out); s.fsync(out) } }
                val pi = PendingIntent.getBroadcast(this, id, Intent(INSTALL_ACTION).setPackage(packageName),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE)
                s.commit(pi.intentSender)
                s.close()
            } catch (e: Exception) {
                status(t("اپ ڈیٹ شروع نہ ہو سکا: ", "Update could not start: ") + (e.message ?: e.javaClass.simpleName))
                runOnUiThread { updBrowser?.visibility = View.VISIBLE }
            }
        }.start()
    }
}
