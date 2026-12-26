package com.billiards

import android.app.Activity
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import androidx.credentials.*
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import org.json.JSONArray
import org.json.JSONObject

/** ثبت‌نام و ورود با جیمیل و ذخیره/بازیابی اطلاعات بازیکن */
object Account {
    /** ورود با جیمیل فعلاً خاموش است؛ برای فعال‌کردن true شود */
    const val ENABLED = false

    private val numbers = listOf("wallet", "xp", "games", "wins", "trophies", "avatar")
    private val texts = listOf("name", "tab", "cue", "paid")

    private fun snapshot(p: SharedPreferences): JSONObject {
        val o = JSONObject()
        numbers.forEach { o.put(it, p.getInt(it, 0)) }
        texts.forEach { k -> p.getString(k, null)?.let { o.put(k, it) } }
        o.put("owned", JSONArray(p.all.keys.filter { it.startsWith("own_") && p.all[it] == true }))
        return o
    }

    private fun restore(p: SharedPreferences, o: JSONObject) {
        val e = p.edit()
        p.all.keys.filter { it.startsWith("own_") }.forEach { e.remove(it) }
        numbers.forEach { e.putInt(it, o.optInt(it)) }
        texts.forEach { if (o.has(it)) e.putString(it, o.getString(it)) }
        val owned = o.optJSONArray("owned") ?: JSONArray()
        for (i in 0 until owned.length()) e.putBoolean(owned.getString(i), true)
        e.putBoolean("onlineGift", true).apply()
    }

    fun sync(p: SharedPreferences) {
        val session = p.getString("session", null) ?: return
        Online.call("/account", null, JSONObject().put("session", session).put("save", snapshot(p))) { _, code ->
            // ورود با همین حساب در گوشی دیگر
            if (code == 401) p.edit().remove("session").remove("email").apply()
        }
    }

    fun signIn(a: Activity, p: SharedPreferences, done: (String) -> Unit) {
        val clientId = p.getString("gid", "").orEmpty()
        if (clientId.isEmpty()) return done("ورود با جیمیل هنوز فعال نشده است")
        val request = GetCredentialRequest.Builder().addCredentialOption(GetSignInWithGoogleOption.Builder(clientId).build()).build()
        CredentialManager.create(a).getCredentialAsync(a, request, null, { r -> Handler(Looper.getMainLooper()).post(r) },
            object : CredentialManagerCallback<GetCredentialResponse, GetCredentialException> {
                override fun onError(e: GetCredentialException) = done("ورود انجام نشد: ${e.message}")
                override fun onResult(result: GetCredentialResponse) {
                    val c = result.credential
                    if (c !is CustomCredential || c.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) return done("حساب نامعتبر است")
                    val body = JSONObject().put("idToken", GoogleIdTokenCredential.createFrom(c.data).idToken)
                        .put("guest", p.getString("guest", "")).put("save", snapshot(p))
                    Online.call("/account", null, body) { j, code ->
                        if (j == null) return@call done(if (code == 409) "این گوشی به حساب دیگری وصل است" else "اتصال برقرار نشد ($code)")
                        j.optJSONObject("save")?.let { restore(p, it) }
                        p.edit().putString("session", j.getString("session")).putString("guest", j.getString("guest"))
                            .putString("email", j.optString("email")).remove("code").apply()
                        done(if (j.isNull("save")) "ثبت‌نام انجام شد" else "اطلاعات شما بازیابی شد")
                    }
                }
            })
    }
}
