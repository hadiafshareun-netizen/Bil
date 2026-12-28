package com.billiards

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.os.Handler
import android.os.Looper
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStream
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

@SuppressLint("MissingPermission")
object BtLink {
    val APP_UUID: UUID = UUID.fromString("8f2a6b1e-3c4d-4e5f-9a7b-1c2d3e4f5a6b")

    /** هر اتاق بارکدی یک UUID مخصوص دارد؛ فقط میزبان همان اتاق به آن گوش می‌دهد. */
    fun uuidFor(code: String): UUID = UUID.nameUUIDFromBytes(("billiards-room-$code").toByteArray())

    private val main = Handler(Looper.getMainLooper())
    private val io = Executors.newSingleThreadExecutor()
    private var servers: List<BluetoothServerSocket> = emptyList()
    @Volatile private var socket: BluetoothSocket? = null
    @Volatile private var out: OutputStream? = null
    private var listener: ((String) -> Unit)? = null
    private val pending = ArrayList<String>()
    var onClosed: (() -> Unit)? = null
    /** وقتی بازی آنلاین است، پیام‌ها از این مسیر فرستاده می‌شوند */
    @Volatile var remote: ((String) -> Unit)? = null

    fun receive(line: String) {
        try { dispatch(line) } catch (e: Exception) { }
    }

    fun setListener(l: ((String) -> Unit)?) {
        listener = l
        if (l != null) {
            val copy = ArrayList(pending)
            pending.clear()
            copy.forEach { l(it) }
        }
    }

    private fun dispatch(line: String) {
        val l = listener
        if (l == null) pending.add(line) else l(line)
    }

    /** منتظر اتصال می‌ماند؛ روی چند UUID هم‌زمان (اتصال عادی + اتصال بارکدی). */
    fun host(adapter: BluetoothAdapter, uuids: List<UUID>, cb: (Boolean) -> Unit) {
        cancelListen()
        val list = ArrayList<BluetoothServerSocket>()
        try {
            for (u in uuids) list.add(adapter.listenUsingRfcommWithServiceRecord("Billiards", u))
        } catch (e: Exception) {
            for (s in list) try { s.close() } catch (x: Exception) { }
            main.post { cb(false) }
            return
        }
        servers = list
        val done = AtomicBoolean(false)
        val failed = AtomicInteger(0)
        for (ss in list) {
            Thread {
                try {
                    val s = ss.accept()
                    if (done.compareAndSet(false, true)) {
                        connected(s)
                        for (o in list) try { o.close() } catch (x: Exception) { }
                        main.post { cb(true) }
                    } else {
                        try { s.close() } catch (x: Exception) { }
                    }
                } catch (e: Exception) {
                    if (failed.incrementAndGet() == list.size && !done.get()) main.post { cb(false) }
                }
            }.start()
        }
    }

    fun join(adapter: BluetoothAdapter, device: BluetoothDevice, uuid: UUID, cb: (Boolean) -> Unit) {
        Thread {
            try {
                adapter.cancelDiscovery()
                val s = device.createRfcommSocketToServiceRecord(uuid)
                s.connect()
                connected(s)
                main.post { cb(true) }
            } catch (e: Exception) {
                main.post { cb(false) }
            }
        }.start()
    }

    private fun connected(s: BluetoothSocket) {
        socket = s
        out = s.outputStream
        Thread {
            try {
                val r = BufferedReader(InputStreamReader(s.inputStream))
                while (true) {
                    val line = r.readLine() ?: break
                    main.post { dispatch(line) }
                }
            } catch (e: Exception) { }
            main.post { if (socket === s) onClosed?.invoke() }
        }.start()
    }

    fun send(line: String) {
        remote?.let { it(line); return }
        io.execute {
            try {
                out?.write((line + "\n").toByteArray())
                out?.flush()
            } catch (e: Exception) { }
        }
    }

    fun cancelListen() {
        for (s in servers) try { s.close() } catch (e: Exception) { }
        servers = emptyList()
    }

    fun close() {
        Online.leave()
        val s = socket
        socket = null
        out = null
        try { s?.close() } catch (e: Exception) { }
        cancelListen()
        pending.clear()
        onClosed = null
        listener = null
    }
}
