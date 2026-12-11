package com.example.quran.feature.surahlist.search.start

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

/**
 * The head of one part of what the search shows before anything is typed: its name, and at the end the one thing that can be done with the part as a whole, in a target of a
 * finger's height. The word of that action ends on the margin of the page like everything under it; its touch area reaches [Spacing.s] past it.
 */
@Composable
internal fun StartHead(title: String, action: String? = null, onAction: () -> Unit = {}, /** What a screen reader says for [action], which stands under the part's name and needs no more words. */ actionDescription: String? = null) {
    val colors = QuranTheme.colors
    Row(Modifier.fillMaxWidth().heightIn(min = HEAD_HEIGHT), verticalAlignment = Alignment.CenterVertically) {
        QuranText(title, QuranTheme.typography.label, Modifier.weight(1f).semantics { heading() }, color = colors.ornamentText)
        if (action != null) {
            QuranText(
                text = action,
                style = QuranTheme.typography.caption,
                modifier = Modifier
                    .offset(x = Spacing.s)
                    .heightIn(min = HEAD_HEIGHT)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button, onClick = onAction)
                    .semantics { if (actionDescription != null) contentDescription = actionDescription }
                    .padding(horizontal = Spacing.s)
                    .wrapContentHeight(),
                color = colors.accent,
            )
        }
    }
}

private val HEAD_HEIGHT = 48.dp
