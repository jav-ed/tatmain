package com.example.quran.core.design.components.controls

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.cards.paper
import com.example.quran.core.design.layout.Spacing

/**
 * A pill: a capsule of paper ([paper]) at least a finger tall that holds a short row, an icon and a word or a number, and answers a tap. The pills that float over a page, the way back to the ayah that is
 * recited and the place in a long dua, are drawn with this one, so they are as tall, as round and as padded as each other. [onClickLabel] is what a screen reader says a tap does; where the words in the pill are
 * not what it should be read as, the caller sets that with a semantics modifier. The caller places the pill and gives it its air from the edge of the page.
 */
@Composable
fun PillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onClickLabel: String? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = Spacing.l),
    gap: Dp = Spacing.s,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier.heightIn(min = TARGET_HEIGHT).paper(CircleShape).clickable(onClickLabel = onClickLabel, role = Role.Button, onClick = onClick).padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(gap),
        content = content,
    )
}

// The smallest height of a thing to touch.
private val TARGET_HEIGHT = 48.dp
