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
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.ParcelUuid
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import java.util.UUID

class MainActivity : Activity() {
    private val accent = Color.rgb(255, 65, 75)
    private val bg = Color.rgb(12, 14, 19)
    private val panel = Color.rgb(25, 29, 38)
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
            setPadding(dp(22), dp(28), dp(22), dp(20))
            setBackgroundColor(bg)
        }
        val brand = text("NERO", 30, Color.WHITE, true)
        root.addView(brand)
        root.addView(text("BLE  •  TEST LAB", 12, accent, true))
        root.addView(space(26))
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(18))
            setBackgroundColor(panel)
        }
        card.addView(text("اختبار إعلان BLE", 20, Color.WHITE, true))
        card.addView(text("يبث معرّف خدمة تجريبي عام، دون انتحال أجهزة أو علامات تجارية.", 14, Color.LTGRAY, false))
        card.addView(space(22))
        status = text("●  متوقف", 15, Color.LTGRAY, true)
        card.addView(status)
        card.addView(space(18))
        card.addView(text("مدة جلسة الاختبار", 14, Color.WHITE, true))
        durationLabel = text("15 ثانية", 18, accent, true)
        card.addView(durationLabel)
        val seek = SeekBar(this).apply {
            max = 25
            progress = 10
            progressTintList = android.content.res.ColorStateList.valueOf(accent)
            thumbTintList = android.content.res.ColorStateList.valueOf(accent)
        }
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, user: Boolean) {
                durationSeconds = p + 5
                durationLabel.text = "$durationSeconds ثانية"
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
        card.addView(seek)
        card.addView(space(12))
        card.addView(text("فاصل الإعلانات: يديره نظام أندرويد تلقائياً بوضع الطاقة المنخفضة.", 12, Color.LTGRAY, false))
        card.addView(space(20))
        startButton = Button(this).apply {
            text = "بدء الاختبار"
            isAllCaps = false
            setTextColor(Color.WHITE)
            setBackgroundTintList(android.content.res.ColorStateList.valueOf(accent))
        }
        startButton.setOnClickListener { if (running) stopTest("أوقفته يدوياً") else beginTest() }
        card.addView(startButton, LinearLayout.LayoutParams(-1, dp(52)))
        root.addView(card)
        root.addView(space(20))
        sessionCount = text("جلسات الاختبار المكتملة: 0", 14, Color.WHITE, true)
        root.addView(sessionCount)
        root.addView(space(12))
        root.addView(text("ملاحظة: عدد الحزم الفعلي غير متاح من واجهة Android BLE القياسية. الحد الأقصى للجلسة 30 ثانية.", 12, Color.GRAY, false))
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
                    status.text = "●  الاختبار يعمل"
                    status.setTextColor(Color.GREEN)
                    startButton.text = "إيقاف الاختبار"
                }
                handler.removeCallbacks(stopTask)
                handler.postDelayed(stopTask, durationSeconds * 1000L)
            }
            override fun onStartFailure(errorCode: Int) {
                runOnUiThread {
                    running = false
                    status.text = "تعذّر بدء الإعلان (رمز $errorCode)"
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
            status.text = "●  متوقف • $message"
            status.setTextColor(Color.LTGRAY)
            startButton.text = "بدء الاختبار"
            sessionCount.text = "جلسات الاختبار التي بدأت: $sessions"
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

    private fun text(value: String, size: Int, color: Int, bold: Boolean) = TextView(this).apply {
        text = value
        textSize = size.toFloat()
        setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }
    private fun space(h: Int) = View(this).apply { layoutParams = LinearLayout.LayoutParams(1, dp(h)) }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()
}
