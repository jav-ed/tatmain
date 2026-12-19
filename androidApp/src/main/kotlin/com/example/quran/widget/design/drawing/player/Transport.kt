package com.example.quran.widget.design.drawing.player

import android.graphics.*
import com.example.quran.widget.appearance.Treatment
import com.example.quran.widget.design.drawing.Page
import com.example.quran.widget.player.Command
import com.example.quran.widget.player.Control
import com.example.quran.widget.player.PlayerCard
import kotlin.math.min

/** The drawing and the launcher's hit regions share the same centres. */
internal class Transport(private val page: Page, private val card: PlayerCard) {
    val controls = mutableListOf<Control>()
    private val brush = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
    private val halo = page.look.treatment == Treatment.Halo

    fun play(x: Float, y: Float, radius: Float, gap: Float? = null) = with(page) {
        val action = card.action ?: return@with
        val fill = if (halo) gold else ink
        val symbol = inks.ground
        if (gap != null && (card.previous || card.next)) {
            skip(x-gap,y,false,card.previous)
            skip(x+gap,y,true,card.next)
        }
        controls += Control(action,x,y,radius)
        brush.style = Paint.Style.FILL
        brush.color = fill
        if (halo) brush.shader = LinearGradient(x-radius,y-radius,x+radius,y+radius,
            intArrayOf(0xffbe843e.toInt(),0xffffe7ad.toInt(),0xffdcac5e.toInt(),0xffffdb94.toInt()),
            floatArrayOf(0f,.38f,.76f,1f),Shader.TileMode.CLAMP)
        canvas.drawCircle(x,y,radius,brush)
        brush.shader = null
        brush.color = symbol
        canvas.save()
        canvas.translate(x,y)
        canvas.scale(radius/24,radius/24)
        when (action) {
            Command.Play -> canvas.drawPath(Path().apply {
                moveTo(-6f,-8.7f)
                quadTo(-6f,-11f,-3.4f,-9.6f)
                lineTo(10.2f,-1.6f)
                quadTo(12.8f,0f,10.2f,1.6f)
                lineTo(-3.4f,9.6f)
                quadTo(-6f,11f,-6f,8.7f)
                close()
            },brush)
            Command.Pause -> {
                canvas.drawRoundRect(-8f,-9f,-2.5f,9f,1.5f,1.5f,brush)
                canvas.drawRoundRect(2.5f,-9f,8f,9f,1.5f,1.5f,brush)
            }
            Command.Cancel -> canvas.drawRoundRect(-8f,-8f,8f,8f,2f,2f,brush)
            Command.Retry -> {
                brush.style = Paint.Style.STROKE
                brush.strokeWidth = 2.2f
                canvas.drawArc(-9f,-9f,9f,9f,187f,315f,false,brush)
                canvas.drawPath(Path().apply { moveTo(-10f,-8f); lineTo(-10f,-1f); lineTo(-3f,-1f) },brush)
            }
            else -> error("A skip command cannot be the main playback control")
        }
        canvas.restore()
    }

    private fun skip(x: Float, y: Float, forward: Boolean, enabled: Boolean) = with(page) {
        if (enabled) controls += Control(if (forward) Command.Next else Command.Previous,x,y,24f)
        brush.color = ink
        brush.alpha = if (enabled) 255 else 75
        brush.style = Paint.Style.STROKE
        brush.strokeWidth = 2.05f
        brush.strokeJoin = Paint.Join.ROUND
        canvas.save()
        canvas.translate(x,y)
        if (!forward) canvas.scale(-1f,1f)
        canvas.drawPath(Path().apply {
            moveTo(8f,-8f); lineTo(8f,8f)
            moveTo(-7f,-8f); lineTo(4f,0f); lineTo(-7f,8f); close()
        },brush)
        canvas.restore()
    }

    fun ring(x: Float, y: Float, r: Float, marks: Boolean = false) = with(page) {
        if (!look.progress || !card.following || card.action == null) return@with
        val count = card.surah.ayahCount
        if (marks && count <= 140) {
            canvas.save()
            canvas.translate(x,y)
            repeat(count) { i ->
                line(0f,-r*1.14f,0f,-r*(if (i%5==0) 1.33f else 1.24f),gold,1.1f,if(i < card.ref.ayah) 250 else 90)
                canvas.rotate(360f/count)
            }
            canvas.restore()
        }
        brush.style = Paint.Style.STROKE
        brush.strokeWidth = min(3f,r*.08f)
        brush.color = gold
        brush.alpha = 70
        canvas.drawCircle(x,y,r,brush)
        brush.alpha = 255
        canvas.drawArc(x-r,y-r,x+r,y+r,-90f,360f*card.progress,false,brush)
    }

    fun lineOfProgress(x: Float, end: Float, y: Float) = with(page) {
        if (!look.progress || !card.following) return@with
        val dotX = x+(end-x)*card.progress
        line(x,y,end,y,ink,2f,70)
        line(x,y,dotX,y,gold,2.2f)
        dot(dotX,y,3.8f,gold)
    }
}
