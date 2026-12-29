package com.billiards

import android.Manifest
import android.animation.ObjectAnimator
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
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.*
import com.google.zxing.integration.android.IntentIntegrator
import java.util.ArrayDeque
import java.util.UUID

/** اتصال بلوتوثی: هم با بارکد (QR) و هم به‌صورت عادی با لیست دستگاه‌ها. */
@SuppressLint("MissingPermission")
class ConnectActivity : Activity() {
    private lateinit var adapter: BluetoothAdapter
    private lateinit var status: TextView
    private lateinit var listBox: LinearLayout
    private lateinit var qrImg: ImageView
    private lateinit var codeTxt: TextView
    private lateinit var hostBtn: TextView
    private var pending: (() -> Unit)? = null
    private val seen = HashSet<String>()
    private var receiver: BroadcastReceiver? = null

    // اتصال با بارکد
    private var qrMode = false
    private var qrUuid: UUID? = null
    private var qrName = ""
    private val queue = ArrayDeque<BluetoothDevice>()
    private val tried = HashSet<String>()
    private var trying = false
    private var restarts = 0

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

        val scroll = ScrollView(this)
        scroll.isFillViewport = true
        scroll.background = Glass.backdrop()
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.gravity = Gravity.CENTER_HORIZONTAL
        col.layoutDirection = View.LAYOUT_DIRECTION_RTL
        col.setPadding(d(18), d(44), d(18), d(26))
        scroll.addView(col)

        col.addView(Ui.headerBlock(this, "بازی بلوتوثی", null))
        val online = Glass.button(this, "🌐  بازی آنلاین (اینترنتی)", Glass.BTN_GREEN, 16f)
        online.setOnClickListener { startActivity(android.content.Intent(this, OnlineActivity::class.java)); finish() }
        col.addView(online, full(d(10)))

        status = TextView(this)
        status.text = "یک نفر میزبان شود و نفر دوم بارکد را اسکن کند، یا از لیست دستگاه‌ها وصل شود"
        status.setTextColor(0xFFFFE082.toInt())
        status.gravity = Gravity.CENTER
        status.textSize = 14f
        status.setPadding(d(16), d(10), d(16), d(10))
        status.background = Glass.panel(this, 22, 0x66FFD54F)
        col.addView(status, full(d(12)))
        ObjectAnimator.ofFloat(status, "alpha", 1f, 0.55f).apply {
            duration = 900; repeatMode = android.animation.ValueAnimator.REVERSE
            repeatCount = android.animation.ValueAnimator.INFINITE
            interpolator = AccelerateDecelerateInterpolator(); start()
        }

        // کارت میزبان
        val hostCard = card()
        hostCard.addView(label("🏠  میزبان (ساخت اتاق)"))
        hostCard.addView(hint("یک نفر اتاق می‌سازد و بارکد را به حریف نشان می‌دهد"))
        hostBtn = Glass.button(this, "ساخت اتاق و نمایش بارکد", Glass.BTN_GREEN, 16f)
        hostCard.addView(hostBtn, full(d(8)))
        qrImg = ImageView(this)
        val qg = GradientDrawable()
        qg.setColor(Color.WHITE)
        qg.cornerRadius = d(22).toFloat()
        qg.setStroke(d(3), 0xAA40C4FF.toInt())
        qrImg.background = qg
        qrImg.setPadding(d(14), d(14), d(14), d(14))
        qrImg.visibility = View.GONE
        hostCard.addView(qrImg, LinearLayout.LayoutParams(d(240), d(240)).apply { topMargin = d(10); gravity = Gravity.CENTER_HORIZONTAL })
        codeTxt = TextView(this)
        codeTxt.setTextColor(0xFFFFD54F.toInt())
        codeTxt.textSize = 20f
        codeTxt.typeface = Typeface.DEFAULT_BOLD
        codeTxt.setPadding(0, d(8), 0, 0)
        codeTxt.gravity = Gravity.CENTER
        codeTxt.visibility = View.GONE
        hostCard.addView(codeTxt)
        col.addView(hostCard, full(d(14)))

