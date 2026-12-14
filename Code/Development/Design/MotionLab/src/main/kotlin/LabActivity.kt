package com.javedab.motionlab

import android.animation.ValueAnimator
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.scene.stillwater.LandscapeScreen
import com.example.quran.core.design.scene.stillwater.LandscapePalette
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.rive.runtime.kotlin.core.Rive
import com.google.android.filament.utils.Utils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LabActivity : ComponentActivity() {
    private var reduceMotion by mutableStateOf(false)

    override fun onResume() {
        super.onResume()
        reduceMotion = !ValueAnimator.areAnimatorsEnabled()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val solo = intent.getStringExtra("solo")
        setContent {
            var comparing by rememberSaveable { mutableStateOf(solo == "Compare") }
            val dark = isSystemInDarkTheme()
            val state = rememberSaveableStateHolder()
            val reduced = reduceMotion
            CompositionLocalProvider(Colors provides if (dark) night else day, LocalSystemReducesMotion provides reduced) {
                if (!comparing && (solo == null || solo == "Compare")) {
                    state.SaveableStateProvider("stillwater") {
                        val colors = Colors.current
                        LandscapeScreen(LandscapePalette(colors.landscapeBase, colors.ink, colors.accent, colors.paper), "Compare") {
                            comparing = true
                        }
                    }
                } else {
                    BackHandler(enabled = comparing) { comparing = false }
                    state.SaveableStateProvider("comparison") {
                        Comparison(if (comparing) null else solo) { comparing = false }
                    }
                }
            }
        }
    }

    @Composable
    private fun Comparison(solo: String?, landscape: () -> Unit) {
        val art by produceState<Artwork?>(null) {
            if (solo == null || solo == "Rive" || solo == "RiveModern") Rive.init(applicationContext)
            if (solo == null || solo == "Filament") Utils.init()
            value = withContext(Dispatchers.Default) { loadArtwork(applicationContext) }
        }
        Box(Modifier.fillMaxSize().background(Colors.current.paper).safeDrawingPadding(),
            contentAlignment = Alignment.Center) {
            val ready = art
            if (ready == null) Label("Preparing the scenes…", 16)
            else if (solo == "RiveModern") RivePlayback(ready.rive)
            else MotionLab(ready, solo, landscape)
        }
    }
}

internal data class Palette(val paper: Color, val ink: Color, val accent: Color, val landscapeBase: Color = paper)
private val night = Palette(Color(0xFF101715), Color(0xFFF0EADB), Color(0xFFD8B673), Color(0xFF091822))
private val day = Palette(Color(0xFFFBF7EE), Color(0xFF1F2420), Color(0xFF0E5C4A))
internal val Colors = staticCompositionLocalOf { day }

@Composable
internal fun Label(text: String, size: Int, color: Color = Colors.current.ink, title: Boolean = false) {
    BasicText(text, style = TextStyle(
        color = color, fontSize = size.sp,
        fontFamily = if (title) FontFamily.Serif else FontFamily.SansSerif,
        fontWeight = if (title) FontWeight.Normal else FontWeight.Medium
    ))
}

