// File 18 v2: Extras.kt (alarm, timer, screenshot, notification, screen report)
package com.babu.sara

import android.content.Context
import android.content.Intent
import android.provider.AlarmClock

fun extraKaam(ctx: Context, t: String, bolo: (String) -> Unit): Boolean {
    fun has(vararg w: String): Boolean = w.any { t.contains(it) }
    val a = JarvisAccess.inst

    if (has("alarm", "अलार्म")) {
        val m = Regex("(\\d{1,2})(?:[:.](\\d{2}))?").find(t)
        if (m == null) {
            bolo("कितने बजे का अलार्म लगाऊँ?")
            return true
        }
        var h = m.groupValues[1].toInt()
        val mi = if (m.groupValues[2].isEmpty()) 0 else m.groupValues[2].toInt()
        val sham = has("pm", "shaam", "शाम", "raat", "रात", "dopahar", "दोपहर", "evening", "night")
        val subah = has(" am", "subah", "सुबह", "morning")
        if (sham && h < 12) h += 12
        if (subah && h == 12) h = 0
        if (h > 23 || mi > 59) {
            bolo("समय समझ नहीं आया, दोबारा बोलो")
            return true
        }
        val i = Intent(AlarmClock.ACTION_SET_ALARM)
        i.putExtra(AlarmClock.EXTRA_HOUR, h)
        i.putExtra(AlarmClock.EXTRA_MINUTES, mi)
        i.putExtra(AlarmClock.EXTRA_SKIP_UI, true)
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            ctx.startActivity(i)
            bolo(h.toString() + " बजकर " + mi + " मिनट का अलार्म लगा दिया")
        } catch (e: Exception) {
            bolo("अलार्म नहीं लग पाया")
        }
        return true
    }

    if (has("timer", "टाइमर")) {
        val m = Regex("(\\d+)\\s*(second|sec|minute|min|hour|hr|घंटे|घंटा|मिनट|सेकंड)").find(t)
        if (m == null) {
            bolo("कितने मिनट का टाइमर लगाऊँ?")
            return true
        }
        val n = m.groupValues[1].toInt()
        val u = m.groupValues[2]
        val s = if (u.startsWith("sec") || u == "सेकंड") n else if (u.startsWith("hour") || u == "hr" || u.startsWith("घंट")) n * 3600 else n * 60
        val i = Intent(AlarmClock.ACTION_SET_TIMER)
        i.putExtra(AlarmClock.EXTRA_LENGTH, s)
        i.putExtra(AlarmClock.EXTRA_SKIP_UI, true)
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            ctx.startActivity(i)
            bolo("टाइमर लगा दिया")
        } catch (e: Exception) {
            bolo("टाइमर नहीं लग पाया")
        }
        return true
    }

    if (has("screen report", "screen dump", "report screen", "स्क्रीन रिपोर्ट")) {
        if (a == null) {
            bolo("पहले एक्सेसिबिलिटी में जार्विस को चालू करो")
        } else {
            val r = a.dump()
            Chat.last = r
            Chat.onUpdate?.invoke(r)
            bolo("स्क्रीन की रिपोर्ट ऐप में है")
        }
        return true
    }

    if (has("screenshot", "screen shot", "स्क्रीनशॉट", "स्क्रीन शॉट", "capture screen")) {
        if (a == null) {
            bolo("पहले एक्सेसिबिलिटी में जार्विस को चालू करो")
        } else if (a.screenshot()) {
            bolo("स्क्रीनशॉट ले लिया")
        } else {
            bolo("स्क्रीनशॉट नहीं ले पाया")
        }
        return true
    }

    if (has("notification", "नोटिफिकेशन", "नोटिफ़िकेशन") && has("kholo", "open", "dikhao", "show", "खोलो", "दिखाओ")) {
        if (a == null) bolo("पहले एक्सेसिबिलिटी में जार्विस को चालू करो") else a.notifications()
        return true
    }

    if (has("quick settings", "quick panel")) {
        if (a == null) bolo("पहले एक्सेसिबिलिटी में जार्विस को चालू करो") else a.quick()
        return true
    }
    return false
}
