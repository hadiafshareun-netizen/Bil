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

@SuppressLint("MissingPermission")
object BtLink {
    private val APP_UUID: UUID = UUID.fromString("8f2a6b1e-3c4d-4e5f-9a7b-1c2d3e4f5a6b")
    private val main = Handler(Looper.getMainLooper())
    private val io = Executors.newSingleThreadExecutor()
    private var server: BluetoothServerSocket? = null
    @Volatile private var socket: BluetoothSocket? = null
    @Volatile private var out: OutputStream? = null
    private var listener: ((String) -> Unit)? = null
    private val pending = ArrayList<String>()
    var onClosed: (() -> Unit)? = null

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

    fun host(adapter: BluetoothAdapter, cb: (Boolean) -> Unit) {
        cancelListen()
        Thread {
            try {
                val ss = adapter.listenUsingRfcommWithServiceRecord("Billiards", APP_UUID)
                server = ss
                val s = ss.accept()
                try { ss.close() } catch (e: Exception) { }
                connected(s)
                main.post { cb(true) }
            } catch (e: Exception) {
                main.post { cb(false) }
            }
        }.start()
    }

    fun join(adapter: BluetoothAdapter, device: BluetoothDevice, cb: (Boolean) -> Unit) {
        Thread {
            try {
                adapter.cancelDiscovery()
                val s = device.createRfcommSocketToServiceRecord(APP_UUID)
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
        io.execute {
            try {
                out?.write((line + "\n").toByteArray())
                out?.flush()
            } catch (e: Exception) { }
        }
    }

    fun cancelListen() {
        try { server?.close() } catch (e: Exception) { }
        server = null
    }

    fun close() {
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
