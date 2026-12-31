package com.billiards

import android.content.SharedPreferences

/** سطح، تجربه، کیف پول، آمار، آواتار و فروشگاه (میز و چوب). قیمت‌ها در TableArt و CueArt هستند. */
object Profile {
    class Info(val level: Int, val cur: Int, val need: Int)

    fun need(level: Int) = 100 + 50 * (level - 1)

    fun info(p: SharedPreferences): Info {
        var xp = p.getInt("xp", 0)
        var lv = 1
        while (xp >= need(lv)) { xp -= need(lv); lv++ }
        return Info(lv, xp, need(lv))
    }

    fun wallet(p: SharedPreferences) = p.getInt("wallet", 0)
    const val CUSTOM = -1
    fun avatar(p: SharedPreferences): Int {
        val a = p.getInt("avatar", 0)
        return if (a == CUSTOM && AvatarArt.photo != null) CUSTOM else a.coerceIn(0, AvatarArt.COUNT - 1)
    }

    /** عکس پروفایل را از گالری می‌گیرد، مربع برش می‌دهد و در حافظه‌ی برنامه ذخیره می‌کند. */
    fun savePhoto(ctx: android.content.Context, uri: android.net.Uri): Boolean = try {
        val o = android.graphics.BitmapFactory.Options(); o.inJustDecodeBounds = true
        ctx.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, o) }
        var ss = 1
        while (o.outWidth / (ss * 2) >= 512 && o.outHeight / (ss * 2) >= 512) ss *= 2
        val o2 = android.graphics.BitmapFactory.Options(); o2.inSampleSize = ss
        val src = ctx.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, o2) }
        if (src == null) false else {
            val side = minOf(src.width, src.height)
            val sq = android.graphics.Bitmap.createBitmap(src, (src.width - side) / 2, (src.height - side) / 2, side, side)
            val out = android.graphics.Bitmap.createScaledBitmap(sq, 400, 400, true)
            java.io.FileOutputStream(java.io.File(ctx.filesDir, "profile_photo.png")).use { out.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
            AvatarArt.photo = out
            true
        }
    } catch (e: Throwable) { false }

    fun loadPhoto(ctx: android.content.Context) {
        try {
            val f = java.io.File(ctx.filesDir, "profile_photo.png")
            if (f.exists()) AvatarArt.photo = android.graphics.BitmapFactory.decodeFile(f.path)
        } catch (e: Throwable) { }
    }
    fun name(p: SharedPreferences) = p.getString("name", "بازیکن") ?: "بازیکن"

    // جام فقط در بازی آنلاین: هر ۱۰ سکه ورودی = ۱ جام
    fun cups(p: SharedPreferences) = p.getInt("trophies", 0)
    fun cupWin(fee: Int) = fee / 10
    /** کسر باخت: از ۵۰۰ به بالا نصف، ۴۰۰ تا ۴۹۹ یک‌چهارم، زیر ۴۰۰ هیچ */
    fun cupLoss(cups: Int, fee: Int) = when {
        cups >= 500 -> cupWin(fee) / 2
        cups >= 400 -> cupWin(fee) / 4
        else -> 0
    }

    fun clearPending(p: SharedPreferences) = p.edit().remove("pendFee").remove("pendRisk").apply()
    /** بازیِ نیمه‌کاره‌ای که شروعِ واقعی نداشته: ورودی و جام برمی‌گردد */
    fun refundPending(p: SharedPreferences) {
        val fee = p.getInt("pendFee", 0)
        if (fee <= 0) return
        Flow.add(p, "refund", fee)
        p.edit().putInt("wallet", wallet(p) + fee).putInt("trophies", cups(p) + p.getInt("pendRisk", 0))
            .remove("pendFee").remove("pendRisk").apply()
    }

    fun addResult(p: SharedPreferences, won: Boolean, draw: Boolean) {
        val e = p.edit()
        e.putInt("xp", p.getInt("xp", 0) + if (won) 40 else if (draw) 20 else 15)
        Flow.add(p, "play", if (won) 20 else if (draw) 5 else 1)
        e.putInt("wallet", wallet(p) + if (won) 20 else if (draw) 5 else 1)
        e.putInt("games", p.getInt("games", 0) + 1)
        if (won) { e.putInt("wins", p.getInt("wins", 0) + 1) }
        e.apply()
    }

    const val LOSS_PRICE = 50
    fun losses(p: SharedPreferences) = (p.getInt("games", 0) - p.getInt("wins", 0)).coerceAtLeast(0)

    /** یک باخت را از آمار حذف می‌کند (بدون جایزه‌ی جام) */
    fun removeLoss(p: SharedPreferences): Boolean {
        if (losses(p) == 0 || wallet(p) < LOSS_PRICE) return false
        Flow.add(p, "loss", LOSS_PRICE)
        p.edit().putInt("games", p.getInt("games", 0) - 1).putInt("wallet", wallet(p) - LOSS_PRICE).apply()
        return true
    }

    class Item(val id: String, val name: String, val price: Int, val tag: String)

    // price فقط برای نشان کمیابی است؛ قیمت فروش در Shop است
    val tables: List<Item> get() = TableArt.styles.map { Item(it.id, it.name, it.price, it.tag) }
    val cues: List<Item> get() = CueArt.styles.map { Item(it.id, it.name, it.price, it.tag) }

    private val defaults = setOf("cue0", "tbl0")

    fun owned(p: SharedPreferences, id: String) = id in defaults || p.getBoolean("own_$id", false)

    fun equippedTableId(p: SharedPreferences): String {
        val id = p.getString("tab", "tbl0") ?: "tbl0"
        return if (owned(p, id)) id else "tbl0"
    }
    fun equippedCueId(p: SharedPreferences): String {
        val id = p.getString("cue", "cue0") ?: "cue0"
        return if (owned(p, id)) id else "cue0"
    }
    fun equippedTable(p: SharedPreferences) = TableArt.styleOf(equippedTableId(p))
    fun equippedCue(p: SharedPreferences) = CueArt.styleOf(equippedCueId(p))
}
