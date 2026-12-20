// File 5 v2: MainActivity.kt (mic se sunna aur Hindi mein bolna)
package com.babu.sara

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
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
        box.addView(status)
        box.addView(btn)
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
                status.text = "तुमने कहा: " + t
                bolo("तुमने कहा " + t)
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
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
        sr?.startListening(i)
    }

    override fun onRequestPermissionsResult(c: Int, p: Array<out String>, g: IntArray) {
        super.onRequestPermissionsResult(c, p, g)
        if (g.isNotEmpty() && g[0] == PackageManager.PERMISSION_GRANTED) sunna()
    }

    override fun onDestroy() {
        sr?.destroy()
        tts.shutdown()
        super.onDestroy()
    }
}
