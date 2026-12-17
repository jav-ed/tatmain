package com.example.quran.feature.prayer.adhan.player.scene.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.prayer.adhan.background.PlayerBackgrounds
import com.example.quran.feature.prayer.adhan.player.Dusk
import kotlin.math.sin

/** Tiny ink silhouettes instead of decoding every full-size painting to open the picker. */
@Composable
internal fun PresetArt(id: String, modifier: Modifier) {
    val place = id.substringAfter(':')
    val tone = tones[place]
    val sky = Brush.verticalGradient(listOf(Dusk.sky, tone?.first ?: Dusk.sky, tone?.second ?: Dusk.lake, Dusk.lake))
    Box(modifier.background(sky), contentAlignment = Alignment.Center) {
        if (tone == null) {
            LucideIcon(if (id == PlayerBackgrounds.CUSTOM) LucideIcons.Image else LucideIcons.Moon, Dusk.gold, size = IconSize.inline)
        } else {
            LandscapeLight(id, moving = false)
            Canvas(Modifier.fillMaxSize()) { skyline(place) }
        }
    }
}

private fun DrawScope.skyline(place: String) {
    val w = size.width
    val h = size.height
    val night = Dusk.lake
    val mountain = place == "fjord" || place == "java"
    if (place != "dusk" && !mountain) drawCircle(Dusk.gold, .046f*w, Offset(.27f*w, .57f*h), .87f)
    repeat(2) { layer ->
        val ridge = Path()
        ridge.moveTo(0f,h)
        for (i in 0..32) {
            val x = i / 32f
            val peaks = if (mountain) .40f*(1-x)*(1-x) + .17f*x*x else 0f
            val y = .76f + layer*.10f - peaks - .054f*sin(8*x+layer) - .024f*sin(22*x+layer) - .011f*sin(61*x)
            ridge.lineTo(x*w, y*h)
        }
        ridge.lineTo(w,h)
        ridge.close()
        drawPath(ridge, night, alpha = if (layer == 0) .53f else .97f)
    }
    if (mountain || place == "sahel") return
    val dome = Offset(.68f*w, .70f*h)
    drawCircle(night, w*.12f, dome)
    drawRect(night, Offset(.56f*w, dome.y), Size(.24f*w, .17f*h))
    drawLine(night, Offset(dome.x, dome.y-w*.15f), dome, w*.012f)
    for (i in 0..1) {
        val x = w * (.49f + .38f*i)
        val y = h * (.52f - .09f*i)
        drawLine(night, Offset(x,y), Offset(x,h*.87f), w*.032f)
        drawLine(night, Offset(x,y-.07f*h), Offset(x,y), w*.012f)
        drawCircle(night, .028f*w, Offset(x,y+.075f*h))
    }
    repeat(6) { i -> drawCircle(Dusk.gold, w*.009f, Offset(w*(.59f+i*.036f),.73f*h), .80f) }
}

private val tones = mapOf(
    "aqsa" to (Color(0xff46355f) to Color(0xfffcab67)), "aqsa-blue" to (Color(0xff20376c) to Color(0xff9784b7)),
    "fjord" to (Color(0xff146575) to Color(0xff20466b)), "dusk" to (Color(0xff09536b) to Color(0xffca8b61)),
    "sahel" to (Color(0xff75577b) to Color(0xffdc8578)), "makkah" to (Color(0xff3d465e) to Color(0xffb79777)),
    "madinah" to (Color(0xff548eaa) to Color(0xffffd6a0)), "java" to (Color(0xff3d6370) to Color(0xff37785a)),
    "andalusia" to (Color(0xff665270) to Color(0xffdf8f61)),
)
