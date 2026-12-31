package com.billiards

import android.content.SharedPreferences
import org.json.JSONObject

/** قانون‌های تماس و چت که از پنل مدیریت می‌آیند، شمارش روزانه و فیلتر کلمات */
object Talk {
    class Rules(j: JSONObject) {
        val chat = j.optBoolean("chat", true)
        /** صفر یعنی نامحدود */
        val chatDaily = j.optInt("chatDaily", 0)
        val chatGame = j.optInt("chatGame", 0)
        val chatExtra = j.optBoolean("chatExtra", false)
        val chatPack = j.optInt("chatPack", 10)
        val chatPrice = j.optInt("chatPrice", 100)
        val chatMax = j.optInt("chatMax", 3)
        val calls = j.optBoolean("calls", true)
        val sec = j.optInt("sec", 10).coerceIn(3, 15)
        val callDaily = j.optInt("callDaily", 0)
        val callGame = j.optInt("callGame", 0)
        val voicePack = j.optInt("vpack", 10)
        val extra = j.optBoolean("extra", false)
        val extraMax = j.optInt("extraMax", 0)
        val price = j.optInt("price", 0)
    }

    fun rules(p: SharedPreferences) = Rules(try { JSONObject(p.getString("rules", "{}")!!) } catch (e: Exception) { JSONObject() })

    /** شمارنده‌ها با شروع روز تازه صفر می‌شوند */
    private fun roll(p: SharedPreferences) {
        val today = (System.currentTimeMillis() + 12_600_000L) / 86_400_000L
        if (p.getLong("talkDay", 0L) < today)
            p.edit().putLong("talkDay", today).putInt("callsUsed", 0).putInt("callsBought", 0).putInt("callPacks", 0).putInt("chatsUsed", 0).putInt("chatsBought", 0).putInt("chatPacks", 0).apply()
    }
    fun used(p: SharedPreferences, key: String): Int { roll(p); return p.getInt(key, 0) }
    fun add(p: SharedPreferences, key: String) { val n = used(p, key); p.edit().putInt(key, n + 1).apply() }

    private val base = ("کیر کیری کون کونی کسکش کصکش کسخل کصخل کسمغز کسننه کصننه جنده جاکش دیوث قحبه مادرجنده مادرقحبه " +
        "حرومزاده حرامزاده پدرسگ پدرسوخته لاشی گوه گایید گاییدم گاییدمت بیناموس " +
        "fuck fucker fucking shit bitch asshole dick pussy whore cunt motherfucker kir kos koon kooni jende koskesh kosnane").split(" ")
    private val suffixes = listOf("", "ها", "های", "ی", "ت", "م", "ش", "تون", "تو", "مون", "شون", "ا")
    private val token = Regex("[\\p{L}\\p{M}\\p{N}\\u200c]+")

    private fun norm(s: String): String {
        val out = StringBuilder()
        for (ch in s.lowercase()) {
            val c = when (ch) { 'ي', 'ى' -> 'ی'; 'ك' -> 'ک'; 'أ', 'إ', 'آ' -> 'ا'; 'ة' -> 'ه'; else -> ch }
            if (c == '\u200c' || c == 'ـ' || Character.getType(c) == Character.NON_SPACING_MARK.toInt()) continue
            if (out.isNotEmpty() && out.last() == c) continue   // کشیدن حرف‌ها اثری ندارد
            out.append(c)
        }
        return out.toString()
    }

    /** کلمه‌ی ناشایست را با ستاره عوض می‌کند */
    fun clean(text: String, p: SharedPreferences): String {
        val extra = p.getString("badwords", "")!!.split("\n").filter { it.isNotBlank() }
        val words = (base + extra.filter { !it.contains(' ') }).map { norm(it) }.filter { it.isNotEmpty() }.toSet()
        val phrases = extra.filter { it.contains(' ') }.map { norm(it) }
        val whole = norm(text)
        if (phrases.any { whole.contains(it) }) return "***"
        fun bad(w: String): Boolean {
            val n = norm(w)
            return suffixes.any { n.endsWith(it) && n.dropLast(it.length) in words } ||
                words.any { it.length >= 5 && n.contains(it) }
        }
        val found = token.findAll(text).toList()
        val hide = ArrayList<IntRange>()
        for (m in found) if (bad(m.value)) hide.add(m.range)
        // حروف جداجدا: «ک ی ر»
        var i = 0
        while (i < found.size) {
            var j = i
            while (j < found.size && found[j].value.length == 1) j++
            if (j - i >= 3 && bad(found.subList(i, j).joinToString("") { it.value })) hide.add(found[i].range.first..found[j - 1].range.last)
            i = maxOf(j, i + 1)
        }
        if (hide.isEmpty()) return text
        val sb = StringBuilder(text)
        for (r in hide.sortedByDescending { it.first }) if (r.last < sb.length) sb.replace(r.first, r.last + 1, "***")
        return sb.toString()
    }
}
