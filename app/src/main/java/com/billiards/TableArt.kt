package com.billiards

import android.content.Context
import android.graphics.Bitmap

/**
 * میزهای بازی: ۷ میز تصویری (res/drawable-nodpi/ui_tbl0..6.webp).
 *
 * همه تصویرها طوری برش و هم‌اندازه شده‌اند که «خط نوک دیواره‌ها» (لبه نمد) دقیقاً روی مستطیل ۲۰۰۰×۱۰۰۰ زمین بازی
 * بنشیند و دور آن یک قاب به پهنای [FR] واحد باشد. پس همه میزها هندسه فیزیکی یکسان (قانونی) دارند:
 * فقط ظاهرشان فرق می‌کند. اندازه بیرونی هر تصویر (۲۰۰۰+۲FR) × (۱۰۰۰+۲FR) واحد است.
 */
object TableArt {
    const val FR = 190f      // پهنای قاب دور زمین (واحد بازی)

    class Style(val id: String, val name: String, val price: Int, val tag: String, val img: String)

    val styles: List<Style> = listOf(
        Style("tbl0", "کلاسیک سبز", 0, "نمد سبز سنتی، قاب چوب گردو و جیب‌های طلایی؛ میز اصیل بیلیارد", "tbl0"),
        Style("tbl1", "فیروزه نئونی", 60, "نمد فیروزه‌ای با قاب آبی و چراغ‌های نئونی", "tbl1"),
        Style("tbl2", "آبی سلطنتی", 70, "نمد آبی سورمه‌ای با قاب مشکی-فلزی و نئون آبی", "tbl2"),
        Style("tbl3", "بنفش نئون", 90, "نمد بنفش با خط‌های نئونی صورتی و آبی", "tbl3"),
        Style("tbl4", "یخ‌زده", 90, "قاب کریستال یخی و فلز سرد؛ نمد آبی روشن", "tbl4"),
        Style("tbl5", "شرابی اشرافی", 100, "نمد شرابی، چوب مهوگنی و جیب‌های برنزی", "tbl5"),
        Style("tbl6", "گدازه", 120, "قاب سنگی با رگه‌های گدازه؛ نمد تیره و داغ", "tbl6")
    )

    fun styleOf(id: String): Style = styles.firstOrNull { it.id == id } ?: styles[0]

    /** تصویر میز را به اندازه‌ی scale (پیکسل به‌ازای هر واحد بازی) درمی‌آورد. اندازه: (۲۰۰۰+۲FR)·scale × (۱۰۰۰+۲FR)·scale */
    fun render(ctx: Context, st: Style, scale: Float): Bitmap {
        val w = ((T.W + 2 * FR) * scale).toInt().coerceAtLeast(2)
        val h = ((T.H + 2 * FR) * scale).toInt().coerceAtLeast(2)
        val src = Assets.get(ctx.applicationContext, st.img)
            ?: return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        return Bitmap.createScaledBitmap(src, w, h, true)
    }
}
