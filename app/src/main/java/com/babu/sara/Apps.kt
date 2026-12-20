// File 9: Apps.kt (kisi bhi app ko naam se kholna)
package com.babu.sara

import android.content.Context
import android.content.Intent
import java.util.Locale

fun appKholo(ctx: Context, t0: String, bolo: (String) -> Unit): Boolean {
    val t = t0.lowercase(Locale.ROOT)
    val opens = listOf("open", "launch", "start", "kholo", "khol", "खोलो", "खोल", "chalu", "shuru", "शुरू")
    if (opens.none { t.contains(it) }) return false
    val skip = opens + listOf("app", "ऐप", "ko", "को", "please", "karo", "kar", "do", "दो", "करो", "the", "my", "mera", "मेरा", "mere")
    val naam = t.split(" ").filter { it.isNotBlank() && it !in skip }.joinToString("")
        .filter { it.isLetterOrDigit() }
    if (naam.length < 3) return false
    val pm = ctx.packageManager
    val li = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    var best: String? = null
    var bestScore = 0
    for (r in pm.queryIntentActivities(li, 0)) {
        val label = r.loadLabel(pm).toString().lowercase(Locale.ROOT).filter { it.isLetterOrDigit() }
        if (label.isEmpty()) continue
        val score = when {
            label == naam -> 3
            label.contains(naam) -> 2
            label.length >= 3 && naam.contains(label) -> 1
            else -> 0
        }
        if (score > bestScore) {
            bestScore = score
            best = r.activityInfo.packageName
        }
    }
    if (best == null) {
        bolo("ये ऐप नहीं मिला")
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
