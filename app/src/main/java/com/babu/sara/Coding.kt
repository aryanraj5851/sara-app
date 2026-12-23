// File 19: Coding.kt (कोडिंग में मदद: लंबे जवाब ऐप में, छोटा सार बोलकर)
package com.babu.sara

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object Chat {
    @Volatile var last: String = ""
    @Volatile var onUpdate: ((String) -> Unit)? = null
}

private val kw = listOf(
    "code", "coding", "python", "java", "kotlin", "html", "css", "flask", "function", "error", "bug",
    "program", "script", "sql", "javascript", "debug", "algorithm", "कोड", "प्रोग्राम", "एरर"
)

fun isCoding(t: String): Boolean = kw.any { t.contains(it) }

fun codingKaam(ctx: Context, t: String, bolo: (String) -> Unit): Boolean {
    if (!isCoding(t)) return false
    if (listOf("open ", "kholo", "khol ", "खोलो").any { t.contains(it) }) return false
    codingPucho(ctx, t, bolo)
    return true
}

fun codingPucho(ctx: Context, q: String, bolo: (String) -> Unit) {
    val p = ctx.getSharedPreferences("sara", Context.MODE_PRIVATE)
    val key = p.getString("key", "") ?: ""
    if (key.isEmpty()) {
        bolo("पहले जेमिनी की चाबी सेव करो")
        return
    }
    val naam = p.getString("naam", "बाबू") ?: "बाबू"
    Thread {
        var ans = ""
        var err = ""
        val models = listOf("gemini-flash-latest", "gemini-flash-lite-latest")
        for (m in models) {
            try {
                val prompt = "तुम जार्विस हो, एक अनुभवी कोडिंग मेंटर। यूज़र शुरुआती है और मोबाइल पर Google Colab, Python, HTML, CSS और Flask में काम करता है। " +
                    "नियम: 1) जवाब की पहली लाइन 'सार: ' से शुरू करो, हिंदी में एक छोटा वाक्य। " +
                    "2) फिर पूरा चलने लायक कोड दो, कोड ब्लॉक में, और हर कोड ब्लॉक की पहली लाइन में कमेंट के रूप में उसका शीर्षक लिखो। " +
                    "3) फिर सरल हिंदी में स्टेप-बाय-स्टेप समझाओ। 4) यूज़र का नाम " + naam + " है। सवाल: " + q
                val part = JSONObject().put("text", prompt)
                val content = JSONObject().put("parts", JSONArray().put(part))
                val cfg = JSONObject().put("maxOutputTokens", 3000)
                val body = JSONObject().put("contents", JSONArray().put(content)).put("generationConfig", cfg)
                val u = "https://generativelanguage.googleapis.com/v1beta/models/" + m + ":generateContent"
                val c = URL(u).openConnection() as HttpURLConnection
                c.requestMethod = "POST"
                c.setRequestProperty("Content-Type", "application/json")
                c.setRequestProperty("x-goog-api-key", key)
                c.connectTimeout = 10000
                c.readTimeout = 60000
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
        val show = if (ans.isEmpty()) "जेमिनी अभी व्यस्त है: " + err.take(80) else ans
        Chat.last = show
        Chat.onUpdate?.invoke(show)
        val sar = show.lines().firstOrNull { it.trim().startsWith("सार") }?.substringAfter(":")?.trim()
        val line = if (ans.isEmpty()) "जेमिनी अभी व्यस्त है" else (sar ?: "जवाब तैयार है") + "। पूरा जवाब ऐप में है"
        try {
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(NotificationChannel("sara", "Jarvis", NotificationManager.IMPORTANCE_LOW))
            val i = Intent(ctx, MainActivity::class.java)
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            val pi = PendingIntent.getActivity(ctx, 0, i, PendingIntent.FLAG_IMMUTABLE)
            val n = Notification.Builder(ctx, "sara")
                .setContentTitle("Jarvis का जवाब तैयार")
                .setContentText(sar ?: "ऐप खोलकर देखो")
                .setStyle(Notification.BigTextStyle().bigText(show.take(3000)))
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build()
            nm.notify(2, n)
        } catch (e: Exception) {
        }
        bolo(line)
    }.start()
}
