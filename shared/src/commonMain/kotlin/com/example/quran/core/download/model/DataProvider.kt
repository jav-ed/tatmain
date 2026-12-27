package com.example.quran.core.download.model

import com.example.quran.core.language.words.DownloadsGiversText
import com.example.quran.core.language.words.DownloadsWordsText
import com.example.quran.core.language.words.SharedStatesText

/**
 * Someone who gave us data and is thanked for it: named in the install flow, on the credits page and in the catalog of what can be
 * downloaded. [gave] says in a few words what they gave, [address] is where it comes from and what the reader is shown as the source.
 * One list, so the flow and the credits page cannot say different things (owner, 2026-10-10).
 *
 * [islamicInstitution] decides the du'a: **the du'a is made for everyone doing Islamic work who names themselves Muslim** (owner, 2026-10-11,
 * widened 2026-12-03, very important), never for a hosting platform or any other organisation that is not one, such as GitHub or Google. Everyone else gets a plain thank you. There is
 * no default on purpose: whoever adds a provider has to answer it, and the answer is written in
 * Project_Manag/Docs/Brand/thanks_And_Dua.md. The app does not guess about one person either, so a person is thanked plainly unless the
 * owner has said otherwise.
 */
enum class DataProvider(private val displayNameWords: () -> String, val address: String, private val gaveWords: () -> String, val islamicInstitution: Boolean, val creditInApp: Boolean = true) {
    Tanzil({ "Tanzil" }, "tanzil.net", { DownloadsGiversText.tanzil }, islamicInstitution = true),
    IslamicNetwork({ "Islamic Network" }, "alquran.cloud", { DownloadsGiversText.islamicNetwork }, islamicInstitution = true),
    MP3Quran({ "MP3Quran.net" }, "mp3quran.net", { DownloadsGiversText.mp3Quran }, islamicInstitution = true),
    // The prayer times site of the Islamic Network, credited by its own name because the files come from it (Project_Manag/Docs/Azan/Adhan/adhan_Voices.md).
    AlAdhan({ "AlAdhan" }, "aladhan.com", { DownloadsGiversText.alAdhan }, islamicInstitution = true),

    // The reading of the German translation (core/audio/spoken/TranslationVoices.kt).
    IslamHouse({ "IslamHouse" }, "islamhouse.com", { DownloadsGiversText.islamHouse }, islamicInstitution = true),

    // Text with explanations (core/data/QuranEncParser.kt). It asks to be named with the version of each text, which TranslationInfo.credit and the credits page do.
    QuranEnc({ "QuranEnc.com" }, "quranenc.com", { DownloadsGiversText.quranEnc }, islamicInstitution = true),

    GoogleFonts({ "Google Fonts" }, "github.com/google/fonts", { DownloadsGiversText.googleFonts }, islamicInstitution = false, creditInApp = false),
    Commons({ "Wikimedia Commons" }, "commons.wikimedia.org", { DownloadsGiversText.commons }, islamicInstitution = false),

    // The faces of the reciters come from our own server (core/audio/faces/ReciterFaces.kt); each face names the page it was taken from. Not an institution, so no du'a.
    ReciterFaces({ DownloadsGiversText.ourServer }, "assets.tatmain.javedab.com", { DownloadsGiversText.faces }, islamicInstitution = false, creditInApp = false),
    // The pictures we make ourselves (the painted Home landscapes, core/scene/painted/PaintedLandscape.kt), served from the same server. Ours, so nobody is thanked and there is no credit line.
    OurDrawings({ DownloadsGiversText.ourServer }, "assets.tatmain.javedab.com", { DownloadsGiversText.drawings }, islamicInstitution = false, creditInApp = false),
    // An Islamic institution (Brand/thanks_And_Dua.md): the pictures of its imams that a face is taken from are thanked with the du'a.
    TwoHolyMosques({ "Presidency of Religious Affairs at the Two Holy Mosques" }, "prh.gov.sa", { DownloadsGiversText.imams }, islamicInstitution = true);

    val displayName: String get() = displayNameWords()
    val gave: String get() = gaveWords()
}

