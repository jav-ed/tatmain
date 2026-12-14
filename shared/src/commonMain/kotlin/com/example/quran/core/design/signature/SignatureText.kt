package com.example.quran.core.design.signature

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.model.BrandName

@Composable
internal fun TatmainName(ink: Color) {
    QuranText(BrandName.LATIN, QuranTheme.typography.brand.copy(fontSize = 40.sp, lineHeight = 45.sp, letterSpacing = (-1.1).sp),
        Modifier.semantics { heading() }, ink)
}

/** Our own reflection. Welcome and About label it separately beneath the imported ayah. */
@Composable
internal fun ColumnScope.TatmainReflection(ink: Color) {
    val prose = QuranTheme.typography.compactEntry.copy(lineBreak = LineBreak.Heading)
    val inset = Modifier.padding(horizontal = Spacing.pageSide)
    // Let each thought wrap independently, even where the platform cannot balance lines.
    NoWidowText("In the remembrance of Allah, the Muslim finds inner peace.",
        prose, inset.widthIn(max = 244.dp), textAlign = TextAlign.Center, color = ink)
    Spacer(Modifier.height(Spacing.xs))
    NoWidowText("A peace that settles the heart, calms the mind and comforts the soul.",
        prose, inset.widthIn(max = 296.dp), textAlign = TextAlign.Center, color = ink)
}
