package com.billiards

import android.content.SharedPreferences

/** سطح، تجربه (XP) و کیف پول بازیکن. */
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

    /** نتیجه بازی: winner == local → برد */
    fun addResult(p: SharedPreferences, won: Boolean, draw: Boolean) {
        val e = p.edit()
        e.putInt("xp", p.getInt("xp", 0) + if (won) 40 else if (draw) 20 else 15)
        e.putInt("wallet", wallet(p) + if (won) 5 else if (draw) 2 else 1)
        e.putInt("games", p.getInt("games", 0) + 1)
        if (won) { e.putInt("wins", p.getInt("wins", 0) + 1); e.putInt("trophies", p.getInt("trophies", 0) + 1) }
        e.apply()
    }

    // فروشگاه: چوب‌ها و رنگ میز
    class Item(val id: String, val name: String, val price: Int, val c1: Int, val c2: Int)

    val cues = listOf(
        Item("cue0", "چوب کلاسیک", 0, 0xFFC8935A.toInt(), 0xFF4FC3F7.toInt()),
        Item("cue1", "چوب طلایی", 30, 0xFFFFD54F.toInt(), 0xFFFF6F00.toInt()),
        Item("cue2", "چوب یخی", 60, 0xFFB3E5FC.toInt(), 0xFF00E5FF.toInt()),
        Item("cue3", "چوب آتشین", 100, 0xFFFF7043.toInt(), 0xFFFFEB3B.toInt()),
        Item("cue4", "چوب بنفش نئون", 150, 0xFFB388FF.toInt(), 0xFFE040FB.toInt())
    )

    // c1 = مرکز نمد ، c2 = لبه نمد
    val tables = listOf(
        Item("tab0", "میز فیروزه‌ای", 0, 0xFF1D93A0.toInt(), 0xFF0A4A5E.toInt()),
        Item("tab1", "میز سبز کلاسیک", 40, 0xFF22B06A.toInt(), 0xFF0B6B3C.toInt()),
        Item("tab2", "میز قرمز", 80, 0xFFC62828.toInt(), 0xFF6A1010.toInt()),
        Item("tab3", "میز بنفش", 120, 0xFF7E57C2.toInt(), 0xFF311B92.toInt())
    )

    fun owned(p: SharedPreferences, id: String) = id.endsWith("0") || p.getBoolean("own_$id", false)

    fun equippedCue(p: SharedPreferences) = cues.firstOrNull { it.id == p.getString("cue", "cue0") } ?: cues[0]
    fun equippedTable(p: SharedPreferences) = tables.firstOrNull { it.id == p.getString("tab", "tab0") } ?: tables[0]
}
