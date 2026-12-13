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
    fun avatar(p: SharedPreferences) = p.getInt("avatar", 0).coerceIn(0, AvatarArt.COUNT - 1)
    fun name(p: SharedPreferences) = p.getString("name", "بازیکن") ?: "بازیکن"

    fun addResult(p: SharedPreferences, won: Boolean, draw: Boolean) {
        val e = p.edit()
        e.putInt("xp", p.getInt("xp", 0) + if (won) 40 else if (draw) 20 else 15)
        e.putInt("wallet", wallet(p) + if (won) 5 else if (draw) 2 else 1)
        e.putInt("games", p.getInt("games", 0) + 1)
        if (won) { e.putInt("wins", p.getInt("wins", 0) + 1); e.putInt("trophies", p.getInt("trophies", 0) + 1) }
        e.apply()
    }

    class Item(val id: String, val name: String, val price: Int, val tag: String)

    val tables: List<Item> = TableArt.styles.map { Item(it.id, it.name, it.price, it.tag) }
    val cues: List<Item> = CueArt.styles.map { Item(it.id, it.name, it.price, it.tag) }

    private val defaults = setOf("cue0", "tab0")

    fun owned(p: SharedPreferences, id: String) = id in defaults || p.getBoolean("own_$id", false)

    fun equippedTableId(p: SharedPreferences): String {
        val id = p.getString("tab", "tab0") ?: "tab0"
        return if (owned(p, id)) id else "tab0"
    }
    fun equippedCueId(p: SharedPreferences): String {
        val id = p.getString("cue", "cue0") ?: "cue0"
        return if (owned(p, id)) id else "cue0"
    }
    fun equippedTable(p: SharedPreferences) = TableArt.styleOf(equippedTableId(p))
    fun equippedCue(p: SharedPreferences) = CueArt.styleOf(equippedCueId(p))
}
