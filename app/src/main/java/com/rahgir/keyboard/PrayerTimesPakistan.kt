package com.rahgir.keyboard

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal data class PrayerCity(val id: String, val nameUr: String, val nameEn: String, val lat: Double, val lon: Double)

internal object PrayerTimesPakistan {
    val cities = listOf(
        PrayerCity("lahore","لاہور","Lahore",31.5204,74.3587),
        PrayerCity("karachi","کراچی","Karachi",24.8607,67.0011),
        PrayerCity("islamabad","اسلام آباد","Islamabad",33.6844,73.0479),
        PrayerCity("rawalpindi","راولپنڈی","Rawalpindi",33.5651,73.0169),
        PrayerCity("peshawar","پشاور","Peshawar",34.0151,71.5249),
        PrayerCity("quetta","کوئٹہ","Quetta",30.1798,66.9750),
        PrayerCity("multan","ملتان","Multan",30.1575,71.5249),
        PrayerCity("faisalabad","فیصل آباد","Faisalabad",31.4504,73.1350),
        PrayerCity("gujranwala","گوجرانوالہ","Gujranwala",32.1877,74.1945),
        PrayerCity("sialkot","سیالکوٹ","Sialkot",32.4945,74.5229),
        PrayerCity("bahawalpur","بہاولپور","Bahawalpur",29.3956,71.6836),
        PrayerCity("sargodha","سرگودھا","Sargodha",32.0836,72.6711),
        PrayerCity("sheikhupura","شیخوپورہ","Sheikhupura",31.7131,73.9783),
        PrayerCity("jhang","جھنگ","Jhang",31.2698,72.3169),
        PrayerCity("dera-ghazi-khan","ڈیرہ غازی خان","Dera Ghazi Khan",30.0561,70.6348),
        PrayerCity("rahim-yar-khan","رحیم یار خان","Rahim Yar Khan",28.4202,70.2952),
        PrayerCity("sahiwal","ساہیوال","Sahiwal",30.6682,73.1114),
        PrayerCity("okara","اوکاڑہ","Okara",30.8081,73.4458),
        PrayerCity("kasur","قصور","Kasur",31.1187,74.4500),
        PrayerCity("gujrat","گجرات","Gujrat",32.5731,74.0780),
        PrayerCity("chiniot","چنیوٹ","Chiniot",31.7200,72.9789),
        PrayerCity("attock","اٹک","Attock",33.7660,72.3609),
        PrayerCity("chakwal","چکوال","Chakwal",32.9328,72.8539),
        PrayerCity("murree","مری","Murree",33.9073,73.3903),
        PrayerCity("muzaffarabad","مظفرآباد","Muzaffarabad",34.3700,73.4711),
        PrayerCity("mirpur","میرپور","Mirpur",33.1478,73.7519),
        PrayerCity("gilgit","گلگت","Gilgit",35.9208,74.3144),
        PrayerCity("skardu","سکردو","Skardu",35.2971,75.6333),
        PrayerCity("hunza","ہنزہ","Hunza",36.3167,74.6500),
        PrayerCity("chitral","چترال","Chitral",35.8518,71.7864),
        PrayerCity("swat","سوات / مینگورہ","Swat / Mingora",34.7795,72.3629),
        PrayerCity("mardan","مردان","Mardan",34.1989,72.0231),
        PrayerCity("kohat","کوہاٹ","Kohat",33.5869,71.4429),
        PrayerCity("bannu","بنوں","Bannu",32.9854,70.6042),
        PrayerCity("dera-ismail-khan","ڈیرہ اسماعیل خان","Dera Ismail Khan",31.8313,70.9017),
        PrayerCity("abbottabad","ایبٹ آباد","Abbottabad",34.1688,73.2215),
        PrayerCity("mansehra","مانسہرہ","Mansehra",34.3300,73.1968),
        PrayerCity("hyderabad","حیدرآباد","Hyderabad",25.3960,68.3578),
        PrayerCity("sukkur","سکھر","Sukkur",27.7052,68.8574),
        PrayerCity("larkana","لاڑکانہ","Larkana",27.5589,68.2120),
        PrayerCity("nawabshah","نواب شاہ","Nawabshah",26.2442,68.4100),
        PrayerCity("mirpur-khas","میرپورخاص","Mirpur Khas",25.5269,69.0111),
        PrayerCity("thatta","ٹھٹھہ","Thatta",24.7461,67.9243),
        PrayerCity("gwadar","گوادر","Gwadar",25.1264,62.3225),
        PrayerCity("turbat","تربت","Turbat",26.0012,63.0485),
        PrayerCity("khuzdar","خضدار","Khuzdar",27.8000,66.6167),
        PrayerCity("sibi","سبی","Sibi",29.5448,67.8764),
        PrayerCity("zhob","ژوب","Zhob",31.3411,69.4481),
        PrayerCity("dera-murad-jamali","ڈیرہ مراد جمالی","Dera Murad Jamali",28.5466,68.2231),
        PrayerCity("mandi-bahauddin","منڈی بہاؤالدین","Mandi Bahauddin",32.5861,73.4917),
        PrayerCity("narowal","نارووال","Narowal",32.1019,74.8730),
        PrayerCity("hafizabad","حافظ آباد","Hafizabad",32.0679,73.6850),
        PrayerCity("burewala","بورے والا","Burewala",30.1667,72.6500),
        PrayerCity("vehari","وہاڑی","Vehari",30.0452,72.3556),
        PrayerCity("khanewal","خانیوال","Khanewal",30.3017,71.9321),
        PrayerCity("lodhran","لودھراں","Lodhran",29.5339,71.6331),
        PrayerCity("bahawalnagar","بہاولنگر","Bahawalnagar",29.9987,73.2536),
        PrayerCity("pakpattan","پاکپتن","Pakpattan",30.3410,73.3866),
        PrayerCity("toba-tek-singh","ٹوبہ ٹیک سنگھ","Toba Tek Singh",30.9713,72.4827),
        PrayerCity("jhelum","جہلم","Jhelum",32.9425,73.7257),
        PrayerCity("wah-cantt","واہ کینٹ","Wah Cantt",33.7982,72.6990),
        PrayerCity("taxila","ٹیکسلا","Taxila",33.7463,72.8397)
    )

    fun fetch(city: PrayerCity, date: Date): JSONObject {
        val day = SimpleDateFormat("dd-MM-yyyy", Locale.US).format(date)
        val url = "https://api.aladhan.com/v1/timings/$day?latitude=${city.lat}&longitude=${city.lon}&method=1&school=1"
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12000
            readTimeout = 12000
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val json = JSONObject(stream.bufferedReader().use { it.readText() })
            if (code !in 200..299 || json.optInt("code") != 200) {
                throw IllegalStateException(json.optString("status", "نماز کے اوقات حاصل نہیں ہوئے"))
            }
            return json.getJSONObject("data")
        } finally {
            connection.disconnect()
        }
    }
}
