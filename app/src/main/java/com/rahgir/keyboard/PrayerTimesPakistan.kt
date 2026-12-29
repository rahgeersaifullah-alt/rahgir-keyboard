package com.rahgir.keyboard

import org.json.JSONObject
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal data class PrayerCity(
    val id: String,
    val nameUr: String,
    val nameEn: String,
    val lat: Double,
    val lon: Double,
    val provinceUr: String
)

/**
 * پاکستان کے ضلعی مراکز اور ان کے جغرافیائی نقاط۔
 * بنیادی فہرست Open Admin Data Pakistan Administrative Divisions (CC BY 4.0) سے۔
 * اوقات ہر منتخب ضلع کے اپنے latitude/longitude سے انٹرنیٹ پر حاصل ہوتے ہیں۔
 */
internal object PrayerTimesPakistan {
    val cities = listOf(
        PrayerCity("pk101", "باغ", "Bagh", 34.003, 73.731, "آزاد جموں و کشمیر"),
        PrayerCity("pk102", "ضلع بھمبر", "Bhimber", 33.014, 74.15, "آزاد جموں و کشمیر"),
        PrayerCity("pk103", "ہٹیاں بالا", "Hattian Bala", 34.170, 73.750, "آزاد جموں و کشمیر"),
        PrayerCity("pk104", "ضلع حویلی", "Haveli", 33.935, 74.12, "آزاد جموں و کشمیر"),
        PrayerCity("pk105", "کوٹلی", "Kotli", 33.454, 73.947, "آزاد جموں و کشمیر"),
        PrayerCity("pk106", "ضلع میر پور", "Mirpur", 33.239, 73.759, "آزاد جموں و کشمیر"),
        PrayerCity("pk107", "مظفر آباد", "Muzaffarabad", 34.323, 73.58, "آزاد جموں و کشمیر"),
        PrayerCity("pk108", "ضلع نیلم", "Neelum", 34.757, 73.985, "آزاد جموں و کشمیر"),
        PrayerCity("pk109", "ضلع پونچھ", "Poonch", 33.786, 73.897, "آزاد جموں و کشمیر"),
        PrayerCity("pk110", "سدھنوتی", "Sudhnoti", 33.704, 73.739, "آزاد جموں و کشمیر"),
        PrayerCity("pk201", "ضلع آواران", "Awaran", 26.424, 65.465, "بلوچستان"),
        PrayerCity("pk202", "ضلع بارکھان", "Barkhan", 29.985, 69.691, "بلوچستان"),
        PrayerCity("pk203", "ضلع چاغی", "Chagai", 28.875, 63.418, "بلوچستان"),
        PrayerCity("pk204", "شمالی ڈیرہ بگٹی", "North Dera Bugti", 29.060, 69.011, "بلوچستان"),
        PrayerCity("pk236", "جنوبی ڈیرہ بگٹی", "South Dera Bugti", 28.820, 69.020, "بلوچستان"),
        PrayerCity("pk205", "گوادر", "Gwadar", 25.425, 62.548, "بلوچستان"),
        PrayerCity("pk206", "ضلع ہرنائی", "Harnai", 30.042, 68.086, "بلوچستان"),
        PrayerCity("pk207", "جعفرآباد", "Jaffarabad", 28.249, 68.103, "بلوچستان"),
        PrayerCity("pk208", "ضلع جھل مگسی", "Jhal Magsi", 28.37, 67.543, "بلوچستان"),
        PrayerCity("pk209", "ضلع کچھی", "Kachhi", 29.341, 67.659, "بلوچستان"),
        PrayerCity("pk210", "قلات", "Kalat", 29.088, 66.77, "بلوچستان"),
        PrayerCity("pk211", "ضلع کیچ", "Kech", 26.008, 63.092, "بلوچستان"),
        PrayerCity("pk212", "ضلع خاران", "Kharan", 28.729, 65.497, "بلوچستان"),
        PrayerCity("pk213", "خضدار", "Khuzdar", 27.294, 66.481, "بلوچستان"),
        PrayerCity("pk239", "وڈھ", "Wadh", 27.190, 66.000, "بلوچستان"),
        PrayerCity("pk214", "ضلع قلعہ عبداللہ", "Killa Abdullah", 31.116, 67.024, "بلوچستان"),
        PrayerCity("pk215", "ضلع قلعہ سیف اللہ", "Killa Saifullah", 31.053, 68.499, "بلوچستان"),
        PrayerCity("pk216", "ضلع کوہلو", "Kohlu", 29.644, 68.807, "بلوچستان"),
        PrayerCity("pk217", "لسبیلہ", "Lasbela", 25.773, 66.603, "بلوچستان"),
        PrayerCity("pk241", "حب", "Hub", 25.050, 66.880, "بلوچستان"),
        PrayerCity("pk242", "اُستہ محمد", "Usta Muhammad", 28.177, 68.043, "بلوچستان"),
        PrayerCity("pk243", "تمپ", "Tump", 26.030, 62.080, "بلوچستان"),
        PrayerCity("pk219", "لورالائی", "Loralai", 30.478, 68.88, "بلوچستان"),
        PrayerCity("pk220", "مستونگ", "Mastung", 29.746, 66.731, "بلوچستان"),
        PrayerCity("pk221", "ضلع موسیٰ خیل", "Musakhel", 30.897, 69.958, "بلوچستان"),
        PrayerCity("pk222", "ضلع نصیر آباد", "Nasirabad", 28.626, 68.129, "بلوچستان"),
        PrayerCity("pk223", "ضلع نوشکی", "Nushki", 29.447, 65.733, "بلوچستان"),
        PrayerCity("pk224", "ضلع پنجگور", "Panjgur", 26.715, 64.202, "بلوچستان"),
        PrayerCity("pk225", "پشین", "Pishin", 30.703, 67.131, "بلوچستان"),
        PrayerCity("pk238", "بارشور", "Barshore", 30.930, 67.100, "بلوچستان"),
        PrayerCity("pk226", "کوئٹہ مشرقی", "Quetta East", 30.190, 67.010, "بلوچستان"),
        PrayerCity("pk237", "کوئٹہ مغربی", "Quetta West", 30.200, 66.950, "بلوچستان"),
        PrayerCity("pk227", "ضلع شیرانی", "Sherani", 31.681, 69.764, "بلوچستان"),
        PrayerCity("pk228", "سیوی", "Sevi", 29.728, 68.251, "بلوچستان"),
        PrayerCity("pk229", "ضلع صحبت پور", "Sohbatpur", 28.542, 68.521, "بلوچستان"),
        PrayerCity("pk230", "ضلع واشک", "Washuk", 27.792, 64.308, "بلوچستان"),
        PrayerCity("pk231", "ژوب", "Zhob", 31.212, 69.197, "بلوچستان"),
        PrayerCity("pk232", "ضلع زیارت", "Ziarat", 30.381, 68.066, "بلوچستان"),
        PrayerCity("pk233", "سوراب", "Surab", 28.490, 66.260, "بلوچستان"),
        PrayerCity("pk234", "ضلع دوکی، پاکستان", "Duki", 30.181, 68.96, "بلوچستان"),
        PrayerCity("pk235", "چمن", "Chaman", 30.856, 66.527, "بلوچستان"),
        PrayerCity("pk301", "ضلع استور", "Astore", 35.248, 74.884, "گلگت بلتستان"),
        PrayerCity("pk302", "دیامر", "Diamir", 35.38, 74.213, "گلگت بلتستان"),
        PrayerCity("pk303", "ضلع گانچھے", "Ghanche", 35.221, 76.66, "گلگت بلتستان"),
        PrayerCity("pk304", "ضلع غذر (2019ء سے)", "Ghizer", 36.377, 73.887, "گلگت بلتستان"),
        PrayerCity("pk305", "گلگت", "Gilgit", 35.967, 74.509, "گلگت بلتستان"),
        PrayerCity("pk306", "ہنزہ", "Hunza", 36.551, 75.205, "گلگت بلتستان"),
        PrayerCity("pk307", "سکردو", "Skardu", 35.257, 75.521, "گلگت بلتستان"),
        PrayerCity("pk308", "ضلع نگر", "Nagar", 36.298, 74.842, "گلگت بلتستان"),
        PrayerCity("pk309", "ضلع کھرمنگ", "Kharmang", 34.837, 75.804, "گلگت بلتستان"),
        PrayerCity("pk310", "ضلع شگر", "Shigar", 35.736, 75.922, "گلگت بلتستان"),
        PrayerCity("pk311", "ضلع داریل", "Darel", 35.699, 73.829, "گلگت بلتستان"),
        PrayerCity("pk312", "ضلع تانگیر", "Tangir", 35.745, 73.316, "گلگت بلتستان"),
        PrayerCity("pk313", "ضلع گوپیس یاسین", "Gupis-Yasin", 36.285, 73.205, "گلگت بلتستان"),
        PrayerCity("pk314", "رونڈو", "Rondu", 35.587, 75.158, "گلگت بلتستان"),
        PrayerCity("pk401", "اسلام آباد", "Islamabad", 33.651, 72.958, "اسلام آباد"),
        PrayerCity("pk501", "ایبٹ آباد", "Abbottabad", 34.095, 73.291, "خیبر پختونخوا"),
        PrayerCity("pk502", "ضلع باجوڑ", "Bajaur", 34.746, 71.486, "خیبر پختونخوا"),
        PrayerCity("pk503", "بنوں", "Bannu", 32.985, 70.655, "خیبر پختونخوا"),
        PrayerCity("pk504", "بٹگرام", "Batagram", 34.762, 73.137, "خیبر پختونخوا"),
        PrayerCity("pk505", "ضلع بونیر", "Buner", 34.431, 72.556, "خیبر پختونخوا"),
        PrayerCity("pk506", "چارسدہ", "Charsadda", 34.248, 71.699, "خیبر پختونخوا"),
        PrayerCity("pk507", "زیریں چترال", "Chitral Lower", 35.847, 71.826, "خیبر پختونخوا"),
        PrayerCity("pk508", "بالائی چترال", "Chitral Upper", 36.328, 72.269, "خیبر پختونخوا"),
        PrayerCity("pk509", "ڈیرہ اسماعیل خان", "D. I. Khan", 31.85, 70.625, "خیبر پختونخوا"),
        PrayerCity("pk510", "ہنگو", "Hangu", 33.412, 70.804, "خیبر پختونخوا"),
        PrayerCity("pk511", "ہری پور", "Haripur", 34.048, 72.876, "خیبر پختونخوا"),
        PrayerCity("pk512", "کرک", "Karak", 33.101, 71.111, "خیبر پختونخوا"),
        PrayerCity("pk513", "ضلع لنڈی کوتل", "Khyber", 34.04, 71.205, "خیبر پختونخوا"),
        PrayerCity("pk514", "کوہاٹ", "Kohat", 33.412, 71.488, "خیبر پختونخوا"),
        PrayerCity("pk515", "زیریں کوہستان", "Kohistan Lower", 35.15, 72.923, "خیبر پختونخوا"),
        PrayerCity("pk516", "بالائی کوہستان", "Kohistan Upper", 35.423, 73.221, "خیبر پختونخوا"),
        PrayerCity("pk517", "کولائی پالس کوہستان", "Kolai Palas Kohistan", 35.067, 73.175, "خیبر پختونخوا"),
        PrayerCity("pk518", "ضلع کرم", "Kurram", 33.69, 70.384, "خیبر پختونخوا"),
        PrayerCity("pk519", "لکی مروت", "Lakki Marwat", 32.57, 70.88, "خیبر پختونخوا"),
        PrayerCity("pk520", "ضلع دیر زیریں", "Lower Dir", 34.841, 71.82, "خیبر پختونخوا"),
        PrayerCity("pk521", "ضلع مالاکنڈ", "Malakand", 34.517, 71.824, "خیبر پختونخوا"),
        PrayerCity("pk522", "مانسہرہ", "Mansehra", 34.696, 73.512, "خیبر پختونخوا"),
        PrayerCity("pk523", "مردان", "Mardan", 34.303, 72.081, "خیبر پختونخوا"),
        PrayerCity("pk524", "ضلع مہمند", "Mohmand", 34.446, 71.366, "خیبر پختونخوا"),
        PrayerCity("pk525", "شمالی وزیرستان", "North Waziristan", 32.957, 69.943, "خیبر پختونخوا"),
        PrayerCity("pk526", "نوشہرہ", "Nowshera", 33.917, 72.003, "خیبر پختونخوا"),
        PrayerCity("pk527", "ضلع اورکزئی", "Orakzai", 33.695, 70.878, "خیبر پختونخوا"),
        PrayerCity("pk528", "پشاور", "Peshawar", 33.942, 71.6, "خیبر پختونخوا"),
        PrayerCity("pk529", "ضلع شانگلہ", "Shangla", 34.847, 72.79, "خیبر پختونخوا"),
        PrayerCity("pk530", "زیریں جنوبی وزیرستان", "South Waziristan Lower", 32.291, 69.678, "خیبر پختونخوا"),
        PrayerCity("pk531", "صوابی", "Swabi", 34.141, 72.477, "خیبر پختونخوا"),
        PrayerCity("pk532", "سوات", "Swat", 35.233, 72.512, "خیبر پختونخوا"),
        PrayerCity("pk533", "ٹانک", "Tank", 32.319, 70.374, "خیبر پختونخوا"),
        PrayerCity("pk534", "تور غر", "Tor Ghar", 34.559, 72.876, "خیبر پختونخوا"),
        PrayerCity("pk535", "دیر بالا", "Upper Dir", 35.311, 72.048, "خیبر پختونخوا"),
        PrayerCity("pk537", "بار سوات", "Bar Swat", 35.210, 72.540, "خیبر پختونخوا"),
        PrayerCity("pk538", "وسطی دیر", "Central Dir", 34.655, 72.040, "خیبر پختونخوا"),
        PrayerCity("pk539", "الائی", "Allai", 34.810, 72.530, "خیبر پختونخوا"),
        PrayerCity("pk540", "پہاڑپور", "Paharpur", 31.830, 70.780, "خیبر پختونخوا"),
        PrayerCity("pk536", "بالائی جنوبی وزیرستان", "South Waziristan Upper", 32.550, 69.800, "خیبر پختونخوا"),
        PrayerCity("pk601", "اٹک", "Attock", 33.503, 72.425, "پنجاب"),
        PrayerCity("pk602", "ضلع بہاولنگر", "Bahawalnagar", 29.577, 72.997, "پنجاب"),
        PrayerCity("pk603", "بہاولپور", "Bahawalpur", 28.83, 71.767, "پنجاب"),
        PrayerCity("pk604", "بھکر", "Bhakkar", 31.681, 71.338, "پنجاب"),
        PrayerCity("pk605", "چکوال", "Chakwal", 32.874, 72.533, "پنجاب"),
        PrayerCity("pk606", "چنیوٹ", "Chiniot", 31.67, 72.792, "پنجاب"),
        PrayerCity("pk607", "ڈیرہ غازی خان", "Dera Ghazi Khan", 30.48, 70.41, "پنجاب"),
        PrayerCity("pk608", "فیصل آباد", "Faisalabad", 31.231, 73.198, "پنجاب"),
        PrayerCity("pk609", "گوجرانوالہ", "Gujranwala", 32.188, 74.054, "پنجاب"),
        PrayerCity("pk610", "گجرات", "Gujrat", 32.718, 74.038, "پنجاب"),
        PrayerCity("pk611", "حافظ آباد", "Hafizabad", 32.051, 73.543, "پنجاب"),
        PrayerCity("pk612", "جھنگ", "Jhang", 31.172, 72.142, "پنجاب"),
        PrayerCity("pk613", "جہلم", "Jhelum", 32.836, 73.373, "پنجاب"),
        PrayerCity("pk614", "قصور", "Kasur", 31.003, 74.14, "پنجاب"),
        PrayerCity("pk615", "خانیوال", "Khanewal", 30.316, 72.065, "پنجاب"),
        PrayerCity("pk616", "خوشاب", "Khushab", 32.125, 72.053, "پنجاب"),
        PrayerCity("pk617", "لاہور", "Lahore", 31.486, 74.405, "پنجاب"),
        PrayerCity("pk618", "لیہ", "Leiah", 30.997, 71.284, "پنجاب"),
        PrayerCity("pk619", "لودھراں", "Lodhran", 29.671, 71.745, "پنجاب"),
        PrayerCity("pk620", "منڈی بہاؤالدین", "Mandi Bahauddin", 32.435, 73.471, "پنجاب"),
        PrayerCity("pk621", "میانوالی", "Mianwali", 32.704, 71.515, "پنجاب"),
        PrayerCity("pk622", "ملتان", "Multan", 29.926, 71.366, "پنجاب"),
        PrayerCity("pk623", "مظفرگڑھ", "Muzaffargarh", 29.892, 71.013, "پنجاب"),
        PrayerCity("pk624", "ننکانہ صاحب", "Nankana Sahib", 31.432, 73.85, "پنجاب"),
        PrayerCity("pk625", "ضلع نارووال", "Narowal", 32.206, 75.043, "پنجاب"),
        PrayerCity("pk626", "اوکاڑہ", "Okara", 30.697, 73.733, "پنجاب"),
        PrayerCity("pk627", "پاکپتن", "Pakpattan", 30.289, 73.307, "پنجاب"),
        PrayerCity("pk628", "رحیم یار خان", "Rahim Yar Khan", 28.485, 70.461, "پنجاب"),
        PrayerCity("pk629", "ضلع راجن پور", "Rajanpur", 29.145, 70.153, "پنجاب"),
        PrayerCity("pk630", "راولپنڈی", "Rawalpindi", 33.541, 73.438, "پنجاب"),
        PrayerCity("pk631", "ساہیوال", "Sahiwal", 30.55, 72.896, "پنجاب"),
        PrayerCity("pk632", "سرگودھا", "Sargodha", 32.069, 72.789, "پنجاب"),
        PrayerCity("pk633", "شیخوپورہ", "Sheikhupura", 31.714, 73.985, "پنجاب"),
        PrayerCity("pk634", "سیالکوٹ", "Sialkot", 32.442, 74.568, "پنجاب"),
        PrayerCity("pk635", "ٹوبہ ٹیک سنگھ", "Toba Tek Singh", 30.929, 72.537, "پنجاب"),
        PrayerCity("pk636", "وہاڑی", "Vehari", 29.983, 72.319, "پنجاب"),
        PrayerCity("pk637", "وزیرآباد", "Wazirabad", 32.444, 74.120, "پنجاب"),
        PrayerCity("pk638", "مری", "Murree", 33.907, 73.394, "پنجاب"),
        PrayerCity("pk639", "کوٹ ادو", "Kot Addu", 30.469, 70.966, "پنجاب"),
        PrayerCity("pk640", "تلہ گنگ", "Talagang", 32.928, 72.415, "پنجاب"),
        PrayerCity("pk641", "تونسہ شریف", "Taunsa", 30.704, 70.650, "پنجاب"),
        PrayerCity("pk701", "بدین", "Badin", 24.752, 68.801, "سندھ"),
        PrayerCity("pk702", "وسطی کراچی", "Central Karachi", 24.948, 67.06, "سندھ"),
        PrayerCity("pk703", "دادو", "Dadu", 26.768, 67.505, "سندھ"),
        PrayerCity("pk704", "مشرقی کراچی", "East Karachi", 24.932, 67.163, "سندھ"),
        PrayerCity("pk705", "گھوٹکی", "Ghotki", 27.866, 69.684, "سندھ"),
        PrayerCity("pk706", "حیدرآباد", "Hyderabad", 25.355, 68.444, "سندھ"),
        PrayerCity("pk707", "جیکب آباد", "Jacobabad", 28.176, 68.514, "سندھ"),
        PrayerCity("pk708", "ضلع جامشورو", "Jamshoro", 25.786, 67.852, "سندھ"),
        PrayerCity("pk709", "قمبر شہدادکوٹ", "Qambar Shahdadkot", 27.647, 67.683, "سندھ"),
        PrayerCity("pk710", "ضلع کشمور", "Kashmore", 28.236, 69.167, "سندھ"),
        PrayerCity("pk711", "خیرپور", "Khairpur", 26.96, 68.941, "سندھ"),
        PrayerCity("pk712", "کورنگی کراچی", "Korangi Karachi", 24.833, 67.146, "سندھ"),
        PrayerCity("pk713", "لاڑکانہ", "Larkana", 27.531, 68.202, "سندھ"),
        PrayerCity("pk714", "ملیر کراچی", "Malir Karachi", 25.207, 67.16, "سندھ"),
        PrayerCity("pk715", "ضلع مٹیاری", "Matiari", 25.771, 68.422, "سندھ"),
        PrayerCity("pk716", "میرپور خاص", "Mirpur Khas", 25.307, 69.16, "سندھ"),
        PrayerCity("pk717", "نوشہرو فیروز", "Naushahro Feroze", 26.888, 68.098, "سندھ"),
        PrayerCity("pk718", "سانگھڑ", "Sanghar", 25.979, 69.291, "سندھ"),
        PrayerCity("pk719", "شہید بینظیر آباد", "Shaheed Benazir Abad", 26.309, 68.284, "سندھ"),
        PrayerCity("pk720", "شکارپور", "Shikarpur", 27.922, 68.572, "سندھ"),
        PrayerCity("pk721", "جنوبی کراچی", "South Karachi", 24.893, 66.842, "سندھ"),
        PrayerCity("pk722", "ضلع سجاول", "Sujawal", 24.388, 68.16, "سندھ"),
        PrayerCity("pk723", "سکھر", "Sukkur", 27.545, 69.065, "سندھ"),
        PrayerCity("pk724", "ٹنڈو الہ یار", "Tando Allahyar", 25.481, 68.753, "سندھ"),
        PrayerCity("pk725", "ضلع ٹنڈو محمد خان", "Tando Muhammad Khan", 25.025, 68.46, "سندھ"),
        PrayerCity("pk726", "ضلع تھرپارکر", "Tharparkar", 24.943, 70.241, "سندھ"),
        PrayerCity("pk727", "ٹھٹہ", "Thatta", 24.694, 67.709, "سندھ"),
        PrayerCity("pk728", "عمرکوٹ", "Umerkot", 25.333, 69.811, "سندھ"),
        PrayerCity("pk729", "مغربی کراچی", "West Karachi", 24.987, 67.008, "سندھ"),
        PrayerCity("pk730", "کیماڑی کراچی", "Keamari Karachi", 24.868, 66.931, "سندھ")
    ).sortedWith(compareBy<PrayerCity>({ it.provinceUr }, { it.nameUr }))

