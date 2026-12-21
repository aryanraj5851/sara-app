// File 8 v2: SaraService.kt (background में "जार्विस" सुनना)
package com.babu.sara

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

class SaraService : Service(), TextToSpeech.OnInitListener {
    private lateinit var tts: TextToSpeech
    private lateinit var brain: Brain
    private var sr: SpeechRecognizer? = null
    private val h = Handler(Looper.getMainLooper())
    private var awakeTill = 0L
    private var speaking = false
    private var stopped = false

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        if (i?.action == "STOP") {
            stopped = true
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onCreate() {
        super.onCreate()
        val ch = NotificationChannel("sara", "Jarvis", NotificationManager.IMPORTANCE_LOW)
        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(ch)
        val n = Notification.Builder(this, "sara")
            .setContentTitle("Jarvis सुन रहा है")
            .setContentText("'जार्विस' बोलकर बुलाओ")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .build()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        } else {
            startForeground(1, n)
        }
        tts = TextToSpeech(this, this)
        brain = Brain(this, { t -> bolo(t) }, { })
    }

    override fun onInit(s: Int) {
        if (s != TextToSpeech.SUCCESS) return
        applyVoice(this, tts)
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(u: String?) {}
            override fun onDone(u: String?) {
                h.post {
                    speaking = false
                    listen()
                }
            }
            override fun onError(u: String?) {
                h.post {
                    speaking = false
                    listen()
                }
            }
        })
        bolo("मैं सुन रहा हूँ, जार्विस बोलकर बुलाओ")
    }

    private fun bolo(t: String) {
        speaking = true
        sr?.cancel()
        tts.speak(bolne(t), TextToSpeech.QUEUE_FLUSH, null, "sara")
    }

    private fun listen() {
        if (stopped || speaking) return
        h.postDelayed({ start() }, 400)
    }

    private fun start() {
        if (stopped || speaking) return
        sr?.destroy()
        sr = SpeechRecognizer.createSpeechRecognizer(this)
        sr?.setRecognitionListener(object : RecognitionListener {
            override fun onResults(r: Bundle?) {
                val t = r?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull() ?: ""
                if (t.isNotEmpty()) suna(t)
                listen()
            }
            override fun onError(e: Int) {
                listen()
            }
            override fun onReadyForSpeech(p: Bundle?) {}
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

    private fun suna(t0: String) {
        val t = t0.lowercase(Locale.ROOT)
        val words = listOf("jarvis", "jarvish", "jarwis", "jarves", "jervis", "जार्विस", "जारविस", "जार्विश", "जरविस")
        var cmd: String? = null
        for (w in words) {
            val ix = t.indexOf(w)
            if (ix >= 0) {
                cmd = t.substring(ix + w.length).trim()
                break
            }
        }
        if (cmd != null) {
            if (cmd.isEmpty()) {
                awakeTill = System.currentTimeMillis() + 10000
                bolo("जी, बोलिए")
            } else {
                awakeTill = 0
                brain.kaam(cmd)
            }
        } else if (System.currentTimeMillis() < awakeTill) {
            awakeTill = 0
            brain.kaam(t)
        }
    }

    override fun onDestroy() {
        stopped = true
        h.removeCallbacksAndMessages(null)
        sr?.destroy()
        tts.shutdown()
        super.onDestroy()
    }
}
