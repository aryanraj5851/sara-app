// File 24: Toggles.kt (वाईफ़ाई, ब्लूटूथ, हॉटस्पॉट, फ्लाइट मोड चालू/बंद)
package com.babu.sara

import android.content.Context
import android.os.Build
import android.view.accessibility.AccessibilityNodeInfo
import java.util.Locale

private fun rukna(ms: Long) {
    try {
        Thread.sleep(ms)
    } catch (e: Exception) {
    }
}

private fun halat(n: AccessibilityNodeInfo): Boolean? {
    var t: AccessibilityNodeInfo = n
    var d = 0
    while (!t.isClickable && d < 4) {
        t = t.parent ?: break
        d++
    }
    if (t.isCheckable) return t.isChecked
    var s = (t.text?.toString() ?: "") + "," + (t.contentDescription?.toString() ?: "")
    if (Build.VERSION.SDK_INT >= 30) s += "," + (t.stateDescription?.toString() ?: "")
    val parts = s.lowercase(Locale.ROOT).split(",", ".", ";").map { it.trim() }
    if (parts.contains("on")) return true
    if (parts.contains("off")) return false
    return null
}

fun toggleKaam(ctx: Context, t: String, bolo: (String) -> Unit): Boolean {
    fun has(vararg w: String): Boolean = w.any { t.contains(it) }
    val tiles: List<String>
    val naam: String
    when {
        has("wifi", "wi-fi", "wi fi", "वाईफाई", "वाई फाई", "वाईफ़ाई") -> {
            tiles = listOf("wi-fi", "wifi")
            naam = "वाईफ़ाई"
        }
        has("bluetooth", "blue tooth", "ब्लूटूथ") -> {
            tiles = listOf("bluetooth")
            naam = "ब्लूटूथ"
        }
        has("hotspot", "hot spot", "हॉटस्पॉट", "हॉट स्पॉट") -> {
            tiles = listOf("hotspot", "mobile hotspot")
            naam = "हॉटस्पॉट"
        }
        has("airplane", "aeroplane", "flight mode", "एयरप्लेन", "फ्लाइट मोड", "हवाई जहाज") -> {
            tiles = listOf("flight mode", "airplane mode", "aeroplane mode")
            naam = "फ्लाइट मोड"
        }
        else -> return false
    }
    val off = Regex("\\boff\\b").containsMatchIn(t) || has("band", "बंद", "बन्द", "ऑफ", "disable")
    val on = Regex("\\bon\\b").containsMatchIn(t) || has("chalu", "चालू", "ऑन", "enable", "start")
    val want: Boolean? = if (off && !on) false else if (on && !off) true else null
    val a = JarvisAccess.inst
    if (a == null) {
        bolo("पहले एक्सेसिबिलिटी में जार्विस को चालू करो")
        return true
    }
    Thread {
        a.quick()
        rukna(1300)
        var n = a.find(tiles, false)
        if (n == null) {
            a.swipeDown()
            rukna(1200)
            n = a.find(tiles, false)
        }
        if (n == null) {
            a.back()
            bolo(naam + " का बटन नहीं दिखा। क्विक पैनल खोलकर स्क्रीन रिपोर्ट बोलो")
            return@Thread
        }
        val cur = halat(n)
        if (want != null && cur != null && want == cur) {
            a.back()
            bolo(naam + (if (cur) " पहले से चालू है" else " पहले से बंद है"))
            return@Thread
        }
        if (!a.clickNode(n)) {
            a.back()
            bolo("बटन दब नहीं पाया")
            return@Thread
        }
        rukna(800)
        a.back()
        bolo(naam + (if (want == null) " बदल दिया" else if (want) " चालू कर दिया" else " बंद कर दिया"))
    }.start()
    return true
}
