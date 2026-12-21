// File 16: Phone.kt (लॉक, स्क्रीन जगाना, स्क्रॉल, लाइक, टैप के आदेश)
package com.babu.sara

import android.content.Context
import android.os.PowerManager

@Suppress("DEPRECATION")
fun wakeScreen(ctx: Context) {
    val pm = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager
    val wl = pm.newWakeLock(PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP, "jarvis:wake")
    wl.acquire(3000)
}

fun phoneKaam(ctx: Context, t: String, bolo: (String) -> Unit): Boolean {
    fun has(vararg w: String): Boolean = w.any { t.contains(it) }
    val a = JarvisAccess.inst
    val phone = has("phone", "फोन", "फ़ोन", "screen", "स्क्रीन", "mobile")

    if (phone && has("unlock", "अनलॉक", "open", "खोलो", "jagao", "जगाओ", "on kar")) {
        wakeScreen(ctx)
        bolo("स्क्रीन जगा दी है, अनलॉक आप खुद पासवर्ड या फ़िंगरप्रिंट से करना, मैं अनलॉक नहीं करता")
        return true
    }
    val need = has("lock", "लॉक", "scroll", "स्क्रॉल", "reel", "रील", "go home", "home jao", "होम जाओ",
        "go back", "back jao", "पीछे जाओ", "वापस जाओ", "recent apps", "like", "लाइक", "click", "tap")
    if (!need) return false
    if (a == null) {
        bolo("पहले एक्सेसिबिलिटी में जार्विस को चालू करो")
        return true
    }
    if (phone && has("lock", "लॉक")) {
        bolo("फ़ोन लॉक कर रहा हूँ")
        a.lock()
        return true
    }
    val next = has("next", "agla", "agli", "अगला", "अगली", "नीचे", "neeche")
    val prev = has("previous", "pichla", "pichli", "पिछला", "पिछली", "ऊपर", "upar", "scroll up")
    if (has("scroll", "स्क्रॉल") || (has("reel", "रील") && (next || prev))) {
        if (prev) a.swipeDown() else a.swipeUp()
        return true
    }
    if (has("go home", "home jao", "होम जाओ")) {
        a.home()
        return true
    }
    if (has("go back", "back jao", "पीछे जाओ", "वापस जाओ")) {
        a.back()
        return true
    }
    if (has("recent apps")) {
        a.recents()
        return true
    }
    if (has("like karo", "like kar", "लाइक")) {
        if (!a.tapText("like")) bolo("लाइक बटन नहीं दिखा")
        return true
    }
    val m = Regex("(?:click|tap)\\s+(?:on\\s+)?(.+)$").find(t)
    if (m != null) {
        val target = m.groupValues[1].trim()
        if (!a.tapText(target)) bolo("वो बटन नहीं दिखा")
        return true
    }
    return false
}
