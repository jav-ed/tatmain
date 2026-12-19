package com.example.quran.widget.reading

import android.content.Context
import com.example.quran.QuranApplication
import com.example.quran.core.data.QuranRepository
import com.example.quran.core.model.QuranMetadata
import com.example.quran.feature.reader.widget.ReadingWidgetState
import com.example.quran.feature.reader.widget.readingWidgetState
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal suspend fun loadReadingLook(context: Context): ReadingWidgetState {
    val app = context.applicationContext as QuranApplication
    return readingWidgetState(Metadata.get(), app.settingsStore.load().lastPosition)
}

// The surah table ships with the app and never changes while it runs: it is read once per process, not on every redraw.
internal object Metadata {
    private val lock = Mutex()
    private var loaded: QuranMetadata? = null

    suspend fun get(): QuranMetadata = lock.withLock { loaded ?: QuranRepository().loadMetadata().also { loaded = it } }
}
