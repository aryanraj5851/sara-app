// File 15 v3: JarvisAccess.kt (tez swipe, long tap, screen report)
package com.babu.sara

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Path
import android.os.Build
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import java.util.Locale

class JarvisAccess : AccessibilityService() {
    companion object {
        @Volatile var inst: JarvisAccess? = null
    }

    override fun onServiceConnected() {
        inst = this
    }

    override fun onUnbind(intent: Intent?): Boolean {
        inst = null
        return super.onUnbind(intent)
    }

    override fun onAccessibilityEvent(e: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    fun lock(): Boolean {
        return if (Build.VERSION.SDK_INT >= 28) performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN) else false
    }

    fun home(): Boolean = performGlobalAction(GLOBAL_ACTION_HOME)

    fun back(): Boolean = performGlobalAction(GLOBAL_ACTION_BACK)

    fun recents(): Boolean = performGlobalAction(GLOBAL_ACTION_RECENTS)

    fun notifications(): Boolean = performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)

    fun quick(): Boolean = performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS)

    fun screenshot(): Boolean {
        return if (Build.VERSION.SDK_INT >= 28) performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT) else false
    }

    fun foreground(): String = rootInActiveWindow?.packageName?.toString() ?: ""

    private fun swipe(fromY: Float, toY: Float, fail: () -> Unit) {
        val dm = resources.displayMetrics
        val x = dm.widthPixels / 2f
        val p = Path()
        p.moveTo(x, dm.heightPixels * fromY)
        p.lineTo(x, dm.heightPixels * toY)
        val g = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(p, 0, 180))
            .build()
        val ok = dispatchGesture(g, object : AccessibilityService.GestureResultCallback() {
            override fun onCancelled(gd: GestureDescription?) {
                fail()
            }
        }, null)
        if (!ok) fail()
    }

    fun swipeUp(fail: () -> Unit = {}) = swipe(0.80f, 0.20f, fail)

    fun swipeDown(fail: () -> Unit = {}) = swipe(0.20f, 0.80f, fail)

    fun doubleTap() {
        val dm = resources.displayMetrics
        val x = dm.widthPixels / 2f
        val y = dm.heightPixels * 0.45f
        val p1 = Path()
        p1.moveTo(x, y)
        val p2 = Path()
        p2.moveTo(x, y)
        val g = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(p1, 0, 40))
            .addStroke(GestureDescription.StrokeDescription(p2, 140, 40))
            .build()
        dispatchGesture(g, null, null)
    }

    private fun allNodes(): List<AccessibilityNodeInfo> {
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

    fun find(words: List<String>, exact: Boolean): AccessibilityNodeInfo? {
        val nodes = allNodes()
        for (w0 in words) {
            val w = w0.lowercase(Locale.ROOT)
            for (n in nodes) {
                if (n.isEditable) continue
                val tx = (n.text?.toString() ?: "").lowercase(Locale.ROOT)
                val cd = (n.contentDescription?.toString() ?: "").lowercase(Locale.ROOT)
                val ok = if (exact) (tx == w || cd == w) else (w.length >= 3 && (tx.contains(w) || cd.contains(w)))
                if (ok) return n
            }
        }
        return null
    }

    fun clickNode(n: AccessibilityNodeInfo): Boolean {
        var t: AccessibilityNodeInfo = n
        while (!t.isClickable) {
            t = t.parent ?: return false
        }
        return t.performAction(AccessibilityNodeInfo.ACTION_CLICK)
    }

    fun tapAny(words: List<String>, exact: Boolean): Boolean {
        val n = find(words, exact) ?: return false
        return clickNode(n)
    }

    fun longTap(words: List<String>, exact: Boolean): Boolean {
        val n = find(words, exact) ?: return false
        var t: AccessibilityNodeInfo = n
        while (!t.isLongClickable) {
            t = t.parent ?: return false
        }
        return t.performAction(AccessibilityNodeInfo.ACTION_LONG_CLICK)
    }

    fun tapText(want: String): Boolean {
        val n = find(listOf(want), true) ?: find(listOf(want), false) ?: return false
        return clickNode(n)
    }

    fun typeText(s: String): Boolean {
        val root = rootInActiveWindow ?: return false
        var f = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
        if (f == null) {
            f = allNodes().firstOrNull { it.isEditable }
        }
        if (f == null) return false
        f.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
        val b = Bundle()
        b.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, s)
        return f.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, b)
    }

    fun dump(): String {
        val sb = StringBuilder()
        sb.append("ऐप: " + foreground() + "\n")
        var k = 0
        for (n in allNodes()) {
            val tx = n.text?.toString() ?: ""
            val cd = n.contentDescription?.toString() ?: ""
            if (tx.isEmpty() && cd.isEmpty()) continue
            val id = n.viewIdResourceName?.substringAfter("/") ?: ""
            val c = if (n.isClickable) "C" else "-"
            sb.append(c + " | " + tx.take(40) + " | " + cd.take(60) + " | " + id + "\n")
            k++
            if (k >= 70) break
        }
        return sb.toString()
    }
}
