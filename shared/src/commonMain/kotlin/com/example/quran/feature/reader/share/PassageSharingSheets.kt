package com.example.quran.feature.reader.share

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.example.quran.core.app.AppState
import com.example.quran.core.design.components.sheets.SheetHost
import com.example.quran.core.design.components.rows.places.placeWords
import com.example.quran.core.model.Quran
import com.example.quran.feature.reader.actions.passageText

/**
 * The two sheets that send a passage out, over whatever screen hosts them: the choice between the text and a picture of the passage ([PassageShareSheet]) and the card of the picture with its looks
 * ([ShareCardSheet]). The reader and the page of a dua host them both, so a passage goes out the same way from either, with the same words, the same credits and the same limits. [shareImage] hands a picture
 * to the system's share sheet; where there is none there is no card and nothing is drawn here, and a screen sends the text at once with [shareText] (null where even that has no way). [onShared] runs when a text or
 * a picture has gone out.
 */
@Composable
fun BoxScope.PassageSharingSheets(
    sharing: PassageSharingState,
    state: AppState.Ready,
    quran: Quran,
    shareText: ((text: String) -> Unit)?,
    shareImage: ImageSharer?,
    onShared: () -> Unit,
) {
    if (shareImage == null) return
    SheetHost(visible = sharing.shareOpen, onDismiss = { sharing.shareOpen = false }) {
        val passage = sharing.sharePassage
        PassageShareSheet(
            place = placeWords(quran.metadata.surah(passage.surah), passage),
            onText = shareText?.let { share -> {
                share(passageText(state, quran, passage))
                sharing.shareOpen = false
                onShared()
            } },
            onImage = {
                sharing.openCard(passage)
                sharing.shareOpen = false
            },
            onClose = { sharing.shareOpen = false },
        )
    }
    SheetHost(visible = sharing.cardOpen, onDismiss = { sharing.cardOpen = false }) {
        val passage = sharing.cardPassage
        val content = remember(quran, state.translation, state.settings.arabicFont, passage) { passageCardContent(state, quran, passage) }
        ShareCardSheet(
            surah = quran.metadata.surah(passage.surah),
            content = content,
            // The first translation the reader reads is the one on the card, with the markup of the file kept for drawing.
            withTranslation = sharing.cardWithTranslation,
            onTranslation = { sharing.cardWithTranslation = it },
            translationLoading = state.settings.translationId != null && state.translation == null,
            look = sharing.cardLook,
            onLook = { sharing.cardLook = it },
            onShare = shareImage,
            onShareText = shareText?.let { share -> {
                share(passageText(state, quran, passage))
                onShared()
                sharing.cardOpen = false
            } },
            onShared = onShared,
            onClose = { sharing.cardOpen = false },
        )
    }
}
