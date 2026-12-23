// File 5 v9: MainActivity.kt (लिखकर सवाल, कोडिंग जवाब, कॉपी बटन)
package com.babu.sara

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var tts: TextToSpeech
    private lateinit var status: TextView
    private lateinit var out: TextView
    private lateinit var brain: Brain
    private var sr: SpeechRecognizer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(48, 120, 48, 48)
        status = TextView(this)
        status.textSize = 22f
        status.text = "नमस्ते, मैं जार्विस हूँ"
        val btn = Button(this)
        btn.text = "बोलो"
        btn.setOnClickListener { sunna() }
        val onBtn = Button(this)
        onBtn.text = "हमेशा सुनो: चालू"
        onBtn.setOnClickListener { chalu() }
        val offBtn = Button(this)
        offBtn.text = "हमेशा सुनो: बंद"
        offBtn.setOnClickListener {
            startService(Intent(this, SaraService::class.java).setAction("STOP"))
            status.text = "हमेशा सुनना बंद कर दिया"
        }
        val qBox = EditText(this)
        qBox.hint = "यहाँ सवाल या कोड की दिक्कत लिखो"
        qBox.minLines = 2
        val codeBtn = Button(this)
        codeBtn.text = "कोडिंग में पूछो"
        codeBtn.setOnClickListener {
            val q = qBox.text.toString().trim()
            if (q.isNotEmpty()) {
                out.text = "सोच रहा हूँ..."
                codingPucho(this, q) { t -> bolo(t) }
            }
        }
        val askBtn = Button(this)
        askBtn.text = "आदेश या सवाल भेजो"
        askBtn.setOnClickListener {
            val q = qBox.text.toString().trim()
            if (q.isNotEmpty()) brain.kaam(q.lowercase(Locale.ROOT))
        }
        out = TextView(this)
        out.textSize = 16f
        out.setTextIsSelectable(true)
        out.text = Chat.last
        val copyBtn = Button(this)
        copyBtn.text = "जवाब कॉपी करो"
        copyBtn.setOnClickListener {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("jarvis", out.text.toString()))
            Toast.makeText(this, "कॉपी हो गया", Toast.LENGTH_SHORT).show()
        }
        val vBtn = Button(this)
        vBtn.text = "आवाज़ बदलो"
        vBtn.setOnClickListener {
            val l = voiceList(tts)
            if (l.isEmpty()) {
                status.text = "कोई हिंदी आवाज़ नहीं मिली"
            } else {
                val p = getSharedPreferences("sara", MODE_PRIVATE)
                val cur = l.indexOfFirst { it.name == p.getString("voice", "") }
                val next = l[(cur + 1) % l.size]
                p.edit().putString("voice", next.name).apply()
                applyVoice(this, tts)
                status.text = "आवाज़: " + next.name
                bolo("मैं जार्विस हूँ, ये मेरी नई आवाज़ है")
            }
        }
        val heavy = Button(this)
        heavy.text = "आवाज़ और भारी"
        heavy.setOnClickListener { pitch(-0.1f) }
        val thin = Button(this)
        thin.text = "आवाज़ थोड़ी पतली"
        thin.setOnClickListener { pitch(0.1f) }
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
        box.addView(onBtn)
        box.addView(offBtn)
        box.addView(qBox)
        box.addView(codeBtn)
        box.addView(askBtn)
        box.addView(out)
        box.addView(copyBtn)
        box.addView(vBtn)
        box.addView(heavy)
        box.addView(thin)
        box.addView(keyBox)
        box.addView(saveBtn)
        val sv = ScrollView(this)
        sv.addView(box)
        setContentView(sv)
        tts = TextToSpeech(this, this)
        brain = Brain(this, { t -> bolo(t) }, { t -> status.text = t })
        askPermissions()
    }

    override fun onResume() {
        super.onResume()
        out.text = Chat.last
        Chat.onUpdate = { t -> runOnUiThread { out.text = t } }
    }

    override fun onPause() {
        Chat.onUpdate = null
        super.onPause()
    }

    private fun pitch(delta: Float) {
        val p = getSharedPreferences("sara", MODE_PRIVATE)
        val n = (p.getFloat("pitch", 0.75f) + delta).coerceIn(0.4f, 1.6f)
        p.edit().putFloat("pitch", n).apply()
        applyVoice(this, tts)
        status.text = "आवाज़ की मोटाई: " + n
        bolo("कैसी लग रही है मेरी आवाज़?")
    }

    private fun askPermissions() {
        val p = ArrayList<String>()
        p.add(Manifest.permission.RECORD_AUDIO)
        p.add(Manifest.permission.READ_CONTACTS)
        p.add(Manifest.permission.CALL_PHONE)
        if (Build.VERSION.SDK_INT >= 33) p.add(Manifest.permission.POST_NOTIFICATIONS)
        val miss = p.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (miss.isNotEmpty()) requestPermissions(miss.toTypedArray(), 1)
    }

    private fun chalu() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            status.text = "पहले माइक की अनुमति दो"
            askPermissions()
            return
        }
        if (!Settings.canDrawOverlays(this)) {
            status.text = "Jarvis को 'दूसरे ऐप्स के ऊपर' की अनुमति दो, फिर वापस आकर चालू दबाओ"
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + packageName)))
            return
        }
        sr?.destroy()
        startForegroundService(Intent(this, SaraService::class.java))
        status.text = "जार्विस अब हमेशा सुन रहा है। 'जार्विस' बोलकर बुलाओ"
    }

    override fun onInit(s: Int) {
        if (s == TextToSpeech.SUCCESS) {
            applyVoice(this, tts)
            bolo("नमस्ते, मैं जार्विस हूँ")
        }
    }

    private fun bolo(t: String) {
        tts.speak(bolne(t), TextToSpeech.QUEUE_FLUSH, null, "sara")
    }

    private fun sunna() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            askPermissions()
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
                    bolo("सुन नहीं पाया")
                    return
                }
                status.text = "तुमने कहा: " + t
                brain.kaam(t)
            }
            override fun onError(e: Int) {
                status.text = "सुन नहीं पाया, दोबारा दबाओ (कोड " + e + ")"
            }
            override fun onReadyForSpeech(p: Bundle?) {
                status.text = "सुन रहा हूँ..."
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

    override fun onDestroy() {
        sr?.destroy()
        tts.shutdown()
        super.onDestroy()
    }
}
