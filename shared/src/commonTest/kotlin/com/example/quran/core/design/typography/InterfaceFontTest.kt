package com.example.quran.core.design.typography

import androidx.compose.ui.text.font.FontFamily
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The interface font (R19) is set on the text of the interface and on nothing of the Quran. */
class InterfaceFontTest {
    @Test
    fun theChosenFamilyIsOnTitlesBodyCaptionsAndLabelsOnly() {
        val chosen = FontFamily.Serif
        val styles = quranTypography(FontFamily.Default, 30f, 16f, TranslationFace.Default, interfaceFont = chosen)

        assertEquals(chosen, styles.title.fontFamily)
        assertEquals(chosen, styles.body.fontFamily)
        assertEquals(chosen, styles.caption.fontFamily)
        assertEquals(chosen, styles.label.fontFamily)
        assertEquals(FontFamily.Default, styles.arabic.fontFamily)
        assertEquals(FontFamily.Default, styles.arabicTitle.fontFamily)
        assertNull(styles.translation.fontFamily, "A translation keeps the face of its own choice, not the interface's")
    }

    @Test
    fun withoutAChoiceTheInterfaceKeepsTheSystemFont() {
        val styles = quranTypography(FontFamily.Default, 30f, 16f, TranslationFace.Default)

        assertNull(styles.title.fontFamily)
        assertNull(styles.body.fontFamily)
        assertNull(styles.caption.fontFamily)
        assertNull(styles.label.fontFamily)
    }
}
