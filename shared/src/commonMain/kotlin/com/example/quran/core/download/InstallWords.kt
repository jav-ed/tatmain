package com.example.quran.core.download

import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.addresses
import com.example.quran.core.download.model.deliveryNote
import com.example.quran.core.download.model.joinedWithAnd
import com.example.quran.core.download.model.InstallProgress
import com.example.quran.core.download.model.PackState
import com.example.quran.core.download.transfer.DownloadFailure

/** What the test server's "no" means for a tester: nothing was changed and the way on is the Test access row of the Downloads page. */
const val TEST_PASSWORD_WORDS = "The test server asks for its password, so nothing was changed. Add or check it under Test access in Downloads, then try again."

private const val UNAUTHORIZED = 401

const val WIFI_VPN_WORDS = "Wi-Fi-only downloads wait while a VPN is active. Turn Wi-Fi only off in Downloads to use your current connection."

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
    total < MEGA -> "${roundedKilo(done)} of ${formatBytes(total)}"
    total < GIGA -> "${tenths(done, MEGA)} of ${formatBytes(total)}"
    else -> "${tenths(done, GIGA)} of ${formatBytes(total)}"
}

private fun roundedKilo(bytes: Long): Long = (bytes + KILO / 2) / KILO

// 1.2 and not 1.23: rounded to one place with integers only, so every platform prints the same.
private fun tenths(bytes: Long, unit: Long): String {
    val rounded = (bytes * 10 + unit / 2) / unit
    return "${rounded / 10}.${rounded % 10}"
}

private const val KILO = 1_000L
private const val MEGA = 1_000_000L
private const val GIGA = 1_000_000_000L

/** The ask before the download: whose work it is and where it comes from. The size stands at the foot of the sheet beside the action, and is said only there (2026-12-11). */
fun DownloadPack.askWords(): String = "From $namedSources" + (by?.let { ", made by $it" } ?: "") + "." + deliveryNote

/**
 * The ask before the packs the reader picked in a list of one kind: how many and whose work they are (their size stands at the foot of the sheet). The maker of each is named in the row, so the ask names the providers only.
 * The one thing the sheet of a single pack adds, a "Delivered from" line when the files come from another address than the provider's own, is said here too.
 */
