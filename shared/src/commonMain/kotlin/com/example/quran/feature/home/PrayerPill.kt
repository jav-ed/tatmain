package com.example.quran.feature.home

import com.example.quran.core.language.words.SharedPagesText
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.HAIRLINE
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

private val PILL_RADIUS = 28.dp

/**
 * The prayer that comes next, in a thin ring of the picture's ink with nothing inside it (a wash would turn the sand or the sky behind it to mud): the prayer with its time in the ink, and under
 * it the time left in the [quiet] ink of the date's small lines. It is the home's one line of news and the name of the slide that stands under it, the arrow at the foot ([EdgeMarks]): a name
 * stands on the side that faces the screen, as the names of the other edges do while the home teaches, so the arrow points at what it brings (Project_Manag/Docs/Design/Home/home_Arrows.md). Where
 * the home touches it it is a real button: it opens the prayer times, over the home from the side the reader put them on.
 */
@Composable
internal fun PrayerPill(text: PrayerLineText, ink: Color, quiet: Color, onClick: (() -> Unit)?, modifier: Modifier) {
    val ring = RoundedCornerShape(PILL_RADIUS)
    Column(
        modifier.clip(ring).border(HAIRLINE, ink.copy(alpha = RING_ALPHA), ring)
            .then(if (onClick == null) Modifier else Modifier.clickable(role = Role.Button, onClickLabel = SharedPagesText.prayerTimes, onClick = onClick))
            .padding(horizontal = Spacing.xl, vertical = Spacing.s),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        QuranText(text.main, QuranTheme.typography.body.copy(fontWeight = FontWeight.SemiBold), color = ink, textAlign = TextAlign.Center)
        text.rest?.let { QuranText(it, QuranTheme.typography.caption, color = quiet, textAlign = TextAlign.Center) }
    }
}
