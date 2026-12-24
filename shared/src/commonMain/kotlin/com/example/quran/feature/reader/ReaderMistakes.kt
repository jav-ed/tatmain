package com.example.quran.feature.reader

/**
 * Where the notice at a wrong ayah leads, handed in by the app. [onOpenAll] opens the page of all known mistakes. [isCorrected] says whether a newer version of a translation waits for the reader,
 * and [onOpenUpdates] opens the place where they take it.
 */
class ReaderMistakes(val onOpenAll: () -> Unit, val isCorrected: (translationId: String) -> Boolean, val onOpenUpdates: () -> Unit)
