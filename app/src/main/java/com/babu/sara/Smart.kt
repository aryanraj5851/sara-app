// File 21: Smart.kt (जार्विस का सुनहरा दिमाग: गलत सुना सुधारना, सही काम चुनना, बातें याद रखना)
package com.babu.sara

import android.content.Context
import android.os.Handler
import android.os.Looper
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object Smart {
    val history = ArrayList<String>()
    @Volatile var depth = 0
}

private fun prompt(q: String, naam: String, hist: List<String>): String {
    val cmds = listOf(
        "lock the phone", "torch on", "torch off", "battery", "time", "volume up", "volume down",
        "open <app name>", "open instagram reels", "next reel", "previous reel", "like it", "follow",
        "scroll down", "scroll up", "share this reel to <name>", "send karo", "switch account to <name>",
        "take screenshot", "screen report", "go home", "go back", "open notifications", "call <name>",
        "<name> ko message bhejo ki <text>", "<name> ko instagram message bhejo ki <text>",
        "play <song> on jiosaavn", "alarm 7:30 subah", "5 minute timer", "write python code for <task>"
    ).joinToString("\n")
    return "तुम जार्विस हो: एक कड़क, आत्मविश्वासी, तेज़ और थोड़े मज़ाकिया लड़के जैसे फ़ोन असिस्टेंट, " +
        "जो फ़िल्मी जार्विस की तरह अपने मालिक की हर बात समझता है और फ़ोन चलाता है। " +
        "यूज़र की बात बोलकर आई है, इसमें सुनने की गलतियाँ हो सकती हैं (जैसे reel की जगह real, torch की जगह touch)। " +
        "पहले अंदाज़ा लगाओ कि असल में क्या कहा गया। अगर बात फ़ोन पर कोई काम करवाने की है, तो नीचे की सूची में से " +
        "सबसे सही कमांड चुनकर type=command में दो (कमांड में <> वाली जगह असली नाम या चीज़ भरो, कमांड वैसी ही रखो जैसी सूची में है)। " +
        "बाकी हर बात (सवाल, गपशप, सलाह) के लिए type=chat दो और say में देवनागरी हिंदी में एक से तीन छोटे वाक्य का जवाब दो। " +
        "खुद को पुरुष की तरह बोलो (रहा हूँ, करता हूँ), कभी-कभी हल्का मज़ाक या व्यंग्य करो, पर बदतमीज़ी कभी नहीं। " +
        "यूज़र का नाम " + naam + " है, कभी-कभी उसे नाम से बुलाओ। " +
        "सिर्फ़ JSON दो, जैसे {\"type\":\"command\",\"command\":\"lock the phone\"} या {\"type\":\"chat\",\"say\":\"...\"}।\n" +
        "उपलब्ध कमांड:\n" + cmds + "\nपिछली बातचीत:\n" + hist.joinToString("\n") + "\nयूज़र: " + q
}

fun smartKaam(ctx: Context, text: String, bolo: (String) -> Unit, run: (String) -> Unit, fallback: () -> Unit) {
    if (Smart.depth > 0) {
        fallback()
        return
    }
    val p = ctx.getSharedPreferences("sara", Context.MODE_PRIVATE)
    val key = p.getString("key", "") ?: ""
    if (key.isEmpty()) {
        fallback()
        return
    }
    val naam = p.getString("naam", "बाबू") ?: "बाबू"
    val ui = Handler(Looper.getMainLooper())
    val hist = ArrayList(Smart.history)
    Thread {
        var out: JSONObject? = null
        for (m in listOf("gemini-flash-lite-latest", "gemini-flash-latest")) {
            try {
                val part = JSONObject().put("text", prompt(text, naam, hist))
                val content = JSONObject().put("parts", JSONArray().put(part))
                val cfg = JSONObject().put("maxOutputTokens", 400).put("responseMimeType", "application/json")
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
                val txt = JSONObject(resp).getJSONArray("candidates").getJSONObject(0)
                    .getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
                out = JSONObject(txt)
                break
            } catch (e: Exception) {
            }
        }
        val o = out
        ui.post {
            if (o == null) {
                fallback()
                return@post
            }
            val type = o.optString("type")
            val say = o.optString("say")
            val cmd = o.optString("command").trim()
            if (type == "command" && cmd.isNotEmpty()) {
                Smart.history.add("यूज़र: " + text)
                Smart.history.add("जार्विस ने किया: " + cmd)
                while (Smart.history.size > 8) Smart.history.removeAt(0)
                Smart.depth++
                try {
                    run(cmd.lowercase())
                } finally {
                    Smart.depth--
                }
            } else if (say.isNotBlank()) {
                Smart.history.add("यूज़र: " + text)
                Smart.history.add("जार्विस: " + say)
                while (Smart.history.size > 8) Smart.history.removeAt(0)
                Chat.last = say
                Chat.onUpdate?.invoke(say)
                bolo(say)
            } else {
                fallback()
            }
        }
    }.start()
}
