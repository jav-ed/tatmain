package com.example.quran.feature.reader

import com.example.quran.feature.reader.correction.CorrectionSource

/** Where the notice at a wrong ayah leads, handed in by the app. [onOpenAll] opens the page of all known mistakes. [corrections] is where a corrected text comes from, or null where the app cannot download. */
class ReaderMistakes(val onOpenAll: () -> Unit, val corrections: CorrectionSource?)
