// File 17 v2: Insta.kt (reels, follow, khata badalna, DM, reel share)
package com.babu.sara

import android.content.Context
import android.content.Intent

const val IG = "com.instagram.android"

fun isReel(t: String): Boolean = listOf("reel", "real", "rill", "रील", "रियल").any { t.contains(it) }

private fun rukna(ms: Long) {
    try {
        Thread.sleep(ms)
    } catch (e: Exception) {
    }
}

private fun igKholo(ctx: Context): Boolean {
    val i = ctx.packageManager.getLaunchIntentForPackage(IG) ?: return false
    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    ctx.startActivity(i)
    return true
}

private fun naamNikalo(t: String): String {
    val noise = listOf(
        "reel", "reels", "real", "share", "send", "bhejo", "bhej", "karo", "kar", "do", "this", "the", "to", "ko",
        "ek", "instagram", "insta", "on", "par", "pe", "per", "in", "a", "please", "ye", "yeh", "message",
        "msg", "dm", "switch", "account", "ac", "badlo", "रील", "को", "शेयर", "भेजो", "करो", "इस", "इसे",
        "मैसेज", "खाता", "अकाउंट", "बदलो"
    )
    return t.split(" ").filter { it.isNotBlank() && it !in noise }.joinToString(" ").trim()
}

