package com.billiards

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory

/**
 * چوب‌های بیلیارد: ۱۲ تصویر آماده (res/drawable-nodpi/ui_cue0..11.webp)؛ هر کدام ۱۱۰۰×۶۴ پیکسل،
 * نوک سمت چپ و پایه سمت راست، پس‌زمینه شفاف.
 */
object CueArt {
    const val L = 1100
    const val HH = 64

    class Style(val id: String, val name: String, val price: Int, val tag: String, val img: String)

    private fun s(i: Int, name: String, price: Int, tag: String) = Style("cue$i", name, price, tag, "cue$i")

    val styles: List<Style> = listOf(
        s(0, "کلاسیک افرا و آبنوس", 0, "نوک افرا و پایه‌ی آبنوس با نگین مسی؛ دقیق و متعادل"),
        s(1, "آبی اقیانوسی", 30, "پایه‌ی آبی مرمرین با نقش‌های فیروزه‌ای روی افرا"),
        s(2, "الماس سرمه‌ای", 40, "افرای روشن با نگین‌های الماسی آبی و سرمه‌ای"),
        s(3, "گردوی طلایی", 50, "چوب گردوی براق با حلقه‌های طلایی"),
        s(4, "ماهون شرابی", 60, "چوب قرمز شرابی با نگین‌های نقره‌ای"),
        s(5, "ستاره بنفش", 80, "بدنه‌ی بنفش مرمرین با ستاره‌ی طلایی"),
        s(6, "زمرد برگی", 90, "بدنه‌ی سبز زمردی با برگ‌های طلایی و حلقه‌های مسی"),
        s(7, "صدف مروارید", 100, "بدنه‌ی صدفی سفید با نگین‌های فیروزه‌ای"),
        s(8, "کربن آبی", 120, "فیبر کربن مشکی با نوار نئونی آبی"),
        s(9, "بنفش سایبری", 140, "کربن مشکی با خطوط نئونی بنفش و صورتی"),
        s(10, "نقره‌ای آینده", 160, "بدنه‌ی نقره‌ای فلزی با دسته‌ی توری و چراغ آبی"),
        s(11, "سیاه و سبز لیمویی", 180, "بدنه‌ی مشکی با دسته‌ی پوست‌ماری سبز لیمویی")
    )

    fun styleOf(id: String): Style = styles.firstOrNull { it.id == id } ?: styles[0]

    fun render(ctx: Context, st: Style): Bitmap {
        try {
            val res = ctx.applicationContext.resources
            val id = res.getIdentifier("ui_" + st.img, "drawable", ctx.packageName)
            if (id != 0) {
                val o = BitmapFactory.Options()
                o.inScaled = false
                val b = BitmapFactory.decodeResource(res, id, o)
                if (b != null) return b
            }
        } catch (e: Throwable) { }
        return Bitmap.createBitmap(L, HH, Bitmap.Config.ARGB_8888)
    }
}
