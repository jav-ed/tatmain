package com.example.quran.core.download

import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.InstallProgress
import com.example.quran.core.download.model.PackState
import com.example.quran.core.language.words.DownloadsReadingText
import com.example.quran.core.language.words.SharedActionsText
import kotlinx.coroutines.flow.StateFlow

/**
 * The three steps the loader shows, in the words the owner chose (First run: Project_Manag/Docs/First_Run/loader.md): what arrived, what was checked, what was added to the app.
 * [label] names the step as finished, [words] says what is happening while it runs. The words of Ar-Rahman stand at the highest place and honoring them is mandatory
 * (Project_Manag/Docs/Brand/honoring_The_Quran.md): we name what is fetched by its language, [READING_NAME], never "the Quran" as a thing that is downloaded; the check is of the download,
 * never of the Quran.
 */
enum class LoaderStep(private val labelWords: () -> String, private val wordsWords: () -> String) {
    Downloaded({ DownloadsReadingText.downloaded }, { DownloadsReadingText.downloading(READING_NAME) }),
    FinalChecks({ DownloadsReadingText.finalChecks }, { DownloadsReadingText.checking }),
    Inclusion({ DownloadsReadingText.inclusion }, { DownloadsReadingText.adding(READING_NAME) });

    val label: String get() = labelWords()
    val words: String get() = wordsWords()
}

/** How the reading pack is named wherever a reader sees it: the language, then (Quran). The one place to change it (Brand/honoring_The_Quran.md). */
val READING_NAME: String get() = DownloadsReadingText.arabicQuran

/** The one thing a reader can do from the loader once it has stopped. */
enum class LoaderAction(private val wordWords: () -> String) {
    TryAgain({ SharedActionsText.tryAgain }),
    Continue({ SharedActionsText.goOn }),
    OpenDownloads({ DownloadsReadingText.openDownloads });

    val word: String get() = wordWords()
}

/**
 * Where the first install of the Quran text stands, for the loader: one value for the bar on the home and for the card in the places that need the text. It is [Quiet] when the
 * text was there from the start, so a reader who comes back never sees it.
 */
sealed interface ReadingLoad {
    /** Nothing to show. */
    data object Quiet : ReadingLoad

    /** On its way: [step] is the one that runs, [fraction] says how far it is while it has a size, [numbers] are the bytes that arrived. */
    data class Working(val step: LoaderStep, val fraction: Float? = null, val numbers: String? = null) : ReadingLoad

    /** It stopped: [why] says it in plain words and [action] is the one thing to do. */
    data class Stopped(val why: String, val action: LoaderAction) : ReadingLoad

    /** The text is here and read. The loader says so for a moment and leaves. */
    data object Done : ReadingLoad
}

/**
 * What the screens of the loader get from the app: where the first install stands and what the action of a stop does. [LoaderAction.OpenDownloads] is the screens' own, because it opens a page.
 */
class ReadingLoader(val load: StateFlow<ReadingLoad>, val perform: (LoaderAction) -> Unit)

/** What a finished first install says: the one alhamdulillah of the moment, then it leaves. */
val READING_DONE_WORDS: String get() = DownloadsReadingText.ready(READING_NAME)

private val NOT_DOWNLOADED_WORDS: String get() = DownloadsReadingText.notYet(READING_NAME)
private val PAUSED_WORDS: String get() = DownloadsReadingText.paused(READING_NAME)
private val WAITING_FOR_WIFI_WORDS: String get() = DownloadsReadingText.waitingWifi(READING_NAME)

/**
 * What the loader shows for [state] of [pack]. The pack is ready when it is placed, but the text is in the app only once it is read: until [textRead] the last step still runs.
 * A stop says what [DownloadFailure.words] says for the pack, which for a text that Tanzil sent in a shape the app cannot use is not "did not match the verified copy".
 */
fun readingLoadOf(state: PackState, pack: DownloadPack, textRead: Boolean): ReadingLoad = when (state) {
    PackState.NotYet -> ReadingLoad.Stopped(NOT_DOWNLOADED_WORDS, LoaderAction.TryAgain)
    PackState.Waiting -> ReadingLoad.Working(LoaderStep.Downloaded)
    PackState.WaitingForWifi -> ReadingLoad.Stopped(WAITING_FOR_WIFI_WORDS, LoaderAction.OpenDownloads)
    is PackState.Working -> when (val progress = state.progress) {
        InstallProgress.Starting, is InstallProgress.TryingAgain -> ReadingLoad.Working(LoaderStep.Downloaded)
        is InstallProgress.Fetching -> ReadingLoad.Working(LoaderStep.Downloaded, progress.fraction(), formatProgress(progress.done, progress.total))
        is InstallProgress.Checking, is InstallProgress.Processing -> ReadingLoad.Working(LoaderStep.FinalChecks)
        InstallProgress.Placing -> ReadingLoad.Working(LoaderStep.Inclusion)
    }
    is PackState.Paused -> ReadingLoad.Stopped(PAUSED_WORDS, LoaderAction.Continue)
    PackState.Ready -> if (textRead) ReadingLoad.Done else ReadingLoad.Working(LoaderStep.Inclusion)
    is PackState.Failed -> ReadingLoad.Stopped(state.failure.words(pack), LoaderAction.TryAgain)
}

// The total of a pack with a guessed size is never below what arrived (see PackInstaller), and the line stops at its end all the same.
private fun InstallProgress.Fetching.fraction(): Float = if (total == 0L) 0f else (done.toFloat() / total).coerceIn(0f, 1f)
