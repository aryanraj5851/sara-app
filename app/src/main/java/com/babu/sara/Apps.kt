// File 9 v2: Apps.kt (kisi bhi app ko naam se kholna, thoda galat suna to bhi chalega)
package com.babu.sara

import android.content.Context
import android.content.Intent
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
    var bestScore = 0
    for (r in pm.queryIntentActivities(li, 0)) {
        val label = r.loadLabel(pm).toString().lowercase(Locale.ROOT).filter { it.isLetterOrDigit() }
        if (label.isEmpty()) continue
        val limit = if (naam.length >= 7) 3 else if (naam.length >= 4) 2 else 0
        val d = doori(naam, label)
        val score = when {
            label == naam -> 100
            label.contains(naam) -> 80
            label.length >= 3 && naam.contains(label) -> 60
            d <= limit -> 50 - d
            else -> 0
        }
        if (score > bestScore) {
            bestScore = score
            best = r.activityInfo.packageName
        }
    }
    if (best == null) {
        bolo("ये ऐप नहीं मिला। मैंने सुना " + naam)
        return true
    }
    val i = pm.getLaunchIntentForPackage(best)
    if (i == null) {
        bolo("ये ऐप नहीं खुला")
    } else {
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(i)
        bolo("खोल रही हूँ")
    }
    return true
}
