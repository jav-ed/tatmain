package com.example.quran.core.credits

import com.example.quran.core.audio.PictureCredit
import com.example.quran.core.download.model.thanksWords
import com.example.quran.core.language.words.SharedActionsText
import com.example.quran.core.model.translation.TranslationChoice
import kotlinx.serialization.Serializable

/** Source metadata only. The views own layout; no Quran or translation content enters these records. */
@Serializable
data class CreditProvider(val id: String, val names: List<String>, val islamicInstitution: Boolean) {
    val thanks: String get() = thanksWords(names, islamicInstitution)
}

/**
 * Original notice words stay intact; the view may unwrap their source-file line breaks for display. What a licence asks of the reader's eye:
 * [short] is always shown, [long] sits behind a tap, so the law does not push the thanks away. [moreLabel] must differ from the others on the
 * same page, so a screen reader and a walkthrough can tell the taps apart.
 */
@Serializable
data class CreditNotice(val short: String, val long: String? = null, val moreLabel: String = SharedActionsText.readMore, val lessLabel: String = SharedActionsText.readLess)

@Serializable
data class CreditEntry(
    val id: String,
    val name: String,
    val providerId: String?,
    val facts: List<String>,
    val notice: CreditNotice? = null,
    val address: String? = null,
    val translations: List<TranslationChoice> = emptyList(),
    val picture: PictureCredit? = null,
)

@Serializable
data class CreditSection(val id: String, val title: String, val entries: List<CreditEntry>, val intro: String? = null, val address: String? = null)
