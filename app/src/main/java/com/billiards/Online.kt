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

    /** بازی به‌خاطر قطع اینترنت (خودمان یا حریف) متوقف است */
    var paused = false
        private set
    var onLink: ((String) -> Unit)? = null
    private var reliable = false
    private var offline = false
    private var ended = false
    private var got = 0
    private val sent = ArrayList<String>()
    private var result: String? = null
    private var retry: Runnable? = null
    private var giveUp: Runnable? = null
    private val critical = listOf("SHOT|", "STATE|", "CFG|", "CALL|")

    fun play(guest: String, room: String, matched: (Int) -> Unit, failed: () -> Unit) {
        leave()
        opponentLeft = false
        myShot = false
        oppShot = false
        reliable = false; offline = false; paused = false; ended = false
        got = 0; sent.clear(); result = null
        val url = "https://$HOST/play?room=$room&guest=$guest&v=2"
        var started = false
        var attempt = 0

        fun stopTimers() {
            retry?.let { main.removeCallbacks(it) }
            giveUp?.let { main.removeCallbacks(it) }
            retry = null
            giveUp = null
        }
        fun finish() {
            stopTimers()
            ended = true
            ws = null
            paused = false
            if (started) BtLink.onClosed?.invoke() else failed()
        }

        fun open(address: String) {
            ws = http.newWebSocket(Request.Builder().url(address).build(), object : WebSocketListener() {
                override fun onMessage(webSocket: WebSocket, text: String) {
                    main.post {
                        if (ws !== webSocket) return@post
                        when {
                            !started && text.startsWith("MATCHED|") -> {
                                started = true
                                val p = text.split("|")
                                reliable = p.getOrNull(2) == "R"
                                BtLink.remote = { line -> main.post { transmit(line) } }
                                matched(if (p[1] == "0") 0 else 1)
                            }
                            text == "RESUMED" -> {
                                offline = false; paused = false; attempt = 0
                                stopTimers()
                                sync()
                                onLink?.invoke("اتصال دوباره برقرار شد")
                            }
                            text == "PEER|0" -> { paused = true; onLink?.invoke("اینترنت حریف قطع شد؛ تا ۳۰ ثانیه منتظر می‌مانیم") }
                            text == "PEER|1" -> { paused = false; sync(); onLink?.invoke("حریف برگشت") }
                            text.startsWith("SYNC|") -> {
                                // هر چه به حریف نرسیده دوباره فرستاده می‌شود
                                val have = text.substring(5).toIntOrNull() ?: return@post
                                for (i in have until sent.size) webSocket.send("SEQ|${i + 1}|${sent[i]}")
                            }
                            text.startsWith("SEQ|") -> {
                                val p = text.split("|", limit = 3)
                                val k = p.getOrNull(1)?.toIntOrNull() ?: return@post
                                if (k == got + 1) { got = k; deliver(p.getOrElse(2) { "" }) }
                                else if (k > got + 1) webSocket.send("SYNC|$got")
                            }
                            else -> deliver(text)
                        }
                    }
                }
                override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                    main.post {
                        if (code == 4000 && ws === webSocket) opponentLeft = true
                        lost(webSocket, code, 0)
                    }
                    webSocket.close(1000, null)
                }
                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    val status = response?.code ?: 0
                    main.post { lost(webSocket, 0, status) }
                }

                /** کد ۴۰۰۰ تا ۴۰۰۳ و ۱۰۰۸ و پاسخ ۴۰۳/۴۱۰ یعنی بازی تمام شده؛ بقیه قطعی اینترنت است */
                private fun lost(s: WebSocket, code: Int, status: Int) {
                    if (ws !== s) return
                    ws = null
                    s.cancel()
                    if (!started || !reliable || ended || code in 4000..4003 || code == 1008 || status == 403 || status == 410) { finish(); return }
                    if (!offline) {
                        offline = true; paused = true
                        onLink?.invoke("اینترنت قطع شد؛ در حال اتصال دوباره…")
                        giveUp = Runnable { ws?.cancel(); finish() }.also { main.postDelayed(it, 35_000) }
                    }
                    // فاصله‌ی تلاش‌ها کم‌کم زیاد می‌شود تا درخواست اضافه ساخته نشود
                    val wait = longArrayOf(1000, 2000, 4000, 6000)[minOf(attempt, 3)]
                    attempt++
                    retry = Runnable { if (ws == null && !ended) open("$url&resume=1") }.also { main.postDelayed(it, wait) }
                }
            })
        }
        cancelTimers = ::stopTimers
        open(url)
    }

    private var cancelTimers: (() -> Unit)? = null

    private fun deliver(text: String) {
        if (text.startsWith("SHOT|")) shot(false)
        BtLink.receive(text)
    }

    private fun sync() {
        ws?.send("SYNC|$got")
        result?.let { ws?.send(it) }
    }

    private fun transmit(line: String) {
        if (line.startsWith("SHOT|")) shot(true)
        if (line.startsWith("RESULT|")) result = line
        if (reliable && critical.any { line.startsWith(it) }) {
            sent.add(line)
            ws?.send("SEQ|${sent.size}|$line")
        } else ws?.send(line)
    }

    fun leave() {
        cancelTimers?.invoke()
        cancelTimers = null
        ended = true
        paused = false
        val s = ws
        ws = null
        BtLink.remote = null
        s?.close(1000, null)
    }
}
