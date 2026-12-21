package com.billiards

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory

/**
 * میزهای بازی: ۲۷ میز تصویری (res/drawable-nodpi/ui_tbl0..26.webp).
 *
 * همه تصویرها طوری برش و هم‌اندازه شده‌اند که «خط نوک دیواره‌ها» (لبه نمد) دقیقاً روی مستطیل ۲۰۰۰×۱۰۰۰ زمین بازی
 * بنشیند. پس همه میزها هندسه فیزیکی یکسان دارند و فقط ظاهرشان فرق می‌کند.
 * دور زمین [PAD] واحد حاشیه‌ی شفاف/قاب در تصویر هست؛ در چیدمان صفحه فقط [FR] واحد از آن به حساب می‌آید
 * (قاب‌های پهن‌تر کمی زیر نوارهای بالا و پایین می‌روند).
 */
object TableArt {
    const val FR = 190f      // پهنای قاب دور زمین که در چیدمان صفحه حساب می‌شود
    const val PAD = 240f     // حاشیه‌ی تصویر دور زمین (واحد بازی)

    class Style(val id: String, val name: String, val price: Int, val tag: String, val img: String)

    private fun s(i: Int, name: String, price: Int, tag: String) = Style("tbl$i", name, price, tag, "tbl$i")

    val styles: List<Style> = listOf(
        s(0, "کلاسیک سبز", 0, "نمد سبز سنتی، قاب چوب گردو و جیب‌های طلایی؛ میز اصیل بیلیارد"),
        s(1, "فیروزه نئونی", 60, "نمد فیروزه‌ای با قاب آبی و چراغ‌های نئونی"),
        s(2, "آبی سلطنتی", 70, "نمد آبی سورمه‌ای با قاب مشکی-فلزی و نئون آبی"),
        s(3, "بنفش نئون", 90, "نمد بنفش با خط‌های نئونی صورتی و آبی"),
        s(4, "یخ‌زده", 90, "قاب کریستال یخی و فلز سرد؛ نمد آبی روشن"),
        s(5, "شرابی اشرافی", 100, "نمد شرابی، چوب مهوگنی و جیب‌های برنزی"),
        s(6, "گدازه", 120, "قاب سنگی با رگه‌های گدازه؛ نمد تیره و داغ"),
        s(7, "مرمر و مس", 110, "قاب مرمر سفید با لبه‌های مسی و نمد آبی نفتی"),
        s(8, "آبنوس سبز", 80, "چوب آبنوس تیره با جیب‌های برنزی و نمد سبز"),
        s(9, "آرکید نئون", 130, "قاب سیاه با نئون صورتی و فیروزه‌ای به سبک بازی‌های قدیمی"),
        s(10, "فیروزه باستانی", 120, "قاب برنزی کهن با رگه‌های نوری فیروزه‌ای"),
        s(11, "کهکشان بنفش", 160, "نمد بنفش کهکشانی و قاب نقره‌ای درخشان"),
        s(12, "زمرد برگی", 140, "قاب سبز تیره با برگ‌های طلایی و نمد زمردی"),
        s(13, "فولاد صنعتی", 90, "قاب فولادی پیچ‌خورده با خط‌های زرد و نمد خاکستری"),
        s(14, "کریستال یخی", 130, "قاب کریستال یخ با درخشش آبی و نمد آبی روشن"),
        s(15, "موج آبی", 120, "قاب آبی با موج‌های نورانی و جیب‌های نقره‌ای"),
        s(16, "سفید آینده", 110, "بدنه‌ی سفید مدرن با لبه‌های مسی و نور فیروزه‌ای"),
        s(17, "ارغوانی گوتیک", 150, "قاب بنفش تیره با نقش‌های نقره‌ای و الماس ارغوانی"),
        s(18, "کاشی ایرانی", 170, "قاب لاجوردی با نقش کاشی و جیب‌های طلایی؛ نمد کرم"),
        s(19, "نیمه‌شب کروم", 100, "قاب کروم براق و نمد سرمه‌ای تیره"),
        s(20, "غروب نارنجی", 110, "نمد نارنجی با قاب فیروزه‌ای و نور غروب"),
        s(21, "قرمز کربنی", 130, "قاب فیبر کربن با لبه‌ی نقره‌ای و نمد قرمز"),
        s(22, "آرت‌دکو آبی", 180, "قاب مشکی با نقش‌های طلایی آرت‌دکو و نمد آبی تند"),
        s(23, "الماس سیاه", 200, "قاب سنگ سیاه، جیب‌های درخشان و نمد شرابی تیره"),
        s(24, "نعنایی مدرن", 90, "بدنه‌ی سفید گرد با نمد سبز نعنایی"),
        s(25, "سیاه و سفید", 150, "قاب سیاه براق با نقش‌های سفید آرت‌دکو"),
        s(26, "زمرد سلطنتی", 220, "قاب سبز با برگ‌های طلا و نگین‌های زمرد؛ شاهکار مجموعه")
    )

    fun styleOf(id: String): Style = styles.firstOrNull { it.id == id } ?: styles[0]

    /** تصویر میز را به اندازه‌ی scale (پیکسل به‌ازای هر واحد بازی) درمی‌آورد. اندازه: (۲۰۰۰+۲PAD)·scale × (۱۰۰۰+۲PAD)·scale */
    fun render(ctx: Context, st: Style, scale: Float): Bitmap {
        val w = ((T.W + 2 * PAD) * scale).toInt().coerceAtLeast(2)
        val h = ((T.H + 2 * PAD) * scale).toInt().coerceAtLeast(2)
        try {
            val res = ctx.applicationContext.resources
            val id = res.getIdentifier("ui_" + st.img, "drawable", ctx.packageName)
            if (id != 0) {
                val bo = BitmapFactory.Options()
                bo.inJustDecodeBounds = true; bo.inScaled = false
                BitmapFactory.decodeResource(res, id, bo)
                var ss = 1
                while (bo.outWidth / (ss * 2) >= w && bo.outHeight / (ss * 2) >= h) ss *= 2
                val o = BitmapFactory.Options()
                o.inScaled = false; o.inSampleSize = ss
                val src = BitmapFactory.decodeResource(res, id, o)
                if (src != null) {
                    val out = Bitmap.createScaledBitmap(src, w, h, true)
                    if (out !== src) src.recycle()
                    return out
                }
            }
        } catch (e: Throwable) { }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    }
}
