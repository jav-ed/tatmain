package com.example.quran.core.design.marks

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.theme.QuranTheme

/** The two letters of a language ([sign], such as De) in the place and the shape of a reciter's face, where a translation is heard and nobody recites. */
@Composable
fun LanguageMark(sign: String, side: Dp, modifier: Modifier = Modifier, round: Boolean = false) {
    GlassMedallion(side, modifier, if (round) CircleShape else RoundedCornerShape(side * PICTURE_CORNER_OF_SIDE)) {
        // The letters are a picture and grow with it, not with the text size of the phone.
        val size = with(LocalDensity.current) { (side * LETTERS_OF_SIDE).toSp() }
        QuranText(sign, QuranTheme.typography.title.copy(fontSize = size, lineHeight = size), color = QuranTheme.colors.heroOrnament)
    }
}

private const val LETTERS_OF_SIDE = 0.42f
