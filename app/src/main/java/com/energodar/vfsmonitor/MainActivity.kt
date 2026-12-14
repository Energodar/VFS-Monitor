package com.energ odar.vfsmonitor

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val title = TextView(this).apply {
            text = "VFS Monitor"
            textSize = 28f
            gravity = Gravity.CENTER
        }

        val status = TextView(this).apply {
            text = "Основа приложения создана.\n\nСледующий этап — безопасное подключение почты и уведомления о письмах VFS Global."
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(32, 24, 32, 24)
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(24, 24, 24, 24)
            addView(title)
            addView(status)
        }

        setContentView(layout)
    }
}