        // کارت مهمان
        val joinCard = card()
        joinCard.addView(label("🎮  مهمان (پیوستن)"))
        joinCard.addView(hint("بارکد میزبان را اسکن کن یا از لیست دستگاه‌ها وصل شو"))
        val scanBtn = Glass.button(this, "📷  اسکن بارکد میزبان", Glass.BTN_BLUE, 16f)
        val listBtn = Glass.button(this, "🔍  جستجوی دستگاه‌ها (اتصال عادی)", Glass.BTN_GLASS, 15f)
        joinCard.addView(scanBtn, full(d(8)))
        joinCard.addView(listBtn, full(d(8)))
        listBox = LinearLayout(this)
        listBox.orientation = LinearLayout.VERTICAL
        joinCard.addView(listBox)
        col.addView(joinCard, full(d(14)))
        val back = Glass.button(this, "بازگشت", Glass.BTN_GLASS, 15f)
        back.setOnClickListener { finish() }
        col.addView(back, full(d(18)))
        setContentView(scroll)
        Ui.addNav(this)

        hostBtn.setOnClickListener { ready { doHost() } }
        scanBtn.setOnClickListener { ready { doScan() } }
        listBtn.setOnClickListener { ready { qrMode = false; doDiscover() } }
    }

    private fun card(): LinearLayout {
        val l = LinearLayout(this)
        l.orientation = LinearLayout.VERTICAL
        l.layoutDirection = View.LAYOUT_DIRECTION_RTL
        l.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 16))
        l.background = Glass.panel(this, 28)
        return l
    }

    private fun label(t: String): TextView {
        val v = TextView(this)
        v.text = t
        v.textSize = 19f
        v.setTextColor(Color.WHITE)
        v.typeface = Typeface.DEFAULT_BOLD
        v.gravity = Gravity.CENTER
        return v
    }

    private fun hint(t: String): TextView {
        val v = TextView(this)
        v.text = t
        v.textSize = 12f
        v.setTextColor(0xFF9FB6E0.toInt())
        v.gravity = Gravity.CENTER
        v.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 4))
        return v
    }

    private fun full(top: Int): LinearLayout.LayoutParams {
        val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        lp.topMargin = top
        return lp
    }

    // ---------- مجوزها ----------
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
        val sc = IntentIntegrator.parseActivityResult(rc, resCode, data)
        if (sc != null) {
            val txt = sc.contents
            if (txt != null) handleQr(txt) else status.text = "اسکن لغو شد"
            return
        }
        if (rc == 2) {
            if (resCode == RESULT_OK) pending?.let { ready(it) } else status.text = "بلوتوث باید روشن باشد"
        }
    }

    // ---------- میزبان ----------
    private fun doHost() {
        if (!Ui.canPlay(this, "bt")) return
        val code = (100000 + java.util.Random().nextInt(900000)).toString()
        val name = (adapter.name ?: "").replace("|", " ")
        val payload = "BIL1|$code|$name"
        qrImg.setImageBitmap(QrUtil.make(payload, 600))
        qrImg.visibility = View.VISIBLE
        qrImg.alpha = 0f; qrImg.scaleX = 0.6f; qrImg.scaleY = 0.6f
        qrImg.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(450).start()
        codeTxt.text = "کد اتاق: $code"
        codeTxt.visibility = View.VISIBLE
        status.text = "منتظر اتصال حریف… بارکد را به او نشان بده"
        hostBtn.isEnabled = false
        val i = Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE)
        i.putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 180)
        startActivity(i)
        BtLink.host(adapter, listOf(BtLink.APP_UUID, BtLink.uuidFor(code))) { ok ->
            if (isDestroyed) return@host
            if (ok) startGame(0) else { status.text = "اتصال برقرار نشد"; hostBtn.isEnabled = true }
        }
    }

    // ---------- مهمان: بارکد ----------
    private fun doScan() {
        IntentIntegrator(this)
            .setDesiredBarcodeFormats(IntentIntegrator.QR_CODE)
            .setPrompt("بارکد صفحه میزبان را اسکن کن")
            .setBeepEnabled(false)
            .setOrientationLocked(false)
            .initiateScan()
    }

    private fun handleQr(text: String) {
        val parts = text.split("|")
        if (parts.size < 3 || parts[0] != "BIL1") { status.text = "این بارکد مربوط به این بازی نیست"; return }
        qrUuid = BtLink.uuidFor(parts[1])
        qrName = parts[2]
        qrMode = true
        queue.clear(); tried.clear(); trying = false; restarts = 0
        status.text = "در حال یافتن میزبان…"
        adapter.bondedDevices?.forEach { enqueue(it) }
        startDiscovery()
    }

    private fun enqueue(dv: BluetoothDevice) {
        if (!tried.add(dv.address)) return
        if (qrName.isNotEmpty() && dv.name == qrName) queue.addFirst(dv) else queue.addLast(dv)
        tryNext()
    }

    private fun tryNext() {
        if (trying || !qrMode) return
        if (!Ui.canPlay(this, "bt")) return
        val dv = queue.pollFirst() ?: return
        val u = qrUuid ?: return
        trying = true
        status.text = "در حال اتصال به ${dv.name ?: dv.address}…"
        BtLink.join(adapter, dv, u) { ok ->
            trying = false
            if (isDestroyed) return@join
            if (ok) { qrMode = false; startGame(1) }
            else if (queue.isEmpty() && restarts < 2) { restarts++; adapter.startDiscovery() }
            else tryNext()
        }
    }

    // ---------- مهمان: لیست عادی ----------
    private fun doDiscover() {
        listBox.removeAllViews()
        seen.clear()
        status.text = "دستگاه میزبان را انتخاب کن"
        adapter.bondedDevices?.forEach { addDevice(it) }
        startDiscovery()
    }

    private fun startDiscovery() {
        if (receiver == null) {
            receiver = object : BroadcastReceiver() {
                override fun onReceive(c: Context, i: Intent) {
                    if (i.action == BluetoothDevice.ACTION_FOUND) {
                        devOf(i)?.let { if (qrMode) enqueue(it) else addDevice(it) }
                    } else if (i.action == BluetoothAdapter.ACTION_DISCOVERY_FINISHED) {
                        if (qrMode && !trying && queue.isEmpty()) {
                            status.text = "میزبان پیدا نشد؛ میزبان باید «ساخت اتاق» را زده باشد. دوباره اسکن کن"
                            qrMode = false
                        }
                    }
                }
            }
            val f = IntentFilter(BluetoothDevice.ACTION_FOUND)
            f.addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
            if (Build.VERSION.SDK_INT >= 33) registerReceiver(receiver, f, Context.RECEIVER_EXPORTED)
            else registerReceiver(receiver, f)
        }
        adapter.startDiscovery()
    }

    @Suppress("DEPRECATION")
    private fun devOf(i: Intent): BluetoothDevice? =
        if (Build.VERSION.SDK_INT >= 33) i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        else i.getParcelableExtra<BluetoothDevice>(BluetoothDevice.EXTRA_DEVICE)

    private fun addDevice(dv: BluetoothDevice) {
        if (!seen.add(dv.address)) return
        val b = Glass.button(this, "📱  ${dv.name ?: "دستگاه"}  •  ${dv.address}", Glass.BTN_GLASS, 14f)
        b.setOnClickListener { connect(dv) }
        listBox.addView(b, full(Ui.dp(this, 8)))
    }

    private fun connect(dv: BluetoothDevice) {
        if (!Ui.canPlay(this, "bt")) return
        status.text = "در حال اتصال…"
        adapter.cancelDiscovery()
        BtLink.join(adapter, dv, BtLink.APP_UUID) { ok ->
            if (isDestroyed) return@join
            if (ok) startGame(1) else status.text = "اتصال ناموفق بود — حریف باید «ساخت اتاق» را زده باشد"
        }
    }

    private fun startGame(local: Int) {
        startActivity(Ui.gameIntent(this, 1, local, 2))
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        try { receiver?.let { unregisterReceiver(it) } } catch (e: Exception) { }
        BtLink.cancelListen()
        try { adapter.cancelDiscovery() } catch (e: Exception) { }
    }
}
