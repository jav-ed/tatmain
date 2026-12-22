package com.example.quran.feature.dua

import com.example.quran.core.design.marks.emblems.EmblemKind
import com.example.quran.core.dua.DuaCatalog

/**
 * The check made when a list is read: every topic of it has an emblem, or the load stops with the id named, before any tile is drawn. Without it a tenth topic would first show as a crash
 * of the page that draws its tile, far from the change that brought it.
 */
internal fun requireTopicEmblems(catalog: DuaCatalog) {
    catalog.categories.forEach { emblemOfTopic(it.id) }
}

/**
 * The emblem each topic of the duas shows. The nine ids are Quran.com's own, as the duas file carries them; the idea behind each emblem is in Project_Manag/Docs/Dua/Redesign/emblems_And_Motion.md.
 * A topic this does not know stops here with its id and gets no stand-in: a new list that brings a tenth topic is a change that somebody has to look at, its emblem included.
 */
internal fun emblemOfTopic(topicId: String): EmblemKind = when (topicId) {
    "essentials" -> EmblemKind.OpenHands
    "prophet-duas" -> EmblemKind.OliveBranch
    "worship-reflection" -> EmblemKind.Moon
    "family-community" -> EmblemKind.Honeycomb
    "forgiveness-mercy" -> EmblemKind.Rain
    "guidance-knowledge" -> EmblemKind.Lantern
    "protection-hardship" -> EmblemKind.DatePalm
    "provision-gratitude" -> EmblemKind.EarOfGrain
    "hereafter-duas" -> EmblemKind.Horizon
    else -> error("The duas topic '$topicId' has no emblem. Draw one and add it to emblemOfTopic in DuaEmblems.kt (Project_Manag/Docs/Dua/Redesign/emblems_And_Motion.md)")
}
