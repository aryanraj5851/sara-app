// File 11: Joke.kt (लड़कों वाली भाषा और बीच-बीच में मज़ाक)
package com.babu.sara

import kotlin.random.Random

private val mazak = listOf(
    "वैसे, मैं बिना चाय के काम करता हूँ, इसकी भी कद्र करो।",
    "काम हो गया, अब मेरी तारीफ़ में दो शब्द बोल सकते हो।",
    "मैं छुट्टी नहीं लेता, यही मेरी सबसे बड़ी खूबी है।",
    "आपके फ़ोन में मुझसे ज़्यादा मेहनती कोई नहीं है।",
    "बस एक आदेश और, फिर मैं थकने का नाटक करूँगा।"
)

fun masc(t: String): String {
    var s = t
    val m = listOf(
        "रही हूँ" to "रहा हूँ",
        "रही थी" to "रहा था",
        "नहीं पाई" to "नहीं पाया",
        "ती हूँ" to "ता हूँ",
        "ती थी" to "ता था",
        "मैं सारा" to "मैं जार्विस"
    )
    for (p in m) s = s.replace(p.first, p.second)
    return s
}

fun bolne(t: String): String {
    val s = masc(t)
    val ack = listOf("कर दी", "खोल रह", "लगा रह", "बढ़ा दी")
    if (s.length < 60 && ack.any { s.contains(it) } && Random.nextInt(4) == 0) {
        return s + " " + mazak.random()
    }
    return s
}
