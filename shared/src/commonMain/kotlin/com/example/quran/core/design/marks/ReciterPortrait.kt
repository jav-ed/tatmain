package com.example.quran.core.design.marks

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import com.example.quran.core.audio.PictureCredit
import com.example.quran.core.audio.Reciter
import com.example.quran.core.audio.Reciters
import com.example.quran.core.audio.LocalReciterPictures
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.theme.QuranTheme

/**
 * The face of a reciter in the lists and on the reciter's page, a square [side] wide. A reviewed photograph is shown in a rounded square.
 * Every other reciter has a mark. Portrait sources and grants are recorded in Quran_Assets: Project_Manag/Docs/Categories/Reciter_Pictures/rules_And_Pipeline.md.
 * A reciter is a person, so the mark is never a building or a face but something from the world of the Quran: the Quran on its stand, the Kaaba, the moon,
 * Islamic geometry or a plant (see [MarkKind]), and none of them claims anything about who the reciter is or how a person looks.
 * [onDeep] is for the deep card of a page: the ring of a picture and the parts of a mark take the gold of the card and mix into the card's own color, not into the paper.
 * [round] is for the player bar: the same in a circle.
 */
@Composable
fun ReciterPortrait(reciter: Reciter, side: Dp, modifier: Modifier = Modifier, onDeep: Boolean = false, round: Boolean = false) {
    val credit = LocalReciterPictures.current.credits[reciter.id]
    val bitmap = credit?.let { rememberPortraitBitmap(it) }
    val photograph = credit != null && (!credit.optional || bitmap != null)
    when {
        photograph -> PictureOf(bitmap, side, modifier, onDeep, if (round) CircleShape else RoundedCornerShape(side * PICTURE_CORNER_OF_SIDE))
        // In a circle a mark is a medallion: it stands on a disc of the card's color, a little smaller than the disc.
        round -> Box(modifier.size(side).clip(CircleShape).background(QuranTheme.colors.surface), contentAlignment = Alignment.Center) { MarkOf(reciter, side * MARK_IN_DISC, Modifier, onDeep = false) }
        else -> MarkOf(reciter, side, modifier, onDeep)
    }
}

/**
 * One named photograph in the shape of the faces, or the quiet square of that shape where the photograph is not on this phone (a gallery photograph that was never downloaded), with a small
 * picture icon in it so that an empty square reads as "a photograph, not here" and not as a broken image.
 */
@Composable
fun PhotographFace(credit: PictureCredit, side: Dp, modifier: Modifier = Modifier) {
    val bitmap = rememberPortraitBitmap(credit)
    Box(modifier, contentAlignment = Alignment.Center) {
        PictureOf(bitmap, side, Modifier, onDeep = false)
        if (bitmap == null) LucideIcon(LucideIcons.Image, QuranTheme.colors.ornament, size = side * ABSENT_ICON_OF_SIDE)
    }
}

@Composable
private fun PictureOf(bitmap: ImageBitmap?, side: Dp, modifier: Modifier, onDeep: Boolean, shape: Shape = RoundedCornerShape(side * PICTURE_CORNER_OF_SIDE)) {
    val colors = QuranTheme.colors
    // The picture is a few tens of kilobytes. Until it is decoded the place is held by a quiet square of the same shape, so nothing moves when it arrives.
    val ring = (if (onDeep) colors.heroOrnament else colors.ornament).copy(alpha = RING_ALPHA)
    Box(modifier.size(side).clip(shape).background(if (onDeep) colors.heroDeep else colors.surface).border(RING_WIDTH, ring, shape)) {
        bitmap?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
    }
}

@Composable
private fun MarkOf(reciter: Reciter, side: Dp, modifier: Modifier, onDeep: Boolean) {
    val colors = QuranTheme.colors
    val mark = remember(reciter) { markOf(markKindOf(reciter)) }
    // The parts are mixed into what is behind them: the paper, or on a deep card the middle of the card's gradient.
    val behind = if (onDeep) lerp(colors.hero, colors.heroDeep, MIDDLE_OF_CARD) else colors.background
    val ornament = if (onDeep) colors.heroOrnament else colors.ornament
    MarkCanvas(mark, side, behind, ornament, modifier)
}

private const val PICTURE_CORNER_OF_SIDE = 0.2f
private const val ABSENT_ICON_OF_SIDE = 0.45f
private const val MIDDLE_OF_CARD = 0.5f
private val RING_WIDTH = 1.dp
private const val MARK_IN_DISC = 0.8f
private const val RING_ALPHA = 0.55f

/**
 * Which mark a reciter has: the place in [Reciters.all] decides, so neighbours in a list never share a mark until the marks run out and begin again, and a
 * reciter added at the end of the list changes none of the others. A reciter that is not in the list is broken data, so this stops.
 */
internal fun markKindOf(reciter: Reciter): MarkKind {
    val place = Reciters.all.indexOf(reciter)
    require(place >= 0) { "${reciter.name} is not in Reciters.all, so it has no place to take a mark from" }
    return MarkKind.entries[place % MarkKind.entries.size]
}
