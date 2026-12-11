package com.billiards

import android.content.SharedPreferences

/** سطح، تجربه (XP)، کیف پول و فروشگاه (میز و چوب). قیمت‌ها را همین‌جا می‌شود عوض کرد. */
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

    fun addResult(p: SharedPreferences, won: Boolean, draw: Boolean) {
        val e = p.edit()
        e.putInt("xp", p.getInt("xp", 0) + if (won) 40 else if (draw) 20 else 15)
        e.putInt("wallet", wallet(p) + if (won) 5 else if (draw) 2 else 1)
        e.putInt("games", p.getInt("games", 0) + 1)
        if (won) { e.putInt("wins", p.getInt("wins", 0) + 1); e.putInt("trophies", p.getInt("trophies", 0) + 1) }
        e.apply()
    }

    /** img = نام تصویر در drawable (اگر خالی باشد با رنگ c1/c2 کشیده می‌شود)؛ cal = مختصات جیب‌ها در تصویر */
    class Item(
        val id: String, val name: String, val price: Int, val c1: Int, val c2: Int,
        val img: String? = null, val cal: FloatArray? = null
    )

    val cues = listOf(
        Item("cue0", "چوب کلاسیک", 0, 0xFFC8935A.toInt(), 0xFF4FC3F7.toInt()),
        Item("cue1", "چوب طلایی", 10, 0xFFFFD54F.toInt(), 0xFFFF6F00.toInt()),
        Item("cue2", "چوب یخی ساده", 15, 0xFFB3E5FC.toInt(), 0xFF00E5FF.toInt()),
        Item("cue3", "چوب آتشین", 20, 0xFFFF7043.toInt(), 0xFFFFEB3B.toInt()),
        Item("cue4", "چوب بنفش نئون", 25, 0xFFB388FF.toInt(), 0xFFE040FB.toInt()),
        Item("cu1", "چوب ماهی کوی", 60, 0, 0, "cue1"),
        Item("cu2", "چوب کریستال یخی", 80, 0, 0, "cue2"),
        Item("cu3", "چوب سایبر", 100, 0, 0, "cue3")
    )

    // c1 = مرکز نمد ، c2 = لبه نمد (برای میز پیش‌فرض بدون تصویر)
    val tables = listOf(
        Item("tab0", "میز فیروزه‌ای (پیش‌فرض)", 0, 0xFF1D93A0.toInt(), 0xFF0A4A5E.toInt()),
        Item("tb01", "واحه خورشید", 60, 0, 0, "tbl01", floatArrayOf(0.0626f, 0.1097f, 0.9372f, 0.887f)),
        Item("tb02", "شهاب‌سنگ", 90, 0, 0, "tbl02", floatArrayOf(0.0607f, 0.1074f, 0.9388f, 0.8894f)),
        Item("tb03", "کریستال", 100, 0, 0, "tbl03", floatArrayOf(0.0637f, 0.1168f, 0.936f, 0.8833f)),
        Item("tb04", "آرت‌دکو سلطنتی", 120, 0, 0, "tbl04", floatArrayOf(0.0613f, 0.109f, 0.9383f, 0.8881f)),
        Item("tb05", "گدازه", 100, 0, 0, "tbl05", floatArrayOf(0.0614f, 0.1101f, 0.9377f, 0.8867f)),
        Item("tb06", "جنگل زمرد", 80, 0, 0, "tbl06", floatArrayOf(0.0623f, 0.1115f, 0.9371f, 0.8853f)),
        Item("tb07", "یخ‌زده", 90, 0, 0, "tbl07", floatArrayOf(0.0636f, 0.1077f, 0.9361f, 0.8821f)),
        Item("tb08", "ستاره‌های طلایی", 110, 0, 0, "tbl08", floatArrayOf(0.0644f, 0.1099f, 0.9356f, 0.8814f)),
        Item("tb09", "شکوفه ساکورا", 120, 0, 0, "tbl09", floatArrayOf(0.0657f, 0.1188f, 0.9327f, 0.8807f)),
        Item("tb10", "مروارید دریا", 100, 0, 0, "tbl10", floatArrayOf(0.0675f, 0.1439f, 0.9317f, 0.8577f)),
        Item("tb11", "سایبر", 90, 0, 0, "tbl11", floatArrayOf(0.0637f, 0.1147f, 0.9383f, 0.8802f)),
        Item("tb12", "ققنوس", 130, 0, 0, "tbl12", floatArrayOf(0.0642f, 0.1245f, 0.9338f, 0.8689f)),
        Item("tb13", "سحابی", 140, 0, 0, "tbl13", floatArrayOf(0.0643f, 0.1057f, 0.9355f, 0.8813f)),
        Item("tb14", "صحرا", 30, 0, 0, "tbl14", floatArrayOf(0.0593f, 0.098f, 0.9397f, 0.8919f)),
        Item("tb15", "کلاسیک قرمز", 20, 0, 0, "tbl15", floatArrayOf(0.0562f, 0.0973f, 0.9426f, 0.9033f)),
        Item("tb16", "نئون مدرن", 50, 0, 0, "tbl16", floatArrayOf(0.0547f, 0.098f, 0.9431f, 0.8985f)),
        Item("tb17", "کلاسیک سبز", 10, 0, 0, "tbl17", floatArrayOf(0.0539f, 0.0928f, 0.9445f, 0.8981f))
    )

    private val tags = mapOf(
        "tb01" to "برگ‌های نخل و خورشید طلایی روی لبه‌ای آتشین؛ نمد فیروزه‌ای درخشان",
        "tb02" to "لبه سنگ شهاب‌سنگی با سیاره‌های ریز و جیب‌های بنفشِ کریستالی",
        "tb03" to "الماس‌های رنگین‌کمانی و لبه صورتی-فیروزه‌ای؛ درخشان مثل جواهر",
        "tb04" to "طلای براق و مشکی با نمد شرابی؛ ظاهر کازینوهای لوکس",
        "tb05" to "رگه‌های گدازه داغ و جیب‌های مسی؛ برای بازیکن‌های آتشین",
        "tb06" to "چوب گردو با برگ‌های طلایی و زمرد؛ آرامش جنگل",
        "tb07" to "کریستال‌های یخی و فلز سرد؛ نمد آبی عمیق",
        "tb08" to "صورت‌های فلکی و سیاره‌ها با قاب طلایی؛ شب بنفش",
        "tb09" to "شکوفه‌های صورتی و امواج نئونی؛ سبک ژاپنی",
        "tb10" to "صدف‌ها و مرواریدهای درخشان؛ دنیای زیر دریا",
        "tb11" to "مدار نئونی سبز و فیروزه‌ای؛ آینده‌نگرانه",
        "tb12" to "بال‌های آتشین ققنوس روی نمد سرخ",
        "tb13" to "کهکشان و سحابی روی نمد؛ ستاره‌ها زیر توپ‌های تو",
        "tb14" to "رنگ‌های گرم کویر با نگین‌های فیروزه",
        "tb15" to "چوب مهوگنی و نمد قرمز؛ همان میز اصیل بیلیارد",
        "tb16" to "خطوط نئونی صورتی و آبی؛ مدرن و تمیز",
        "tb17" to "نمد سبز سنتی با چوب قهوه‌ای؛ ساده و حرفه‌ای",
        "cu1" to "نقش ماهی‌های کوی قرمز و سفید با دسته چرم مشکی؛ هنر ژاپنی",
        "cu2" to "بدنه کریستال یخی با دانه‌برف و نوک یاقوتی",
        "cu3" to "مدارهای نئونی سبز و صورتی روی دسته پوست‌ماری؛ طراحی آینده"
    )

    fun tagOf(id: String): String = tags[id] ?: "طرح ساده و تمیز؛ مناسب بازی روزانه"

    private val defaults = setOf("cue0", "tab0")

    fun owned(p: SharedPreferences, id: String) = id in defaults || p.getBoolean("own_$id", false)

    fun equippedCue(p: SharedPreferences) = cues.firstOrNull { it.id == p.getString("cue", "cue0") } ?: cues[0]
    fun equippedTable(p: SharedPreferences) = tables.firstOrNull { it.id == p.getString("tab", "tab0") } ?: tables[0]
}
