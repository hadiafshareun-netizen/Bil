package com.billiards

import android.app.Activity
import android.app.AlertDialog
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.net.Uri
import android.os.IBinder
import com.farsitel.bazaar.IUpdateCheckService

/** از بازار می‌پرسد نسخه‌ی تازه‌ای منتشر شده یا نه */
object Update {
    fun link(c: Context) = "https://cafebazaar.ir/app/${c.packageName}"
    private var checked = false

    fun check(a: Activity) {
        if (checked) return
        val app = a.applicationContext
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName, binder: IBinder) {
                // مقدار -1 یعنی به‌روزرسانی وجود ندارد
                val latest = try { IUpdateCheckService.Stub.asInterface(binder).getVersionCode(app.packageName) } catch (e: Exception) { -1L }
                checked = true
                runCatching { app.unbindService(this) }
                @Suppress("DEPRECATION")
                val current = app.packageManager.getPackageInfo(app.packageName, 0).versionCode
                if (latest > current && !a.isFinishing) show(a)
            }
            override fun onServiceDisconnected(name: ComponentName) {}
        }
        val intent = Intent("com.farsitel.bazaar.service.UpdateCheckService.BIND").setPackage("com.farsitel.bazaar")
        // اگر بازار نصب نباشد، بی‌صدا رد می‌شود
        runCatching { if (!app.bindService(intent, connection, Context.BIND_AUTO_CREATE)) app.unbindService(connection) }
    }

    private fun show(a: Activity) {
        AlertDialog.Builder(a, android.R.style.Theme_Material_Dialog_Alert)
            .setTitle("🎱 نسخه‌ی تازه آماده است")
            .setMessage("برای امکانات جدید و رفع ایرادها، بازی را از بازار به‌روز کنید.")
            .setPositiveButton("به‌روزرسانی") { _, _ ->
                val market = Intent(Intent.ACTION_VIEW, Uri.parse("bazaar://details?id=${a.packageName}")).setPackage("com.farsitel.bazaar")
                runCatching { a.startActivity(market) }.onFailure { a.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link(a)))) }
            }
            .setNegativeButton("بعداً", null)
            .show()
    }
}
