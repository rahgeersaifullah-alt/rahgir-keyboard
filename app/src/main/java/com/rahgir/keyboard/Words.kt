package com.rahgir.keyboard

import android.content.SharedPreferences

// بنیادی الفاظ کی چھوٹی فہرست۔ اصل بہتری آپ کے اپنے لکھے ہوئے الفاظ (ذاتی لغت) سے آتی ہے۔
object Words {
    val ur: List<String> = ("السلام علیکم شکریہ مہربانی براہ کرم آپ ہم میں تم وہ یہ کیا کیوں کیسے کہاں کب کون کتنا اچھا اچھی برا بہت تھوڑا زیادہ کم سب کچھ کوئی نہیں ہاں جی ٹھیک ہے ہیں تھا تھی تھے ہوں ہو گا گی گے کرنا کرتا کرتی کرتے کریں کیجیے کہتے کہا کہہ گیا گئی گئے آیا آئی آئے جانا جاتا جاتی جاتے دیکھ دیکھنا دیکھیں سنیں بتائیں بتایا لیکن مگر اگر تو بھی ہی اور یا کہ جو جب تب پھر اب ابھی ہمیشہ کبھی کہیں یہاں وہاں اندر باہر ساتھ بغیر لیے لئے کیونکہ چونکہ اس اسی ان انہیں ہمارا ہماری ہمارے آپکا میرا میری میرے تمہارا اپنا اپنی اپنے " +
        "پاکستان اسلام آباد لاہور کراچی پشاور کوئٹہ ملتان فیصل آباد سرگودھا راولپنڈی بہاولپور خبر خبریں حکومت وزیر اعظم صدر پولیس عدالت فیصلہ سیاست معیشت تعلیم صحت کھیل موسم بارش رپورٹ ذرائع مطابق اطلاع مزید تفصیلات جاری " +
        "آج کل پیر منگل بدھ جمعرات جمعہ ہفتہ اتوار صبح دوپہر شام رات وقت دن سال مہینہ اللہ تعالیٰ دعا نماز روزہ عید مبارک رمضان قرآن خیریت خوش خوشی غم افسوس مرحوم مغفرت جنت صبر محبت دوست بھائی بہن والد والدہ ماں باپ بیٹا بیٹی بچے " +
        "گھر کام کاروبار قیمت پیسے رقم ادائیگی موصول آرڈر رابطہ فون نمبر پیغام جواب سوال مدد ضرورت اہم فوری فوراً جلد بعد پہلے شاید بالکل واقعی ضرور ملاقات اجلاس میٹنگ دفتر درخواست گزارش عرض جناب محترم صاحب صاحبہ")
        .split(" ").filter { it.isNotEmpty() }.distinct()

    // لفظ کے بعد عام طور پر آنے والے الفاظ (اگلے لفظ کی تجویز)
    val next: Map<String, List<String>> = mapOf(
        "السلام" to listOf("علیکم"), "جزاک" to listOf("اللہ"), "ان" to listOf("شاء"), "شاء" to listOf("اللہ"),
        "ماشاء" to listOf("اللہ"), "سبحان" to listOf("اللہ"), "الحمد" to listOf("للہ"),
        "بہت" to listOf("شکریہ", "خوب", "اچھا"), "آپ" to listOf("کا", "کی", "کے", "کیسے"),
        "میں" to listOf("ٹھیک", "آ", "نے"), "براہ" to listOf("کرم"), "اللہ" to listOf("تعالیٰ", "حافظ", "آپ"),
        "کیا" to listOf("حال", "آپ", "ہوا"), "شکریہ" to listOf("آپ", "بہت"), "خوش" to listOf("رہیں", "آمدید"),
        "نیک" to listOf("تمناؤں", "خواہشات"), "مبارک" to listOf("ہو", "باد")
    )

