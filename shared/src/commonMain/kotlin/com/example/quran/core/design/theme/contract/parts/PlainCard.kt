package com.example.quran.core.design.theme.contract.parts

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.theme.QuranTheme

/** A rule of the ink above and below, no fill and no box (owner's pick of 2026-12-11). */
@Composable
internal fun PlainCard(modifier: Modifier, footRule: Boolean, content: @Composable BoxScope.() -> Unit) {
    val rule = QuranTheme.colors.text
    Box(
        modifier.drawBehind {
            val width = CARD_RULE.toPx()
            drawLine(rule, Offset(0f, width / 2), Offset(size.width, width / 2), width)
            if (footRule) drawLine(rule, Offset(0f, size.height - width / 2), Offset(size.width, size.height - width / 2), width)
        },
        content = content,
    )
}

private val CARD_RULE = 1.dp
