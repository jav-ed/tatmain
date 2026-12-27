package com.example.quran.feature.reader.offer

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.example.quran.core.design.components.controls.buttons.PrimaryButton
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.language.words.ReaderPageText
import com.example.quran.core.model.translation.TranslationChoice
import com.example.quran.feature.reader.sheets.FootCard
import com.example.quran.feature.reader.sheets.FootCardWords
import kotlinx.coroutines.delay

/** The one offer of a translation in the language of the phone. [onSeen] is told once the card stood long enough to be read; [onTake] reads with it and [onClose] leaves things as they are. */
class TranslationOffer(val choice: TranslationChoice, val onSeen: () -> Unit, val onTake: () -> Unit, val onClose: () -> Unit)

@Composable
internal fun TranslationOfferCard(offer: TranslationOffer?, visible: Boolean, modifier: Modifier = Modifier) {
    // The card keeps its last words while it slides away.
    val last = remember { arrayOfNulls<TranslationOffer>(1) }
    if (offer != null) last[0] = offer
    val shown = visible && offer != null
    LaunchedEffect(shown, offer?.choice?.id) {
        if (shown) {
            delay(SEEN_MILLIS)
            checkNotNull(offer).onSeen()
        }
    }
    FootCard(shown, modifier) {
        val now = last[0] ?: return@FootCard
        FootCardWords(LucideIcons.Languages, ReaderPageText.alsoInLanguage(now.choice.languageName), listOf(now.choice.name, ReaderPageText.alsoInLanguageLine), now.onClose)
        PrimaryButton(ReaderPageText.readInLanguage(now.choice.languageName), now.onTake, Modifier.fillMaxWidth().padding(top = Spacing.m))
    }
}

private const val SEEN_MILLIS = 2_000L
