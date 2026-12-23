// File 25: Ord.kt (पहले, दूसरे, तीसरे जैसे क्रम के सारे रूप पहचानना)
package com.babu.sara

private val pre = listOf(
    1 to listOf("pehl", "pahl", "phal", "pehal", "pahel", "pehel", "first", "1st", "पहल", "पहेल", "फर्स्ट", "फस्ट", "पेहल"),
    2 to listOf("dusr", "doosr", "dusar", "doosar", "second", "2nd", "दूसर", "दुसर", "सेकंड", "सेकेंड"),
    3 to listOf("tees", "tisr", "tisar", "third", "3rd", "तीसर", "थर्ड", "तिसर"),
    4 to listOf("chauth", "chouth", "fourth", "4th", "चौथ", "फोर्थ"),
    5 to listOf("paanch", "panch", "fifth", "5th", "पांच", "पाँच", "फिफ्थ"),
    6 to listOf("chhath", "chath", "sixth", "6th", "छठ", "सिक्स्थ")
)

fun ordTok(w: String): Int {
    val x = w.lowercase()
    if (x.length < 3) return 0
    for ((n, l) in pre) {
        for (p in l) {
            if (x.startsWith(p)) return n
        }
    }
    return 0
}

fun kramank2(t: String): Int {
    for (w in t.split(" ")) {
        val k = ordTok(w)
        if (k > 0) return k
    }
    return 0
}

fun naamNikalo2(t: String): String {
    val noise = listOf(
        "reel", "reels", "real", "share", "send", "bhejo", "bhej", "karo", "kar", "do", "this", "the", "to", "ko",
        "ek", "instagram", "insta", "on", "par", "pe", "per", "in", "a", "please", "ye", "yeh", "message",
        "msg", "dm", "person", "persons", "wale", "wala", "vala", "wali", "रील", "को", "शेयर", "भेजो",
        "करो", "इस", "इसे", "मैसेज", "व्यक्ति", "वाले", "वाला"
    )
    return t.split(" ").filter { it.isNotBlank() && it !in noise && ordTok(it) == 0 }.joinToString(" ").trim()
}
