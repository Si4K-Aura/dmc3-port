package com.dmc3port.app

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val title = TextView(this).apply { text = "DMC3 Port"; textSize = 28f }
        val start = Button(this).apply { text = "Start" }
        start.setOnClickListener { title.text = "Hello!" }
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
            addView(title)
            addView(start)
        }
        setContentView(layout)
    }
}
