// File 17 v3: Insta.kt (follow, unfollow, comment, share, DM, khata badalna)
package com.babu.sara

import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import java.util.Locale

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

private val ordMap = mapOf(
    "first" to 1, "pehle" to 1, "pehla" to 1, "पहले" to 1, "पहला" to 1, "1st" to 1,
    "second" to 2, "doosre" to 2, "dusre" to 2, "dusra" to 2, "दूसरे" to 2, "दूसरा" to 2, "2nd" to 2,
    "third" to 3, "teesre" to 3, "tisre" to 3, "teesra" to 3, "तीसरे" to 3, "तीसरा" to 3, "3rd" to 3,
    "fourth" to 4, "chauthe" to 4, "चौथे" to 4, "चौथा" to 4, "4th" to 4,
    "fifth" to 5, "paanchwe" to 5, "panchwe" to 5, "पाँचवे" to 5, "पांचवे" to 5, "5th" to 5,
    "sixth" to 6, "chhathe" to 6, "छठे" to 6, "6th" to 6
)

private fun kramank(t: String): Int {
    for ((k, v) in ordMap) {
        if (t.contains(k)) return v
    }
    return 0
}

private fun naamNikalo(t: String): String {
    val noise = listOf(
        "reel", "reels", "real", "share", "send", "bhejo", "bhej", "karo", "kar", "do", "this", "the", "to", "ko",
        "ek", "instagram", "insta", "on", "par", "pe", "per", "in", "a", "please", "ye", "yeh", "message",
        "msg", "dm", "switch", "account", "ac", "badlo", "person", "wale", "wala", "रील", "को", "शेयर", "भेजो",
        "करो", "इस", "इसे", "मैसेज", "खाता", "अकाउंट", "बदलो"
    ) + ordMap.keys
    return t.split(" ").filter { it.isNotBlank() && it !in noise }.joinToString(" ").trim()
}

private class Row(val n: AccessibilityNodeInfo, val r: Rect)

private fun sheetPeople(a: JarvisAccess): List<AccessibilityNodeInfo> {
    val root = a.rootInActiveWindow ?: return emptyList()
    val h = a.resources.displayMetrics.heightPixels
    val skip = setOf(
        "send", "search", "add to story", "copy link", "share to", "add to your story", "notes", "whatsapp",
        "messages", "more", "create group", "broadcast channel", "new group", "close", "reels", "home", "suggested"
    )
    val rows = ArrayList<Row>()
    val q = ArrayDeque<AccessibilityNodeInfo>()
    q.add(root)
    while (q.isNotEmpty()) {
        val n = q.removeFirst()
        for (i in 0 until n.childCount) {
            val c = n.getChild(i)
            if (c != null) q.add(c)
        }
        val tx = (n.text?.toString() ?: "").trim()
        if (tx.isEmpty() || n.isEditable) continue
        if (tx.lowercase(Locale.ROOT) in skip) continue
        val r = Rect()
        n.getBoundsInScreen(r)
        if (r.top < h * 0.45f || r.width() <= 0) continue
        rows.add(Row(n, r))
    }
    rows.sortWith(compareBy<Row>({ it.r.top / 120 }, { it.r.left }))
    return rows.map { it.n }
}

