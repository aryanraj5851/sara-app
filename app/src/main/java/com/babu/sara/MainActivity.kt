// File 5 v11: MainActivity.kt (gol logo, logo par tap se gallery, photo ka home shortcut)
package com.babu.sara

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.text.InputType
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var tts: TextToSpeech
    private lateinit var status: TextView
    private lateinit var out: TextView
    private lateinit var cover: ImageView
    private lateinit var brain: Brain
    private var sr: SpeechRecognizer? = null

    private fun rang(h: String): Int = Color.parseColor(h)

    private fun mk(text: String, color: String): Button {
        val b = Button(this)
        b.text = text
        b.setTextColor(Color.WHITE)
        b.isAllCaps = false
        b.textSize = 16f
        val d = GradientDrawable()
        d.cornerRadius = 48f
        d.setColor(rang(color))
        b.background = d
        val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        lp.setMargins(0, 18, 0, 0)
        b.layoutParams = lp
        return b
    }

    private fun card(v: TextView) {
        val d = GradientDrawable()
        d.cornerRadius = 32f
        d.setColor(rang("#111C2E"))
        d.setStroke(2, rang("#1E88E5"))
        v.background = d
        v.setPadding(32, 28, 32, 28)
        v.setTextColor(Color.WHITE)
        val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        lp.setMargins(0, 18, 0, 0)
        v.layoutParams = lp
    }

    private fun galleryKholo() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT)
        i.addCategory(Intent.CATEGORY_OPENABLE)
        i.type = "image/*"
        startActivityForResult(i, 77)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val p = getSharedPreferences("sara", MODE_PRIVATE)
        val dp = resources.displayMetrics.density
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(48, 90, 48, 60)

        cover = ImageView(this)
        cover.scaleType = ImageView.ScaleType.CENTER_CROP
        val cd = GradientDrawable()
        cd.shape = GradientDrawable.OVAL
        cd.setStroke(4, rang("#FFC107"))
        cover.background = cd
        cover.clipToOutline = true
        cover.setOnClickListener { galleryKholo() }
        val clp = LinearLayout.LayoutParams((150 * dp).toInt(), (150 * dp).toInt())
        clp.gravity = Gravity.CENTER_HORIZONTAL
        cover.layoutParams = clp
        val saved = p.getString("cover", null)
        if (saved != null) {
            try {
                cover.setImageURI(Uri.parse(saved))
            } catch (e: Exception) {
                cover.setImageResource(R.drawable.ic_jarvis)
            }
        } else {
            cover.setImageResource(R.drawable.ic_jarvis)
        }

        val title = TextView(this)
        title.text = "J.A.R.V.I.S"
        title.textSize = 30f
        title.setTextColor(rang("#FFC107"))
        title.gravity = Gravity.CENTER
        title.letterSpacing = 0.25f
        title.setPadding(0, 24, 0, 0)

        status = TextView(this)
        status.textSize = 18f
        status.setTextColor(rang("#00E5FF"))
        status.gravity = Gravity.CENTER
        status.text = "नमस्ते, मैं जार्विस हूँ"
        status.setPadding(0, 12, 0, 12)

        val btn = mk("बोलो", "#1E88E5")
        btn.setOnClickListener { sunna() }
        val onBtn = mk("हमेशा सुनो: चालू", "#2E7D32")
        onBtn.setOnClickListener { chalu() }
        val offBtn = mk("हमेशा सुनो: बंद", "#C62828")
        offBtn.setOnClickListener {
            startService(Intent(this, SaraService::class.java).setAction("STOP"))
            status.text = "हमेशा सुनना बंद कर दिया"
        }

        val qBox = EditText(this)
        qBox.hint = "यहाँ सवाल या कोड की दिक्कत लिखो"
        qBox.setHintTextColor(rang("#7A8AA3"))
        qBox.minLines = 2
        card(qBox)
        val codeBtn = mk("कोडिंग में पूछो", "#EF6C00")
        codeBtn.setOnClickListener {
            val q = qBox.text.toString().trim()
            if (q.isNotEmpty()) {
                out.text = "सोच रहा हूँ..."
                codingPucho(this, q) { t -> bolo(t) }
            }
        }
        val askBtn = mk("आदेश या सवाल भेजो", "#00897B")
        askBtn.setOnClickListener {
            val q = qBox.text.toString().trim()
            if (q.isNotEmpty()) brain.kaam(q.lowercase(Locale.ROOT))
        }
        out = TextView(this)
        out.textSize = 16f
        out.setTextIsSelectable(true)
        out.text = Chat.last
        card(out)
        val copyBtn = mk("जवाब कॉपी करो", "#FFB300")
        copyBtn.setTextColor(Color.BLACK)
        copyBtn.setOnClickListener {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("jarvis", out.text.toString()))
            Toast.makeText(this, "कॉपी हो गया", Toast.LENGTH_SHORT).show()
        }

        val langBtn = mk("", "#6A1B9A")
        fun langText() {
            langBtn.text = if ((p.getString("lang", "en-IN") ?: "en-IN") == "hi-IN") "सुनने की भाषा: हिंदी" else "सुनने की भाषा: English"
        }
        langText()
        langBtn.setOnClickListener {
            val n = if ((p.getString("lang", "en-IN") ?: "en-IN") == "hi-IN") "en-IN" else "hi-IN"
            p.edit().putString("lang", n).apply()
            langText()
        }
        val autoBtn = mk("", "#AD1457")
        fun autoText() {
            autoBtn.text = if (p.getBoolean("autosend", true)) "इंस्टाग्राम ऑटो-सेंड: चालू" else "इंस्टाग्राम ऑटो-सेंड: बंद"
        }
        autoText()
        autoBtn.setOnClickListener {
            p.edit().putBoolean("autosend", !p.getBoolean("autosend", true)).apply()
            autoText()
        }

        val vBtn = mk("आवाज़ बदलो", "#3949AB")
        vBtn.setOnClickListener {
            val l = voiceList(tts)
            if (l.isEmpty()) {
                status.text = "कोई हिंदी आवाज़ नहीं मिली"
            } else {
                val cur = l.indexOfFirst { it.name == p.getString("voice", "") }
                val next = l[(cur + 1) % l.size]
                p.edit().putString("voice", next.name).apply()
                applyVoice(this, tts)
                status.text = "आवाज़: " + next.name
                bolo("मैं जार्विस हूँ, ये मेरी नई आवाज़ है")
            }
        }
        val heavy = mk("आवाज़ और भारी", "#3949AB")
        heavy.setOnClickListener { pitch(-0.1f) }
        val thin = mk("आवाज़ थोड़ी पतली", "#3949AB")
        thin.setOnClickListener { pitch(0.1f) }
        val coverBtn = mk("कवर फ़ोटो चुनो (या ऊपर के लोगो पर टैप करो)", "#D81B60")
        coverBtn.setOnClickListener { galleryKholo() }

        val keyBox = EditText(this)
        keyBox.hint = "Gemini key यहाँ चिपकाओ"
        keyBox.setHintTextColor(rang("#7A8AA3"))
        keyBox.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        card(keyBox)
        val saveBtn = mk("चाबी सेव करो", "#FFC107")
        saveBtn.setTextColor(Color.BLACK)
        saveBtn.setOnClickListener {
            val k = keyBox.text.toString().trim()
            if (k.isNotEmpty()) {
                p.edit().putSt
