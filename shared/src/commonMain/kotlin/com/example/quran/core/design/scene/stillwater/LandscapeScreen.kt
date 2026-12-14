package com.example.quran.core.design.scene.stillwater

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quran.core.design.motion.*
import com.example.quran.core.design.motion.canvas.*
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.delay
import kotlin.math.*

internal data class LandscapePalette(val footer: Color, val ink: Color, val accent: Color, val onAccent: Color)

@Composable
internal fun LandscapeScreen(palette: LandscapePalette, exitLabel: String, onExit: () -> Unit) {
    var hour by rememberSaveable { mutableStateOf(Hour.Sunset) }
    var rain by rememberSaveable { mutableStateOf(false) }
    var playing by rememberSaveable { mutableStateOf(true) }
    val reduced = LocalSystemReducesMotion.current
    val moving = playing && !reduced
    val footer = palette.footer
    BoxWithConstraints(Modifier.fillMaxSize().background(footer).safeDrawingPadding()) {
        val wide = maxWidth > maxHeight && maxWidth >= 520.dp
        val controlsWidth = (maxWidth * .45f).coerceAtMost(360.dp)
        val maxControlsHeight = maxHeight * .42f
        val scene: @Composable (Modifier) -> Unit = { modifier ->
            Lake(hour, rain, moving, { hour = Hour.entries[(hour.ordinal + 1) % Hour.entries.size] },
                { rain = !rain }, exitLabel, onExit, footer, modifier)
        }
        val controls: @Composable (Modifier) -> Unit = { modifier ->
            Controls(palette, hour, { hour = it }, rain, { rain = !rain }, playing, { playing = !playing }, modifier)
        }
        if (wide) {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                scene(Modifier.weight(1f).fillMaxHeight())
                controls(Modifier.width(controlsWidth))
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                scene(Modifier.fillMaxWidth().weight(1f))
                controls(Modifier.fillMaxWidth().heightIn(max = maxControlsHeight))
            }
        }
    }
}

@Composable
private fun Lake(
    hour: Hour, rain: Boolean, moving: Boolean, changeHour: () -> Unit, toggleRain: () -> Unit,
    exitLabel: String, onExit: () -> Unit, footer: Color, modifier: Modifier,
) {
    val clock = rememberCanvasSeconds(moving)
    val light = animateFloatAsState(hour.ordinal.toFloat(), motionSpec(Motion.SKY_MILLIS / 2), label = "Light")
    val weather = animateFloatAsState(if (rain) 1f else 0f, motionSpec(Motion.SLOW_MILLIS), label = "Rain")
    val ripples = remember { WaterRipples() }
    var pan by rememberSaveable { mutableFloatStateOf(0f) }
    var stars by remember { mutableIntStateOf(0) }
    var streakStart by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(stars) {
        if (stars != 0) {
            streakStart = clock.floatValue - if (moving) 0f else 1.09f
            delay(4500)
            stars = 0
        }
    }
    val reveal = animateFloatAsState(if (stars == 0) 0f else 1f, motionSpec(Motion.DONE_MILLIS), label = "Starlight")
    fun splash(x: Float, y: Float) = ripples.add(x, y, clock.floatValue, paused = !moving)
    Box(modifier.clipToBounds()) {
        Spacer(Modifier.matchParentSize().semantics {
            contentDescription = "A mountain lake at ${hour.name.lowercase()}, ${if (rain) "raining" else "clear"}"
            customActions = listOf(
                CustomAccessibilityAction("Change light") { changeHour(); true },
                CustomAccessibilityAction("Ripple the water") { splash(.52f, .35f); true },
                CustomAccessibilityAction("Reveal stars") { stars++; true },
                CustomAccessibilityAction("Move the view") { pan = if (pan >= .5f) -.55f else .55f; true }
            )
        }.pointerInput(hour, rain, moving) {
            detectTapGestures(
                onLongPress = { if (it.y < HORIZON * size.height) stars++ },
                onTap = { p ->
                    val x = (p.x/size.width).coerceIn(0f,1f)
                    val y = (p.y/size.height).coerceIn(0f,1f)
                    val cy = when (hour) { Hour.Day -> .224f; Hour.Sunset -> .329f; Hour.Night -> .254f }
                    val center = Offset(size.width*LIGHT_X + pan * min(size.width,size.height) / 80f, size.height*cy)
                    when {
                        y >= HORIZON -> splash(x, ((y-HORIZON)/(1-HORIZON)).coerceIn(0f,1f))
                        (p-center).getDistance() <= max(36.dp.toPx(), min(size.width,size.height)*.13f) -> changeHour()
                        else -> toggleRain()
                    }
                }
            )
        }.pointerInput(Unit) {
            detectDragGestures { change, delta ->
                change.consume()
                pan = Parallax.drag(pan, delta, androidx.compose.ui.geometry.Size(size.width.toFloat(),size.height.toFloat()), .85f)
            }
        }.drawWithCache {
            val art = Stillwater(size)
            val palette by derivedStateOf { Light(light.value, weather.value) }
            val fade = Brush.verticalGradient(listOf(footer.copy(alpha=0f),footer),startY=size.height*.89f,endY=size.height)
            val shade = Brush.verticalGradient(listOf(Color(0x70081529),Color.Transparent),endY=size.height*.24f)
            onDrawBehind {
                val t = clock.floatValue
                val trail = (t - streakStart) / 1.75f
                art.paint(this,palette,t,pan,weather.value,reveal.value,ripples,trail)
                if (footer.luminance() < .5f) {
                    drawRect(fade, Offset(0f, size.height * .89f), Size(size.width, size.height * .11f))
                }
                drawRect(shade, size = Size(size.width, size.height * .24f))
            }
        })
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            BasicText(
                "Stillwater", modifier = Modifier.weight(1f).padding(end = 8.dp),
                style = TextStyle(color = Color.White, fontFamily = FontFamily.Serif, fontSize = 29.sp),
                autoSize = TextAutoSize.StepBased(12.sp, 29.sp, .5.sp), maxLines = 1
            )
            Box(Modifier.heightIn(min=48.dp).clip(CircleShape).clickable(role=Role.Button, onClick=onExit),
                contentAlignment = Alignment.Center) {
                Box(Modifier.clip(CircleShape).background(Color(0x5509172b))
                    .border(1.dp,Color.White.copy(alpha=.45f),CircleShape).padding(horizontal=16.dp,vertical=8.dp)) {
                    Label(exitLabel, 14, Color.White)
                }
            }
        }
    }
}

