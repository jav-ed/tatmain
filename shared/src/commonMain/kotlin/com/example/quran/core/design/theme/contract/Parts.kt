package com.example.quran.core.design.theme.contract

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import com.example.quran.core.design.theme.contract.parts.PlainCard
import com.example.quran.core.design.theme.contract.parts.PlainChapterMark
import com.example.quran.core.design.theme.contract.parts.PlainDivider
import com.example.quran.core.design.theme.contract.parts.PlainSectionHeading
import com.example.quran.core.design.theme.contract.parts.PlainSheetEdge

/**
 * What a look draws in its own way, beside its colors and type (Project_Manag/Docs/Design/Themes/theme_Architecture.md). Every part has a plain drawing as its default, which Ink and Classic show:
 * a look names only the parts where it differs, and a mix is `copy` of one look's parts with another's. The shared components ask for their part, so a screen never asks which look is on.
 */
@Immutable
data class Parts(
    /** The words over a group of rows. */
    val sectionHeading: @Composable (title: String, modifier: Modifier) -> Unit = { title, modifier -> PlainSectionHeading(title, modifier) },
    /** A thin line between things. */
    val divider: @Composable (modifier: Modifier, color: Color) -> Unit = { modifier, color -> PlainDivider(modifier, color) },
    /** The surface of the card of a page. With `footRule` false the card has a foot of its own. */
    val card: @Composable (modifier: Modifier, footRule: Boolean, content: @Composable BoxScope.() -> Unit) -> Unit = { modifier, footRule, content -> PlainCard(modifier, footRule, content) },
    /** What tells the paper of a sheet from the page under it, cut to the sheet's shape. */
    val sheetEdge: @Composable (shape: Shape) -> Modifier = { shape -> PlainSheetEdge(shape) },
    /** The small mark that closes the head of a chapter. */
    val chapterMark: @Composable (modifier: Modifier) -> Unit = { modifier -> PlainChapterMark(modifier) },
)
