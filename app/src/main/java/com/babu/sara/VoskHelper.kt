// File 12: VoskHelper.kt (Vosk ka model download aur taiyaar karna)
package com.babu.sara

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipInputStream

const val MODEL_URL = "https://alphacephei.com/vosk/models/vosk-model-small-en-us-0.15.zip"

fun modelDir(ctx: Context): File = File(ctx.filesDir, "vosk-model")

fun modelReady(ctx: Context): Boolean {
    val f = File(modelDir(ctx), ".ok")
    return f.exists() && f.readText() == MODEL_URL
}

fun downloadModel(ctx: Context, progress: (String) -> Unit): Boolean {
    try {
        val zip = File(ctx.cacheDir, "model.zip")
        val c = URL(MODEL_URL).openConnection() as HttpURLConnection
        c.instanceFollowRedirects = true
        c.connectTimeout = 15000
        c.readTimeout = 30000
        var total = 0L
        var lastMb = -1L
        c.inputStream.use { ins ->
            FileOutputStream(zip).use { out ->
                val buf = ByteArray(65536)
                while (true) {
                    val n = ins.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    total += n
                    val mb = total / (1024 * 1024)
                    if (mb != lastMb) {
                        lastMb = mb
                        progress("मॉडल डाउनलोड: " + mb + " MB")
                    }
                }
            }
        }
        progress("मॉडल खोल रहा हूँ...")
        val tmp = File(ctx.filesDir, "vosk-tmp")
        tmp.deleteRecursively()
        tmp.mkdirs()
        var top = ""
        ZipInputStream(zip.inputStream()).use { zin ->
            while (true) {
                val e = zin.nextEntry ?: break
                val f = File(tmp, e.name)
                if (!f.canonicalPath.startsWith(tmp.canonicalPath)) continue
                if (top.isEmpty()) top = e.name.substringBefore("/")
                if (e.isDirectory) {
                    f.mkdirs()
                } else {
                    f.parentFile?.mkdirs()
                    FileOutputStream(f).use { zin.copyTo(it) }
                }
            }
        }
        zip.delete()
        val dir = modelDir(ctx)
        dir.deleteRecursively()
        if (!File(tmp, top).renameTo(dir)) return false
        File(dir, ".ok").writeText(MODEL_URL)
        tmp.deleteRecursively()
        return true
    } catch (e: Exception) {
        return false
    }
}
