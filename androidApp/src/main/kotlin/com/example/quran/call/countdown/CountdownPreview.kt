package com.example.quran.call.countdown

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.quran.R
import com.example.quran.QuranApplication
import com.example.quran.core.design.scene.SkyNow
import com.example.quran.core.language.words.PrayerCallCountdownText
import com.example.quran.core.scene.painted.readyPlaces
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.scene.ScenePicture
import com.example.quran.widget.design.drawing.widgetPreview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
internal fun CountdownPreview(window: PrayerWindow, style: CountdownStyle, sky: SkyNow, enabled: Boolean) {
    val context = LocalContext.current
    val installed = readyPlaces().has(ScenePicture.Dusk)
    val scene by produceState<ImageBitmap?>(null, installed) {
        val app = context.applicationContext as QuranApplication
        value = withContext(Dispatchers.IO) {
            if (installed) checkNotNull(app.widgetDrawing.paintings.still(ScenePicture.Dusk, sky, 1024, 480)) {
                "The installed Dusk picture is unavailable for the countdown preview"
            }.asImageBitmap() else context.widgetPreview(ScenePicture.Dusk).asImageBitmap()
        }
    }
    val tint = Color(style.tint)
    val type = QuranTheme.typography
    val now by produceState(System.currentTimeMillis() / 1000, window, enabled) {
        value = System.currentTimeMillis() / 1000
        while (enabled && value < window.end) {
            delay(if (value < window.start) (window.start - value) * 1000 else 1000)
            value = System.currentTimeMillis() / 1000
        }
    }
    val active = enabled && window.active(now)
    val left = if (active) (window.end - now).toInt() else window.duration * 2 / 3
    val shown = when {
        style == CountdownStyle.PrayerTime -> window.time
        style == CountdownStyle.Progress && left > 60 -> PrayerCallCountdownText.minutes((left+59)/60)
        else -> (left / 60).toString().padStart(2, '0') + ":" + (left % 60).toString().padStart(2, '0')
    }
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Color(0xff072529))) {
        scene?.let { Image(it, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop) }
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color(0xc3071c20),Color.Transparent,Color(0x7008151a)))))
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(36.dp)) {
            val heading = if (active) PrayerCallCountdownText.live else PrayerCallCountdownText.previewWord
            QuranText(PrayerCallCountdownText.previewLine(heading, window.name, window.time), type.caption, color = Color.White)
            // Reserve the track height across styles so changing tabs never moves the controls.
            val track = style == CountdownStyle.Progress
            Column(Modifier.fillMaxWidth().background(Color(0xf3091519), RoundedCornerShape(28.dp))
                .padding(horizontal = 18.dp, vertical = if (track) 13.dp else 19.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Image(painterResource(R.drawable.ic_countdown), null, Modifier.size(22.dp), colorFilter = ColorFilter.tint(tint))
                    QuranText(window.name, type.body, Modifier.weight(1f), Color.White)
                    QuranText(shown, type.figure, color = tint)
                }
                if (track) {
                    Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(4.dp)).background(tint.copy(alpha = .25f))) {
                        Box(Modifier.fillMaxWidth(1f - left.toFloat()/window.duration).fillMaxHeight().background(tint))
                    }
                }
            }
        }
    }
}
