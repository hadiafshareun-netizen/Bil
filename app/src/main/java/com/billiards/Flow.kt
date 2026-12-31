package com.billiards

import android.content.SharedPreferences

/** دفتر گردش سکه: همراه همان درخواست «آنلاینم» فرستاده می‌شود */
object Flow {
    private val keys = listOf("win", "cut", "robot", "bt", "play", "refund", "buy", "bonus", "gift", "fee", "loss", "shop", "card", "event", "take")
    fun add(p: SharedPreferences, k: String, n: Int) {
        if (n > 0) p.edit().putInt("fl_$k", p.getInt("fl_$k", 0) + n).apply()
    }
    fun pending(p: SharedPreferences) = keys.associateWith { p.getInt("fl_$it", 0) }.filterValues { it > 0 }
    fun text(m: Map<String, Int>) = m.entries.joinToString(",") { "${it.key}:${it.value}" }
    fun sent(p: SharedPreferences, m: Map<String, Int>) {
        val e = p.edit()
        for ((k, n) in m) e.putInt("fl_$k", maxOf(0, p.getInt("fl_$k", 0) - n))
        e.apply()
    }
}
