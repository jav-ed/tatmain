package com.example.quran.widget.design.drawing.paper

import android.graphics.*
import com.example.quran.widget.design.drawing.Page
import com.example.quran.widget.appearance.PaperStyle
import kotlin.math.min
import kotlin.random.Random

private fun Page.pen(width:Float, opacity:Int = 255) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color=gold
    strokeWidth=width
    style=Paint.Style.STROKE
    alpha=opacity
    strokeCap=Paint.Cap.ROUND
}

internal fun Page.binding(midY: Float, room: Float, flowers: Boolean) {
    val inset = if (h < 100f) 3f else 7f
    val rule=pen(.85f,188)
    val radius = min(28f, h / 2) - inset
    canvas.drawRoundRect(inset, inset, w-inset, h-inset, radius, radius, rule)
    if (h < 100f) return
    rule.strokeWidth=.4f
    canvas.drawRoundRect(10f,10f,w-10,h-10,18f,18f,rule)
    if (!flowers) return
    val factor = min(1.2f, min(room / 87f, w / 400f))
    for (i in 0..1) {
        canvas.save()
        if (i==1) canvas.scale(-1f,1f,w/2,h/2)
        // The small floral terminals borrow the rhythm of a hand-tooled binding.
        canvas.translate(8.5f,midY)
        canvas.scale(factor,factor)
        for (j in 0..1) {
            val stroke=Path().apply {
                moveTo(0f,-38f)
                cubicTo(0f,-17f,19f,-17f,19f,-8f)
                cubicTo(19f,0f,9f,-1f,10f,-7f)
                cubicTo(11f,-11f,16f,-9f,15f,-6f)
                moveTo(2f,-20f)
                cubicTo(0f,-10f,6f,-6f,6f,0f)
            }
            canvas.drawPath(stroke,pen(.86f,220))
            val leaf=Path().apply {
                moveTo(4f,-23f)
                quadTo(9f,-31f,8f,-37f)
                quadTo(15f,-30f,4f,-23f)
                moveTo(11f,-18f)
                quadTo(20f,-25f,22f,-28f)
                quadTo(21f,-19f,11f,-18f)
                moveTo(20f,-13f)
                quadTo(25f,-18f,31f,-17f)
                quadTo(25f,-11f,20f,-13f)
            }
            canvas.drawPath(leaf,pen(1f,200).apply {style=Paint.Style.FILL})
            dot(24f,-7.5f,1.3f,gold)
            dot(12.5f,-27f,.85f,gold)
            canvas.scale(1f,-1f)
        }
        canvas.drawPath(Path().apply {
            moveTo(19f,0f);quadTo(29f,3.8f,37f,0f);quadTo(29f,-3.8f,19f,0f)
        },rule)
        dot(41f,0f,1.35f,gold)
        canvas.restore()
    }
}

/** [way] is where the sun stands on the arc, from 0 to 1. Without a time to show it stays at noon, as an ornament. */
internal fun Page.dial(cx: Float, cy: Float, radius: Float, way: Float = .5f) {
    canvas.save()
    canvas.translate(cx, cy)
    canvas.scale(radius / 98f, radius / 98f)
    val tick=pen(.75f,180)
    for (k in -TICKS..TICKS) {
        canvas.save()
        canvas.rotate(TICK*k)
        val len=when {k%10==0->13f; k%5==0->8f; else->4f}
        line(0f,-94f,0f,-94f+len,gold,if (len>9) 1.15f else .68f,210)
        if(k%10==0) dot(0f,-77f,1f,gold)
        canvas.restore()
    }
    for (r in listOf(97f,97.9f,86f)) {
        canvas.drawArc(-r,-r,r,r,155f,230f,false,tick)
    }
    canvas.rotate(TICK*TICKS*(2*way-1))
    dot(0f,-86f,10f,inks.ground)
    canvas.drawCircle(0f,-86f,8.5f,tick)
    dot(0f,-86f,5.6f,gold)
    canvas.restore()
}

