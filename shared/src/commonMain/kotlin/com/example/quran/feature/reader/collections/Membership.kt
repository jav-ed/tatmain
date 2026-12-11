package com.example.quran.feature.reader.collections

import com.example.quran.core.model.SavedPassage
import com.example.quran.core.personal.AyahCollection

/** The places of this collection that hold all of [passage]: usually the place itself, or a longer run that was put in before. */
fun AyahCollection.holding(passage: SavedPassage): List<SavedPassage> = passages.filter { it.covers(passage) }

/** Whether [passage] is in this collection, as itself or inside a longer run that was put in. */
fun AyahCollection.holds(passage: SavedPassage): Boolean = holding(passage).isNotEmpty()
