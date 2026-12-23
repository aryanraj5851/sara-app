// File 20 v2: Music.kt (JioSaavn par gaana aur singer ka naam)
package com.babu.sara

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore

const val SAAVN = "com.jio.media.jiobeats"

fun musicKaam(ctx: Context, t: String, bolo: (String) -> Unit): Boolean {
    val names = listOf(
        "jio saavn", "jio savan", "jio sawan", "jio sawn", "jio saavan", "jiosaavn", "jiosavan",
        "saavn", "saavan", "जियो सावन", "जियो साव"
    )
    if (names.none { t.contains(it) }) return false
    var s = t
    for (n in names) s = s.replace(n, " ")
    val noise = listOf(
        "play", "chalao", "lagao", "laga", "gana", "gaana", "song", "songs", "par", "pe", "per", "on", "sunao",
        "bajao", "music", "please", "kholo", "open", "se", "में", "पर", "चलाओ", "लगाओ", "गाना", "चला", "दो",
        "do", "karo", "kar", "mere", "liye", "the", "a", "jio", "jiosaavn"
    )
    val cs = s.split(" ").filter { it.isNotBlank() && it !in noise }.joinToString(" ").trim()
    var title = cs
    var artist = ""
    val by = Regex("^(.+?)\\s+(?:by|singer|sung by|gayak|गायक)\\s+(.+)$").find(cs)
    val ka = Regex("^(.+?)\\s+(?:ka|ke|ki|का|के|की)\\s+(.+)$").find(cs)
    if (by != null) {
        title = by.groupValues[1].trim()
        artist = by.groupValues[2].trim()
    } else if (ka != null) {
        artist = ka.groupValues[1].trim()
        title = ka.groupValues[2].trim()
    }
    val launch = ctx.packageManager.getLaunchIntentForPackage(SAAVN)
    if (launch == null) {
        bolo("जियो सावन ऐप नहीं मिला")
        return true
    }
    if (title.isEmpty() && artist.isEmpty()) {
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(launch)
        bolo("जियो सावन खोल रहा हूँ, कौन सा गाना चलाऊँ?")
        return true
    }
    val q = (title + " " + artist).trim()
    try {
        val i = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH)
        i.setPackage(SAAVN)
        i.putExtra(MediaStore.EXTRA_MEDIA_FOCUS, if (artist.isNotEmpty()) "vnd.android.cursor.item/audio" else "vnd.android.cursor.item/*")
        i.putExtra(SearchManager.QUERY, q)
        if (title.isNotEmpty()) i.putExtra(MediaStore.EXTRA_MEDIA_TITLE, title)
        if (artist.isNotEmpty()) i.putExtra(MediaStore.EXTRA_MEDIA_ARTIST, artist)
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
