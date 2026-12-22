package com.example.quran.core.design.scene.choice.gallery

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.scene.SkyNow
import com.example.quran.core.design.scene.choice.PicturePreview
import com.example.quran.core.design.scene.web.Dusk
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.actionWord
import com.example.quran.core.download.model.PackState
import com.example.quran.core.scene.Scene
import com.example.quran.core.scene.SceneLight
import com.example.quran.core.scene.SceneMovement
import com.example.quran.core.scene.ScenePicture
import com.example.quran.resources.Res
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.decodeToImageBitmap

private val CORNER = 12.dp

@Composable
internal fun BackgroundTile(
    picture: ScenePicture, selection: BackgroundSelection, sky: SkyNow, modifier: Modifier,
    ratio: Float, dark: Boolean = false,
) {
    val colors = QuranTheme.colors
    val text = if (dark) Dusk.ink else colors.text
    val accent = if (dark) Dusk.gold else colors.ornament
    val caption = QuranTheme.typography.caption
    val current = selection.selected == picture
    val status = selection.status(picture)
    val state = selection.states[picture.packId]
    val action = state?.actionWord()
    val retry = state == null && selection.center?.backgrounds?.problem?.collectAsState()?.value != null
    val enabled = status == null || action != null || retry
    Column(
        modifier.clickable(enabled, onClickLabel = action, role = if (status == null) Role.RadioButton else Role.Button) {
            selection.tap(picture)
        }.semantics(mergeDescendants = true) { selected = current },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        val shape = RoundedCornerShape(CORNER)
        Box(Modifier.fillMaxWidth().aspectRatio(ratio).clip(shape).background(colors.background)) {
            Thumbnail(picture, sky)
            Box(Modifier.matchParentSize().border(if (current) 2.dp else 1.dp, if (current) accent else colors.divider, shape))
            if (current || status != null) {
                val symbol = when {
                    status == null -> LucideIcons.Check
                    state is PackState.Working || state == PackState.Waiting || state == PackState.WaitingForWifi -> LucideIcons.PauseFilled
                    state is PackState.Failed -> LucideIcons.CircleAlert
                    else -> LucideIcons.Download
                }
                Box(Modifier.align(Alignment.TopEnd).padding(Spacing.xs).size(24.dp)
                    .background(if (status == null) accent else Dusk.lake, CircleShape), contentAlignment = Alignment.Center) {
                    LucideIcon(symbol, if (status == null) colors.background else Dusk.ink, size = IconSize.small)
                }
            }
        }
        QuranText(picture.label, caption.copy(fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal),
            color = text, textAlign = TextAlign.Center)
        if (status != null) QuranText(status, caption, color = if (dark) Dusk.quiet else colors.textSecondary, textAlign = TextAlign.Center)
    }
}

// Scrolling through all 23 pictures must never decode a shelf of full-size paintings.
// The three built-in backgrounds already have their own still renderer.
@Composable
private fun Thumbnail(picture: ScenePicture, sky: SkyNow) {
    val pack = picture.packId
    if (pack == null) {
        PicturePreview(Scene(picture, SceneLight.SunAndMoon, SceneMovement.None), sky, Modifier.fillMaxSize(), CORNER)
        return
    }
    PackPreview(pack)
}

/** The small picture of a background that comes as a download, from the app itself, so a card shows it before it is on the phone. */
@Composable
internal fun PackPreview(pack: String) {
    val image by key(pack) {
        produceState<ImageBitmap?>(null) {
            val path = "files/background_previews/${pack.substringAfter(':')}.webp"
            value = withContext(Dispatchers.Default) { Res.readBytes(path).decodeToImageBitmap() }
        }
    }
    image?.let { Image(it, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
}
