// File 10: Voice.kt (आवाज़ चुनना, भारी या पतली करना)
package com.babu.sara

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import java.util.Locale

fun voiceList(tts: TextToSpeech): List<Voice> {
    val v: Set<Voice> = try { tts.voices } catch (e: Exception) { null } ?: return emptyList()
    return v.filter { it.locale.language == "hi" }.sortedBy { it.name }
}

fun applyVoice(ctx: Context, tts: TextToSpeech) {
    val p = ctx.getSharedPreferences("sara", Context.MODE_PRIVATE)
    tts.language = Locale("hi", "IN")
    val name = p.getString("voice", null)
    if (name != null) {
        val v = voiceList(tts).firstOrNull { it.name == name }
        if (v != null) tts.voice = v
    }
    tts.setPitch(p.getFloat("pitch", 0.75f))
    tts.setSpeechRate(p.getFloat("rate", 0.95f))
}
