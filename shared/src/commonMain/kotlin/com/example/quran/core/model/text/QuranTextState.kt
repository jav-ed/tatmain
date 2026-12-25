package com.example.quran.core.model.text

import com.example.quran.core.model.Quran

/**
 * Where the Quran text is. The tables of the Quran ([QuranMetadata]) ship with the app and are there from the first frame; the text comes after them
 * (First run: Project_Manag/Docs/First_Run). A screen that reads the text is drawn from [Available] only, and says that the text is on its way until then.
 */
sealed interface QuranTextState {
    /** The text is not read yet. The screens that need it say so and open by themselves once it is here. */
    data object Coming : QuranTextState

    /** The text, with the tables it was checked against. */
    class Available(val quran: Quran) : QuranTextState
}
