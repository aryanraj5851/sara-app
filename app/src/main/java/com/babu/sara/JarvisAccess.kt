// File 15: JarvisAccess.kt (लॉक, स्क्रॉल, टैप जैसे हाथ-पैर)
package com.babu.sara

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Path
import android.os.Build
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

    private fun swipe(fromY: Float, toY: Float) {
        val dm = resources.displayMetrics
        val x = dm.widthPixels / 2f
        val p = Path()
        p.moveTo(x, dm.heightPixels * fromY)
        p.lineTo(x, dm.heightPixels * toY)
        val g = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(p, 0, 280))
            .build()
        dispatchGesture(g, null, null)
    }

    fun swipeUp() = swipe(0.75f, 0.25f)

    fun swipeDown() = swipe(0.25f, 0.75f)

    fun tapText(want: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val w = want.trim().lowercase(Locale.ROOT)
        if (w.isEmpty()) return false
        var found: AccessibilityNodeInfo? = null
        var partial: AccessibilityNodeInfo? = null
        val q = ArrayDeque<AccessibilityNodeInfo>()
        q.add(root)
        while (q.isNotEmpty()) {
            val n = q.removeFirst()
            val tx = (n.text?.toString() ?: "").lowercase(Locale.ROOT)
            val cd = (n.contentDescription?.toString() ?: "").lowercase(Locale.ROOT)
            if (tx == w || cd == w) {
                found = n
                break
            }
            if (partial == null && w.length >= 3 && (tx.contains(w) || cd.contains(w))) partial = n
            for (i in 0 until n.childCount) {
                val c = n.getChild(i)
                if (c != null) q.add(c)
            }
        }
        var t: AccessibilityNodeInfo = found ?: partial ?: return false
        while (!t.isClickable) {
            t = t.parent ?: return false
        }
        return t.performAction(AccessibilityNodeInfo.ACTION_CLICK)
    }
}
