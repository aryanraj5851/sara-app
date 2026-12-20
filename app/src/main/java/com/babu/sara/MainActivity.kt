// File 5 v6: MainActivity.kt (call aur WhatsApp message ke saath)
package com.babu.sara

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Bundle
import android.provider.ContactsContract
import android.provider.MediaStore
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var tts: TextToSpeech
    private lateinit var status: TextView
    private var sr: SpeechRecognizer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(48, 160, 48, 48)
        status = TextView(this)
        status.textSize = 22f
        status.text = "नमस्ते, मैं सारा हूँ"
        val btn = Button(this)
        btn.text = "बोलो"
        btn.setOnClickListener { sunna() }
        val keyBox = EditText(this)
        keyBox.hint = "Gemini key यहाँ चिपकाओ"
        keyBox.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        val saveBtn = Button(this)
        saveBtn.text = "चाबी सेव करो"
        saveBtn.setOnClickListener {
            val k = keyBox.text.toString().trim()
            if (k.isNotEmpty()) {
                getSharedPreferences("sara", MODE_PRIVATE).edit().putString("key", k).apply()
                keyBox.setText("")
                status.text = "चाबी सेव हो गई"
            }
        }
        box.addView(status)
        box.addView(btn)
        box.addView(keyBox)
        box.addView(saveBtn)
        setContentView(box)
        tts = TextToSpeech(this, this)
    }

    override fun onInit(s: Int) {
        if (s == TextToSpeech.SUCCESS) {
            tts.language = Locale("hi", "IN")
            bolo("नमस्ते, मैं सारा हूँ")
        }
    }

    private fun bolo(t: String) {
        tts.speak(t, TextToSpeech.QUEUE_FLUSH, null, "sara")
    }

    private fun torch(on: Boolean) {
        try {
            val cm = getSystemService(Context.CAMERA_SERVICE) as CameraManager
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
        val i = packageManager.getLaunchIntentForPackage(p)
        if (i == null) {
            bolo("ऐप नहीं मिला")
        } else {
            startActivity(i)
            bolo("खोल रही हूँ")
        }
    }

    private fun izajat(): Boolean {
        val need = arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.CALL_PHONE)
        if (need.all { checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }) return true
        requestPermissions(need, 2)
        bolo("अनुमति दे दो, फिर दोबारा बोलो")
        return false
    }

    private fun dhundo(naam: String): Pair<String, String>? {
        if (naam.isEmpty()) return null
        val c = contentResolver.query(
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
        bolo(f.first + " को कॉल लगा रही हूँ")
        val num = f.second.filter { it.isDigit() || it == '+' }
        startActivity(Intent(Intent.ACTION_CALL, Uri.parse("tel:" + num)))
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
            startActivity(i)
            bolo("मैसेज तैयार है, भेजने के लिए सेंड दबाओ")
        } catch (e: Exception) {
            bolo("व्हाट्सएप नहीं खुला")
        }
    }

    private fun gemini(q: String) {
        val key = getSharedPreferences("sara", MODE_PRIVATE).getString("key", "") ?: ""
        if (key.isEmpty()) {
            bolo("पहले जेमिनी की चाबी सेव करो")
            return
        }
        status.text = "सोच रही हूँ..."
        Thread {
            var ans = ""
            var err = ""
            val models = listOf("gemini-flash-lite-latest", "gemini-flash-latest")
            for (m in models) {
                try {
                    val prompt = "तुम सारा हो, एक मीठी लड़की जैसी फ़ोन असिस्टेंट। हिंदी देवनागरी में सिर्फ़ एक या दो छोटे वाक्य में जवाब दो। सवाल: " + q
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
            runOnUiThread {
                if (ans.isEmpty()) {
                    status.text = "जेमिनी अभी व्यस्त है: " + err.take(80)
                    bolo("जेमिनी अभी व्यस्त है")
                } else {
                    status.text = ans
                    bolo(ans)
                }
            }
        }.start()
    }

    private fun kaam(t0: String) {
        val t = t0.lowercase(Locale.ROOT)
        fun has(vararg w: String): Boolean = w.any { t.contains(it) }
        when {
            has("message", "msg", "मैसेज") && (t.contains(" ko ") || t.contains(" को ")) -> whatsappMsg(t)
            has("call", "कॉल") -> callKaro(t)
            has("torch", "टॉर्च", "टार्च", "flashlight", "फ्लैश") -> {
                val off = has("off", "ऑफ", "बंद", "बुझा", "band")
                torch(!off)
                bolo(if (off) "टॉर्च बंद कर दी" else "टॉर्च चालू कर दी")
            }
            has("battery", "बैटरी") -> {
                val bm = getSystemService(Context.BATTERY_SERVICE) as BatteryManager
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
                    val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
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
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u)))
                bolo("यूट्यूब खोल रही हूँ")
            }
            has("whatsapp", "व्हाट्सएप", "व्हाट्सऐप", "वाट्सएप") -> openPkg("com.whatsapp")
            has("camera", "कैमरा") -> {
                startActivity(Intent(MediaStore.ACTION_IMAGE_CAPTURE))
                bolo("कैमरा खोल रही हूँ")
            }
            has("chrome", "क्रोम") -> openPkg("com.android.chrome")
            else -> gemini(t0)
        }
    }

    private fun sunna() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 1)
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            status.text = "इस फ़ोन में आवाज़ पहचान नहीं मिली"
            return
        }
        sr?.destroy()
        sr = SpeechRecognizer.createSpeechRecognizer(this)
        sr?.setRecognitionListener(object : RecognitionListener {
            override fun onResults(r: Bundle?) {
                val t = r?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull() ?: ""
                if (t.isEmpty()) {
                    bolo("सुन नहीं पाई")
                    return
                }
                status.text = "तुमने कहा: " + t
                kaam(t)
            }
            override fun onError(e: Int) {
                status.text = "सुन नहीं पाई, दोबारा दबाओ (कोड " + e + ")"
            }
            override fun onReadyForSpeech(p: Bundle?) {
                status.text = "सुन रही हूँ..."
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(v: Float) {}
            override fun onBufferReceived(b: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(p: Bundle?) {}
            override fun onEvent(t: Int, p: Bundle?) {}
        })
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
        sr?.startListening(i)
    }

    override fun onRequestPermissionsResult(c: Int, p: Array<out String>, g: IntArray) {
        super.onRequestPermissionsResult(c, p, g)
        if (c == 1 && g.isNotEmpty() && g[0] == PackageManager.PERMISSION_GRANTED) sunna()
    }

    override fun onDestroy() {
        sr?.destroy()
        tts.shutdown()
        super.onDestroy()
    }
}
