package com.example.quran.widget.design.drawing.player

import android.graphics.*
import com.example.quran.widget.appearance.Treatment
import com.example.quran.widget.design.drawing.Inks
import com.example.quran.widget.design.drawing.Page
import com.example.quran.widget.design.drawing.paper.olive
import com.example.quran.widget.design.drawing.paper.paperInks
import com.example.quran.widget.design.drawing.paper.paperStock
import com.example.quran.widget.appearance.PaperStyle
import kotlin.math.max
import kotlin.math.min

internal fun playerInks(design: Treatment) = when (design) {
    Treatment.Halo -> Inks(0xfffff6e5.toInt(),0xffd6e6dd.toInt(),0xfff3cb84.toInt(),0xff071f20.toInt())
    Treatment.Madinah -> Inks(Color.WHITE,0xfffff8ee.toInt(),0xffffde9f.toInt(),0xff09152d.toInt())
    Treatment.Folio -> paperInks(PaperStyle.Bookplate, false).copy(text = 0xff143d35.toInt())
    else -> error("Invalid recitation design $design")
}

internal fun Page.madinah(city: Bitmap) {
    val zoom = max(w / city.width, h / city.height)
    val x = (w-city.width*zoom)*.86f
    val y = (h-city.height*zoom)*.60f
    val brush = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    canvas.drawBitmap(city,null,RectF(x,y,x+city.width*zoom,y+city.height*zoom),brush)
    val square = w < 246f && h > 106f
    brush.shader = LinearGradient(0f,0f,w,0f,
        intArrayOf(0xf50b142e.toInt(),0xb90b142e.toInt(),if (square) 0x660b142e else 0x1a0b142e),
        floatArrayOf(0f,.45f,.79f),Shader.TileMode.CLAMP)
    canvas.drawRect(0f,0f,w,h,brush)
    brush.shader = LinearGradient(0f,0f,0f,h,
        intArrayOf(0x280a112a,0x0a0a112a,0xeb070e24.toInt()),floatArrayOf(0f,.47f,1f),Shader.TileMode.CLAMP)
    canvas.drawRect(0f,0f,w,h,brush)
}

internal fun Page.playerGround() {
    when (look.treatment) {
        Treatment.Folio -> {
            paperStock(PaperStyle.Bookplate)
            if (h >= 100f) olive(w*.35f,h*.48f,corner = true)
            else if (w >= 315f) {
                canvas.save()
                canvas.translate(-min(77f,w*.21f),-6f)
                olive(w*.18f,h*.82f,corner = true)
                canvas.restore()
            }
        }
        Treatment.Halo -> {
            val brush = Paint().apply {
                shader = RadialGradient(w*.30f,h*.28f,max(w,h)*.87f,0xff15554e.toInt(),inks.ground,Shader.TileMode.CLAMP)
            }
            canvas.drawRect(0f,0f,w,h,brush)
        }
        Treatment.Madinah -> Unit
        else -> error("Unsupported recitation face ${look.treatment}")
    }
}

internal fun Page.portrait(image: Bitmap, x: Float, y: Float, radius: Float) {
    canvas.save()
    canvas.clipPath(Path().apply { addCircle(x,y,radius,Path.Direction.CW) })
    canvas.drawBitmap(image,null,RectF(x-radius,y-radius,x+radius,y+radius),
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    canvas.restore()
    canvas.drawCircle(x,y,radius,Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (look.treatment == Treatment.Folio) 0xffceac62.toInt() else ink
        strokeWidth = 1.15f
        style = Paint.Style.STROKE
    })
}

internal fun Page.bookmark(x: Float, width: Float, height: Float) {
    val ribbon = Path().apply {
        moveTo(x-width/2,0f)
        lineTo(x-width/2,height)
        lineTo(x,height*.81f)
        lineTo(x+width/2,height)
        lineTo(x+width/2,0f)
    }
    canvas.drawPath(ribbon, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink })
    canvas.save()
    canvas.scale(.88f,.92f,x,0f)
    canvas.drawPath(ribbon, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xfff3cb84.toInt()
        style = Paint.Style.STROKE
        strokeWidth = .7f
    })
    canvas.restore()
}