fun instaKaam(ctx: Context, t: String, bolo: (String) -> Unit): Boolean {
    fun has(vararg w: String): Boolean = w.any { t.contains(it) }
    val ig = has("instagram", "insta", "इंस्टा")
    val reel = isReel(t)
    val scroll = has("next", "previous", "agla", "agli", "pichla", "pichli", "अगला", "अगली", "पिछला", "पिछली", "scroll", "स्क्रॉल")
    val shareWord = has("share", "bhejo", "send", "शेयर", "भेजो")
    val dm = has("message", "msg", "dm", "मैसेज", "inbox")
    val a = JarvisAccess.inst

    val followWord = Regex("\\bfollow\\b").containsMatchIn(t) || has("फॉलो", "फ़ॉलो")
    if (followWord && !has("unfollow", "following", "followers")) {
        if (a == null) {
            bolo("पहले एक्सेसिबिलिटी में जार्विस को चालू करो")
            return true
        }
        if (a.foreground() != IG) {
            bolo("पहले इंस्टाग्राम खोलो")
            return true
        }
        Thread {
            if (a.tapAny(listOf("follow"), true)) bolo("फॉलो कर दिया") else bolo("फॉलो बटन नहीं दिखा")
        }.start()
        return true
    }

    if (has("switch account", "account switch", "switch ac", "ac switch", "account badlo", "switch the account", "खाता बदलो", "अकाउंट बदलो")) {
        if (a == null) {
            bolo("पहले एक्सेसिबिलिटी में जार्विस को चालू करो")
            return true
        }
        if (a.foreground() != IG) {
            bolo("पहले इंस्टाग्राम खोलो")
            return true
        }
        val naam = naamNikalo(t)
        Thread {
            if (!a.longTap(listOf("profile"), true)) {
                bolo("प्रोफ़ाइल टैब नहीं दिखा")
                return@Thread
            }
            rukna(1500)
            if (naam.isEmpty()) {
                bolo("खाते खुल गए, कौन सा चुनूँ? नाम बताओ")
                return@Thread
            }
            val n = a.find(listOf(naam), false)
            if (n == null || !a.clickNode(n)) {
                bolo(naam + " खाता नहीं मिला")
                return@Thread
            }
            bolo(naam + " पर बदल रहा हूँ")
        }.start()
        return true
    }

    if (!reel && !ig && a != null && has("send karo", "send kar", "bhej do", "send it", "send now", "सेंड करो", "भेज दो") && a.foreground() == IG) {
        Thread {
            if (a.tapAny(listOf("send"), true)) bolo("भेज दिया") else bolo("सेंड बटन नहीं दिखा")
        }.start()
        return true
    }

    if (reel && shareWord && !scroll) {
        if (a == null) {
            bolo("पहले एक्सेसिबिलिटी में जार्विस को चालू करो")
            return true
        }
        if (a.foreground() != IG) {
            bolo("पहले इंस्टाग्राम पर वो रील खोलो")
            return true
        }
        val naam = naamNikalo(t)
        Thread {
            val ok = a.tapAny(listOf("send post", "share", "send reel"), true) || a.tapAny(listOf("send post", "share"), false)
            if (!ok) {
                bolo("शेयर बटन नहीं दिखा")
                return@Thread
            }
            if (naam.isEmpty()) {
                bolo("शेयर खोल दिया, किसे भेजूँ? नाम बताओ")
                return@Thread
            }
            rukna(1600)
            if (!a.typeText(naam)) {
                a.tapAny(listOf("search"), false)
                rukna(700)
                if (!a.typeText(naam)) {
                    bolo("सर्च बॉक्स नहीं मिला")
                    return@Thread
                }
            }
            rukna(1800)
            val n = a.find(listOf(naam), false)
            if (n == null || !a.clickNode(n)) {
                bolo(naam + " नहीं मिला")
                return@Thread
            }
            rukna(600)
            bolo(naam + " चुन लिया, भेजने के लिए सेंड करो बोलो")
        }.start()
        return true
    }

    if (reel && !scroll && !shareWord) {
        if (a != null && a.foreground() == IG) {
            Thread {
                if (a.tapAny(listOf("reels"), true)) bolo("रील्स खोल दी") else bolo("रील्स टैब नहीं दिखा")
            }.start()
            return true
        }
        if (!igKholo(ctx)) {
            bolo("इंस्टाग्राम नहीं मिला")
            return true
        }
        if (a == null) {
            bolo("इंस्टाग्राम खोल दिया")
            return true
        }
        Thread {
            rukna(2600)
            if (a.tapAny(listOf("reels"), true)) bolo("रील्स खोल दी") else bolo("इंस्टाग्राम खुला, रील्स टैब नहीं दिखा")
        }.start()
        return true
    }

    if (ig && dm) {
        if (a == null) {
            bolo("पहले एक्सेसिबिलिटी में जार्विस को चालू करो")
            return true
        }
        val hasName = t.contains(" ko ") || t.contains(" को ")
        val sep = if (t.contains(" ko ")) " ko " else " को "
        val p = if (hasName) t.substringAfter(sep).split(Regex(" (ki|ke|कि|के|that) "), 2) else listOf("")
        if (hasName && (p.size < 2 || p[1].isBlank())) {
            bolo("मैसेज में क्या लिखूँ? ऐसे बोलो: रवि को इंस्टाग्राम मैसेज भेजो कि हेलो")
            return true
        }
        val naam = if (hasName) naamNikalo(t.substringBefore(sep)) else ""
        val msg = if (hasName) p[1].trim() else ""
        if (!igKholo(ctx)) {
            bolo("इंस्टाग्राम नहीं मिला")
            return true
        }
        Thread {
            rukna(2600)
            a.tapAny(listOf("home"), true)
            rukna(900)
            if (!a.tapAny(listOf("messenger", "direct", "message"), false)) {
                bolo("मैसेज का आइकन नहीं दिखा")
                return@Thread
            }
            if (naam.isEmpty()) {
                bolo("मैसेज खोल दिए")
                return@Thread
            }
            rukna(1800)
            a.tapAny(listOf("search"), false)
            rukna(800)
            if (!a.typeText(naam)) {
                bolo("सर्च बॉक्स नहीं मिला")
                return@Thread
            }
            rukna(1800)
            val n = a.find(listOf(naam), false)
            if (n == null || !a.clickNode(n)) {
                bolo(naam + " नहीं मिला")
                return@Thread
            }
            rukna(2000)
            if (!a.typeText(msg)) {
                bolo("मैसेज बॉक्स नहीं मिला")
                return@Thread
            }
            rukna(500)
            bolo("मैसेज टाइप कर दिया, भेजने के लिए सेंड करो बोलो")
        }.start()
        return true
    }
    return false
}
