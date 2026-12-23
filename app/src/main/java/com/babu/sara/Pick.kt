// File 22: Pick.kt (सुने हुए विकल्पों में से सबसे सही चुनना)
package com.babu.sara

private val words = listOf(
    "lock", "torch", "scroll", "reel", "like", "follow", "comment", "share", "send", "open", "call", "message",
    "battery", "volume", "screenshot", "alarm", "timer", "instagram", "whatsapp", "youtube", "play", "next",
    "previous", "switch", "account", "phone", "jarvis", "screen", "report", "notification",
    "लॉक", "टॉर्च", "रील", "लाइक", "फॉलो", "कमेंट", "शेयर", "खोलो", "कॉल", "मैसेज", "बैटरी", "वॉल्यूम",
    "स्क्रीनशॉट", "अलार्म", "टाइमर", "इंस्टाग्राम", "व्हाट्सएप", "यूट्यूब"
)

fun pick(l: List<String>): String {
    if (l.isEmpty()) return ""
    var best = l[0]
    var bs = -1
    for (s in l) {
        val t = s.lowercase()
        var sc = 0
        for (w in words) {
            if (t.contains(w)) sc++
        }
        if (sc > bs) {
            bs = sc
            best = s
        }
    }
    return best
}
