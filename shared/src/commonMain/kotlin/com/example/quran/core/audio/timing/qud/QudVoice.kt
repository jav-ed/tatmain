package com.example.quran.core.audio.timing.qud

import com.example.quran.core.model.AyahRef

/**
 * The recitation of QUD Technologies (Qur'anic Universal Audio) whose times a voice takes. [recitation] is its name in the download link. The build writes this from
 * `Code/Development/Assets/Reciters/Qud/selection.json`; QUD's data itself is never in the app, in git or on our hosting, the phone fetches it from QUD's own release (its license, section 6a:
 * Quran_Resources, `Project_Manag/Docs/External/Permissions/Granted/qud_Technologies.md`).
 *
 * [addresses] is the SHA-256 of the folder address of the recordings QUD timed (ours, or a copy measured to be the same), so times made for another recording are refused.
 * [notTaken] are the surahs whose times do not fit our file or are not whole, they keep the voice's published times. [faulty] are those of them where QUD left ayat out because the recording has a fault.
 * [heard] are ayat QUD left out that the owner heard in our recording between the ayah before and the one after (4:92 of Al-Muaiqly, 2026-12-01): the app takes them from the end of the one
 * before to the start of the one after. A missing ayah that nobody heard is never filled.
 */
data class QudVoice(val recitation: String, val addresses: String, val notTaken: Set<Int>, val faulty: Set<Int>, val heard: Set<AyahRef> = emptySet()) {
    init {
        require(Regex("[a-z0-9_]+").matches(recitation)) { "Not the name of a recitation of QUD: $recitation" }
        require(Regex("[a-f0-9]{64}").matches(addresses)) { "A recitation of QUD needs the SHA-256 of its addresses: $recitation" }
        require(notTaken.containsAll(faulty)) { "A surah with a fault cannot be taken: $recitation, ${faulty - notTaken}" }
        require(heard.none { it.surah in notTaken || it.ayah == 1 }) { "A heard ayah lies in a surah that is not taken, or has no ayah before it: $recitation, $heard" }
    }

    /** Always the newest release: QUD takes old releases down, so an address with a version in it would die. */
    val url: String get() = "https://github.com/QUD-Technologies/quranic-universal-audio/releases/latest/download/$recitation.zip"

    companion object {
        /** The credit in the words QUD's license asks for (section 8a). */
        const val CREDIT = "QUD Technologies - Qur'anic Universal Audio (https://qud.dev)"
        const val LICENSE_ADDRESS = "github.com/QUD-Technologies/quranic-universal-audio/blob/main/LICENSE"
    }
}
