package com.example.quran.feature.reader

import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SavedPassage
import com.example.quran.core.personal.AyahCollection
import com.example.quran.core.personal.HighlightColor
import com.example.quran.core.personal.Note

/**
 * What the reader knows about what the reader keeps (saved places, marks, notes, collections) and how to change it, handed in by the app so the reader never imports the database.
 */
class ReaderPersonal(
    /** The highlighted ayat and their colours (feature P5). */
    val highlights: Map<AyahRef, HighlightColor>,
    /** Marks the ayah with the colour, or takes the mark away when the colour is null. */
    val onSetHighlight: (AyahRef, HighlightColor?) -> Unit,
    /** The reader's notes in reading order (feature P4). */
    val notes: List<Note>,
    val onAddNote: (SavedPassage, body: String) -> Unit,
    val onEditNote: (id: String, body: String) -> Unit,
    val onDeleteNote: (id: String) -> Unit,
    /** The collections the reader made, the oldest first (feature P2). */
    val collections: List<AyahCollection>,
    /** Makes a collection with the name and puts the place in it. */
    val onCreateCollection: (name: String, first: SavedPassage) -> Unit,
    val onAddToCollection: (id: String, passage: SavedPassage) -> Unit,
    val onRemoveFromCollection: (id: String, passage: SavedPassage) -> Unit,
    /** The places the reader has saved: ayat and runs of ayat (feature P1). */
    val favorites: Set<SavedPassage>,
    /** Saves the ayah, or takes it out of the saved places when it is in them. */
    val onToggleFavorite: (AyahRef) -> Unit,
    /** Saves the run of ayat the reader chose. */
    val onSavePassage: (SavedPassage) -> Unit,
)
