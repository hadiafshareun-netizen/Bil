package com.billiards

import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

object Online {
    const val HOST = "mute-water-1601bil-server.www-adsl-1395.workers.dev"
    private val http = OkHttpClient.Builder().pingInterval(10, TimeUnit.SECONDS).build()
    private val main = Handler(Looper.getMainLooper())
    private var ws: WebSocket? = null
    /** حریف از بازی خارج شده است (نه قطع اینترنتِ خودمان) */
    var opponentLeft = false
    private var myShot = false
    private var oppShot = false
    val bothShot get() = myShot && oppShot
    var onBothShot: (() -> Unit)? = null
    private fun shot(mine: Boolean) {
        if (mine) myShot = true else oppShot = true
        if (bothShot) main.post { onBothShot?.invoke(); onBothShot = null }
    }

    /** پاسخ سرور؛ در خطا null و کد وضعیت (۰ یعنی شبکه) */
    fun bell(guest: String, ring: () -> Unit, lost: (WebSocket) -> Unit): WebSocket =
        http.newWebSocket(Request.Builder().url("https://$HOST/bell?guest=$guest").build(), object : WebSocketListener() {
            override fun onMessage(webSocket: WebSocket, text: String) = ring()
            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) { webSocket.close(1000, null); lost(webSocket) }
            override fun onFailure(webSocket: WebSocket, t: Throwable, response: okhttp3.Response?) = lost(webSocket)
        })

    private val cache = java.util.concurrent.ConcurrentHashMap<String, Pair<Long, org.json.JSONObject>>()
    fun forget() = cache.clear()

    /** لیگ و اخبار تا ۱۰ دقیقه از حافظه‌ی گوشی خوانده می‌شوند */
    fun cached(path: String, cb: (org.json.JSONObject?) -> Unit) {
        val old = cache[path]
        if (old != null && android.os.SystemClock.elapsedRealtime() - old.first < 600_000L) { cb(old.second); return }
        call(path, null, null) { j, _ ->
            if (j != null) { val now = android.os.SystemClock.elapsedRealtime(); j.put("at", now); cache[path] = now to j }
            cb(j)
        }
    }

    fun call(path: String, token: String?, body: JSONObject?, cb: (JSONObject?, Int) -> Unit) {
        val b = Request.Builder().url("https://$HOST$path")
        if (token != null) b.header("Authorization", "Bearer $token")
        if (body != null) b.post(body.toString().toRequestBody("application/json".toMediaType()))
        http.newCall(b.build()).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) { main.post { cb(null, 0) } }
            override fun onResponse(call: Call, response: Response) {
                var json: JSONObject? = null
                val code = response.code
                try { response.use { if (it.isSuccessful) json = JSONObject(it.body!!.string()) } } catch (e: Exception) { }
                main.post { cb(json, code) }
            }
        })
    }

    /** حضور را اعلام می‌کند؛ نتیجه تعداد آنلاین‌هاست و null یعنی وصل نیست */
    fun presence(p: SharedPreferences, cb: (Int?) -> Unit) {
        Account.sync(p)
        val guest = p.getString("guest", null)
            ?: java.util.UUID.randomUUID().toString().also { p.edit().putString("guest", it).apply() }
        val name = android.net.Uri.encode(Profile.name(p))
        val flow = Flow.pending(p)
        call("/online?guest=$guest&name=$name&coins=${Profile.wallet(p)}&level=${Profile.info(p).level}&cups=${Profile.cups(p)}&flow=${Flow.text(flow)}", null, null) { j, _ ->
            val msg = j?.optString("msg").orEmpty()
            if (msg.isNotEmpty()) p.edit().putString("pm", msg).apply()
            j?.optJSONObject("cards")?.let { p.edit().putString("cardcfg", it.toString()).apply() }
            if (j != null) Cards.call(p, "op=sync")
            val gift = j?.optInt("gift") ?: 0
            if (j != null) Flow.sent(p, flow)
            if (gift != 0) Flow.add(p, if (gift > 0) "gift" else "take", kotlin.math.abs(gift))
            if (gift != 0) p.edit().putInt("wallet", maxOf(0, Profile.wallet(p) + gift)).apply()
            j?.optJSONArray("items")?.let { a -> val e = p.edit(); for (i in 0 until a.length()) e.putBoolean("own_" + a.getString(i), true); e.apply() }
            j?.optJSONObject("store")?.let { p.edit().putString("store", it.toString()).apply() }
            j?.optJSONObject("pay")?.let { o -> p.edit().putInt("cut", o.optInt("cut", 20)).putInt("robotPay", o.optInt("robot")).putInt("btPay", o.optInt("bt")).putInt("payCap", o.optInt("cap")).putInt("fcut", o.optInt("fcut", o.optInt("cut", 20))).apply() }
            j?.optJSONArray("fees")?.let { a -> p.edit().putString("fees", (0 until a.length()).joinToString(",") { a.getInt(it).toString() }).apply() }
            if (j != null) p.edit().putString("gid", j.optString("gid")).putBoolean("talk", j.optInt("talk") == 1).apply()
            j?.optJSONObject("limits")?.let { p.edit().putString("limits", it.toString()).apply() }
            j?.optJSONObject("rules")?.let { p.edit().putString("rules", it.toString()).apply() }
            j?.optJSONArray("words")?.let { a -> p.edit().putString("badwords", (0 until a.length()).joinToString("\n") { a.getString(it) }).apply() }
            cb(j?.let { if (it.optBoolean("showCount", true)) it.optInt("count") else -1 })
        }
    }

    fun play(guest: String, room: String, matched: (Int) -> Unit, failed: () -> Unit) {
        leave()
        opponentLeft = false
        myShot = false
        oppShot = false
        val req = Request.Builder().url("https://$HOST/play?room=$room&guest=$guest").build()
        var started = false
        ws = http.newWebSocket(req, object : WebSocketListener() {
            override fun onMessage(webSocket: WebSocket, text: String) {
                main.post {
                    if (ws !== webSocket) return@post
                    if (!started && text.startsWith("MATCHED|")) {
                        started = true
                        BtLink.remote = { line -> webSocket.send(line); if (line.startsWith("SHOT|")) shot(true) }
                        matched(if (text.endsWith("0")) 0 else 1)
                    } else {
                        if (text.startsWith("SHOT|")) shot(false)
                        BtLink.receive(text)
                    }
                }
            }
            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) { if (code == 4000) main.post { if (ws === webSocket) opponentLeft = true }; end(webSocket) }
            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) { end(webSocket) }
            private fun end(s: WebSocket) {
                main.post {
                    if (ws !== s) return@post
                    ws = null
                    s.close(1000, null)
                    if (started) BtLink.onClosed?.invoke() else failed()
                }
            }
        })
    }

    fun leave() {
        val s = ws
        ws = null
        BtLink.remote = null
        s?.close(1000, null)
    }
}
