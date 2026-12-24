// File 27: Shortcut.kt (home screen par photo wala Jarvis shortcut)
package com.babu.sara

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.drawable.Icon
import android.net.Uri

fun homeShortcut(ctx: Context, u: Uri) {
    try {
        val sm = ctx.getSystemService(ShortcutManager::class.java) ?: return
        if (!sm.isRequestPinShortcutSupported) return
        val raw = ctx.contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it) } ?: return
        val s = 192
        val side = minOf(raw.width, raw.height)
        val sq = Bitmap.createBitmap(raw, (raw.width - side) / 2, (raw.height - side) / 2, side, side)
        val sc = Bitmap.createScaledBitmap(sq, s, s, true)
        val out = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawCircle(s / 2f, s / 2f, s / 2f, p)
        p.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        c.drawBitmap(sc, 0f, 0f, p)
        val i = Intent(ctx, MainActivity::class.java)
        i.action = Intent.ACTION_MAIN
        val info = ShortcutInfo.Builder(ctx, "jarvis_" + System.currentTimeMillis())
            .setShortLabel("Jarvis")
            .setIcon(Icon.createWithBitmap(out))
            .setIntent(i)
            .build()
        sm.requestPinShortcut(info, null)
    } catch (e: Exception) {
    }
}
