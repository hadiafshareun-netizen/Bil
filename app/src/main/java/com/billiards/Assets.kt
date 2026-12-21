package com.billiards

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory

/** بارگذاری تصاویر رابط کاربری (res/drawable-nodpi/ui_*.webp) با حافظه نهان. */
object Assets {
    private val cache = HashMap<String, Bitmap?>()

    @Synchronized
    fun get(ctx: Context, name: String): Bitmap? {
        if (cache.containsKey(name)) return cache[name]
        var b: Bitmap? = null
        try {
            val id = ctx.resources.getIdentifier("ui_$name", "drawable", ctx.packageName)
            if (id != 0) {
                val o = BitmapFactory.Options()
                o.inScaled = false
                b = BitmapFactory.decodeResource(ctx.resources, id, o)
            }
        } catch (e: Throwable) { }
        cache[name] = b
        return b
    }

    fun init(ctx: Context) {
        AvatarArt.imgAvatar = get(ctx.applicationContext, "avatar")
        if (AvatarArt.photo == null) Profile.loadPhoto(ctx.applicationContext)
    }
}
