package com.example.quran.widget.design.drawing.paper

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import com.example.quran.widget.appearance.PaperStyle
import com.example.quran.widget.design.drawing.Inks
import com.example.quran.widget.design.drawing.Page
import kotlin.math.abs
import kotlin.math.max
import kotlin.random.Random

internal val NIGHT_INK = 0xfffcf2d9.toInt()

internal fun paperInks(style: PaperStyle, dark: Boolean): Inks {
    val stock = when (style) {
        PaperStyle.Olive -> if (dark) 0xff243d36 else 0xfffffbee
        PaperStyle.Bookplate -> if (dark) 0xff162222 else 0xfffff9e9
        PaperStyle.Meridian -> if (dark) 0xff1c2a42 else 0xfffff8e9
        PaperStyle.Plain -> error("Plain paper uses the reader's theme")
    }
    val text = if (style == PaperStyle.Meridian) 0xff1c2a42 else 0xff172f2b
    return if (dark) Inks(NIGHT_INK, 0xffd3cec0.toInt(), 0xfff1c47c.toInt(), stock.toInt())
    else Inks(text.toInt(), 0xff48564d.toInt(), 0xff805017.toInt(), stock.toInt())
}

// A small repeating tile avoids generating a screen-sized noise bitmap for each preview.
private val fibres by lazy {
    val random = Random(2471)
    val pixels = IntArray(96 * 96) {
        val n = random.nextInt(-11, 12)
        val shade = if (n < 0) 0 else 255
        Color.argb(abs(n), shade, shade, shade)
    }
    Bitmap.createBitmap(pixels, 96, 96, Bitmap.Config.ARGB_8888)
}

internal fun Page.paperStock(style: PaperStyle = look.paper) {
    val night = ink == NIGHT_INK
    val edge = when (style) {
        PaperStyle.Bookplate -> if (night) 0xff091517 else 0xffeaddbe
        PaperStyle.Meridian -> if (night) 0xff0b1325 else 0xffefd8b7
        PaperStyle.Olive -> if (night) 0xff0c221e else 0xffe2e4cc
        PaperStyle.Plain -> error("Plain paper has no grain")
    }
    val layer = Paint()
    layer.shader = RadialGradient(w*.38f, h*.28f, max(w,h)*.72f, inks.ground, edge.toInt(), Shader.TileMode.CLAMP)
    canvas.drawRect(0f, 0f, w, h, layer)
    layer.shader = BitmapShader(fibres, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    canvas.drawRect(0f, 0f, w, h, layer)
}