// Anchor the engraving to the top right. Scale it uniformly to keep the sun round.
internal fun Page.olive(width: Float, height: Float, corner: Boolean = false) {
    val night = ink == NIGHT_INK
    val factor = min(width / 190f, height / (if (corner) 108f else 149f))
    canvas.save()
    canvas.clipRect(0f,0f,w,height)
    canvas.translate(w - 400f * factor, 0f)
    canvas.scale(factor,factor)
    val green=Color.parseColor(if(night) "#bac994" else "#415b43")
    val shade=Color.parseColor(if(night) "#859e72" else "#71835c")
    val stem=Paint(Paint.ANTI_ALIAS_FLAG).apply {color=green; style=Paint.Style.STROKE; strokeWidth=1.35f}
    val random=Random(72)
    if (!corner) contours(green)
    fun leaf(x:Float,y:Float,angle:Float,length:Float,wide:Float) {
        canvas.save()
        canvas.translate(x,y)
        canvas.rotate(angle)
        canvas.scale(length,wide)
        val shape=Path().apply {
            moveTo(0f,0f)
            cubicTo(.19f,-.89f,.49f,-.76f,1f,-.39f)
            cubicTo(.73f,-.13f,.23f,.84f,0f,0f)
        }
        val fill=Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color=if(random.nextBoolean()) green else shade
            alpha=random.nextInt(175,248)
        }
        canvas.drawPath(shape,fill)
        canvas.clipPath(shape)
        val underside=Path().apply {
            moveTo(0f,0f);quadTo(.4f,-.24f,1f,-.39f);lineTo(.65f,1f);lineTo(.1f,1f);close()
        }
        fill.color=inks.ground; fill.alpha=75
        canvas.drawPath(underside,fill)
        canvas.restore()
        canvas.save()
        canvas.translate(x,y)
        canvas.rotate(angle)
        val vein=pen(.46f,180).apply { color=inks.ground;alpha=160 }
        canvas.drawPath(Path().apply{moveTo(0f,0f);quadTo(.4f*length,-.24f*wide,.94f*length,-.37f*wide)},vein)
        canvas.restore()
    }
    val twig=Path().apply {
        moveTo(416f,-18f)
        cubicTo(357f,3f,339f,74f,274f,104f)
        moveTo(365f,17f);quadTo(308f,20f,258f,61f)
        moveTo(343f,48f);quadTo(349f,85f,323f,119f)
        moveTo(383f,4f);quadTo(376f,50f,393f,86f)
    }
    canvas.drawPath(twig,stem)
    leaf(277f,102f,155f,39f,10f)
    leaf(293f,93f,190f,43f,12f)
    leaf(310f,83f,127f,49f,13f)
    leaf(314f,81f,204f,41f,11f)
    leaf(325f,69f,172f,31f,9f)
    leaf(338f,92f,132f,37f,11f)
    leaf(342f,74f,62f,44f,12f)
    leaf(350f,39f,89f,43f,10f)
    leaf(322f,27f,149f,42f,11f)
    leaf(308f,32f,201f,46f,13f)
    leaf(290f,39f,174f,52f,10f)
    leaf(269f,53f,157f,42f,12f)
    leaf(347f,19f,206f,47f,11f)
    leaf(378f,9f,114f,53f,14f)
    leaf(380f,33f,106f,56f,15f)
    leaf(383f,47f,53f,55f,12f)
    leaf(390f,77f,105f,42f,10f)
    for((x,y) in listOf(319f to 54f,331f to 48f,369f to 78f,290f to 58f)) {
        canvas.save()
        canvas.translate(x,y)
        canvas.rotate(23f)
        canvas.drawLine(0f,-2f,0f,-18f,stem)
        canvas.drawOval(-5.3f,-8.6f,5.3f,8.6f,Paint(1).apply{color=if(night) gold else ink})
        canvas.drawOval(-3f,-5.7f,-1.2f,-1f,Paint(1).apply{color=inks.ground;alpha=140})
        canvas.restore()
    }
    canvas.restore()
}

private fun Page.contours(green: Int) {
    // Closely spaced contour hatching fades into the unprinted margin.
    val hatch=pen(.58f)
    hatch.shader=LinearGradient(149f,0f,371f,0f,Color.TRANSPARENT,green,Shader.TileMode.CLAMP)
    hatch.alpha=93
    for(i in 0..33) {
        val y=i*2.35f
        val path=Path().apply {
            moveTo(140f,146f+y*.51f)
            cubicTo(212f,144f+y*.68f,231f,93f+y*1.1f,285f,111f+y*.89f)
            cubicTo(351f,132f+y*.49f,379f,56f+y*1.65f,408f,65f+y*1.5f)
        }
        canvas.drawPath(path,hatch)
    }
    val sun=pen(1f,138)
    canvas.drawCircle(227f,98f,12f,sun.apply {style=Paint.Style.FILL})
    canvas.drawCircle(227f,98f,15f,sun.apply {style=Paint.Style.STROKE;strokeWidth=.5f})
}

// Strips and empty states leave the centre clear for the full text.
/** The edge of a card that holds only the six times. A sprig or a scale would run through them, so only the binding of Bookplate stays. */
internal fun Page.paperFrame() {
    if (look.paper == PaperStyle.Bookplate) binding(h/2, h, false)
}

/** The picture of a card that holds only a few words. A strip has no room for one: cut down to its height, a sprig or a scale looks like a smudge. */
internal fun Page.paperAccent() {
    if (h < 100f) return paperFrame()
    when (look.paper) {
        PaperStyle.Olive -> olive(min(w*.42f, 120f), h*.34f, corner = true)
        PaperStyle.Bookplate -> binding(h/2, h, false)
        PaperStyle.Meridian -> {
            val length = min(w*.35f, 96f)
            for (i in -10..10) {
                val x = w/2 + length*i/20
                line(x, 0f, x, if (i%5==0) 7f else 3.5f, gold, .8f, 165)
            }
        }
        PaperStyle.Plain -> Unit
    }
}

private const val TICKS = 40
private const val TICK = 2.82f
