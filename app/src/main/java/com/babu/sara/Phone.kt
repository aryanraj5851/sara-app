// File 16 v4: Phone.kt (lock, scroll, like, tap aur baaki sab handlers)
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
    if (instaKaam(ctx, t, bolo)) return true
    if (toggleKaam(ctx, t, bolo)) return true
    if (extraKaam(ctx, t, bolo)) return true
    if (musicKaam(ctx, t, bolo)) return true
    if (codingKaam(ctx, t, bolo)) return true

    fun has(vararg w: String): Boolean = w.any { t.contains(it) }
    val a = JarvisAccess.inst
    val phone = has("phone", "फोन", "फ़ोन", "screen", "स्क्रीन", "mobile")

    fun hath(): JarvisAccess? {
        if (a == null) bolo("पहले एक्सेसिबिलिटी में जार्विस को चालू करो")
        return a
    }

    if (phone && has("unlock", "अनलॉक", "open", "खोलो", "jagao", "जगाओ", "on kar")) {
        wakeScreen(ctx)
        bolo("स्क्रीन जगा दी है, अनलॉक आप खुद पासवर्ड या फ़िंगरप्रिंट से करना, मैं अनलॉक नहीं करता")
        return true
    }
    if (phone && has("lock", "लॉक")) {
        val x = hath() ?: return true
        bolo("फ़ोन लॉक कर रहा हूँ")
        x.lock()
        return true
    }
    val next = has("next", "agla", "agli", "अगला", "अगली", "नीचे", "neeche")
    val prev = has("previous", "pichla", "pichli", "पिछला", "पिछली", "ऊपर", "upar", "scroll up")
    if (has("scroll", "स्क्रॉल") || (isReel(t) && (next || prev))) {
        val x = hath() ?: return true
        val f = { bolo("स्वाइप नहीं हुआ") }
        if (prev) x.swipeDown(f) else x.swipeUp(f)
        return true
    }
    if (has("go home", "home jao", "होम जाओ")) {
        val x = hath() ?: return true
        x.home()
        return true
    }
    if (has("go back", "back jao", "पीछे जाओ", "वापस जाओ")) {
        val x = hath() ?: return true
        x.back()
        return true
    }
    if (has("recent apps")) {
        val x = hath() ?: return true
        x.recents()
        return true
    }
    if (has("like karo", "like kar", "लाइक", "like this", "like it")) {
        val x = hath() ?: return true
        if (x.foreground() == IG) {
            x.doubleTap()
        } else if (!x.tapText("like")) {
            bolo("लाइक बटन नहीं दिखा")
        }
        return true
    }
    val m = Regex("^(?:click|tap)\\s+(?:on\\s+)?(.+)$").find(t)
    if (m != null) {
        val x = hath() ?: return true
        val target = m.groupValues[1].trim()
        if (!x.tapText(target)) bolo("वो बटन नहीं दिखा")
        return true
    }
    return false
}