@Composable
private fun MotionLab(art: Artwork, solo: String?, landscapeScreen: () -> Unit) {
    val time = rememberSaveable { mutableFloatStateOf(0f) }
    var running by rememberSaveable { mutableStateOf(ValueAnimator.areAnimatorsEnabled()) }
    var yaw by rememberSaveable { mutableFloatStateOf(0f) }
    var selected by rememberSaveable { mutableStateOf(Player.Compose) }
    LaunchedEffect(running) {
        if (running) {
            val initial = time.floatValue
            val start = withFrameNanos { it }
            while (true) withFrameNanos {
                if (running) time.floatValue = ((initial + (it - start) / 6_000_000_000.0) % 1).toFloat()
            }
        }
    }
    val palette = Colors.current
    val landscape = Modifier.fillMaxWidth().aspectRatio(900f / 504f).clip(RoundedCornerShape(18.dp))
    val model = Modifier.fillMaxWidth().aspectRatio(1.74f).clip(RoundedCornerShape(18.dp))
    // The device probe renders one scene at the same size, with no other animated views.
    if (solo != null) {
        if (solo == "Filament") Journal(art, time, yaw, model)
        else Dawn(Player.valueOf(solo), art, time, landscape)
        return
    }
    Column(
        Modifier.widthIn(max = 590.dp).fillMaxHeight().verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            Label("Dawn", 30, title = true)
            Box(Modifier.heightIn(min=48.dp).clickable(role=Role.Button, onClick=landscapeScreen),
                contentAlignment=Alignment.Center) { Label("Stillwater", 15, palette.accent) }
        }
        Box(landscape.semantics { contentDescription = "Sunrise over a lake in $selected" }) {
            Dawn(selected, art, time, Modifier.fillMaxSize())
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (player in Player.entries) {
                val active = player == selected
                val shape = RoundedCornerShape(12.dp)
                Column(Modifier.weight(1f).clip(shape)
                    .then(if (active) Modifier.border(2.dp, palette.accent, shape)
                          else Modifier.background(palette.ink.copy(alpha = .06f))),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Dawn(player, art, time, Modifier.fillMaxWidth().aspectRatio(900f / 504f)
                                .clip(RoundedCornerShape(8.dp)))
                            Spacer(Modifier.height(6.dp))
                            Label(player.name, 13, if (active) palette.accent else palette.ink)
                            Spacer(Modifier.height(4.dp))
                        }
                        Box(Modifier.matchParentSize().selectable(active, role = Role.Tab) { selected = player }
                            .semantics { contentDescription = "Enlarge ${player.name}" })
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            Label("The journal", 23, title = true)
            Label("Blender + Filament", 13, palette.accent)
        }
        Box(model) {
            Journal(art, time, yaw, Modifier.fillMaxSize())
            Box(Modifier.matchParentSize().semantics {
                contentDescription = "Rotate the journal"
                progressBarRangeInfo = ProgressBarRangeInfo(yaw, -3.14f..3.14f)
                setProgress { yaw = it.coerceIn(-3.14f,3.14f); true }
            }.pointerInput(Unit) {
                detectHorizontalDragGestures { change, dx ->
                    change.consume()
                    yaw = (yaw + dx / size.width * 4f).coerceIn(-3.14f, 3.14f)
                }
            })
            Box(Modifier.align(Alignment.BottomStart).padding(12.dp)) {
                Label("Drag to rotate", 12, Color.White)
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(86.dp,48.dp).clip(CircleShape).background(palette.accent)
                .clickable(role = Role.Button) { running = !running }, contentAlignment = Alignment.Center) {
                Label(if (running) "Pause" else "Play", 15, palette.paper)
            }
            Timeline(time, Modifier.weight(1f)) {
                running = false
                time.floatValue = it.coerceIn(0f,1f)
            }
            Box(Modifier.height(48.dp).widthIn(min = 48.dp).clickable(role = Role.Button) {
                yaw = 0f
                time.floatValue = 0f
                running = false
            }, contentAlignment = Alignment.Center) { Label("Reset", 14, palette.accent) }
        }
    }
}

@Composable
private fun Timeline(time: State<Float>, modifier: Modifier, seek: (Float) -> Unit) {
    val accent = Colors.current.accent
    Canvas(modifier.height(48.dp).semantics {
        contentDescription = "All scenes, six seconds"
        progressBarRangeInfo = ProgressBarRangeInfo(time.value, 0f..1f)
        setProgress { seek(it); true }
    }.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown()
            val inset = 9.dp.toPx()
            fun move(x: Float) = seek((x - inset) / (size.width - 2 * inset))
            move(down.position.x)
            down.consume()
            horizontalDrag(down.id) { move(it.position.x); it.consume() }
        }
    }) {
        val margin = 9.dp.toPx()
        val start = Offset(margin, center.y)
        val end = Offset(size.width - margin, center.y)
        val thumb = Offset(margin + (end.x - margin) * time.value, center.y)
        drawLine(accent.copy(alpha = .28f), start, end, 4.dp.toPx(), StrokeCap.Round)
        drawLine(accent, start, thumb, 4.dp.toPx(), StrokeCap.Round)
        drawCircle(accent, margin, thumb)
    }
}
