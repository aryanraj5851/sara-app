// File 5: MainActivity.kt (pehli screen: Sara ka namaste)
package com.babu.sara

import android.app.Activity
import android.os.Bundle
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val t = TextView(this)
        t.text = "नमस्ते, मैं सारा हूँ"
        t.textSize = 24f
        t.setPadding(48, 200, 48, 48)
        setContentView(t)
    }
}