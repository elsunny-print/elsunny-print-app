package com.elsunny.print

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.net.InetSocketAddress
import java.net.Socket

class MainActivity : Activity() {

    private lateinit var status: TextView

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
            text = "دوس على الماكينة لاختبار الاتصال"
            textSize = 17f
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 32)
        }
        layout.addView(subtitle)

        val printers = listOf(
            "HP P57750" to "192.168.1.107",
            "HP E58650" to "192.168.1.115",
            "HP E77660" to "192.168.1.105"
        )

        for ((name, ip) in printers) {
            val button = Button(this).apply {
                text = "$name\n$ip"
                textSize = 19f
                setOnClickListener { testPrinter(name, ip) }
            }
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                170
            )
            params.setMargins(0, 0, 0, 24)
            layout.addView(button, params)
        }

        status = TextView(this).apply {
            text = "لسه مفيش اختبار"
            textSize = 18f
            gravity = Gravity.CENTER
            setPadding(0, 16, 0, 0)
        }
        layout.addView(status)

        setContentView(layout)
    }

    private fun testPrinter(name: String, ip: String) {
        status.text = "جاري الاتصال بـ $name ..."
        status.setTextColor(Color.BLACK)

        Thread {
            var ok = false
            try {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(ip, 9100), 3000)
                    ok = socket.isConnected
                }
            } catch (e: Exception) {
                ok = false
            }

            runOnUiThread {
                if (ok) {
                    status.text = "✅ $name متصلة وجاهزة"
                    status.setTextColor(Color.parseColor("#1B7A2E"))
                } else {
                    status.text = "❌ مش عارف أوصل لـ $name\nاتأكد إنك على نفس الواي فاي وإن الماكينة شغالة"
                    status.setTextColor(Color.parseColor("#B00020"))
                }
            }
        }.start()
    }
}
