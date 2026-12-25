package com.example.quran.feature.reader.sheets

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import com.example.quran.feature.reader.ayah.notice.MistakeSheet
import com.example.quran.feature.reader.correction.ReaderCorrection
import com.example.quran.feature.reader.ayah.notice.rememberMistake
import com.example.quran.core.app.AppState
import com.example.quran.core.design.components.sheets.SheetHost
import com.example.quran.core.design.components.rows.places.placeWords
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.Quran
import com.example.quran.core.model.SavedPassage
import com.example.quran.core.model.translation.Translation
import com.example.quran.core.model.holding
import com.example.quran.feature.reader.actions.AyahActionsSheet
import com.example.quran.feature.reader.actions.AyahSheetActions
import com.example.quran.feature.reader.actions.AyahSheetFacts
import com.example.quran.feature.reader.actions.CompareTranslationsSheet
import com.example.quran.feature.reader.actions.passageText
import com.example.quran.feature.reader.collections.CollectionSheet
import com.example.quran.feature.reader.collections.holding
import com.example.quran.feature.reader.notes.NoteSheet
import com.example.quran.feature.reader.share.PassageSharingSheets
import com.example.quran.core.contact.report.ReportFacts
import com.example.quran.core.contact.report.ReportPlace
import com.example.quran.core.contact.report.ReportSheet
import com.example.quran.feature.reader.ReaderAudio
import com.example.quran.feature.reader.ReaderDevice
import com.example.quran.feature.reader.ReaderMistakes
import com.example.quran.feature.reader.ReaderPersonal

/**
 * The sheets that slide up over the reader: "Go to a surah" ([surahSheet]), the actions of a held ayah,
 * the notes on it, the collections, the translations side by side and the card to share as a picture. Their state is [sheets]. They sit in the
 * box of the reader, over the text and its dim layer.
 */