    // سرائیکی الفاظ (بنیادی فہرست؛ سرائیکی بولنے والے سے جانچ لیں)
    val sk: List<String> = ("کیویں کتھاں کݙاں کیڑھا کیڑھی ڈاڈھا ڈاڈھی میڈا میڈی میڈے تیڈا تیڈی تیڈے ساݙا ساݙی ساݙے ہُݨ ایتھے اوتھے کوں نال توں تساں اساں ہاں ناہیں کائنی چنگا چنگی روٹی پانی گھر ڈیکھو ویندا ویندی آندا آندی بیٹھو کھادا پیتا سئیں ادا بھینڑ پُتر دھی مہربانی شکریہ سلام رب راکھا خوش ہووے تھیوے گال گالھ کرینداں کریسوں ڈیوے ڈتا آ ونڄ ڈیکھ سنڑ بہوں سکھ خیر نصیب دعا بیمار ٹھیک ملدے ملسوں پچھوں اڳوں اج کل رات صبح").split(" ").filter { it.isNotEmpty() }.distinct()

    // خود درستی: عام غلط املا → درست املا (سپیس دبانے پر)
    val fixEn: Map<String, String> = mapOf(
        "teh" to "the", "adn" to "and", "recieve" to "receive", "wich" to "which", "thier" to "their",
        "becuase" to "because", "definately" to "definitely", "seperate" to "separate", "occured" to "occurred",
        "untill" to "until", "tommorow" to "tomorrow", "tomorow" to "tomorrow", "wierd" to "weird", "freind" to "friend",
        "beleive" to "believe", "alot" to "a lot", "im" to "I'm", "dont" to "don't", "cant" to "can't", "wont" to "won't",
        "didnt" to "didn't", "doesnt" to "doesn't", "isnt" to "isn't", "ive" to "I've", "youre" to "you're",
        "thats" to "that's", "whats" to "what's", "i" to "I", "thankyou" to "thank you", "goverment" to "government"
    )
    val fixUr: Map<String, String> = mapOf(
        "انشااللہ" to "ان شاء اللہ", "انشاءاللہ" to "ان شاء اللہ", "انشاللہ" to "ان شاء اللہ",
        "ماشااللہ" to "ماشاء اللہ", "ماشاءاللہ" to "ماشاء اللہ", "ماشاللہ" to "ماشاء اللہ",
        "سبحاناللہ" to "سبحان اللہ", "الحمدللہ" to "الحمد للہ", "جزاکاللہ" to "جزاک اللہ",
        "السلامعلیکم" to "السلام علیکم", "شکریا" to "شکریہ", "نہی" to "نہیں", "حافض" to "حافظ", "مبارکہو" to "مبارک ہو"
    )

    val en: List<String> = ("the and you your hello thanks thank please good morning evening night today tomorrow yesterday message call number work home office meeting time news report welcome congratulations regards sorry okay yes what when where why how with from have will would could should about because before after again always never people friend family important urgent send received payment order price contact available tonight weekend monday tuesday wednesday thursday friday saturday sunday happy birthday wishes best luck love miss soon later right now just really actually probably maybe tell know think need want going coming looking waiting hope see let help")
        .split(" ").filter { it.isNotEmpty() }.distinct()
}

// ذاتی لغت: صرف اسی فون کی ایپ ڈیٹا میں رہتی ہے، کہیں بھیجی نہیں جاتی
object Dict {
    private val map = LinkedHashMap<String, Int>()
    private var loaded = false

    private fun load(p: SharedPreferences) {
        if (loaded) return
        loaded = true
        p.getString("dict", "")?.split("\n")?.forEach { line ->
            val t = line.split("\t")
            if (t.size == 2) t[1].toIntOrNull()?.let { map[t[0]] = it }
        }
    }

    private fun save(p: SharedPreferences) {
        p.edit().putString("dict", map.entries.joinToString("\n") { "${it.key}\t${it.value}" }).apply()
    }

    fun add(p: SharedPreferences, w: String) {
        load(p)
        map[w] = (map[w] ?: 0) + 1
        if (map.size > 1500) {
            val k = map.entries.minByOrNull { it.value }?.key
            if (k != null) map.remove(k)
        }
        save(p)
    }

    fun suggest(p: SharedPreferences, prefix: String, ignoreCase: Boolean): List<String> {
        load(p)
        return map.entries
            .filter { it.key.length > prefix.length && it.key.startsWith(prefix, ignoreCase) }
            .sortedByDescending { it.value }
            .map { it.key }
    }

