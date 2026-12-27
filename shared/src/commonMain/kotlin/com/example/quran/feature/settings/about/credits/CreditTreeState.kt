package com.example.quran.feature.settings.about.credits

import com.example.quran.core.language.words.SettingsAboutThanksText
import com.example.quran.core.language.words.SharedPagesText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import com.example.quran.core.audio.LocalReciterPictures
import com.example.quran.core.credits.CreditInventory
import com.example.quran.core.credits.tree.CreditTree
import com.example.quran.core.design.components.loading.LoadingBanner
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.model.translation.TranslationChoice
import com.example.quran.core.prayer.adhan.AdhanVoice
import com.example.quran.core.prayer.adhan.AdhanVoices

/**
 * The tree of the credits for one page of it, or null in the few milliseconds after launch in which the photograph credits and the adhan voices are still being read: the tree needs
 * both, and a tree built without them would leave a kind out, which is exactly what its checks stop. Every page of the tree asks for its own. It is a few hundred small records, so
 * there is no cache to keep right (the adhan catalogue is read once by [AdhanVoices.load] and kept).
 */
@Composable
fun rememberCreditTree(translations: List<TranslationChoice>): CreditTree? {
    val pictures = LocalReciterPictures.current
    val voices by produceState<List<AdhanVoice>?>(null) { value = AdhanVoices.load() }
    val read = voices
    if (!pictures.loaded || read == null) return null
    return remember(translations, pictures, read) { CreditTree.create(CreditInventory.create(translations, pictures.allCredits, read), pictures.allCredits) }
}

/** What a page of the tree shows while [rememberCreditTree] is still null: the one way the app waits (the Bismillah banner), under the title the hub has. */
@Composable
fun CreditsLoading(onBack: () -> Unit) {
    PageScaffold(title = SharedPagesText.thanks, onBack = onBack) { LoadingBanner(SettingsAboutThanksText.gathering) }
}

/** The page of every source by kind, and the row that opens it. */
val SOURCES_TITLE: String get() = SettingsAboutThanksText.sources