@Composable
internal fun BoxScope.ReaderSheets(
    sheets: ReaderSheetState,
    state: AppState.Ready,
    quran: Quran,
    personal: ReaderPersonal,
    audio: ReaderAudio,
    /** Starts choosing a run of ayat that begins at this one. */
    onChooseRange: (AyahRef) -> Unit,
    onRangeShared: () -> Unit,
    device: ReaderDevice,
    mistakes: ReaderMistakes,
    correction: ReaderCorrection,
    loadTranslation: suspend (id: String) -> Translation,
    /** The surah the top bar names, which "Go to a surah" is about. */
    surah: Int,
    surahSheet: @Composable (current: Int, onClose: () -> Unit) -> Unit,
) {
    val noteDrafts = rememberSaveableStateHolder()
    val actionsRef = sheets.actionsRef
    // The one plain-text clipboard call that every target has in common code, see ReaderScreen.
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    SheetHost(visible = sheets.surahsOpen, onDismiss = { sheets.surahsOpen = false }) {
        surahSheet(surah) { sheets.surahsOpen = false }
    }
    SheetHost(visible = sheets.actionsOpen, onDismiss = { sheets.actionsOpen = false }) {
        // What is copied and what is shared is the same text: the Arabic, the translation when it is loaded, the place and the credit.
        fun actionsText(): String = passageText(state, quran, SavedPassage(actionsRef))
        AyahActionsSheet(
            facts = AyahSheetFacts(
                surah = quran.metadata.surah(actionsRef.surah),
                ayah = actionsRef.ayah,
                holding = personal.favorites.holding(actionsRef),
                highlight = personal.highlights[actionsRef],
                noteCount = personal.notes.count { actionsRef in it.passage },
                collectionCount = personal.collections.count { collection -> collection.passages.any { actionsRef in it } },
                page = quran.metadata.pageOf(actionsRef),
                juz = quran.metadata.juzOf(actionsRef),
                startsAtAyah = audio.startsAtAyah(actionsRef.surah),
            ),
            actions = AyahSheetActions(
                onHighlight = { color ->
                    personal.onSetHighlight(actionsRef, color)
                    sheets.actionsOpen = false
                },
                onNotes = {
                    sheets.openNotes(actionsRef)
                    sheets.actionsOpen = false
                },
                onCollect = {
                    sheets.openCollect(SavedPassage(actionsRef))
                    sheets.actionsOpen = false
                },
                onPlayFromHere = {
                    audio.onPlayFrom(actionsRef)
                    sheets.actionsOpen = false
                },
                onPlayThisOnly = {
                    audio.onPlayRange(actionsRef, actionsRef)
                    sheets.actionsOpen = false
                },
                onPlayPage = {
                    audio.onPlayPage(actionsRef)
                    sheets.actionsOpen = false
                },
                onPlayJuz = {
                    audio.onPlayJuz(actionsRef)
                    sheets.actionsOpen = false
                },
                onChooseReciter = {
                    sheets.actionsOpen = false
                    audio.onChooseReciter()
                },
                onToggleSaved = {
                    personal.onToggleFavorite(actionsRef)
                    sheets.actionsOpen = false
                },
                onChooseRange = {
                    onChooseRange(actionsRef)
                    sheets.actionsOpen = false
                },
                onCompare = {
                    sheets.compareOpen = true
                    sheets.actionsOpen = false
                },
                onCopy = { clipboard.setText(AnnotatedString(actionsText())) },
                onShare = device.shareText?.let { share ->
                    {
                        share(actionsText())
                        sheets.actionsOpen = false
                    }
                },
                onShareImage = device.shareImage?.let {
                    {
                        sheets.sharing.openCard(SavedPassage(actionsRef))
                        sheets.actionsOpen = false
                    }
                },
                onReport = {
                    sheets.reportOpen = true
                    sheets.actionsOpen = false
                },
            ),
            onClose = { sheets.actionsOpen = false },
        )
    }
    SheetHost(visible = sheets.notesOpen, onDismiss = { sheets.notesOpen = false }) {
        // Keep the passage after range selection ends; an edit still belongs to the note's original stored passage.
        val passage = sheets.notesPassage
        // A closed draft stays with its full passage, never with the next sheet opened at this position.
        noteDrafts.SaveableStateProvider(passage.toString()) {
            NoteSheet(
                surah = quran.metadata.surah(passage.surah),
                passage = passage,
                notes = personal.notes.filter { passage.overlaps(it.passage) },
                onAdd = { body -> personal.onAddNote(passage, body) },
                onEdit = personal.onEditNote,
                onDelete = personal.onDeleteNote,
                onClose = { sheets.notesOpen = false },
            )
        }
    }
    SheetHost(visible = sheets.collectOpen, onDismiss = { sheets.collectOpen = false }) {
        val collectPassage = sheets.collectPassage
        CollectionSheet(
            where = placeWords(quran.metadata.surah(collectPassage.surah), collectPassage),
            passage = collectPassage,
            collections = personal.collections,
            onAdd = { collection -> personal.onAddToCollection(collection.id, collectPassage) },
            // A place that is in the collection inside a longer run goes with that run.
            onRemove = { collection -> collection.holding(collectPassage).forEach { personal.onRemoveFromCollection(collection.id, it) } },
            onCreate = { name -> personal.onCreateCollection(name, collectPassage) },
            onClose = { sheets.collectOpen = false },
        )
    }
    SheetHost(visible = sheets.compareOpen, onDismiss = { sheets.compareOpen = false }) {
        CompareTranslationsSheet(
            surah = quran.metadata.surah(actionsRef.surah),
            ayah = actionsRef.ayah,
            arabic = quran.arabicIn(state.settings.arabicFont.script).ayah(actionsRef),
            choices = state.translationChoices,
            settings = state.settings,
            load = loadTranslation,
            onClose = { sheets.compareOpen = false },
        )
    }
    SheetHost(visible = sheets.reportOpen, onDismiss = { sheets.reportOpen = false }) {
        ReportSheet(
            ReportPlace(actionsRef.surah, quran.metadata.surah(actionsRef.surah).transliteratedName, actionsRef.ayah),
            ReportFacts.of(state.settings, state.translationChoices, device.appVersion),
            onClose = { sheets.reportOpen = false },
        )
    }
    SheetHost(visible = sheets.mistakeOpen, onDismiss = { sheets.mistakeOpen = false }) {
        // The sheet slides away over an ayah whose translation was changed or corrected meanwhile: then there is nothing left to explain.
        val here = rememberMistake(sheets.mistakeIn, actionsRef, state.shownTranslation(sheets.mistakeIn), loadTranslation)
        if (here != null) MistakeSheet(
            here = here,
            translation = state.translationChoices.first { it.id == here.translationId }.label,
            onUpdate = if (correction.canTake(here.translationId)) ({ sheets.mistakeOpen = false; correction.take(here.translationId) }) else null,
            onCompare = { sheets.mistakeOpen = false; sheets.compareOpen = true },
            onAllMistakes = { sheets.mistakeOpen = false; mistakes.onOpenAll() },
            onClose = { sheets.mistakeOpen = false },
        )
    }
    // The choice of text or picture and the card of the picture are the sheets the page of a dua hosts too, see PassageSharingSheets.
    PassageSharingSheets(sheets.sharing, state, quran, device.shareText, device.shareImage, onShared = onRangeShared)
}
