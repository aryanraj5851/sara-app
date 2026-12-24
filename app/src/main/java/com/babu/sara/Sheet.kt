// File 26: Sheet.kt (share list aur switch dhundhne ke madadgar)
package com.babu.sara

import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import java.util.Locale

fun JarvisAccess.nodes(): List<AccessibilityNodeInfo> {
    val out = ArrayList<AccessibilityNodeInfo>()
    val root = rootInActiveWindow ?: return out
    val q = ArrayDeque<AccessibilityNodeInfo>()
    q.add(root)
    while (q.isNotEmpty()) {
        val n = q.removeFirst()
        out.add(n)
        for (i in 0 until n.childCount) {
            val c = n.getChild(i)
            if (c != null) q.add(c)
        }
    }
    return out
}

fun JarvisAccess.hasEditable(): Boolean = nodes().any { it.isEditable }

fun JarvisAccess.firstSwitch(): AccessibilityNodeInfo? {
    val c = nodes().filter { it.isCheckable }
    if (c.isEmpty()) return null
    return c.minByOrNull {
        val r = Rect()
        it.getBoundsInScreen(r)
        r.top
    }
}

fun sheetPeople2(a: JarvisAccess): List<AccessibilityNodeInfo> {
    val all = a.nodes()
    val h = a.resources.displayMetrics.heightPixels
    var top = (h * 0.5f).toInt()
    val ed = all.firstOrNull { it.isEditable }
    if (ed != null) {
        val r = Rect()
        ed.getBoundsInScreen(r)
        top = r.bottom
    }
    val skip = setOf(
        "send", "search", "add to story", "copy link", "share to", "add to your story", "notes", "whatsapp",
        "messages", "more", "create group", "broadcast channel", "new group", "close", "reels", "home",
        "suggested", "profile", "share", "story", "facebook", "threads", "sms", "email"
    )
    val rows = ArrayList<Pair<Rect, AccessibilityNodeInfo>>()
    for (n in all) {
        val tx = (n.text?.toString() ?: "").trim()
        if (tx.isEmpty() || n.isEditable) continue
        val low = tx.lowercase(Locale.ROOT)
        if (low in skip) continue
        if (low.contains("views") || low.contains("likes") || low.contains("comments") || low.contains("plays")) continue
        if (Regex("[0-9.,kmb ]+").matches(low)) continue
        val r = Rect()
        n.getBoundsInScreen(r)
        if (r.top < top || r.width() <= 0 || r.height() <= 0) continue
        rows.add(Pair(r, n))
    }
    rows.sortWith(compareBy<Pair<Rect, AccessibilityNodeInfo>>({ it.first.top / 150 }, { it.first.left }))
    return rows.map { it.second }
}
