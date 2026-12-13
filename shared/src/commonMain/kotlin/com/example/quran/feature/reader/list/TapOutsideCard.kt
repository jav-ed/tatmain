package com.example.quran.feature.reader.list

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.runtime.Composable
import com.example.quran.core.model.AyahRef

/** The key of the item of an ayah in the reader's list. */
internal fun ayahItemKey(surah: Int, ayah: Int) = "$surah:$ayah"

/**
 * Calls [onOutside] for a tap that lands in the list above or below the card of the tapped ayah [open] (feature R14), so the row in the card closes on a tap anywhere else on the page. It only watches:
 * it takes no touch from the card, the text or the buttons, and a tap on another ayah still reaches that ayah, which moves the row to its own card. A touch that moves is a scroll, which closes the row
 * itself, so only a still touch counts here.
 */
@Composable
internal fun Modifier.closeOnTapOutsideCard(open: AyahRef?, listState: LazyListState, onOutside: () -> Unit): Modifier {
    if (open == null) return this
    val slop = LocalViewConfiguration.current.touchSlop
    return pointerInput(open) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val up = waitForUpOrCancellation(PointerEventPass.Initial) ?: return@awaitEachGesture
            if ((up.position - down.position).getDistance() > slop) return@awaitEachGesture
            val card = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == ayahItemKey(open.surah, open.ayah) }
            // The card is the whole item of the ayah; an item that is not on screen cannot be tapped, so any tap is outside it.
            val inside = card != null && up.position.y >= card.offset && up.position.y <= card.offset + card.size
            if (!inside) onOutside()
        }
    }
}
