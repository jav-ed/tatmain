package com.example.quran.feature.dua

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import com.example.quran.core.model.SavedPassage

/**
 * What the page of a dua can do to send one of its passages out, handed in by the entry (the sheets that do it belong to the reader, and the features never import each other), or null where the build has no way
 * to send anything: the cards then offer no Share. [share] starts it for one passage. [sheets] are the sheets it uses, which the page hosts over itself like its own, and [isOpen] is true while one of them is open, so that
 * Back closes it ([close]) before it leaves the page.
 */
class DuaSharing(
    val share: (SavedPassage) -> Unit,
    val isOpen: Boolean,
    val close: () -> Unit,
    val sheets: @Composable BoxScope.() -> Unit,
)
