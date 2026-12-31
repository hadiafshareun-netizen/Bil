package com.billiards

import android.content.SharedPreferences
import android.widget.Toast
import androidx.activity.ComponentActivity
import ir.cafebazaar.poolakey.Connection
import ir.cafebazaar.poolakey.ConnectionState
import ir.cafebazaar.poolakey.Payment
import ir.cafebazaar.poolakey.config.PaymentConfiguration
import ir.cafebazaar.poolakey.config.SecurityCheck
import ir.cafebazaar.poolakey.entity.PurchaseInfo
import ir.cafebazaar.poolakey.request.PurchaseRequest
import org.json.JSONObject

/** خرید درون‌برنامه‌ای بازار: سکه مصرفی است؛ میز و چوب یک بار برای همیشه. */
class Shop(private val act: ComponentActivity, private val p: SharedPreferences, private val changed: () -> Unit) {
    class Pack(val sku: String, val title: String, val coins: Int, val price: Int)

    private val cfg get() = JSONObject(p.getString("store", null) ?: "{}")
    private var payment: Payment? = null
    private var connection: Connection? = null
    private var bazaarPrices = mapOf<String, String>()

    val bonus get() = cfg.optInt("bonus", 1000)
    val packs: List<Pack> get() {
        val a = cfg.optJSONArray("packs") ?: return emptyList()
        return (0 until a.length()).map { a.getJSONObject(it) }.filter { it.optBoolean("on") }
            .map { Pack(it.getString("sku"), it.optString("title"), it.getInt("coins"), it.getInt("price")) }
    }

    fun onSale(id: String) = cfg.optJSONObject("items")?.optJSONObject(id)?.optBoolean("off") != true

    /** قیمت نمایشی: بدون تخفیف پویا، همان قیمتی که بازار دریافت می‌کند */
    fun label(sku: String): String {
        val c = cfg
        if (!c.optBoolean("dyn")) bazaarPrices[sku]?.let { return it }
        val t = packs.firstOrNull { it.sku == sku }?.price
            ?: c.optJSONObject("items")?.optJSONObject(sku)?.optInt("price")?.takeIf { it > 0 }
            ?: c.optInt("price", 50000)
        return String.format("%,d تومان", t)
    }

    fun connect() {
        if (connection != null) return
        val key = cfg.optString("rsa")
        if (key.isEmpty()) return
        val pay = Payment(context = act, config = PaymentConfiguration(localSecurityCheck = SecurityCheck.Enable(rsaPublicKey = key)))
        payment = pay
        connection = pay.connect {
            connectionSucceed {
                pay.getPurchasedProducts {
                    querySucceed { list -> list.forEach { deliver(it) } }
                    queryFailed { }
                }
                val skus = packs.map { it.sku } + (Profile.tables + Profile.cues).map { it.id }.filter { it != "tbl0" && it != "cue0" }
                pay.getInAppSkuDetails(skuIds = skus) {
                    getSkuDetailsSucceed { l -> bazaarPrices = l.associate { it.sku to it.price }; changed() }
                    getSkuDetailsFailed { }
                }
            }
            connectionFailed { connection = null }
            disconnected { connection = null }
        }
    }

    fun close() {
        if (connection?.getState() == ConnectionState.Connected) connection?.disconnect()
        connection = null
    }

    fun buy(sku: String) {
        if (connection?.getState() != ConnectionState.Connected) {
            connect()
            return toast("اتصال به بازار برقرار نیست. بازار و اینترنت را بررسی کن و دوباره بزن")
        }
        if (!cfg.optBoolean("dyn")) return launch(sku, null)
        Online.call("/price?sku=$sku", null, null) { j, _ ->
            val token = j?.optString("token").orEmpty()
            if (token.isEmpty()) toast("دریافت قیمت انجام نشد") else launch(sku, token)
        }
    }

    private fun launch(sku: String, token: String?) {
        payment?.purchaseProduct(registry = act.activityResultRegistry, request = PurchaseRequest(productId = sku, payload = "", dynamicPriceToken = token)) {
            purchaseSucceed { deliver(it) }
            purchaseCanceled { }
            purchaseFailed { toast("خرید انجام نشد") }
            failedToBeginFlow { toast("خرید شروع نشد؛ برنامه‌ی بازار را به‌روز کن") }
        }
    }

    private fun paid() = p.getString("paid", "").orEmpty().split(",").filter { it.isNotEmpty() }

    private fun deliver(info: PurchaseInfo) {
        val sku = info.productId
        val item = sku.startsWith("tbl") || sku.startsWith("cue")
        val mark = info.purchaseToken.hashCode().toString(16)
        // میز، چوب و سکه فقط پس از تأیید سرور داده می‌شود
        fun consume() {
            if (!item) payment?.consumeProduct(info.purchaseToken) { consumeSucceed { }; consumeFailed { } }
        }
        if (mark in paid() && (!item || p.getBoolean("own_$sku", false))) return consume()
        val body = JSONObject().put("guest", p.getString("guest", "")).put("json", info.originalJson).put("sig", info.dataSignature)
        Online.call("/iap", null, body) { j, status ->
            if (j == null) return@call toast(if (status == 402 || status == 401) "این خرید تأیید نشد" else "خرید ثبت شد؛ پس از تأیید سرور تحویل می‌شود (فروشگاه را دوباره باز کن)")
            if (item) p.edit().putBoolean("own_$sku", true).apply()
            if (mark !in paid()) {
                val coins = j.optInt("coins")
                Flow.add(p, "buy", coins)
                p.edit().putInt("wallet", Profile.wallet(p) + coins).putString("paid", (paid() + mark).takeLast(300).joinToString(",")).commit()
                if (coins > 0) { toast("$coins سکه به حساب تو اضافه شد"); Sfx.play(Sfx.WIN, 0.5f, 1.2f) }
                Account.sync(p)
                changed()
            }
            consume()
        }
    }

    private fun toast(t: String) = Toast.makeText(act, t, Toast.LENGTH_LONG).show()
}
