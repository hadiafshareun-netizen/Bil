package com.billiards

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.content.Intent
import android.widget.Button

object Ui {
    fun dp(c: Context, v: Int): Int = (v * c.resources.displayMetrics.density).toInt()

    fun button(c: Context, text: String, c1: Int, c2: Int): Button {
        val b = Button(c)
        b.text = text
        b.setTextColor(Color.WHITE)
        b.textSize = 18f
        b.isAllCaps = false
        b.typeface = Typeface.DEFAULT_BOLD
        val g = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(c1, c2))
        g.cornerRadius = dp(c, 28).toFloat()
        b.background = g
        b.setPadding(dp(c, 24), dp(c, 12), dp(c, 24), dp(c, 12))
        b.stateListAnimator = null
        return b
    }

    /** دکمه‌ی برگشت بالای صفحه */
    fun addNav(a: Activity) {
        val root = a.findViewById<android.view.ViewGroup>(android.R.id.content)
        root.getChildAt(0)?.let { it.setPadding(it.paddingLeft, it.paddingTop + dp(a, 44), it.paddingRight, it.paddingBottom) }
        fun chip(text: String, side: Int, onClick: () -> Unit) {
            val t = android.widget.TextView(a)
            t.text = text
            t.textSize = 15f
            t.setTextColor(Color.WHITE)
            t.gravity = android.view.Gravity.CENTER
            t.typeface = Typeface.DEFAULT_BOLD
            t.background = glass(a, 20)
            t.setPadding(dp(a, 16), 0, dp(a, 16), 0)
            t.setOnClickListener { onClick() }
            val lp = android.widget.FrameLayout.LayoutParams(-2, dp(a, 40), android.view.Gravity.TOP or side)
            lp.setMargins(dp(a, 12), dp(a, 30), dp(a, 12), 0)
            a.addContentView(t, lp)
        }
        chip("برگشت ›", android.view.Gravity.RIGHT) { a.finish() }
    }

    fun background(): GradientDrawable =
        GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(0xFF071B33.toInt(), 0xFF0B5A3C.toInt()))

    @Suppress("DEPRECATION")
    fun fullscreen(a: Activity) {
        if (android.os.Build.VERSION.SDK_INT >= 28) {
            val lp = a.window.attributes
            lp.layoutInDisplayCutoutMode = android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            a.window.attributes = lp
        }
        a.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)
        a.window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN)
    }

    fun version(c: Context): String = try {
        c.packageManager.getPackageInfo(c.packageName, 0).versionName ?: ""
    } catch (e: Exception) { "" }

    /** بلوک سرتیتر: آیکون (اختیاری) + قاب تاجدار با عنوان */
    fun headerBlock(c: Context, title: String, icon: String?): android.widget.LinearLayout {
        val box = android.widget.LinearLayout(c)
        box.orientation = android.widget.LinearLayout.VERTICAL
        box.gravity = android.view.Gravity.CENTER_HORIZONTAL
        if (icon != null) {
            val iv = android.widget.ImageView(c)
            iv.setImageBitmap(Assets.get(c, icon))
            box.addView(iv, android.widget.LinearLayout.LayoutParams(dp(c, 84), dp(c, 84)))
        }
        box.addView(HeaderView(c, title), android.widget.LinearLayout.LayoutParams(-1, -2))
        return box
    }

    /** رفتن به صفحه بعد با محو شدن نرم (تاخیر و انتقال) */
    fun go(a: Activity, i: Intent) {
        a.startActivity(i)
        a.overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }

    fun glass(c: Context, radius: Int = 20, border: Int = 0x6640C4FF): GradientDrawable {
        val g = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(0x99101E3A.toInt(), 0xCC060B20.toInt()))
        g.cornerRadius = dp(c, radius).toFloat()
        g.setStroke(dp(c, 2), border)
        return g
    }

    /** تنظیمات بازی را از ترجیحات می‌خواند و Intent بازی را می‌سازد. */
    fun gameIntent(c: Context, mode: Int, local: Int, level: Int): Intent {
        val prefs = c.getSharedPreferences("b", Context.MODE_PRIVATE)
        val pro = prefs.getBoolean("pro", true)
        val i = Intent(c, GameActivity::class.java)
        i.putExtra("mode", mode)
        i.putExtra("local", local)
        i.putExtra("level", level)
        i.putExtra("pro", pro)
        i.putExtra("shotSec", if (pro) 30 else 45)
        i.putExtra("matchSec", prefs.getInt("matchMin", 0) * 60)
        return i
    }

    // ---------- سقف بازی روزانه (۱- یعنی نامحدود) ----------
    private fun dayKey(mode: String) = "play_${mode}_" + java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).format(java.util.Date())

    fun canPlay(c: Context, mode: String): Boolean {
        val p = c.getSharedPreferences("b", Context.MODE_PRIVATE)
        val max = org.json.JSONObject(p.getString("limits", null) ?: "{}").optInt(mode, -1)
        if (max < 0 || p.getInt(dayKey(mode), 0) < max) return true
        android.widget.Toast.makeText(c, "سقف بازی امروز در این بخش پر شده است", android.widget.Toast.LENGTH_LONG).show()
        return false
    }

    fun countPlay(c: Context, mode: String) {
        val p = c.getSharedPreferences("b", Context.MODE_PRIVATE)
        p.edit().putInt(dayKey(mode), p.getInt(dayKey(mode), 0) + 1).apply()
    }
}
