package com.example.quran.entries.dua

import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.quran.entries.ScreenWiring
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.QuranTextState
import com.example.quran.core.model.SavedPassage
import com.example.quran.feature.dua.DuaSharing
import com.example.quran.feature.reader.actions.passageText
import com.example.quran.feature.reader.share.PassageSharingSheets
import com.example.quran.feature.reader.share.PassageSharingState

/**
 * What the page of a dua knows about sending a passage out, or null where the build has nothing to send with, or the Quran is not here yet to be sent (the cards then show no Share, as the reader shows none). It
 * uses the reader's own two sheets and the state the reader keeps for them, so a passage goes out the same way from a dua as from the reader: the choice between the text and a picture, the card with its looks and the
 * credits. A build that can send a text but no picture sends the text at once, as the reader does. The state is saved with the page, so a sheet that is open stays open through a turn of the phone.
 */
@Composable
internal fun duaSharingOf(wiring: ScreenWiring): DuaSharing? {
    val sharing = rememberSaveable(saver = PassageSharingState.Saver) { PassageSharingState(CLOSED_AT) }
    val shareText = wiring.platform.shareText
    val shareImage = wiring.platform.shareImage
    if (shareText == null && shareImage == null) return null
    val state = wiring.state
    val quran = (state.text as? QuranTextState.Available)?.quran ?: return null
    return DuaSharing(
        share = { passage -> if (shareImage != null) sharing.openShare(passage) else checkNotNull(shareText)(passageText(state, quran, passage)) },
        isOpen = sharing.shareOpen || sharing.cardOpen,
        close = sharing::close,
        sheets = { PassageSharingSheets(sharing, state, quran, shareText, shareImage, onShared = {}) },
    )
}

// Where the closed sheets point until the first one opens; it is never drawn.
private val CLOSED_AT = SavedPassage(AyahRef(1, 1))