fun instaKaam(ctx: Context, t: String, bolo: (String) -> Unit): Boolean {
    fun has(vararg w: String): Boolean = w.any { t.contains(it) }
    val ig = has("instagram", "insta", "इंस्टा")
    val reel = isReel(t)
    val scroll = has("next", "previous", "agla", "agli", "pichla", "pichli", "अगला", "अगली", "पिछला", "पिछली", "scroll", "स्क्रॉल")
    val shareWord = has("share", "bhejo", "send", "शेयर", "भेजो")
    val dm = has("message", "msg", "dm", "मैसेज", "inbox")
    val a = JarvisAccess.inst
    val auto = ctx.getSharedPreferences("sara", Context.MODE_PRIVATE).getBoolean("autosend", true)

    val commentWord = Regex("\\bcomment\\b").containsMatchIn(t) || has("कमेंट", "कमेन्ट")
    if (commentWord && !has("comments")) {
        if (a == null) {
            bolo("पहले एक्सेसिबिलिटी में जार्विस को चालू करो")
            return true
        }
        if (a.foreground() != IG) {
            bolo("पहले इंस्टाग्राम खोलो")
            return true
        }
        val m = Regex("(?:comment|कमेंट|कमेन्ट)(?:\\s+(?:karo|kar|likho|do|this|करो|लिखो))*\\s+(.+)$").find(t)
        val txt = m?.groupValues?.get(1)?.trim() ?: ""
        Thread {
            if (!a.tapAny(listOf("comment"), true) && !a.tapAny(listOf("comment"), false)) {
                bolo("कमेंट बटन नहीं दिखा")
                return@Thread
            }
            if (txt.isEmpty()) {
                bolo("कमेंट खोल दिया, क्या लिखूँ?")
                return@Thread
            }
            rukna(1600)
            if (!a.typeText(txt)) {
                bolo("कमेंट बॉक्स नहीं मिला")
                return@Thread
            }
            bolo("कमेंट टाइप कर दिया, पोस्ट करने के लिए पोस्ट करो बोलो")
        }.start()
        return true
    }

    if (a != null && a.foreground() == IG && has("post karo", "post kar", "पोस्ट करो")) {
        Thread {
            if (a.tapAny(listOf("post"), true)) bolo("पोस्ट कर दिया") else bolo("पोस्ट बटन नहीं दिखा")
        }.start()
        return true
    }

    val unfollowWord = Regex("\\bunfollow\\b").containsMatchIn(t) || has("अनफॉलो", "अनफ़ॉलो")
    if (unfollowWord) {
        if (a == null) {
            bolo("पहले एक्सेसिबिलिटी में जार्विस को चालू करो")
            return true
        }
        if (a.foreground() != IG) {
            bolo("पहले इंस्टाग्राम खोलो")
            return true
        }
        Thread {
            if (!a.tapAny(listOf("following"), true)) {
                bolo("फॉलोइंग बटन नहीं दिखा")
                return@Thread
            }
            rukna(1000)
            if (a.tapAny(listOf("unfollow"), true)) bolo("अनफॉलो कर दिया") else bolo("अनफॉलो की पुष्टि का बटन नहीं दिखा")
        }.start()
        return true
    }

    val followWord = Regex("\\bfollow\\b").containsMatchIn(t) || has("फॉलो", "फ़ॉलो")
    if (followWord && !has("following", "followers")) {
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
                val k = kramank2(t)
        val vyakti = has("person", "व्यक्ति", "wale", "wala", "vala", "wali", "वाले", "वाला")
        val naam = if (k > 0) "" else naamNikalo2(t)
        if (k == 0 && vyakti && naam.isEmpty()) {
            bolo("कौन सा व्यक्ति? पहले, दूसरे या तीसरे बोलो, या नाम बताओ")
            return true
        }
        Thread {
                        val ok = a.hasEditable() || a.tapAny(listOf("send post", "share", "send reel"), true) || a.tapAny(listOf("send post", "share"), false)
            if (!ok) {
                bolo("शेयर बटन नहीं दिखा")
                return@Thread
            }
            if (k == 0 && naam.isEmpty()) {
                bolo("शेयर खोल दिया, किसे भेजूँ? नाम बताओ, या पहले, दूसरे, तीसरे व्यक्ति बोलो")
                return@Thread
            }
            rukna(1700)
            var label = naam
            if (k > 0) {
                                val list = sheetPeople2(a)
                if (list.size < k) {
                    bolo("लिस्ट में सिर्फ़ " + list.size + " लोग दिखे")
                    return@Thread
                }
                val n = list[k - 1]
                label = n.text?.toString() ?: (k.toString() + " नंबर वाले व्यक्ति")
                if (!a.clickNode(n)) {
                    bolo("चुन नहीं पाया")
                    return@Thread
                }
            } else {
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
            }
            rukna(800)
            if (auto) {
                if (a.tapAny(listOf("send"), true)) bolo(label + " को रील भेज दी") else bolo(label + " चुन लिया, सेंड बटन नहीं दिखा")
            } else {
                bolo(label + " चुन लिया, भेजने के लिए सेंड करो बोलो")
            }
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
            rukna(600)
            if (auto) {
                if (a.tapAny(listOf("send"), true)) bolo("मैसेज भेज दिया") else bolo("मैसेज टाइप कर दिया, सेंड बटन नहीं दिखा")
            } else {
                bolo("मैसेज टाइप कर दिया, भेजने के लिए सेंड करो बोलो")
            }
        }.start()
        return true
    }
    return false
}
