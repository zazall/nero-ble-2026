package com.nero.ble

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.BluetoothLeAdvertiser
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.ParcelUuid
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import java.util.UUID

class MainActivity : Activity() {
    private val accent = Color.rgb(255, 70, 82)
    private val bg = Color.rgb(9, 11, 16)
    private val panel = Color.rgb(20, 24, 33)
    private val muted = Color.rgb(151, 160, 176)
    private val handler = Handler(Looper.getMainLooper())
    private var advertiser: BluetoothLeAdvertiser? = null
    private var callback: AdvertiseCallback? = null
    private var running = false
    private var sessions = 0
    private var durationSeconds = 15
    private lateinit var status: TextView
    private lateinit var durationLabel: TextView
    private lateinit var startButton: Button
    private lateinit var sessionCount: TextView

    private val stopTask = Runnable { stopTest("انتهت مدة الاختبار") }
    private val serviceId = ParcelUuid(UUID.fromString("7b8e0001-7a3d-4f21-9c6b-4a8f2e110001"))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(22))
            setBackgroundColor(bg)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brandBlock = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        brandBlock.addView(text("N E R O", 25, Color.WHITE, true))
        brandBlock.addView(text("WIRELESS TEST ENVIRONMENT", 9, muted, true))
        header.addView(brandBlock, LinearLayout.LayoutParams(0, -2, 1f))
        val version = text("BUILD 01", 10, accent, true).apply {
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = shape(Color.rgb(43, 24, 31), 30)
        }
        header.addView(version)
        root.addView(header)
        root.addView(space(26))

        val hero = card()
        hero.addView(text("BLUETOOTH LOW ENERGY", 11, accent, true))
        hero.addView(space(8))
        hero.addView(text("مختبر اختبار BLE", 24, Color.WHITE, true))
        hero.addView(space(7))
        hero.addView(text("جلسة إعلان تجريبية بمعرّف خدمة عام، مع تحكم واضح في مدة التشغيل.", 13, muted, false))
        hero.addView(space(18))
        val statusRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(11), dp(12), dp(11))
            background = shape(Color.rgb(29, 34, 45), 14)
        }
        val dot = text("●", 12, muted, true)
        statusRow.addView(dot)
        status = text("  النظام متوقف", 13, Color.WHITE, true)
        statusRow.addView(status)
        hero.addView(statusRow)
        root.addView(hero)
        root.addView(space(14))

        val controls = card()
        controls.addView(text("إعدادات الجلسة", 17, Color.WHITE, true))
        controls.addView(space(5))
        controls.addView(text("مدة الاختبار", 12, muted, false))
        val durationRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        durationLabel = text("15 ثانية", 20, accent, true)
        durationRow.addView(durationLabel, LinearLayout.LayoutParams(0, -2, 1f))
        durationRow.addView(text("من 5 إلى 30 ثانية", 10, muted, false))
        controls.addView(space(8))
        controls.addView(durationRow)
        val seek = SeekBar(this).apply {
            max = 25
            progress = 10
            progressTintList = android.content.res.ColorStateList.valueOf(accent)
            thumbTintList = android.content.res.ColorStateList.valueOf(Color.WHITE)
        }
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, user: Boolean) {
                durationSeconds = p + 5
                durationLabel.text = "$durationSeconds ثانية"
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
        controls.addView(seek)
        controls.addView(space(10))
        controls.addView(text("وضع الإعلان: طاقة منخفضة • غير قابل للاتصال", 11, muted, false))
        controls.addView(space(18))

        startButton = Button(this).apply {
            text = "بدء الاختبار"
            isAllCaps = false
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            background = shape(accent, 16)
            elevation = dp(2).toFloat()
        }
        startButton.setOnClickListener {
            if (running) stopTest("أوقفته يدوياً") else beginTest()
        }
        controls.addView(startButton, LinearLayout.LayoutParams(-1, dp(54)))
        root.addView(controls)
        root.addView(space(14))

        val stats = card()
        stats.addView(text("إحصائيات", 15, Color.WHITE, true))
        stats.addView(space(12))
        val statsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val statBlock = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        sessionCount = text("0", 25, Color.WHITE, true)
        statBlock.addView(sessionCount)
        statBlock.addView(text("جلسات بدأت", 11, muted, false))
        statsRow.addView(statBlock, LinearLayout.LayoutParams(0, -2, 1f))
        val tag = text("LOCAL TEST", 10, Color.rgb(118, 211, 165), true).apply {
            setPadding(dp(10), dp(8), dp(10), dp(8))
            background = shape(Color.rgb(23, 48, 42), 12)
        }
        statsRow.addView(tag)
        stats.addView(statsRow)
        root.addView(stats)
        root.addView(space(12))
        root.addView(text("ملاحظة: Android لا يوفّر عدّاداً دقيقاً لحزم الإعلان عبر الواجهة القياسية. فاصل الإعلانات يديره النظام.", 10, muted, false))
        setContentView(root)
    }

    private fun beginTest() {
        if (Build.VERSION.SDK_INT >= 31 && checkSelfPermission(Manifest.permission.BLUETOOTH_ADVERTISE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_ADVERTISE, Manifest.permission.BLUETOOTH_CONNECT), 41)
            return
        }
        val manager = getSystemService(BLUETOOTH_SERVICE) as BluetoothManager
        val adapter: BluetoothAdapter? = manager.adapter
        if (adapter == null || !adapter.isEnabled) {
            toast("فعّل البلوتوث أولاً")
            return
        }
        val ble = adapter.bluetoothLeAdvertiser
        if (ble == null) {
            toast("هذا الجهاز لا يدعم BLE Advertising")
            return
        }
        advertiser = ble
        val settings = AdvertiseSettings.Builder()
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_POWER)
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_LOW)
            .setConnectable(false)
            .setTimeout(durationSeconds * 1000)
            .build()
        val data = AdvertiseData.Builder()
            .addServiceUuid(serviceId)
            .setIncludeDeviceName(false)
            .build()
        val cb = object : AdvertiseCallback() {
            override fun onStartSuccess(settingsInEffect: AdvertiseSettings) {
                running = true
                sessions++
                runOnUiThread {
                    status.text = "  الاختبار يعمل الآن"
                    status.setTextColor(Color.rgb(118, 211, 165))
                    startButton.text = "إيقاف الاختبار"
                    startButton.background = shape(Color.rgb(174, 48, 61), 16)
                }
                handler.removeCallbacks(stopTask)
                handler.postDelayed(stopTask, durationSeconds * 1000L)
            }
            override fun onStartFailure(errorCode: Int) {
                runOnUiThread {
                    running = false
                    status.text = "  تعذّر بدء الإعلان ($errorCode)"
                    status.setTextColor(accent)
                    startButton.text = "إعادة المحاولة"
                }
            }
        }
        callback = cb
        try {
            ble.startAdvertising(settings, data, cb)
        } catch (e: SecurityException) {
            toast("يلزم السماح بصلاحية Bluetooth")
        }
    }

    private fun stopTest(message: String) {
        handler.removeCallbacks(stopTask)
        try {
            if (Build.VERSION.SDK_INT < 31 || checkSelfPermission(Manifest.permission.BLUETOOTH_ADVERTISE) == PackageManager.PERMISSION_GRANTED) {
                callback?.let { advertiser?.stopAdvertising(it) }
            }
        } catch (_: Exception) {}
        running = false
        runOnUiThread {
            status.text = "  متوقف • $message"
            status.setTextColor(muted)
            startButton.text = "بدء الاختبار"
            startButton.background = shape(accent, 16)
            sessionCount.text = "$sessions"
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, results)
        if (requestCode == 41 && results.isNotEmpty() && results.all { it == PackageManager.PERMISSION_GRANTED }) beginTest()
        else toast("الصلاحيات مطلوبة لتشغيل اختبار BLE")
    }

    override fun onDestroy() {
        stopTest("أُغلق التطبيق")
        super.onDestroy()
    }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(17), dp(17), dp(17), dp(17))
        background = shape(panel, 20)
    }

    private fun shape(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun text(value: String, size: Int, color: Int, bold: Boolean) = TextView(this).apply {
        text = value
        textSize = size.toFloat()
        setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    private fun space(h: Int) = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(1, dp(h))
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()
}
