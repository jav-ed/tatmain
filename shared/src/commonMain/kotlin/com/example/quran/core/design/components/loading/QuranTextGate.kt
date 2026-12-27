package com.example.quran.core.design.components.loading

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.marks.quran.book.QURAN_BOOK_WAIT_SECONDS
import com.example.quran.core.design.marks.quran.book.QURAN_BOOK_WIDTH
import com.example.quran.core.design.marks.quran.book.QuranBook
import com.example.quran.core.download.READING_NAME
import com.example.quran.core.download.ReadingLoad
import com.example.quran.core.language.words.DownloadsSheetText
import com.example.quran.core.model.Quran
import com.example.quran.core.model.text.QuranTextState

/*
 * The one way a screen that reads the Quran text is drawn (First run: Project_Manag/Docs/First_Run). The text comes after the tables of the Quran, so such a screen is handed the
 * [Quran] only from here, and until it is here the screen says that the Quran is being prepared and opens by itself when it arrives. A screen that needs only the tables never comes here.
 */

/** A whole page: until the text is here the page keeps its [title] and its way back, and [content] is drawn with the Quran once it is. */
@Composable
fun QuranTextPage(text: QuranTextState, title: String, onBack: () -> Unit, content: @Composable (Quran) -> Unit) {
    when (text) {
        is QuranTextState.Available -> content(text.quran)
        QuranTextState.Coming -> PageScaffold(title, onBack) { QuranTextComing(withBook = true) }
    }
}

/** A part of a page: [content] is drawn with the Quran once the text is here, and until then the small card stands in its place. */
@Composable
fun QuranTextPart(text: QuranTextState, modifier: Modifier = Modifier, content: @Composable (Quran) -> Unit) {
    when (text) {
        is QuranTextState.Available -> content(text.quran)
        QuranTextState.Coming -> QuranTextComing(modifier)
    }
}

/**
 * The card that says the Quran is being prepared: the banner of the app, the one way it shows that it waits. When the install has stopped it says that it is not ready yet; the bar of the
 * loader at the foot of the page says why and holds the one thing to do (First run: Project_Manag/Docs/First_Run/loader.md). The words follow Brand/honoring_The_Quran.md.
 * A whole page that waits ([withBook]) shows the large book under the banner, which opens while the Quran is made ready; a part of a page keeps the small card.
 */
@Composable
fun QuranTextComing(modifier: Modifier = Modifier, withBook: Boolean = false) {
    val load by LocalReadingLoader.current.load.collectAsState()
    val message = if (load is ReadingLoad.Stopped) DownloadsSheetText.notReady(READING_NAME) else DownloadsSheetText.preparing(READING_NAME)
    if (!withBook) {
        LoadingBanner(message, modifier.padding(vertical = Spacing.xl))
        return
    }
    Column(modifier.fillMaxWidth().padding(vertical = Spacing.xl), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.xl)) {
        // The Bismillah and the words come first; the book opens under them after a moment.
        LoadingBanner(message)
        QuranBook(Modifier.width(QURAN_BOOK_WIDTH), startDelaySeconds = QURAN_BOOK_WAIT_SECONDS)
    }
}
