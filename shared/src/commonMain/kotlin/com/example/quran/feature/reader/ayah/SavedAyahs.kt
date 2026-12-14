package com.example.quran.feature.reader.ayah

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.model.SavedAyahIndex
import com.example.quran.core.model.SavedPassage

/** Share the lookup across all rows, even while playback, scrolling or zoom changes what is visible. */
@Composable
internal fun rememberSavedAyahs(passages: Set<SavedPassage>, metadata: QuranMetadata): SavedAyahIndex =
    remember(passages, metadata) { SavedAyahIndex(passages, metadata) }
