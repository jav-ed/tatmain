package com.example.quran.backup.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quran.QuranApplication
import com.example.quran.R
import com.example.quran.feature.personal.backup.backupLandscape
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.scene.ScenePicture
import com.example.quran.widget.design.drawing.widgetPreview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun Folio() {
    Image(painterResource(R.drawable.backup_folio), null, Modifier.fillMaxWidth().height(154.dp), contentScale = ContentScale.Fit)
}

@Composable
private fun backdrop(scene: ScenePicture): ImageBitmap {
    val app = LocalContext.current.applicationContext as QuranApplication
    val preview = remember(scene) { app.widgetPreview(scene).asImageBitmap() }
    // Reuse the installed landscape when present. The packaged portrait is available offline from the first launch.
    return produceState(preview, scene) {
        withContext(Dispatchers.IO) {
            app.widgetDrawing.paintings.panorama(checkNotNull(scene.place))?.let { value = it.asImageBitmap() }
        }
    }.value
}

@Composable
internal fun Horizon(label: String, title: String, detail: String) {
    val type = QuranTheme.typography
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color(0xff022729))) {
        Image(backupLandscape(), null, Modifier.matchParentSize(),
            contentScale = ContentScale.Crop, alignment = Alignment.CenterEnd)
        Box(Modifier.matchParentSize().background(Brush.horizontalGradient(
            0f to Color(0xe9001f22), .45f to Color(0xa8001f22), 1f to Color.Transparent)))
        Column(Modifier.fillMaxWidth(.77f).heightIn(min = 192.dp).padding(20.dp), verticalArrangement = Arrangement.Center) {
            QuranText(label, type.caption, color = Color(0xffffd990))
            Spacer(Modifier.height(9.dp))
            QuranText(title, type.title.copy(fontSize = 34.sp, lineHeight = 38.sp), color = Color(0xfffff6e2))
            Spacer(Modifier.height(4.dp))
            QuranText(detail, type.caption, color = Color.White)
        }
    }
}

@Composable
internal fun Passage() {
    val art = backdrop(ScenePicture.Andalusia)
    val gold = QuranTheme.colors.ornamentText
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(Modifier.size(202.dp, 196.dp)) {
            val shape = remember { object : Shape {
                override fun createOutline(size: Size, layoutDirection: androidx.compose.ui.unit.LayoutDirection,
                                           density: androidx.compose.ui.unit.Density) = Outline.Generic(arch(size))
            } }
            Image(art, null, Modifier.fillMaxSize().padding(11.dp).clip(shape), contentScale = ContentScale.Crop)
            Canvas(Modifier.matchParentSize()) {
                for (offset in listOf(2.dp, 6.dp, 11.dp)) {
                    inset(offset.toPx()) {
                        val dashed = if (offset == 6.dp) PathEffect.dashPathEffect(floatArrayOf(2f, 6f)) else null
                        drawPath(arch(size), gold, style = Stroke(if (offset == 11.dp) 1.4.dp.toPx() else .65.dp.toPx(), pathEffect = dashed))
                    }
                }
                val centre = Offset(size.width / 2f, size.height * .36f)
                val disc = Path().apply { addOval(Rect(centre, 12.dp.toPx())) }
                val cut = Path().apply { addOval(Rect(centre + Offset(4.dp.toPx(), -4.dp.toPx()), 11.dp.toPx())) }
                drawPath(Path.combine(PathOperation.Difference, disc, cut), Color(0xffffe0a1))
            }
        }
    }
}

private fun arch(s: Size) = Path().apply {
    moveTo(0f, s.height)
    lineTo(0f, s.height * .44f)
    cubicTo(0f, s.height * .21f, s.width * .28f, s.height * .19f, s.width / 2, 0f)
    cubicTo(s.width * .72f, s.height * .19f, s.width, s.height * .21f, s.width, s.height * .44f)
    lineTo(s.width, s.height)
    close()
}
