package com.billiards

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.*

@SuppressLint("MissingPermission")
class ConnectActivity : Activity() {
    private lateinit var adapter: BluetoothAdapter
    private lateinit var status: TextView
    private lateinit var listBox: LinearLayout
    private lateinit var hostBtn: Button
    private var pending: (() -> Unit)? = null
    private val seen = HashSet<String>()
    private var receiver: BroadcastReceiver? = null

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        Ui.fullscreen(this)
        val a = getSystemService(BluetoothManager::class.java)?.adapter
        if (a == null) {
            Toast.makeText(this, "این دستگاه بلوتوث ندارد", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        adapter = a
        fun d(v: Int) = Ui.dp(this, v)

        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.gravity = Gravity.CENTER_HORIZONTAL
        col.setPadding(d(24), d(16), d(24), d(16))
        col.background = Ui.background()

        val title = TextView(this)
        title.text = "بازی بلوتوثی"
        title.textSize = 30f
        title.setTextColor(Color.WHITE)
        title.typeface = Typeface.DEFAULT_BOLD
        col.addView(title)

        status = TextView(this)
        status.text = "یک نفر «ساخت اتاق» و نفر دیگر «پیوستن» را بزند"
        status.setTextColor(0xFFFFE082.toInt())
        status.gravity = Gravity.CENTER
        col.addView(status)

        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER
        hostBtn = Ui.button(this, "ساخت اتاق (میزبان)", 0xFF00E676.toInt(), 0xFF00A152.toInt())
        val joinBtn = Ui.button(this, "پیوستن (مهمان)", 0xFF00B0FF.toInt(), 0xFF2962FF.toInt())
        val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        lp.setMargins(d(8), d(10), d(8), d(10))
        row.addView(hostBtn, lp)
        row.addView(joinBtn, lp)
        col.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        listBox = LinearLayout(this)
        listBox.orientation = LinearLayout.VERTICAL
        val sv = ScrollView(this)
        sv.addView(listBox)
        col.addView(sv, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(col)

        hostBtn.setOnClickListener { ready { doHost() } }
        joinBtn.setOnClickListener { ready { doJoin() } }
    }

    private fun ready(next: () -> Unit) {
        val need = if (Build.VERSION.SDK_INT >= 31)
            arrayOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_ADVERTISE)
        else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        val miss = need.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        pending = next
        if (miss.isNotEmpty()) { requestPermissions(miss.toTypedArray(), 1); return }
        if (!adapter.isEnabled) { startActivityForResult(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE), 2); return }
        pending = null
        next()
    }

    override fun onRequestPermissionsResult(rc: Int, perms: Array<out String>, res: IntArray) {
        super.onRequestPermissionsResult(rc, perms, res)
        if (res.isNotEmpty() && res.all { it == PackageManager.PERMISSION_GRANTED }) {
            pending?.let { ready(it) }
        } else status.text = "مجوز بلوتوث لازم است"
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(rc: Int, resCode: Int, data: Intent?) {
        super.onActivityResult(rc, resCode, data)
        if (rc == 2) {
            if (resCode == RESULT_OK) pending?.let { ready(it) } else status.text = "بلوتوث باید روشن باشد"
        }
    }

    private fun doHost() {
        hostBtn.isEnabled = false
        status.text = "منتظر اتصال حریف…"
        val i = Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE)
        i.putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 120)
        startActivity(i)
        BtLink.host(adapter) { ok ->
            if (isDestroyed) return@host
            if (ok) startGame(0) else { status.text = "اتصال برقرار نشد"; hostBtn.isEnabled = true }
        }
    }

    @Suppress("DEPRECATION")
    private fun devOf(i: Intent): BluetoothDevice? =
        if (Build.VERSION.SDK_INT >= 33) i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        else i.getParcelableExtra<BluetoothDevice>(BluetoothDevice.EXTRA_DEVICE)

    private fun doJoin() {
        listBox.removeAllViews()
        seen.clear()
        status.text = "دستگاه میزبان را انتخاب کن"
        adapter.bondedDevices?.forEach { addDevice(it) }
        if (receiver == null) {
            receiver = object : BroadcastReceiver() {
                override fun onReceive(c: Context, i: Intent) {
                    if (i.action == BluetoothDevice.ACTION_FOUND) devOf(i)?.let { addDevice(it) }
                }
            }
            val f = IntentFilter(BluetoothDevice.ACTION_FOUND)
            if (Build.VERSION.SDK_INT >= 33) registerReceiver(receiver, f, Context.RECEIVER_EXPORTED)
            else registerReceiver(receiver, f)
        }
        adapter.startDiscovery()
    }

    private fun addDevice(dv: BluetoothDevice) {
        if (!seen.add(dv.address)) return
        val b = Ui.button(this, "${dv.name ?: "دستگاه"}  •  ${dv.address}", 0xFF37474F.toInt(), 0xFF263238.toInt())
        b.setOnClickListener { connect(dv) }
        val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        lp.setMargins(0, Ui.dp(this, 6), 0, Ui.dp(this, 6))
        listBox.addView(b, lp)
    }

    private fun connect(dv: BluetoothDevice) {
        status.text = "در حال اتصال…"
        adapter.cancelDiscovery()
        BtLink.join(adapter, dv) { ok ->
            if (isDestroyed) return@join
            if (ok) startGame(1) else status.text = "اتصال ناموفق بود — حریف باید «ساخت اتاق» را زده باشد"
        }
    }

    private fun startGame(local: Int) {
        val it = Intent(this, GameActivity::class.java)
        it.putExtra("mode", 1)
        it.putExtra("local", local)
        startActivity(it)
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        try { receiver?.let { unregisterReceiver(it) } } catch (e: Exception) { }
        BtLink.cancelListen()
        try { adapter.cancelDiscovery() } catch (e: Exception) { }
    }
}
