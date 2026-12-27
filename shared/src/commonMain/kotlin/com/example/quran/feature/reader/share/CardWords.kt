package com.example.quran.feature.reader.share

import androidx.compose.ui.graphics.ImageBitmap
import com.example.quran.core.language.words.ReaderShareText
import com.example.quran.core.translations.mistakes.lineAt
import com.example.quran.core.app.AppState
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.Quran
import com.example.quran.core.model.SavedPassage

/** Hands a finished picture to the system's share sheet under a file name, or null on a platform that has none (then no card is offered). */
typealias ImageSharer = suspend (image: ImageBitmap, fileName: String) -> Unit

/** Exact imported lines in reading order. Source text is never joined, shortened or rewritten for the card. */
class CardContent(
    val place: String,
    val passage: SavedPassage,
    /** Who published the Arabic (ArabicScript.source). */
    val arabicSource: String,
    val ayahs: List<CardAyah>,
) {
    init {
        require(ayahs.size == passage.ayahCount) { "Image card $passage needs ${passage.ayahCount} imported ayat; got ${ayahs.size}" }
        ayahs.forEachIndexed { index, ayah ->
            require(ayah.ref == AyahRef(passage.surah, passage.first.ayah + index)) { "Image card $passage has an out-of-order ayah at index $index: ${ayah.ref}" }
            require(ayah.arabic.isNotBlank()) { "Image card $passage has empty imported Arabic at ${ayah.ref}" }
            require(ayah.translation?.text?.isNotBlank() != false || ayah.notice != null) { "Image card $passage has an empty translation at ${ayah.ref}" }
            require(ayah.translation?.id == ayahs.first().translation?.id && ayah.translation?.credit == ayahs.first().translation?.credit) {
                "Image card $passage must use one credited translation for every ayah"
            }
        }
    }

    val translation: CardTranslation? get() = ayahs.first().translation
    fun withoutTranslation(): CardContent = CardContent(place, passage, arabicSource, ayahs.map { it.copy(translation = null, notice = null) })
}

/** [notice] says a mistake we know of in the translation of this ayah. It stands above those words, as in the reader: whoever receives the picture has no other way to learn of it. */
data class CardAyah(val ref: AyahRef, val arabic: String, val translation: CardTranslation?, val notice: String? = null)

/** Read only from the chosen, verified sources, including the translation's display markup. */
fun passageCardContent(state: AppState.Ready, quran: Quran, passage: SavedPassage): CardContent {
    require(quran.metadata.contains(passage.first) && quran.metadata.contains(passage.last)) { "Image card passage $passage does not exist" }
    val surah = quran.metadata.surah(passage.surah)
    val script = state.settings.arabicFont.script
    val arabic = quran.arabicIn(script)
    return CardContent("${surah.transliteratedName} $passage", passage, script.source, (passage.first.ayah..passage.last.ayah).map { number ->
        val ref = AyahRef(passage.surah, number)
        CardAyah(ref, arabic.ayah(ref), state.translation?.let { CardTranslation(it.info.id, it.info.credit, it.lines.ayah(ref)) }, state.translation?.mistakes?.at(ref)?.lineAt(ref))
    })
}

// Bound both composition work and the eventual RGBA allocation (at most 1080 × 8192, about 34 MiB per bitmap).
const val MAX_CARD_AYAHS = 20
const val MAX_CARD_HEIGHT_PX = 8192

/** One translation line for the card: [id] picks its type face, [credit] is how the credit line names it (TranslationInfo.credit), [text] is the imported line. */
class CardTranslation(val id: String, val credit: String, val text: String)

/** The name of the picture file of an ayah: "tatmain-2-34.png". */
fun cardFileName(surah: Int, ayah: Int, last: Int = ayah): String {
    require(surah in 1..114 && ayah > 0 && last >= ayah) { "Invalid image-card filename reference $surah:$ayah-$last" }
    return if (ayah == last) "tatmain-$surah-$ayah.png" else "tatmain-$surah-$ayah-$last.png"
}

/** The size of the Arabic on the card in sp: a short ayah is set large, a long one smaller, so that the card stays a card and not a long strip. */
fun cardArabicSize(letters: Int): Float = when {
    letters <= 70 -> 34f
    letters <= 160 -> 28f
    letters <= 320 -> 23f
    else -> 19f
}

/** The credit lines under the card, the same as the ones of a copied text. */
fun cardCredits(arabicSource: String, translation: CardTranslation?): List<String> = buildList {
    add(ReaderShareText.arabicText(arabicSource))
    if (translation != null) add(ReaderShareText.translation(translation.credit))
}
