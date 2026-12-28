package com.elsunny.print

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.ByteArrayOutputStream
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.math.max

class MainActivity : Activity() {

    private var selectedPrinter = ""
    private var selectedIp = ""
    private var selectedFile: Uri? = null
    private var copies = 1
    private var colorMode = true
    private var duplex = false

    private lateinit var status: TextView
    private lateinit var fileLabel: TextView
    private lateinit var copiesLabel: TextView
    private lateinit var colorButton: Button
    private lateinit var duplexButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showHome()
    }

    private fun baseLayout(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
            setBackgroundColor(Color.parseColor("#F2F5F9"))
        }
    }

    private fun showLayout(layout: LinearLayout) {
        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#F2F5F9"))
            addView(layout)
        }
        setContentView(scroll)
    }

    private fun addButton(layout: LinearLayout, text: String, height: Int = 130): Button {
        val button = Button(this).apply {
            this.text = text
            textSize = 18f
        }
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, height
        )
        params.setMargins(0, 0, 0, 20)
        layout.addView(button, params)
        return button
    }

    private fun showHome() {
        val layout = baseLayout()

        val title = TextView(this).apply {
            text = "مكتبة السني"
            textSize = 30f
            setTextColor(Color.parseColor("#0B2C4A"))
            gravity = Gravity.CENTER
        }
        layout.addView(title)

        val subtitle = TextView(this).apply {
            text = "اختر الماكينة"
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
            val button = addButton(layout, "$name\n$ip", 170)
            button.setOnClickListener {
                selectedPrinter = name
                selectedIp = ip
                selectedFile = null
                copies = 1
                colorMode = true
                duplex = false
                showPrintScreen()
            }
        }

        showLayout(layout)
    }

    private fun showPrintScreen() {
        val layout = baseLayout()

        val title = TextView(this).apply {
            text = selectedPrinter
            textSize = 26f
            setTextColor(Color.parseColor("#0B2C4A"))
            gravity = Gravity.CENTER
        }
        layout.addView(title)

        val ipLabel = TextView(this).apply {
            text = selectedIp
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 24)
        }
        layout.addView(ipLabel)

        val testButton = addButton(layout, "اختبار الاتصال", 110)
        testButton.setOnClickListener { testPrinter() }

        val fileButton = addButton(layout, "اختر ملف PDF أو صورة", 110)
        fileButton.setOnClickListener {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
                putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/pdf", "image/*"))
            }
            startActivityForResult(intent, 100)
        }

        fileLabel = TextView(this).apply {
            text = "لسه مخترتش ملف"
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 20)
        }
        layout.addView(fileLabel)

        copiesLabel = TextView(this).apply {
            text = "عدد النسخ: $copies"
            textSize = 18f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 12)
        }
        layout.addView(copiesLabel)

        val plusButton = addButton(layout, "نسخة زيادة +", 100)
        plusButton.setOnClickListener {
            copies++
            copiesLabel.text = "عدد النسخ: $copies"
        }

        val minusButton = addButton(layout, "نسخة أقل -", 100)
        minusButton.setOnClickListener {
            if (copies > 1) copies--
            copiesLabel.text = "عدد النسخ: $copies"
        }

        colorButton = addButton(layout, "ألوان", 100)
        colorButton.setOnClickListener {
            colorMode = !colorMode
            colorButton.text = if (colorMode) "ألوان" else "أبيض وأسود"
        }

        duplexButton = addButton(layout, "وش واحد", 100)
        duplexButton.setOnClickListener {
            duplex = !duplex
            duplexButton.text = if (duplex) "وش وضهر" else "وش واحد"
        }

        val printButton = addButton(layout, "اطبع", 140)
        printButton.setOnClickListener {
            if (selectedFile == null) {
                Toast.makeText(this, "اختر ملف الأول", Toast.LENGTH_SHORT).show()
            } else {
                printFile()
            }
        }

        status = TextView(this).apply {
            text = ""
            textSize = 17f
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 20)
        }
        layout.addView(status)

        val backButton = addButton(layout, "رجوع للماكينات", 100)
        backButton.setOnClickListener { showHome() }

        showLayout(layout)
    }

    private fun prepareImage(uri: Uri): ByteArray {
        val maxSide = 2480

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }

        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) {
            sample *= 2
        }

        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        var bitmap = contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: throw Exception("مش عارف أقرا الصورة")

        if (Build.VERSION.SDK_INT >= 24) {
            try {
                val orientation = contentResolver.openInputStream(uri)?.use {
                    ExifInterface(it).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                } ?: ExifInterface.ORIENTATION_NORMAL

                val degrees = when (orientation) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
                if (degrees != 0f) {
                    val matrix = Matrix().apply { postRotate(degrees) }
                    bitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                }
            } catch (e: Exception) {
            }
        }

        val longest = max(bitmap.width, bitmap.height)
        if (longest > maxSide) {
            val ratio = maxSide.toFloat() / longest
            bitmap = Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * ratio).toInt(),
                (bitmap.height * ratio).toInt(),
                true
            )
        }

        if (!colorMode) {
            val gray = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(gray)
            val paint = Paint().apply {
                colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
            }
            canvas.drawBitmap(bitmap, 0f, 0f, paint)
            bitmap = gray
        }

        val output = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, output)
        return output.toByteArray()
    }

    private fun printFile() {
        val uri = selectedFile ?: return
        val mime = contentResolver.getType(uri) ?: ""
        val isPdf = mime == "application/pdf"
        val language = if (isPdf) "PDF" else "JPEG"

        status.text = "جاري تجهيز وإرسال الملف لـ $selectedPrinter ..."
        status.setTextColor(Color.BLACK)

        Thread {
            var ok = false
            var error = ""
            try {
                val bytes = if (isPdf) {
                    contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw Exception("مش عارف أقرا الملف")
                } else {
                    prepareImage(uri)
                }

                Socket().use { socket ->
                    socket.connect(InetSocketAddress(selectedIp, 9100), 5000)
                    val out = socket.getOutputStream()

                    val header = "\u001B%-12345X@PJL JOB NAME=\"ElsnyPrint\"\r\n" +
                        "@PJL SET COPIES=$copies\r\n" +
                        "@PJL SET DUPLEX=${if (duplex) "ON" else "OFF"}\r\n" +
                        "@PJL SET BINDING=LONGEDGE\r\n" +
                        "@PJL ENTER LANGUAGE=$language\r\n"
                    val footer = "\r\n\u001B%-12345X@PJL EOJ\r\n\u001B%-12345X"

                    out.write(header.toByteArray(Charsets.US_ASCII))
                    out.write(bytes)
                    out.write(footer.toByteArray(Charsets.US_ASCII))
                    out.flush()
                }
                ok = true
            } catch (e: Exception) {
                error = e.message ?: "خطأ غير معروف"
            }

            runOnUiThread {
                if (ok) {
                    status.text = "✅ اتبعت الملف لـ $selectedPrinter"
                    status.setTextColor(Color.parseColor("#1B7A2E"))
                } else {
                    status.text = "❌ فشل الإرسال: $error"
                    status.setTextColor(Color.parseColor("#B00020"))
                }
            }
        }.start()
    }

    private fun testPrinter() {
        status.text = "جاري الاتصال بـ $selectedPrinter ..."
        status.setTextColor(Color.BLACK)

        Thread {
            var ok = false
            try {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(selectedIp, 9100), 3000)
                    ok = socket.isConnected
                }
            } catch (e: Exception) {
                ok = false
            }
            runOnUiThread {
                if (ok) {
                    status.text = "✅ $selectedPrinter متصلة وجاهزة"
                    status.setTextColor(Color.parseColor("#1B7A2E"))
                } else {
                    status.text = "❌ مش عارف أوصل لـ $selectedPrinter"
                    status.setTextColor(Color.parseColor("#B00020"))
                }
            }
        }.start()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 100 && resultCode == RESULT_OK) {
            selectedFile = data?.data
            fileLabel.text = "الملف: " + getFileName(selectedFile)
        }
    }

    private fun getFileName(uri: Uri?): String {
        if (uri == null) return ""
        var name = "ملف مختار"
        contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (index >= 0 && cursor.moveToFirst()) {
                name = cursor.getString(index)
            }
        }
        return name
    }
}(header.toByteArray(Charsets.US_ASCII))
                    out.write(bytes)
                    out.write(footer.toByteArray(Charsets.US_ASCII))
                    out.flush()
                }
                ok = true
            } catch (e: Exception) {
                error = e.message ?: "خطأ غير معروف"
            }

            runOnUiThread {
                if (ok) {
                    status.text = "✅ اتبعت الملف لـ $selectedPrinter"
                    status.setTextColor(Color.parseColor("#1B7A2E"))
                } else {
                    status.text = "❌ فشل الإرسال: $error"
                    status.setTextColor(Color.parseColor("#B00020"))
                }
            }
        }.start()
    }

    private fun testPrinter() {
        status.text = "جاري الاتصال بـ $selectedPrinter ..."
        status.setTextColor(Color.BLACK)

        Thread {
            var ok = false
            try {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(selectedIp, 9100), 3000)
                    ok = socket.isConnected
                }
            } catch (e: Exception) {
                ok = false
            }
            runOnUiThread {
                if (ok) {
                    status.text = "✅ $selectedPrinter متصلة وجاهزة"
                    status.setTextColor(Color.parseColor("#1B7A2E"))
                } else {
                    status.text = "❌ مش عارف أوصل لـ $selectedPrinter"
                    status.setTextColor(Color.parseColor("#B00020"))
                }
            }
        }.start()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 100 && resultCode == RESULT_OK) {
            selectedFile = data?.data
            fileLabel.text = "الملف: " + getFileName(selectedFile)
        }
    }

    private fun getFileName(uri: Uri?): String {
        if (uri == null) return ""
        var name = "ملف مختار"
        contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (index >= 0 && cursor.moveToFirst()) {
                name = cursor.getString(index)
            }
        }
        return name
    }
}
