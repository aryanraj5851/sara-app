// File 8 v6: SaraService.kt (ek saans mein "Jarvis lock the phone" jaisi command)
package com.babu.sara

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.ToneGenerator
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
import org.json.JSONObject
import org.vosk.LibVosk
import org.vosk.LogLevel
import org.vosk.Model
import org.vosk.Recognizer

class SaraService : Service(), TextToSpeech.OnInitListener {
    private val WAKE = 0
    private val LISTEN = 2
    private val RESPOND = 3

    private lateinit var tts: TextToSpeech
    private lateinit var brain: Brain
    private var sr: SpeechRecognizer? = null
    private val h = Handler(Looper.getMainLooper())

    @Volatile private var mode = 0
    @Volatile private var modeSince = 0L
    @Volatile private var speaking = false
    @Volatile private var needReset = false
    @Volatile private var alive = true
    @Volatile private var blockUntil = 0L
    private var ttsReady = false
    private var tries = 0

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        if (i?.action == "STOP") {
            alive = false
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    private fun note(text: String): Notification =
        Notification.Builder(this, "sara")
            .setContentTitle("Jarvis")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .build()

    private fun suchna(text: String) {
        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).notify(1, note(text))
    }

    override fun onCreate() {
        super.onCreate()
        val ch = NotificationChannel("sara", "Jarvis", NotificationManager.IMPORTANCE_LOW)
        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(ch)
        val n = note("शुरू हो रहा है...")
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        } else {
            startForeground(1, n)
        }
        tts = TextToSpeech(this, this)
        brain = Brain(this, { t -> bolo(t) }, { })
        modeSince = System.currentTimeMillis()
        Thread {
            try {
                shuru()
            } catch (e: Throwable) {
                suchna("गड़बड़: " + (e.message ?: e.javaClass.simpleName).take(80))
            }
        }.start()
    }

    override fun onInit(s: Int) {
        if (s != TextToSpeech.SUCCESS) return
        applyVoice(this, tts)
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(u: String?) {}
            override fun onDone(u: String?) {
                h.post { baatKhatam() }
            }
            override fun onError(u: String?) {
                h.post { baatKhatam() }
            }
        })
        ttsReady = true
    }

    private fun bolo(t: String) {
        if (!ttsReady) return
        speaking = true
        tts.speak(bolne(t), TextToSpeech.QUEUE_FLUSH, null, "sara")
    }

    private fun baatKhatam() {
        speaking = false
        needReset = true
        if (mode == RESPOND) backToWake()
    }

    private fun backToWake() {
        sr?.destroy()
        sr = null
        speaking = false
        needReset = true
        blockUntil = System.currentTimeMillis() + 2500
        modeSince = System.currentTimeMillis()
        mode = WAKE
        h.postDelayed({ if (mode == WAKE) suchna("Jarvis सुन रहा है") }, 5000)
    }

    private fun beep() {
        try {
            val t = ToneGenerator(AudioManager.STREAM_MUSIC, 100)
            t.startTone(ToneGenerator.TONE_PROP_BEEP, 150)
            h.postDelayed({ t.release() }, 400)
        } catch (e: Exception) {
        }
    }

    private fun jaaga() {
        tries = 0
        suchna("सुन लिया, बीप के बाद बोलिए")
        beep()
        h.postDelayed({ startCommand() }, 550)
    }

    private fun chalao(cmd: String) {
        suchna("सुना: " + cmd.take(60))
        brain.kaam(cmd)
        h.postDelayed({
            if (mode == RESPOND && !speaking) backToWake()
        }, 4000)
    }

    private fun startCommand() {
        if (mode != LISTEN) return
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            suchna("आवाज़ पहचान नहीं मिली")
            backToWake()
            return
        }
        sr?.destroy()
        sr = SpeechRecognizer.createSpeechRecognizer(this)
        sr?.setRecognitionListener(object : RecognitionListener {
            override fun onResults(r: Bundle?) {
                                val t = pick(r?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION) ?: arrayListOf())
                if (t.isEmpty()) {
                    suchna("कुछ सुनाई नहीं दिया")
                    backToWake()
                    return
                }
                mode = RESPOND
                modeSince = System.currentTimeMillis()
                chalao(t)
            }
            override fun onError(e: Int) {
                suchna("सुन नहीं पाया, कोड " + e)
                val dobara = e == SpeechRecognizer.ERROR_RECOGNIZER_BUSY || e == SpeechRecognizer.ERROR_CLIENT
                if (dobara && tries < 2) {
                    tries++
                    sr?.destroy()
                    sr = null
                    h.postDelayed({ startCommand() }, 800)
                } else {
                    backToWake()
                }
            }
            override fun onReadyForSpeech(p: Bundle?) {
                suchna("बोलिए...")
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
                i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, getSharedPreferences("sara", MODE_PRIVATE).getString("lang", "en-IN") ?: "en-IN")
        i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
        i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L)
        sr?.startListening(i)
    }

    private fun shuru() {
        if (!modelReady(this)) {
            suchna("मॉडल डाउनलोड हो रहा है...")
            h.post { bolo("मॉडल डाउनलोड हो रहा है, वाईफ़ाई चालू रखो") }
            val ok = downloadModel(this) { t -> suchna(t) }
            if (!ok) {
                suchna("मॉडल डाउनलोड नहीं हुआ, नेट देखकर दोबारा चालू करो")
                h.post { bolo("मॉडल डाउनलोड नहीं हुआ") }
                return
            }
        }
        LibVosk.setLogLevel(LogLevel.WARNINGS)
        val model = Model(modelDir(this).path)
        val rec = Recognizer(model, 16000.0f, "[\"jarvis\", \"[unk]\"]")
        val rec2 = Recognizer(model, 16000.0f)
        suchna("Jarvis सुन रहा है")
        h.post { bolo("मैं तैयार हूँ, जार्विस बोलकर बुलाओ") }
        loop(rec, rec2)
        rec.close()
        rec2.close()
        model.close()
    }

    private fun tala(s: String): String {
        val frag = setOf("jarvis", "jar", "jer", "jarves", "service", "this", "vis", "is", "jarvish", "jarvi", "travis")
        val w = s.trim().split(" ").filter { it.isNotBlank() }.toMutableList()
        var k = 0
        while (k < 2 && w.isNotEmpty() && w[0] in frag) {
            w.removeAt(0)
            k++
        }
        return w.joinToString(" ")
    }

    private fun loop(rec: Recognizer, rec2: Recognizer) {
        val rate = 16000
        val minBuf = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val buf = ShortArray(1600)
        val chunks = ArrayList<ShortArray>()
        var ar: AudioRecord? = null
        while (alive) {
            if (mode != WAKE) {
                val cur = ar
                if (cur != null) {
                    try { cur.stop() } catch (e: Exception) {}
                    cur.release()
                    ar = null
                }
                chunks.clear()
                if (System.currentTimeMillis() - modeSince > 25000) h.post { backToWake() }
                Thread.sleep(100)
                continue
            }
            if (ar == null) {
                try {
                    val r = AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(minBuf, 8000))
                    if (r.state != AudioRecord.STATE_INITIALIZED) {
                        r.release()
                        Thread.sleep(500)
                        continue
                    }
                    r.startRecording()
                    rec.reset()
                    ar = r
                } catch (e: Exception) {
                    Thread.sleep(500)
                    continue
                }
            }
            val rd = ar ?: continue
            val n = rd.read(buf, 0, buf.size)
            if (n <= 0) continue
            if (speaking || System.currentTimeMillis() < blockUntil) {
                needReset = true
                chunks.clear()
                continue
            }
            if (needReset) {
                rec.reset()
                chunks.clear()
                needReset = false
            }
            chunks.add(buf.copyOf(n))
            if (chunks.size > 120) chunks.removeAt(0)
            if (rec.acceptWaveForm(buf, n)) {
                val text = JSONObject(rec.result).optString("text").trim()
                if (text.startsWith("jarvis")) {
                    var cmd = ""
                    if (text.length > 6) {
                        rec2.reset()
                        for (c in chunks) rec2.acceptWaveForm(c, c.size)
                        cmd = tala(JSONObject(rec2.finalResult).optString("text"))
                    }
                    chunks.clear()
                    rec.reset()
                    modeSince = System.currentTimeMillis()
                    if (cmd.isNotEmpty()) {
                        mode = RESPOND
                        h.post { chalao(cmd) }
                    } else {
                        mode = LISTEN
                        h.post { jaaga() }
                    }
                } else {
                    chunks.clear()
                }
            }
        }
        val last = ar
        if (last != null) {
            try { last.stop() } catch (e: Exception) {}
            last.release()
        }
    }

    override fun onDestroy() {
        alive = false
        h.removeCallbacksAndMessages(null)
        sr?.destroy()
        tts.shutdown()
        super.onDestroy()
    }
}
