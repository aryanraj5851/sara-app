// File 20: Music.kt (JioSaavn पर गाना चलाना)
package com.babu.sara

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore

const val SAAVN = "com.jio.media.jiobeats"

fun musicKaam(ctx: Context, t: String, bolo: (String) -> Unit): Boolean {
    fun has(vararg w: String): Boolean = w.any { t.contains(it) }
    val names = arrayOf("jiosaavn", "jio saavn", "jio savan", "jio sawan", "jio sawn", "jio saavan", "jiosavan", "saavn", "saavan", "जियो सावन", "जियो साव")
    if (!has(*names)) return false
    val noise = listOf(
        "jiosaavn", "jio", "saavn", "saavan", "savan", "sawan", "sawn", "jiosavan", "play", "chalao", "lagao", "laga",
        "gana", "gaana", "song", "songs", "par", "pe", "per", "on", "ka", "ki", "ko", "sunao", "bajao", "music",
        "please", "kholo", "open", "se", "में", "पर", "चलाओ", "लगाओ", "गाना", "जियो", "सावन", "चला", "दो", "do",
        "karo", "kar", "mere", "liye", "the", "a", "by"
    )
    val q = t.split(" ").filter { it.isNotBlank() && it !in noise }.joinToString(" ").trim()
    val pm = ctx.packageManager
    val launch = pm.getLaunchIntentForPackage(SAAVN)
    if (launch == null) {
        bolo("जियो सावन ऐप नहीं मिला")
        return true
    }
    if (q.isEmpty()) {
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(launch)
        bolo("जियो सावन खोल रहा हूँ, कौन सा गाना चलाऊँ?")
        return true
    }
    try {
        val i = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH)
        i.setPackage(SAAVN)
        i.putExtra(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/*")
        i.putExtra(SearchManager.QUERY, q)
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(i)
        bolo(q + " चला रहा हूँ")
    } catch (e: Exception) {
        try {
            val v = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.jiosaavn.com/search/" + Uri.encode(q)))
            v.setPackage(SAAVN)
            v.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(v)
            bolo(q + " खोज रहा हूँ")
        } catch (e2: Exception) {
            bolo("गाना नहीं चल पाया")
        }
    }
    return true
}
