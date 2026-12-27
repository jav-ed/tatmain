package com.example.quran.feature.reader.share

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.text.style.TextDirection
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.loading.LoadingBanner
import com.example.quran.core.design.components.sheets.FootAction
import com.example.quran.core.design.components.sheets.SheetSurface
import com.example.quran.core.design.components.rows.SwitchRow
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.ReaderPageText
import com.example.quran.core.language.words.ReaderShareText
import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.core.language.words.SharedPlacesText
import com.example.quran.core.language.words.SharedTimeText
import com.example.quran.core.model.SurahInfo
import kotlinx.coroutines.launch

/**
 * The card of an ayah or passage as a picture to send (P9): the actual export layer is scaled down for the preview, followed by the existing
 * looks and optional translation. The sheet closes only after the complete image reaches the platform's sharer.
 */
@Composable
fun ShareCardSheet(
    surah: SurahInfo,
    content: CardContent,
    look: CardLook,
    onLook: (CardLook) -> Unit,
    withTranslation: Boolean,
    onTranslation: (Boolean) -> Unit,
    translationLoading: Boolean,
    onShare: ImageSharer,
    onShareText: (() -> Unit)?,
    onShared: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val scope = rememberCoroutineScope()
    val layer = rememberGraphicsLayer()
    val shown = remember(content, withTranslation) { if (withTranslation) content else content.withoutTranslation() }
    // Each set of choices must record its own frame before it can be exported; a previous layer is never reused as a substitute.
    var recorded by remember(shown, look) { mutableStateOf(false) }
    var height by remember(shown, look) { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    val tooMany = content.ayahs.size > MAX_CARD_AYAHS
    val tooTall = height > MAX_CARD_HEIGHT_PX
    val waiting = withTranslation && translationLoading
    val passage = content.passage
    fun share() {
        check(recorded && height in 1..MAX_CARD_HEIGHT_PX && !tooMany && !waiting) { "Image card $passage is not ready for export: recorded=$recorded, height=$height, ayat=${content.ayahs.size}, loading=$waiting" }
        busy = true
        scope.launch {
            try {
                val image = layer.toImageBitmap()
                check(image.width == (CARD_WIDTH_DP * CARD_DENSITY).toInt() && image.height == height) {
                    "Image card $passage exported ${image.width}x${image.height}, expected 1080x$height"
                }
                onShare(image, cardFileName(passage.surah, passage.first.ayah, passage.last.ayah))
                onShared()
                onClose()
            } finally {
                busy = false
            }
        }
    }
    // One action at the foot: the image, or the words where the image cannot hold them. Nothing is offered while the image is being written.
    val foot = when {
        busy -> null
        tooMany || tooTall -> onShareText?.let { FootAction.Ready(ReaderShareText.asText, it) }
        !recorded || waiting -> FootAction.Blocked(ReaderShareText.shareImage, ReaderShareText.drawing)
        else -> FootAction.Ready(ReaderShareText.shareImage, { share() })
    }
    SheetSurface(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.m), foot = foot) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                QuranText(ReaderShareText.asImage, typography.title)
                val ayahs = if (passage.isSingleAyah) SharedPlacesText.ayahInSentence(passage.first.ayah) else SharedPlacesText.ayatInSentence(passage.first.ayah, passage.last.ayah)
                QuranText("${surah.number}. ${surah.transliteratedName} · $ayahs", typography.caption.copy(textDirection = TextDirection.ContentOrLtr), color = colors.textSecondary)
            }
            IconSymbolButton(LucideIcons.X, SharedPagesText.close, onClose)
        }
        if (waiting && !tooMany) LoadingBanner(ReaderPageText.loadingTranslation)
        if (!tooMany && !waiting) key(shown, look) {
            CardPreview(shown, look, layer, onMeasured = { height = it }, onRecorded = { recorded = true })
        }
        if (tooMany || tooTall) {
            QuranText(ReaderShareText.tooMuch, typography.entry)
            QuranText(limitReason(shown, tooMany, onShareText != null), typography.body.copy(textDirection = TextDirection.ContentOrLtr), color = colors.textSecondary)
        }
        if (busy) {
            // Choices cannot change the recorded layer while the bitmap is being read or the PNG is being written.
            LoadingBanner(ReaderShareText.preparing)
        } else {
            if (!tooMany && !tooTall) LookChoices(look, onLook)
            // The card carries the translation the reader reads; an Arabic-only card can leave it off.
            if ((content.translation != null || translationLoading) && !tooMany) SwitchRow(ReaderShareText.withTranslation, withTranslation, onTranslation)
            if (tooMany || tooTall) TextButton(if (passage.isSingleAyah) ReaderShareText.backToAyah else ReaderShareText.smallerRange, onClose, Modifier.fillMaxWidth())
        }
    }
}

/** An oversized single ayah cannot be made smaller by choosing fewer ayat; name only available recovery actions. */
private fun limitReason(content: CardContent, tooMany: Boolean, canShareText: Boolean): String {
    val actions = buildList {
        if (!tooMany && content.translation != null) add(ReaderShareText.leaveTranslation)
        if (!content.passage.isSingleAyah) add(if (tooMany) ReaderShareText.chooseAtMost(MAX_CARD_AYAHS) else ReaderShareText.chooseFewer)
        if (canShareText) add(if (tooMany) ReaderShareText.passageAsText else ReaderShareText.orAsText)
        if (isEmpty()) add(ReaderShareText.closePreview)
    }
    val prefix = if (tooMany) "" else if (content.passage.isSingleAyah) ReaderShareText.ayahTooTall + " " else ReaderShareText.ayatTooTall + " "
    return prefix + ReaderShareText.advice(actions.reduce(SharedTimeText::or).replaceFirstChar { it.uppercase() })
}
