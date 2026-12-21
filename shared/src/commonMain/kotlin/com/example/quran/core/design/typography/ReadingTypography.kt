package com.example.quran.core.design.typography

import androidx.compose.runtime.Composable
import com.example.quran.core.settings.ReadingSettings

// The app and desktop previews share the same serif for titles and figures, whatever face the reader chose for the interface.
@Composable
fun ReadingSettings.typography() =
    quranTypography(
        arabicFont.family(), arabicSize, translationSize, translationFace(translationId, translationFont), lineSpacing, interfaceFont.family(), voiceFont = LatinFont.Newsreader.family(),
        wordsFont = arabicFont.wordsFamily(), madaniFont = arabicFont.madani.family(), arabicEndsAyah = arabicFont.script.endsAyah,
    )