    private val pairs = LinkedHashMap<String, Int>()      // "پچھلا\tلفظ" -> گنتی
    private var pairsLoaded = false
    private fun loadPairs(p: SharedPreferences) {
        if (pairsLoaded) return
        pairsLoaded = true
        p.getString("pairs", "")?.split("\n")?.forEach { line ->
            val t = line.split("\t")
            if (t.size == 3) t[2].toIntOrNull()?.let { pairs[t[0] + "\t" + t[1]] = it }
        }
    }
    private fun savePairs(p: SharedPreferences) {
        p.edit().putString("pairs", pairs.entries.joinToString("\n") { it.key + "\t" + it.value }).apply()
    }
    fun addPair(p: SharedPreferences, prev: String, w: String) {
        loadPairs(p)
        val k = prev + "\t" + w
        pairs[k] = (pairs[k] ?: 0) + 1
        if (pairs.size > 3000) { val x = pairs.entries.minByOrNull { it.value }?.key; if (x != null) pairs.remove(x) }
        savePairs(p)
    }
    fun next(p: SharedPreferences, prev: String): List<String> {
        loadPairs(p)
        return pairs.entries.filter { it.key.startsWith(prev + "\t") }.sortedByDescending { it.value }
            .map { it.key.substringAfter("\t") }
    }
    fun clear(p: SharedPreferences) { load(p); loadPairs(p); map.clear(); pairs.clear(); save(p); savePairs(p) }
}


// ایموجی تلاش کے الفاظ (اردو اور انگریزی)
object EmojiKw {
    val data = """😀|smile grin happy khush muskurahat ہنسی مسکراہٹ خوش
😂|laugh lol funny ہنسی قہقہہ
🤣|rofl laugh hansi ہنسی
😊|blush smile خوش مسکراہٹ
😍|love heart eyes pyar پیار محبت عشق
🥰|love hearts pyar محبت
😘|kiss pyar بوسہ
😎|cool glasses
😢|cry sad udaas رونا اداس
😭|cry sob sad رونا
😡|angry gussa غصہ
😴|sleep neend نیند
🤔|think soch سوچ
😷|mask sick bimar بیمار ماسک
🙏|pray dua thanks please دعا شکریہ
🤲|dua pray hands دعا
👍|thumbs up like ok اچھا
👎|thumbs down dislike
👏|clap taliyan تالی
🙌|celebrate hooray
🤝|handshake deal ہاتھ ملانا
💪|strong muscle taqat طاقت
✌️|peace victory
👋|wave hello bye hi سلام
❤️|heart love dil pyar دل پیار
💔|broken heart gham دل ٹوٹا غم
💕|hearts love
🎉|party congratulations mubarak مبارک
🎂|birthday cake salgirah سالگرہ
🎁|gift tohfa تحفہ
🌹|rose flower gulab گلاب پھول
🌙|moon chand چاند
⭐|star sitara ستارہ
☀️|sun dhoop سورج دھوپ
🌧️|rain barish بارش
🔥|fire aag آگ
💧|water paani پانی
🕌|mosque masjid مسجد
📿|tasbeeh beads تسبیح
🕋|kaaba makkah کعبہ
☪️|islam crescent اسلام
🤍|white heart
📞|phone call فون
📱|mobile phone موبائل
💻|laptop computer
📷|camera photo تصویر
📰|news newspaper خبر اخبار
🏠|home house ghar گھر
🚗|car gaari گاڑی
✈️|plane flight jahaz جہاز
☕|tea chai coffee چائے
🍽️|food eat khana کھانا
🍛|food biryani curry
🍎|apple fruit phal پھل
🍉|watermelon tarbooz تربوز
🥭|mango aam آم
⚽|football soccer
🏏|cricket
🏆|trophy winner
🇵🇰|pakistan flag پاکستان جھنڈا
✅|done yes correct ٹھیک
❌|no wrong cross غلط
⚠️|warning
🔔|bell notification
💡|idea light خیال
📌|pin
🕐|clock time وقت
📅|calendar date تاریخ
💰|money paisa پیسہ
🎤|mic microphone
🎧|headphones
🐶|dog kutta کتا
🐱|cat billi بلی
🐴|horse ghora گھوڑا
🐪|camel unt اونٹ
🌳|tree darakht درخت
🌈|rainbow
🤗|hug gale لگنا
🥺|please pleading
😳|shock shy
😱|scared shock
🥳|party celebrate"""
}