/**
 * The thanks that follows a download, in the natural voice (Project_Manag/Docs/Brand/natural_Voice.md). For an Islamic institution it is the
 * thanks and the du'a for them with Ar-Rahman. "Them", because a provider is a team or a family and the app does not guess about one person.
 * For anyone else it is a plain thank you with no du'a at all (Project_Manag/Docs/Brand/thanks_And_Dua.md). [names] are the ones thanked:
 * the provider, and for a recitation the reciter too.
 */
fun thanksWords(names: List<String>, islamicInstitution: Boolean): String {
    val who = names.joinedWithAnd()
    return if (islamicInstitution) {
        DownloadsGiversText.jazakAllah(who, DUA_FOR_THEM)
    } else {
        DownloadsGiversText.thankYou(who)
    }
}

/** The two parts of [THANKS_TO_ALL_GIVERS], which the thanks page sets in two sizes. */
val THANKS_LARGE: String get() = DownloadsGiversText.jazakAllahShort
val TO_ALL_GIVERS: String get() = DownloadsGiversText.toAll

/** The one thanks the thanks page opens with, said once for all its givers, who are Islamic institutions (core/credits/tree/Givers.kt). A screen reader hears it as one sentence. */
val THANKS_TO_ALL_GIVERS: String get() = "$THANKS_LARGE $TO_ALL_GIVERS"

val DUA_FOR_THEM: String get() = DownloadsGiversText.dua

/** Names the way we say them: "A", "A and B", "A, B and C". An empty list is broken data, so this stops. */
fun List<String>.joinedWithAnd(): String {
    require(isNotEmpty()) { "A list of names needs a name" }
    return if (size == 1) this[0] else SharedStatesText.and(dropLast(1).reduce { first, second -> SharedStatesText.comma(first, second) }, last())
}

/** The thanks to one provider: with the du'a only if it is an Islamic institution. */
fun DataProvider.thanks(): String = thanksWords(listOf(displayName), islamicInstitution)

/**
 * The thanks after a pack: the du'a follows the provider of the pack, so a pack from a provider that is not an Islamic institution never gets one.
 * A provider that only gave a few files of it ([DownloadPack.alsoFrom]) is thanked after that, by the same rule. When both are Islamic
 * institutions they are named in one thanks with one du'a: the same words twice in a row would read like a stutter (natural voice, one reaction per moment).
 */
fun DownloadPack.thanks(): String {
    val other = alsoFrom
    if (other != null && other.islamicInstitution && provider.islamicInstitution) return thanksWords(thanked + other.displayName, islamicInstitution = true)
    return thanksWords(thanked, provider.islamicInstitution) + (other?.let { " " + it.thanks() } ?: "")
}

/** The addresses the files of a pack are fetched from, for "from cdn.islamic.network": the hosts of the file addresses, which can differ from the provider's own address. */
val DownloadPack.addresses: String get() = listOf(this).addresses()

/** The addresses the packs of a list come from, each once, in the order the providers are met. */
fun List<DownloadPack>.addresses(): String =
    flatMap { pack -> pack.files.map { it.url.substringAfter("https://").substringBefore('/') } }.distinct().joinedWithAnd()

/** What a pack's source says: the provider's words, and a line for the few files that come from another one. */
fun DownloadPack.source(): String =
    provider.source(by) + (alsoFrom?.let { " " + DownloadsGiversText.fewFrom(it.address, it.displayName, it.gave) } ?: "") +
        deliveryNote

/** Authorship and delivery are separate; avoid repeating the address when they are already the same. */
val DownloadPack.deliveryNote: String
    get() = if (addresses == listOfNotNull(provider, alsoFrom).distinct().map { it.address }.joinedWithAnd()) "" else " " + DownloadsWordsText.delivered(addresses)

/** Where the data comes from, said plainly above the thanks: the address and what was given, and who made it when that is known. */
fun DataProvider.source(madeBy: String? = null): String =
    DownloadsGiversText.filesFrom(address, displayName, gave) + (madeBy?.let { " " + DownloadsGiversText.madeBy(it) } ?: "")
