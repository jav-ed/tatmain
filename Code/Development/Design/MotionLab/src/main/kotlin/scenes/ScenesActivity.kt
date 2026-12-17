package com.javedab.motionlab.scenes

import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.javedab.motionlab.scenes.gl.GlSceneView
import kotlinx.coroutines.delay

/** The three ways to draw a Tatmain_Web adhan scene on the phone, side by side in one place. */
internal enum class Way(val label: String) { Gl("GL"), WebView("WebView"), Agsl("AGSL") }

/**
 * Tatmain Scenes: the prototype of Investigation/Ui_Assets/Animation/Web_Scenes. Start a way directly with
 *   adb shell am start -n com.javedab.motionlab/.scenes.ScenesActivity --es scene Makkah --es way Gl
 * `--ez bare true` hides the controls, `--ef at 20` holds the scene's clock at 20 seconds.
 */
class ScenesActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val startScene = intent.getStringExtra("scene")?.let(WebScene::valueOf) ?: WebScene.Makkah
        val startWay = intent.getStringExtra("way")?.let(Way::valueOf) ?: Way.Gl
        // A clean frame for pictures and measurements: no chips, no counter.
        val bare = intent.getBooleanExtra("bare", false)
        // Holds the clock at one second, so the ways can be compared picture against picture.
        val held = if (intent.hasExtra("at")) intent.getFloatExtra("at", 0f) else null
        setContent {
            var scene by rememberSaveable { mutableStateOf(startScene) }
            var way by rememberSaveable { mutableStateOf(startWay) }
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                // A new key starts the chosen way afresh, so each one is measured from its own first frame.
                key(scene, way) {
                    val stats = remember { FrameStats() }
                    Scene(scene, way, stats, held)
                    if (!bare) Counter(stats)
                }
                if (!bare) Choices(scene, way, { scene = it }, { way = it })
            }
        }
    }
}

@Composable
private fun Scene(scene: WebScene, way: Way, stats: FrameStats, held: Float?) {
    when (way) {
        Way.Gl -> GlSceneView(scene, stats, held)
        Way.WebView -> WebViewScene(scene, stats, held)
        Way.Agsl -> {
            check(Build.VERSION.SDK_INT >= 33) { "AGSL needs Android 13; this phone runs API ${Build.VERSION.SDK_INT}" }
            if (scene == WebScene.Makkah) AgslScene(scene, stats, held)
            else Note("AGSL has no vertex stage. Only Makkah is translated.")
        }
    }
}

@Composable
private fun Choices(scene: WebScene, way: Way, pickScene: (WebScene) -> Unit, pickWay: (Way) -> Unit) {
    Column(Modifier.fillMaxWidth().safeDrawingPadding().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Seven scenes do not fit one line on a phone, so the row scrolls.
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (s in WebScene.entries) Chip(s.title, s == scene) { pickScene(s) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (w in Way.entries) Chip(w.label, w == way) { pickWay(w) }
        }
    }
}

// Frames per second over the last second and the cost of the last draw call on its own thread.
@Composable
private fun BoxScope.Counter(stats: FrameStats) {
    var line by remember { mutableStateOf("") }
    LaunchedEffect(stats) {
        var frames = stats.frames
        var at = SystemClock.uptimeMillis()
        while (true) {
            delay(1000)
            val now = SystemClock.uptimeMillis()
            val fps = (stats.frames - frames) * 1000f / (now - at)
            line = "%.0f fps · draw %.1f ms · %s".format(fps, stats.drawMillis, stats.lightSize)
            frames = stats.frames
            at = now
        }
    }
    BasicText(line, Modifier.align(androidx.compose.ui.Alignment.BottomCenter).safeDrawingPadding().padding(16.dp),
        style = TextStyle(color = Color.White, fontSize = 13.sp))
}

@Composable
private fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    BasicText(text, Modifier.clip(RoundedCornerShape(50)).background(if (selected) Color(0xCCF0EADB) else Color(0x66000000))
        .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
        style = TextStyle(color = if (selected) Color.Black else Color.White, fontSize = 14.sp))
}

@Composable
private fun Note(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
        BasicText(text, style = TextStyle(color = Color.White, fontSize = 15.sp))
    }
}