fun List<DownloadPack>.askWords(): String {
    val providers = flatMap { listOfNotNull(it.provider, it.alsoFrom) }.distinct()
    val named = providers.map { "${it.displayName} (${it.address})" }.joinedWithAnd()
    val delivery = if (addresses() == providers.map { it.address }.joinedWithAnd()) "" else " Delivered from ${addresses()}."
    return "${countWords()} from $named.$delivery"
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
fun AssetKind.countWords(count: Int): String {
    val (one, many) = when (this) {
        AssetKind.Translation -> "translation" to "translations"
        AssetKind.Font -> "font" to "fonts"
        AssetKind.Adhan -> "voice" to "voices"
        AssetKind.Picture -> "photograph" to "photographs"
        AssetKind.Background -> "background" to "backgrounds"
        AssetKind.Drawing -> "drawing" to "drawings"
        AssetKind.Recitation -> error("Recitations are picked on the page of their reciter, not in a list of a kind")
        AssetKind.QuranText -> "text" to "texts"
    }
    return if (count == 1) "1 $one" else "$count $many"
}

/** Whose work it is and where it comes from, "Tanzil (tanzil.net)": the ask names the provider before anything is taken, not only an address. */
private val DownloadPack.namedSources: String
    get() = listOfNotNull(provider, alsoFrom).distinct().map { "${it.displayName} (${it.address})" }.joinedWithAnd()

/** What the flow says while the pack is on its way. */
fun InstallProgress.words(pack: DownloadPack): String = when (this) {
    InstallProgress.Starting -> "Getting ready"
    is InstallProgress.TryingAgain -> "The server did not answer. ${retry.words}"
    is InstallProgress.Fetching -> if (pack.kind == AssetKind.Font) "Downloading your font" else "Downloading from ${pack.addresses}"
    is InstallProgress.Checking -> if (pack.kind == AssetKind.Font) "Preparing your font" else "Checking that every byte is exactly as ${pack.provider.displayName} published it"
    is InstallProgress.Processing -> words
    InstallProgress.Placing -> "Putting it in place"
}

/** The same step in a few words, for the line of a row in a list where the long form does not fit. */
fun InstallProgress.shortWords(): String = when (this) {
    InstallProgress.Starting -> "Getting ready"
    is InstallProgress.TryingAgain -> retry.words
    is InstallProgress.Fetching -> "Downloading · ${formatProgress(done, total)}"
    is InstallProgress.Checking -> "Checking every byte"
    is InstallProgress.Processing -> "Making it ready · step $step of $steps"
    InstallProgress.Placing -> "Putting it in place"
}

/** The second line under the step: the numbers, when there are any. */
fun InstallProgress.numbers(): String? = when (this) {
    is InstallProgress.Fetching -> formatProgress(done, total)
    is InstallProgress.Processing -> "Step $step of $steps"
    else -> null
}

/** What a finished install says. */
const val INSTALLED_WORDS = "Alhamdulillah, it is installed."

/** What a stopped install says, with the kept size when there is one. */
fun PackState.Paused.words(): String = if (keptBytes > 0) "Paused, ${formatBytes(keptBytes)} kept" else "Waiting to continue"

/**
 * What a failure says. Nothing here cheers: the fact, what is still true, and a du'a for ease by Ar-Rahman where the reader is
 * disappointed. The instruction stays plain and comes last.
 */
fun DownloadFailure.words(pack: DownloadPack): String = if (pack.kind == AssetKind.Font) fontWords() else when (this) {
    is DownloadFailure.NoConnection -> "No connection, so nothing was changed. May Ar-Rahman make it easy for you. Try again when you are online."
    is DownloadFailure.TimedOut -> "${pack.provider.displayName} did not answer in time, so nothing was changed. May Ar-Rahman make it easy for you. Try again in a moment."
    // Only a test build meets this: the hosted files are behind the testing-phase password (Test access in Downloads).
    is DownloadFailure.ServerSaid -> if (code == UNAUTHORIZED) TEST_PASSWORD_WORDS else
        "${pack.provider.displayName} could not give the file just now (answer $code), so nothing was changed. May Ar-Rahman make it easy for you. Try again later."
    is DownloadFailure.NoRoom -> "There is not enough room on the phone: ${formatBytes(neededBytes)} are needed. Nothing was started. May Ar-Rahman make it easy for you."
    // A text we hold only by its size has no verified copy to differ from: what arrived failed the checks of its own shape. It says "could not be used", never a word about the Quran itself.
    is DownloadFailure.ChangedAtSource -> if (pack.files.any { it.sizeIsHint })
        "The files from ${pack.provider.displayName} could not be used, so nothing was added and the app is as it was. May Ar-Rahman make it easy for you. Try again later."
    else "This file did not match the verified copy from ${pack.provider.displayName}, so the app cannot use it. Try again later."
    is DownloadFailure.Other -> "Something went wrong and nothing was changed. May Ar-Rahman make it easy for you. Try again."
}

private fun DownloadFailure.fontWords(): String = when (this) {
    is DownloadFailure.NoConnection -> "No connection right now. Your font choice is unchanged. Try again when you are online."
    is DownloadFailure.ServerSaid -> if (code == UNAUTHORIZED) TEST_PASSWORD_WORDS else "The font could not be downloaded just now. Your choice is unchanged. Try again in a moment."
    is DownloadFailure.TimedOut -> "The font could not be downloaded just now. Your choice is unchanged. Try again in a moment."
    is DownloadFailure.NoRoom -> "There is not enough space for this font. ${formatBytes(neededBytes)} is needed. Free some space, then try again."
    is DownloadFailure.ChangedAtSource -> "The font download could not be verified. It has not been installed. Please try again."
    is DownloadFailure.Other -> "The font could not be saved. Your choice is unchanged. Please try again."
}

/**
 * The line under a pack in a list that is grouped by [DownloadPack.detail] (the language of a translation): what it is when it is not here yet, where it stands when it is on its way or here.
 * The group says the language, so the line does not say it again, and the maker is left out when the title is already the maker's name ("Sherif Ahmeti" under "Sherif Ahmeti").
 */
fun DownloadPack.rowWords(state: PackState, builtIn: Boolean): String = when (state) {
    PackState.NotYet -> listOfNotNull(formatBytes(bytes), by?.takeIf { it != title }).joinToString(" · ")
    PackState.Waiting -> "Waiting for its turn"
    PackState.WaitingForWifi -> "Waiting for Wi-Fi"
    is PackState.Working -> state.progress.shortWords()
    is PackState.Paused -> state.words()
    PackState.Ready -> if (builtIn) "Part of the app" else "On this phone · ${formatBytes(bytes)}"
    is PackState.Failed -> if ((state.failure as? DownloadFailure.ServerSaid)?.code == UNAUTHORIZED) "Needs the test password" else "Did not work, nothing was changed"
}

/** The one word of the action on the right of a row, or null when a tap on the row is the way on (a pack that is here is looked at, not acted on). */
fun PackState.actionWord(): String? = when (this) {
    PackState.NotYet -> "Get"
    PackState.Waiting, PackState.WaitingForWifi, is PackState.Working -> "Pause"
    is PackState.Paused -> "Continue"
    PackState.Ready -> null
    is PackState.Failed -> "Try again"
}
