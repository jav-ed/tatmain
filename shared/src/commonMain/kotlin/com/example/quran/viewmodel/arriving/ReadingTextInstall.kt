package com.example.quran.viewmodel.arriving

import androidx.compose.runtime.snapshotFlow
import com.example.quran.core.data.QuranRepository
import com.example.quran.core.download.LoaderAction
import com.example.quran.core.download.ReadingLoad
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.PackState
import com.example.quran.core.download.readingLoadOf
import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.model.text.QuranTextState
import com.example.quran.viewmodel.AppStateHolder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/**
 * The Quran text that is not on the phone yet. The app asks for it at once, the one install it starts by itself because it cannot do its first job without the text, and it reads the
 * text as soon as the pack is ready, so the screens that were saying "Preparing Arabic (Quran)" open by themselves (First run: Project_Manag/Docs/First_Run). The pack goes through the same center as every
 * download: a stop, a failure or a missing connection shows in its row, and the next start asks for it again, because it is the app and not the reader who needs this text.
 * [load] is what the loader says all along: the three steps while the text comes, the reason when it stops, the thanks when it is here.
 */
internal class ReadingTextInstall(
    private val holder: AppStateHolder,
    private val repository: QuranRepository,
    private val metadata: QuranMetadata,
    private val pack: DownloadPack,
    private val scope: CoroutineScope,
    private val load: MutableStateFlow<ReadingLoad>,
) {
    private var center: DownloadCenter? = null

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun start(center: DownloadCenter?) {
        val downloads = checkNotNull(center) { "The Quran text is not on this phone and this platform has no way to download it" }
        this.center = downloads
        scope.launch {
            downloads.get(pack.id)
            // The last step of the loader, adding the text to the app, is the reading of it into memory: until then the pack is placed and the loader still runs.
            downloads.states.map { it.getValue(pack.id) }.distinctUntilChanged()
                .flatMapLatest { state -> snapshotFlow { state to readingLoadOf(state, pack, textRead = false) } }
                .onEach { (_, reading) -> load.value = reading }
                .first { (state, _) -> state == PackState.Ready }
            val quran = repository.loadQuran(metadata, pack)
            holder.update { it.with(text = QuranTextState.Available(quran)) }
            load.value = ReadingLoad.Done
            delay(DONE_STAYS_MILLIS)
            load.value = ReadingLoad.Quiet
        }
    }

    /** What the one action of a stop does: the center is asked for the pack again. Opening the downloads is the screens' own, it opens a page. */
    fun perform(action: LoaderAction) {
        when (action) {
            LoaderAction.TryAgain, LoaderAction.Continue -> checkNotNull(center) { "The loader has nothing to ask before the install has started" }.get(pack.id)
            LoaderAction.OpenDownloads -> error("Opening the downloads is for the screens, it opens a page")
        }
    }

    private companion object {
        // How long the thanks stands before the loader leaves: long enough to be read, short enough not to hold the home.
        const val DONE_STAYS_MILLIS = 2_500L
    }
}
