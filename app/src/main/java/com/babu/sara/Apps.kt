// File 9 v4: Apps.kt (दो शब्द वाले नाम सही पकड़ना, वेबसाइट भी खोलना)
package com.babu.sara

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.util.Locale

fun doori(a: String, b: String): Int {
    val d = IntArray(b.length + 1) { it }
    for (i in 1..a.length) {
        var prev = d[0]
        d[0] = i
        for (j in 1..b.length) {
            val tmp = d[j]
            val cost = if (a[i - 1] == b[j - 1]) 0 else 1
            d[j] = minOf(d[j] + 1, d[j - 1] + 1, prev + cost)
            prev = tmp
        }
    }
    return d[b.length]
}

fun appKholo(ctx: Context, t0: String, bolo: (String) -> Unit): Boolean {
    val t = t0.lowercase(Locale.ROOT)
    val opens = listOf("open", "launch", "start", "kholo", "khol", "खोलो", "खोल", "chalu", "shuru", "शुरू")
    if (opens.none { t.contains(it) }) return false
    val skip = opens + listOf("app", "ऐप", "ko", "को", "please", "karo", "kar", "do", "दो", "करो", "the", "my", "mera", "मेरा", "mere")
    var naam = t.split(" ").filter { it.isNotBlank() && it !in skip }.joinToString("")
        .filter { it.isLetterOrDigit() }
    if (naam.length < 2) return false
    val alias = mapOf("insta" to "instagram", "fb" to "facebook", "yt" to "youtube", "ig" to "instagram", "gpay" to "googlepay")
    naam = alias[naam] ?: naam
    val pm = ctx.packageManager
    val li = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    var best: String? = null
    var bestName = ""
    var bestScore = 0
    for (r in pm.queryIntentActivities(li, 0)) {
        val shown = r.loadLabel(pm).toString()
        val label = shown.lowercase(Locale.ROOT).filter { it.isLetterOrDigit() }
        if (label.isEmpty()) continue
        val limit = if (naam.length >= 7) 3 else if (naam.length >= 4) 2 else 0
        val d = doori(naam, label)
        val score = when {
            label == naam -> 100
            label.contains(naam) -> 80
            label.length >= 3 && naam.contains(label) && label.length * 10 >= naam.length * 6 -> 60
            d <= limit -> 50 - d
            else -> 0
        }
        if (score > bestScore) {
            bestScore = score
            best = r.activityInfo.packageName
            bestName = shown
        }
    }
    if (best == null) {
        val web = mapOf(
            "colab" to "https://colab.research.google.com",
            "googlecolab" to "https://colab.research.google.com",
            "github" to "https://github.com",
            "aistudio" to "https://aistudio.google.com"
        )
        val site = web[naam]
        if (site != null) {
            val w = Intent(Intent.ACTION_VIEW, Uri.parse(site))
            w.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(w)
            bolo("वेबसाइट खोल रही हूँ")
            return true
        }
        bolo("ये ऐप नहीं मिला। मैंने सुना " + naam)
        return true
    }
    val i = pm.getLaunchIntentForPackage(best)
    if (i == null) {
        bolo(bestName + " नहीं खुल पाया")
        return true
    }
    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        ctx.startActivity(i)
        bolo(bestName + " खोल रही हूँ")
    } catch (e: Exception) {
        bolo(bestName + " नहीं खुला, एंड्रॉइड ने रोक दिया")
    }
    return true
}
