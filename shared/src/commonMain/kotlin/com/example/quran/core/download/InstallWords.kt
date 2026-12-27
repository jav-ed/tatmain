package com.example.quran.core.download

import com.example.quran.core.download.model.DataProvider
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.addresses
import com.example.quran.core.download.model.deliveryNote
import com.example.quran.core.download.model.joinedWithAnd
import com.example.quran.core.download.model.InstallProgress
import com.example.quran.core.download.model.PackState
import com.example.quran.core.download.transfer.DownloadFailure
import com.example.quran.core.language.words.DownloadsWordsText
import com.example.quran.core.language.words.ReaderMistakesText
import com.example.quran.core.language.words.SharedActionsText
import com.example.quran.core.language.words.SharedCountsText
import com.example.quran.core.language.words.SharedPlacesText
import com.example.quran.core.language.words.SharedStatesText


val WIFI_VPN_WORDS: String get() = DownloadsWordsText.vpn

/*
 * What the install flow and the download lists say, in the natural voice (Project_Manag/Docs/Brand/natural_Voice.md): one reaction per moment,
 * alhamdulillah only when it is done, a failure never cheers and asks Ar-Rahman for ease, instructions stay plain. Only our own words are here,
 * never a word of the Quran. The wording is the table of Project_Manag/Docs/Investigation/Downloads/install_Experience.md.
 */

/** A size in the units a reader knows: 52 KB, 0.9 MB, 1.2 GB. Decimal units, one place after the point from a megabyte up. */
fun formatBytes(bytes: Long): String = when {
    bytes < KILO -> "$bytes B"
    roundedKilo(bytes) < KILO -> "${roundedKilo(bytes)} KB"
    bytes < GIGA - MEGA / 20 -> "${tenths(bytes, MEGA)} MB"
    else -> "${tenths(bytes, GIGA)} GB"
}

/** "0.4 of 2.5 MB": both numbers in the unit of the whole, so the unit does not jump while the bytes arrive. */
fun formatProgress(done: Long, total: Long): String = when {
    total < MEGA -> SharedPlacesText.of(roundedKilo(done), formatBytes(total))
    total < GIGA -> SharedPlacesText.of(tenths(done, MEGA), formatBytes(total))
    else -> SharedPlacesText.of(tenths(done, GIGA), formatBytes(total))
}

private fun roundedKilo(bytes: Long): Long = (bytes + KILO / 2) / KILO

// 1.2 and not 1.23: rounded to one place with integers only, so every platform prints the same. The sign between them is the one of the language.
private fun tenths(bytes: Long, unit: Long): String {
    val rounded = (bytes * 10 + unit / 2) / unit
    return "${rounded / 10}${SharedStatesText.decimal}${rounded % 10}"
}

private const val KILO = 1_000L
private const val MEGA = 1_000_000L
private const val GIGA = 1_000_000_000L

/** The ask before the download: whose work it is and where it comes from. The size stands at the foot of the sheet beside the action, and is said only there (2026-12-11). */
fun DownloadPack.askWords(): String = (by?.let { DownloadsWordsText.fromMadeBy(namedSources, it) } ?: DownloadsWordsText.from(namedSources)) + deliveryNote

/**
 * The ask before the packs the reader picked in a list of one kind: how many and whose work they are (their size stands at the foot of the sheet). The maker of each is named in the row, so the ask names the providers only.
 * The one thing the sheet of a single pack adds, a "Delivered from" line when the files come from another address than the provider's own, is said here too.
 */
fun List<DownloadPack>.askWords(): String {
    val providers = flatMap { listOfNotNull(it.provider, it.alsoFrom) }.distinct()
    val named = providers.map { "${it.displayName} (${it.address})" }.joinedWithAnd()
    val delivery = if (addresses() == providers.map { it.address }.joinedWithAnd()) "" else " " + DownloadsWordsText.delivered(addresses())
    return DownloadsWordsText.countFrom(countWords(), named) + delivery
}

/**
 * What these packs of one kind amount to, "3 voices", "5 photographs". A pack of photographs is a reciter's gallery with one or more photographs, so the photographs are counted and not the galleries:
 * three galleries of five photographs read "5 photographs" (a count of galleries under that word made the owner think only three could be had, 2026-10-30).
 */
fun List<DownloadPack>.countWords(): String {
    val kind = first().kind
    return kind.countWords(if (kind == AssetKind.Picture) sumOf { it.files.size } else size)
}

/** "1 photograph", "3 photographs": a count of one kind in the words of the lists. Recitations are counted on the page of their reciter, so there is no word for them here. */
fun AssetKind.countWords(count: Int): String = when (this) {
    AssetKind.Translation -> SharedCountsText.translations(count)
    AssetKind.Font -> SharedCountsText.fonts(count)
    AssetKind.Adhan -> SharedCountsText.voices(count)
    AssetKind.Picture -> SharedCountsText.photographs(count)
    AssetKind.Background -> SharedCountsText.backgrounds(count)
    AssetKind.SpokenTranslation -> error("Readings of a translation are picked on the page of their language, not in a list of a kind")
    AssetKind.Recitation -> error("Recitations are picked on the page of their reciter, not in a list of a kind")
    AssetKind.QuranText -> SharedCountsText.texts(count)
}

/** Whose work it is and where it comes from, "Tanzil (tanzil.net)": the ask names the provider before anything is taken, not only an address. */
private val DownloadPack.namedSources: String
    get() = listOfNotNull(provider, alsoFrom).distinct().map { "${it.displayName} (${it.address})" }.joinedWithAnd()

