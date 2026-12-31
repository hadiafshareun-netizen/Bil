package com.billiards

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Base64
import org.json.JSONObject
import org.webrtc.*
import org.webrtc.audio.JavaAudioDeviceModule

/** تماس WebRTC؛ اگر وصل نشود fail صدا زده می‌شود تا تماس قدیمی ادامه دهد */
class Rtc(
    private val ctx: Context, private val offerer: Boolean, private val allowDirect: Boolean,
    private val send: (String) -> Unit, private val fail: () -> Unit,
) {
    private val main = Handler(Looper.getMainLooper())
    private var factory: PeerConnectionFactory? = null
    private var source: AudioSource? = null
    private var track: AudioTrack? = null
    private var pc: PeerConnection? = null
    private var pending: SessionDescription? = null
    private var sent = false
    private var dead = false
    private var muted = false
    private val timeout = Runnable { giveUp() }
    private val flush = Runnable { sendLocal() }

    fun start(guest: String) {
        main.postDelayed(timeout, 12_000)
        Online.call("/turn?guest=$guest", null, null) { j, _ -> main.post { if (!dead) open(j) } }
    }

    private fun open(j: JSONObject?) {
        val relay = j?.optBoolean("relay") == true
        val list = j?.optJSONArray("ice")
        // بدون سرور واسطه، IP دو طرف دیده می‌شود؛ پس فقط بین دوستان
        if (list == null || (!relay && !allowDirect)) { giveUp(); return }
        try {
            PeerConnectionFactory.initialize(PeerConnectionFactory.InitializationOptions.builder(ctx).createInitializationOptions())
            val adm = JavaAudioDeviceModule.builder(ctx).createAudioDeviceModule()
            val f = PeerConnectionFactory.builder().setAudioDeviceModule(adm).createPeerConnectionFactory()
            adm.release()
            factory = f
            val servers = (0 until list.length()).map { i ->
                val o = list.getJSONObject(i)
                val u = o.getJSONArray("urls")
                PeerConnection.IceServer.builder((0 until u.length()).map { u.getString(it) })
                    .setUsername(o.optString("username")).setPassword(o.optString("credential")).createIceServer()
            }
            val cfg = PeerConnection.RTCConfiguration(servers)
            if (relay && !allowDirect) cfg.iceTransportsType = PeerConnection.IceTransportsType.RELAY
            val p = f.createPeerConnection(cfg, watcher) ?: run { giveUp(); return }
            pc = p
            source = f.createAudioSource(MediaConstraints())
            track = f.createAudioTrack("a", source).also { it.setEnabled(!muted); p.addTrack(it, listOf("s")) }
            val remote = pending
            if (offerer) p.createOffer(sdp { local(it) }, MediaConstraints())
            else if (remote != null) apply(remote)
        } catch (e: Throwable) { giveUp() }
    }

    fun onSdp(kind: String, data: String) {
        val type = if (kind == "O") SessionDescription.Type.OFFER else SessionDescription.Type.ANSWER
        val d = SessionDescription(type, String(Base64.decode(data, Base64.NO_WRAP)))
        if (pc == null) pending = d else apply(d)
    }

    private fun apply(d: SessionDescription) {
        val p = pc ?: return
        p.setRemoteDescription(sdp(set = {
            if (d.type == SessionDescription.Type.OFFER) pc?.createAnswer(sdp { local(it) }, MediaConstraints())
        }), d)
    }

    private fun local(d: SessionDescription) {
        pc?.setLocalDescription(sdp(), d)
        main.postDelayed(flush, 2_500)
    }

    /** یک پیام با همه‌ی مسیرها، تا تعداد درخواست‌ها کم بماند */
    private fun sendLocal() {
        val d = pc?.localDescription ?: return
        if (sent || dead) return
        sent = true
        val kind = if (d.type == SessionDescription.Type.OFFER) "O" else "A"
        send("VOICE|SDP|$kind|" + Base64.encodeToString(d.description.toByteArray(), Base64.NO_WRAP))
    }

    fun mute(on: Boolean) { muted = on; track?.setEnabled(!on) }

    private fun giveUp() { if (!dead) { close(); fail() } }

    fun close() {
        if (dead) return
        dead = true
        main.removeCallbacks(timeout); main.removeCallbacks(flush)
        pc?.dispose(); pc = null
        source?.dispose(); source = null
        factory?.dispose(); factory = null
    }

    private fun sdp(set: () -> Unit = {}, made: (SessionDescription) -> Unit = {}) = object : SdpObserver {
        override fun onCreateSuccess(d: SessionDescription) { main.post { if (!dead) made(d) } }
        override fun onSetSuccess() { main.post { if (!dead) set() } }
        override fun onCreateFailure(e: String?) { main.post { giveUp() } }
        override fun onSetFailure(e: String?) { main.post { giveUp() } }
    }

    private val watcher = object : PeerConnection.Observer {
        override fun onIceConnectionChange(s: PeerConnection.IceConnectionState) {
            main.post {
                if (s == PeerConnection.IceConnectionState.CONNECTED) main.removeCallbacks(timeout)
                if (s == PeerConnection.IceConnectionState.FAILED) giveUp()
            }
        }
        override fun onIceGatheringChange(s: PeerConnection.IceGatheringState) {
            if (s == PeerConnection.IceGatheringState.COMPLETE) main.post { sendLocal() }
        }
        override fun onSignalingChange(s: PeerConnection.SignalingState) {}
        override fun onIceConnectionReceivingChange(b: Boolean) {}
        override fun onIceCandidate(c: IceCandidate) {}
        override fun onIceCandidatesRemoved(c: Array<out IceCandidate>) {}
        override fun onAddStream(s: MediaStream) {}
        override fun onRemoveStream(s: MediaStream) {}
        override fun onDataChannel(d: DataChannel) {}
        override fun onRenegotiationNeeded() {}
    }
}
