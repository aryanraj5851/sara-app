// File 24 v2: Toggles.kt (wifi, bluetooth, hotspot, flight mode: settings page ka asli switch)
package com.babu.sara

import android.content.Context
import android.content.Intent
import android.provider.Settings

private fun rukna(ms: Long) {
    try {
        Thread.sleep(ms)
    } catch (e: Exception) {
    }
}

fun toggleKaam(ctx: Context, t: String, bolo: (String) -> Unit): Boolean {
    fun has(vararg w: String): Boolean = w.any { t.contains(it) }
    val action: String
    val naam: String
    var hotspot = false
    when {
        has("wifi", "wi-fi", "wi fi", "वाईफाई", "वाई फाई", "वाईफ़ाई") -> {
            action = Settings.ACTION_WIFI_SETTINGS
            naam = "वाईफ़ाई"
        }
        has("bluetooth", "blue tooth", "ब्लूटूथ") -> {
            action = Settings.ACTION_BLUETOOTH_SETTINGS
            naam = "ब्लूटूथ"
        }
        has("hotspot", "hot spot", "हॉटस्पॉट", "हॉट स्पॉट") -> {
            action = "android.settings.TETHER_SETTINGS"
            naam = "हॉटस्पॉट"
            hotspot = true
        }
        has("airplane", "aeroplane", "flight mode", "एयरप्लेन", "फ्लाइट मोड", "हवाई जहाज") -> {
            action = Settings.ACTION_AIRPLANE_MODE_SETTINGS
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
    val hot = hotspot
    Thread {
        val i = Intent(action)
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            ctx.startActivity(i)
        } catch (e: Exception) {
            bolo(naam + " की सेटिंग नहीं खुली")
            return@Thread
        }
        rukna(1900)
        var backs = 1
        if (hot) {
            if (!a.tapAny(listOf("mobile hotspot"), false)) {
                a.back()
                bolo("हॉटस्पॉट का पेज नहीं मिला")
                return@Thread
            }
            rukna(1600)
            backs = 2
        }
        val sw = a.firstSwitch()
        if (sw == null) {
            repeat(backs) {
                a.back()
                rukna(300)
            }
            bolo(naam + " का स्विच नहीं दिखा। उस पेज पर स्क्रीन रिपोर्ट बोलो")
            return@Thread
        }
        val cur = sw.isChecked
        if (want != null && want == cur) {
            repeat(backs) {
                a.back()
                rukna(300)
            }
            bolo(naam + (if (cur) " पहले से चालू है" else " पहले से बंद है"))
            return@Thread
        }
        if (!a.clickNode(sw)) {
            repeat(backs) {
                a.back()
                rukna(300)
            }
            bolo("स्विच दब नहीं पाया")
            return@Thread
        }
        rukna(1000)
        repeat(backs) {
            a.back()
            rukna(400)
        }
        bolo(naam + (if (want == null) " बदल दिया" else if (want) " चालू कर दिया" else " बंद कर दिया"))
    }.start()
    return true
}