/** What the flow says while the pack is on its way. */
fun InstallProgress.words(pack: DownloadPack): String = when (this) {
    InstallProgress.Starting -> DownloadsWordsText.gettingReady
    is InstallProgress.TryingAgain -> DownloadsWordsText.noAnswer(retry.words)
    is InstallProgress.Fetching -> if (pack.kind == AssetKind.Font) DownloadsWordsText.yourFont else DownloadsWordsText.downloadingFrom(pack.addresses)
    is InstallProgress.Checking -> if (pack.kind == AssetKind.Font) DownloadsWordsText.preparingFont else DownloadsWordsText.checkingExactly(pack.provider.displayName)
    is InstallProgress.Processing -> words
    InstallProgress.Placing -> DownloadsWordsText.placing
}

/** The same step in a few words, for the line of a row in a list where the long form does not fit. */
fun InstallProgress.shortWords(): String = when (this) {
    InstallProgress.Starting -> DownloadsWordsText.gettingReady
    is InstallProgress.TryingAgain -> retry.words
    is InstallProgress.Fetching -> DownloadsWordsText.downloading(formatProgress(done, total))
    is InstallProgress.Checking -> DownloadsWordsText.checking
    is InstallProgress.Processing -> DownloadsWordsText.makingReady(step, steps)
    InstallProgress.Placing -> DownloadsWordsText.placing
}

/** The second line under the step: the numbers, when there are any. */
fun InstallProgress.numbers(): String? = when (this) {
    is InstallProgress.Fetching -> formatProgress(done, total)
    is InstallProgress.Processing -> DownloadsWordsText.step(step, steps)
    else -> null
}

/** What a finished install says. */
val INSTALLED_WORDS: String get() = DownloadsWordsText.installed

/** What a stopped install says, with the kept size when there is one. */
fun PackState.Paused.words(): String = if (keptBytes > 0) DownloadsWordsText.pausedKept(formatBytes(keptBytes)) else DownloadsWordsText.waitingToContinue

/**
 * What a failure says. Nothing here cheers: the fact, what is still true, and a du'a for ease by Ar-Rahman where the reader is
 * disappointed. The instruction stays plain and comes last.
 */
fun DownloadFailure.words(pack: DownloadPack): String = if (pack.kind == AssetKind.Font) fontWords() else when (this) {
    is DownloadFailure.NoConnection -> DownloadsWordsText.noConnection
    is DownloadFailure.TimedOut -> DownloadsWordsText.timedOut(pack.provider.displayName)
    is DownloadFailure.ServerSaid ->
        DownloadsWordsText.serverSaid(pack.provider.displayName, code)
    is DownloadFailure.NoRoom -> DownloadsWordsText.noRoom(formatBytes(neededBytes))
    // A text we hold only by its size has no verified copy to differ from: what arrived failed the checks of its own shape. It says "could not be used", never a word about the Quran itself.
    is DownloadFailure.ChangedAtSource -> if (pack.files.any { it.sizeIsHint })
        DownloadsWordsText.notUsable(pack.provider.displayName)
    else DownloadsWordsText.notMatching(pack.provider.displayName)
    is DownloadFailure.Other -> DownloadsWordsText.wentWrong
}

private fun DownloadFailure.fontWords(): String = when (this) {
    is DownloadFailure.NoConnection -> DownloadsWordsText.fontNoConnection
    is DownloadFailure.ServerSaid -> DownloadsWordsText.fontNotNow
    is DownloadFailure.TimedOut -> DownloadsWordsText.fontNotNow
    is DownloadFailure.NoRoom -> DownloadsWordsText.fontNoRoom(formatBytes(neededBytes))
    is DownloadFailure.ChangedAtSource -> DownloadsWordsText.fontUnverified
    is DownloadFailure.Other -> DownloadsWordsText.fontNotSaved
}

/**
 * The line under a pack in a list that is grouped by [DownloadPack.detail] (the language of a translation): what it is when it is not here yet, where it stands when it is on its way or here.
 * The group says the language, so the line does not say it again, and the maker is left out when the title is already the maker's name ("Sherif Ahmeti" under "Sherif Ahmeti").
 */
fun DownloadPack.rowWords(state: PackState, builtIn: Boolean): String = when (state) {
    PackState.NotYet -> listOfNotNull(formatBytes(bytes), by?.takeIf { it != title }, quranEncVersion()).joinToString(" · ")
    PackState.Waiting -> DownloadsWordsText.waitingTurn
    PackState.WaitingForWifi -> ReaderMistakesText.waitingWifi
    is PackState.Working -> state.progress.shortWords()
    is PackState.Paused -> state.words()
    PackState.Ready -> if (builtIn) DownloadsWordsText.partOfApp else DownloadsWordsText.onPhone(formatBytes(bytes))
    is PackState.Failed -> DownloadsWordsText.didNotWork
}

// QuranEnc asks for its name and the version, and they tell a newer copy from an older one of the same work.
private fun DownloadPack.quranEncVersion(): String? = version?.takeIf { kind == AssetKind.Translation && provider == DataProvider.QuranEnc }?.let { DownloadsWordsText.nameVersion(provider.displayName, it) }

/** The one word of the action on the right of a row, or null when a tap on the row is the way on (a pack that is here is looked at, not acted on). */
fun PackState.actionWord(): String? = when (this) {
    PackState.NotYet -> SharedActionsText.get
    PackState.Waiting, PackState.WaitingForWifi, is PackState.Working -> SharedActionsText.pause
    is PackState.Paused -> SharedActionsText.goOn
    PackState.Ready -> null
    is PackState.Failed -> SharedActionsText.tryAgain
}