@Composable
private fun Label(text: String, size: Int, color: Color) {
    BasicText(text, style = TextStyle(color = color, fontSize = size.sp,
        fontWeight = FontWeight.Medium, textAlign = TextAlign.Center))
}

@Composable
private fun Controls(
    palette: LandscapePalette,
    hour: Hour, select: (Hour) -> Unit, raining: Boolean, toggleRain: () -> Unit,
    playing: Boolean, togglePlay: () -> Unit, modifier: Modifier,
) {
    val muted = palette.ink.copy(alpha=.76f)
    val reduced = LocalSystemReducesMotion.current
    Column(modifier.verticalScroll(rememberScrollState()).padding(horizontal=20.dp,vertical=10.dp),
        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Row(Modifier.selectableGroup().fillMaxWidth().background(palette.ink.copy(.09f),CircleShape).padding(4.dp)) {
            for (choice in Hour.entries) {
                val active = choice == hour
                Box(Modifier.weight(1f).heightIn(min=48.dp).clip(CircleShape)
                    .background(if (active) palette.accent else Color.Transparent)
                    .selectable(active, role=Role.RadioButton) { select(choice) }.padding(horizontal=4.dp),
                    contentAlignment=Alignment.Center) {
                    Label(choice.name, 15, if (active) palette.onAccent else palette.ink)
                }
            }
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            Box(Modifier.weight(1f).heightIn(min=48.dp).clip(CircleShape).border(1.dp,muted.copy(.36f),CircleShape)
                .clickable(role=Role.Button,onClick=toggleRain),contentAlignment=Alignment.Center) {
                Label(if (raining) "Stop rain" else "Add rain",15,palette.ink)
            }
            Box(Modifier.weight(1f).heightIn(min=48.dp).clip(CircleShape).border(1.dp,muted.copy(.36f),CircleShape)
                .clickable(enabled=!reduced,role=Role.Button,onClick=togglePlay),contentAlignment=Alignment.Center) {
                Label(if (reduced) "Motion off" else if (playing) "Pause" else "Play",15,palette.ink)
            }
        }
        val body = if (hour == Hour.Night) "moon" else "sun"
        BasicText("Tap the $body or the lake. Drag to look around.\nHold the sky to reveal stars.",
            style=TextStyle(color=muted,fontSize=13.sp,lineHeight=19.sp,textAlign=TextAlign.Center, textDirection=TextDirection.Content))
    }
}