    val provinces: List<String> get() = cities.map { it.provinceUr }.distinct()

    fun fetchMonth(city: PrayerCity, year: Int, month: Int, fiqh: String = "hanafi"): JSONArray {
        val method = if (fiqh == "jafari") 0 else 1
        val school = if (fiqh == "jafari") 0 else 1
        val url = "https://api.aladhan.com/v1/calendar/$year/$month?latitude=${city.lat}&longitude=${city.lon}&method=$method&school=$school"
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"; connectTimeout = 20000; readTimeout = 20000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "RahgirKeyboard/2.6")
        }
        try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val json = JSONObject(stream.bufferedReader().use { it.readText() })
            if (code !in 200..299 || json.optInt("code") != 200) throw IllegalStateException(json.optString("status", "ماہانہ اوقات حاصل نہیں ہوئے"))
            return json.getJSONArray("data")
        } finally { connection.disconnect() }
    }

    fun fetch(city: PrayerCity, date: Date, fiqh: String = "hanafi"): JSONObject {
        val day = SimpleDateFormat("dd-MM-yyyy", Locale.US).format(date)
        val method = if (fiqh == "jafari") 0 else 1 // 0: Ja'fari (Ithna-Ashari), 1: Hanafi
        val school = if (fiqh == "jafari") 0 else 1
        val url = "https://api.aladhan.com/v1/timings/$day?latitude=${city.lat}&longitude=${city.lon}&method=$method&school=$school"
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15000
            readTimeout = 15000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "RahgirKeyboard/2.4")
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
