package com.elsunny.print

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 64, 48, 48)
            setBackgroundColor(Color.parseColor("#F2F5F9"))
        }

        val title = TextView(this).apply {
            text = "مكتبة السني"
            textSize = 30f
            setTextColor(Color.parseColor("#0B2C4A"))
            gravity = Gravity.CENTER
        }
        layout.addView(title)

        val subtitle = TextView(this).apply {
            text = "اختر الماكينة"
            textSize = 18f
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 32)
        }
        layout.addView(subtitle)

        val printers = listOf(
            "HP P57750",
            "HP E58650",
            "HP E77660"
        )

        for (printer in printers) {
            val button = Button(this).apply {
                text = printer
                textSize = 20f
                setOnClickListener {
                    Toast.makeText(
                        this@MainActivity,
                        "اخترت $printer",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                160
            )
            params.setMargins(0, 0, 0, 24)
            layout.addView(button, params)
        }

        setContentView(layout)
    }
}
