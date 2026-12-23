// File 7 v2: Brain.kt (जार्विस का दिमाग: नाम याद रखना, लड़कों वाली भाषा, मज़ाकिया जवाब)
package com.babu.sara

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract
import android.provider.MediaStore
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar
import java.util.Locale

class Brain(
    private val ctx: Context,
    private val bolo: (String) -> Unit,
    private val dikhao: (String) -> Unit
) {
    private val ui = Handler(Looper.getMainLooper())

    private fun prefs() = ctx.getSharedPreferences("sara", Context.MODE_PRIVATE)

    private fun mera(): String = prefs().getString("naam", "बाबू") ?: "बाबू"

    private fun go(i: Intent) {
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(i)
    }

    private fun naamKaam(t: String): Boolean {
        val mine = listOf("mera naam", "मेरा नाम", "my name")
        if (mine.none { t.contains(it) }) {
            if (listOf("tumhara naam", "तुम्हारा नाम", "your name", "aapka naam", "आपका नाम").any { t.contains(it) }) {
                bolo("मेरा नाम जार्विस है, और आपका नाम " + mera() + " है")
                return true
            }
            return false
        }
        val ask = listOf("kya hai", "क्या है", "what is", "what's")
        if (ask.any { t.contains(it) }) {
            bolo("आपका नाम " + mera() + " है, मैं भूलता नहीं")
            return true
        }
        val m = Regex("(?:mera naam|मेरा नाम|my name is)\\s+(.+?)(?:\\s+(?:hai|है|hain))?\\s*$").find(t)
        val n = m?.groupValues?.get(1)?.trim() ?: ""
        if (n.isEmpty()) {
            bolo("नाम समझ नहीं आया, ऐसे बोलो: मेरा नाम राहुल है")
        } else {
            prefs().edit().putString("naam", n).apply()
            bolo("ठीक है " + n + ", अब से मैं आपको इसी नाम से बुलाऊँगा")
        }
        return true
    }

    private fun torch(on: Boolean) {
        try {
            val cm = ctx.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            for (id in cm.cameraIdList) {
                val c = cm.getCameraCharacteristics(id)
                if (c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true) {
                    cm.setTorchMode(id, on)
                    return
                }
            }
        } catch (e: Exception) {
            bolo("टॉर्च नहीं चली")
        }
    }

    private fun openPkg(p: String) {
        val i = ctx.packageManager.getLaunchIntentForPackage(p)
        if (i == null) {
            bolo("ऐप नहीं मिला")
        } else {
            go(i)
            bolo("खोल रहा हूँ")
        }
    }

    private fun izajat(): Boolean {
        val need = arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.CALL_PHONE)
        if (need.all { ctx.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }) return true
        bolo("ऐप खोलकर अनुमति दे दो")
        return false
    }

    private fun dhundo(naam: String): Pair<String, String>? {
        if (naam.isEmpty()) return null
        val c = ctx.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER),
            null, null, null
        ) ?: return null
        c.use {
            while (it.moveToNext()) {
                val n = it.getString(0) ?: ""
                if (n.lowercase(Locale.ROOT).contains(naam)) {
                    return Pair(n, it.getString(1) ?: "")
                }
            }
        }
        return null
    }

    private fun number(n: String): String {
        val d = n.filter { it.isDigit() }
        return if (d.length == 10) "91" + d else if (d.length == 11 && d.startsWith("0")) "91" + d.substring(1) else d
    }

    private fun callKaro(t: String) {
        if (!izajat()) return
        val skip = listOf("call", "कॉल", "karo", "kar", "do", "ko", "lagao", "laga", "phone", "please", "को", "करो", "लगाओ", "फोन", "दो")
        val naam = t.split(" ").filter { it.isNotBlank() && it !in skip }.joinToString(" ")
        val f = dhundo(naam)
        if (f == null) {
            bolo("ये कॉन्टैक्ट नहीं मिला")
            return
        }
        bolo(f.first + " को कॉल लगा रहा हूँ")
        val num = f.second.filter { it.isDigit() || it == '+' }
        go(Intent(Intent.ACTION_CALL, Uri.parse("tel:" + num)))
    }

    private fun whatsappMsg(t: String) {
        if (!izajat()) return
        val sep = if (t.contains(" ko ")) " ko " else " को "
        val a = t.substringBefore(sep)
        val rest = t.substringAfter(sep)
        val p = rest.split(Regex(" (ki|ke|कि|के|that) "), 2)
        if (p.size < 2 || p[1].isBlank()) {
            bolo("मैसेज में क्या लिखूँ? ऐसे बोलो: रवि को मैसेज भेजो कि मैं लेट हूँ")
            return
        }
        val skip = listOf("whatsapp", "message", "msg", "send", "pe", "par", "per", "me", "mein", "ek", "व्हाट्सएप", "मैसेज", "पर", "पे", "में")
        val naam = a.split(" ").filter { it.isNotBlank() && it !in skip }.joinToString(" ")
        val f = dhundo(naam)
        if (f == null) {
            bolo("ये कॉन्टैक्ट नहीं मिला")
            return
        }
        val msg = p[1].trim()
        val u = "https://wa.me/" + number(f.second) + "?text=" + Uri.encode(msg)
        val i = Intent(Intent.ACTION_VIEW, Uri.parse(u))
        i.setPackage("com.whatsapp")
        try {
            go(i)
            bolo("मैसेज तैयार है, भेजने के लिए सेंड दबाओ")
        } catch (e: Exception) {
            bolo("व्हाट्सएप नहीं खुला")
        }
    }

    private fun gemini(q: String) {
        val key = prefs().getString("key", "") ?: ""
        if (key.isEmpty()) {
            bolo("पहले जेमिनी की चाबी सेव करो")
            return
        }
        dikhao("सोच रहा हूँ...")
        Thread {
            var ans = ""
            var err = ""
            val models = listOf("gemini-flash-lite-latest", "gemini-flash-latest")
            for (m in models) {
                try {
                    val prompt = "तुम जार्विस हो, एक कड़क, आत्मविश्वासी और थोड़े मज़ाकिया लड़के जैसे फ़ोन असिस्टेंट। " +
                        "तुम खुद को हमेशा पुरुष की तरह बोलते हो (रहा हूँ, करता हूँ)। यूज़र का नाम " + mera() +
                        " है, कभी-कभी उसे इसी नाम से बुलाओ। हिंदी देवनागरी में सिर्फ़ एक या दो छोटे वाक्य में जवाब दो। " +
                        "कभी-कभी हल्का मज़ाक या हल्का व्यंग्य करो, पर कभी बदतमीज़ी मत करो। सवाल: " + q
                    val part = JSONObject().put("text", prompt)
                    val content = JSONObject().put("parts", JSONArray().put(part))
                    val cfg = JSONObject().put("maxOutputTokens", 400)
                    val body = JSONObject().put("contents", JSONArray().put(content)).put("generationConfig", cfg)
                    val u = "https://generativelanguage.googleapis.com/v1beta/models/" + m + ":generateContent"
                    val c = URL(u).openConnection() as HttpURLConnection
                    c.requestMethod = "POST"
                    c.setRequestProperty("Content-Type", "application/json")
                    c.setRequestProperty("x-goog-api-key", key)
                    c.connectTimeout = 10000
                    c.readTimeout = 20000
                    c.doOutput = true
                    c.outputStream.use { it.write(body.toString().toByteArray()) }
                    val resp = c.inputStream.bufferedReader().readText()
                    ans = JSONObject(resp).getJSONArray("candidates").getJSONObject(0)
                        .getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
                    if (ans.isNotEmpty()) break
                } catch (e: Exception) {
                    err = (e.message ?: e.javaClass.simpleName)
                }
            }
            ui.post {
                if (ans.isEmpty()) {
                    dikhao("जेमिनी अभी व्यस्त है: " + err.take(80))
                    bolo("जेमिनी अभी व्यस्त है")
                } else {
                    dikhao(masc(ans))
                    bolo(ans)
                }
            }
        }.start()
    }

    fun kaam(t0: String) {
        val t = t0.lowercase(Locale.ROOT)
        fun has(vararg w: String): Boolean = w.any { t.contains(it) }
                if (naamKaam(t)) return
        if (phoneKaam(ctx, t, bolo)) return
        when {
            has("message", "msg", "मैसेज") && (t.contains(" ko ") || t.contains(" को ")) -> whatsappMsg(t)
            has("call", "कॉल") -> callKaro(t)
            has("torch", "टॉर्च", "टार्च", "flashlight", "फ्लैश") -> {
                val off = has("off", "ऑफ", "बंद", "बुझा", "band")
                torch(!off)
                bolo(if (off) "टॉर्च बंद कर दी" else "टॉर्च चालू कर दी")
            }
            has("battery", "बैटरी") -> {
                val bm = ctx.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
                val p = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                bolo("बैटरी " + p + " प्रतिशत है")
            }
            has("time", "टाइम", "समय", "बजे") -> {
                val c = Calendar.getInstance()
                val h = c.get(Calendar.HOUR)
                val hh = if (h == 0) 12 else h
                bolo("अभी " + hh + " बजकर " + c.get(Calendar.MINUTE) + " मिनट हुए हैं")
            }
            has("volume", "वॉल्यूम", "आवाज") -> {
                val up = has("up", "बढ", "ज्यादा", "तेज", "badha", "increase")
                val down = has("down", "कम", "घटा", "धीम", "kam", "decrease")
                if (up || down) {
                    val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                    val d = if (up) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
                    am.adjustStreamVolume(AudioManager.STREAM_MUSIC, d, AudioManager.FLAG_SHOW_UI)
                    bolo(if (up) "आवाज़ बढ़ा दी" else "आवाज़ कम कर दी")
                } else {
                    bolo("आवाज़ बढ़ाओ या कम करो बोलो")
                }
            }
            has("youtube", "यूट्यूब") -> {
                val stop = listOf("youtube", "यूट्यूब", "पर", "पे", "में", "चलाओ", "लगाओ", "खोलो", "search", "सर्च", "करो", "pe", "par", "per", "lagao", "chalao", "karo", "kholo")
                val q = t.split(" ").filter { it.isNotBlank() && it !in stop }.joinToString(" ")
                val u = if (q.isEmpty()) "https://www.youtube.com" else "https://www.youtube.com/results?search_query=" + Uri.encode(q)
                go(Intent(Intent.ACTION_VIEW, Uri.parse(u)))
                bolo("यूट्यूब खोल रहा हूँ")
            }
            has("whatsapp", "व्हाट्सएप", "व्हाट्सऐप", "वाट्सएप") -> openPkg("com.whatsapp")
            has("camera", "कैमरा") -> {
                go(Intent(MediaStore.ACTION_IMAGE_CAPTURE))
                bolo("कैमरा खोल रहा हूँ")
            }
            has("chrome", "क्रोम") -> openPkg("com.android.chrome")
                        else -> if (!appKholo(ctx, t, bolo)) smartKaam(ctx, t0, bolo, { c -> kaam(c) }, { gemini(t0) })
        }
    }
}
