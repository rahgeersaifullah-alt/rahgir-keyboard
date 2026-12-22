package com.rahgir.keyboard
object Words {
    val en = listOf("the","this","that","there","their","thanks","please","people","Pakistan","good","great","hello","how","what","when","where","with","will","would","you","your","friend","family","today","tomorrow","beautiful","important","because","Allah","Inshallah")
    val ur = listOf("اور","آپ","آپکا","آپکی","آپکے","اللہ","السلام","پاکستان","بہت","بھی","براہ","خوش","خوبصورت","سلام","شکریہ","مہربانی","محبت","دوست","زندگی","صحت","عزت","کامیابی","انشاءاللہ","ماشاءاللہ","فرمائیں","کریں","ہے","ہیں","میں","ہم","یہ","وہ")
    val sk = listOf("تے","تہاݙا","تہاݙی","تہاݙے","اساں","وݙا","وݙی","ݙیوے","ݙیو","ہاں","اے","کیتے","اللہ","پاکستان","شکریہ","سلام","محبت","خوشی","صحت","زندگی","کامیابی")
    val next = mapOf("good" to listOf("morning","evening","luck","work"), "thank" to listOf("you"), "السلام" to listOf("علیکم"), "آپ" to listOf("کا","کی","کے","سے","کو"), "اللہ" to listOf("تعالیٰ","پاک","آپ","ہم"), "تہاݙے" to listOf("نال","واسطے","پیار"))
    val fixEn = mapOf("teh" to "the", "thier" to "their", "recieve" to "receive")
    val fixUr = mapOf("انشااللہ" to "ان شاء اللہ", "ماشااللہ" to "ما شاء اللہ")
}
