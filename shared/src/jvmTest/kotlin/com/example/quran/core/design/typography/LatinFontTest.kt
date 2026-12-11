package com.example.quran.core.design.typography

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import com.example.quran.core.fonts.LocalDownloadedFonts
import com.example.quran.core.fonts.installedFontFixture

/**
 * The Latin faces (R19) are really loaded and drawn: each one sets the same plain word differently from the system font and from each other,
 * a variable face answers to the weight asked for, and the choice reaches a translation only where the face has the letters of its language.
 * The word is our own, not the Quran's.
 */
@OptIn(ExperimentalTestApi::class)
@org.junit.experimental.categories.Category(com.example.quran.testing.UiTests::class)
class LatinFontTest {
    private var font by mutableStateOf(LatinFont.System)
    private var weight by mutableStateOf(FontWeight.Normal)
    private var translationId by mutableStateOf<String?>("en.sahih")
    private var face: TranslationFace? = null
    private val installed by lazy { installedFontFixture() }

    // A font resource loads a moment after the first frame (the text is drawn in the system font until then), so a picture is only taken once it has changed.
    private fun SkikoComposeUiTest.showWord() = setContent {
        CompositionLocalProvider(LocalDownloadedFonts provides installed) {
            Box(Modifier.size(420.dp, 60.dp).background(Color.White)) {
                BasicText("Hamburgefonstiv 0123", style = TextStyle(fontFamily = font.family(), fontSize = 28.sp, fontWeight = weight))
            }
        }
    }

    private fun SkikoComposeUiTest.picture(): List<Int> {
        val bitmap = onRoot().captureToImage().asSkiaBitmap()
        return (0 until bitmap.height).flatMap { y -> (0 until bitmap.width).map { x -> bitmap.getColor(x, y) } }
    }

    private fun SkikoComposeUiTest.pictureThatIsNot(seen: Collection<List<Int>>, what: String): List<Int> {
        var now = picture()
        waitUntil(timeoutMillis = LOAD_MILLIS) { now = picture(); now !in seen }
        check(now !in seen) { "$what was drawn like something already seen" }
        return now
    }

    @Test
    fun everyFaceSetsTheWordDifferentlyFromTheSystemFontAndFromTheOthers() = runSkikoComposeUiTest(size = Size(420f, 60f), density = Density(1f)) {
        showWord()
        val seen = mutableListOf(picture())
        for (chosen in LatinFont.entries.filter { it != LatinFont.System }) {
            font = chosen
            seen += pictureThatIsNot(seen, chosen.displayName)
        }
        assertEquals(LatinFont.entries.size, seen.size)
    }

    @Test
    fun aVariableFaceAnswersToTheWeightAskedFor() = runSkikoComposeUiTest(size = Size(420f, 60f), density = Density(1f)) {
        font = LatinFont.Figtree
        showWord()
        val normal = pictureThatIsNot(emptyList(), "Figtree")
        weight = FontWeight.Bold
        pictureThatIsNot(listOf(normal), "Figtree bold")
    }

    @Test
    fun aFaceWithTwoStaticFilesGivesItsBoldToo() = runSkikoComposeUiTest(size = Size(420f, 60f), density = Density(1f)) {
        font = LatinFont.AtkinsonHyperlegible
        showWord()
        val normal = pictureThatIsNot(emptyList(), "Atkinson Hyperlegible")
        weight = FontWeight.Bold
        pictureThatIsNot(listOf(normal), "Atkinson Hyperlegible bold")
    }

    private fun SkikoComposeUiTest.faceFor(id: String?, chosen: LatinFont): TranslationFace {
        translationId = id
        font = chosen
        waitForIdle()
        return assertNotNull(face)
    }

    @Test
    fun aTranslationInLatinScriptTakesTheChosenFaceAndOtherScriptsKeepTheirOwn() = runSkikoComposeUiTest {
        setContent { CompositionLocalProvider(LocalDownloadedFonts provides installed) { face = translationFace(translationId, font) } }

        assertNull(faceFor("en.sahih", LatinFont.System).family, "The system font is no family of ours")
        assertNotNull(faceFor("de.aburida", LatinFont.Lora).family)
        assertEquals(1.45f, faceFor("de.aburida", LatinFont.Lora).lineHeight)

        // Newsreader's small letters are shorter than the others', so it is set a little larger to read as big as they do at the same size.
        assertEquals(1.15f, faceFor("de.aburida", LatinFont.Newsreader).sizeScale)
        assertEquals(1f, faceFor("de.aburida", LatinFont.Literata).sizeScale)

        // Urdu is set in its own Nastaliq, larger and taller, whatever the Latin face is.
        val urdu = faceFor("ur.jalandhry", LatinFont.Lora)
        assertNotNull(urdu.family)
        assertEquals(1.15f, urdu.sizeScale)

        // Cyrillic, Arabic and Bengali have no letters in these faces.
        assertNull(faceFor("uz.sodik", LatinFont.Lora).family)
        assertNull(faceFor("ar.muyassar", LatinFont.Lora).family)
        assertNull(faceFor("bn.bengali", LatinFont.Lora).family)
        assertNull(faceFor(null, LatinFont.Lora).family)
    }

    @Test
    fun aFaceThatLacksLettersOfALanguageLeavesThatTranslationInTheSystemFont() = runSkikoComposeUiTest {
        setContent { CompositionLocalProvider(LocalDownloadedFonts provides installed) { face = translationFace(translationId, font) } }

        // Atkinson Hyperlegible has no capital dotted I (Turkish), Figtree and Atkinson no schwa (Azeri), and no face has the letters of Hausa and Amazigh.
        assertNull(faceFor("tr.diyanet", LatinFont.AtkinsonHyperlegible).family)
        assertNotNull(faceFor("tr.diyanet", LatinFont.Lora).family)
        assertNull(faceFor("az.musayev", LatinFont.Figtree).family)
        assertNotNull(faceFor("az.musayev", LatinFont.Literata).family)
        for (chosen in LatinFont.entries) {
            assertNull(faceFor("ha.gumi", chosen).family, "Hausa in $chosen")
            assertNull(faceFor("ber.mensur", chosen).family, "Amazigh in $chosen")
        }
    }

    private companion object {
        const val LOAD_MILLIS = 10_000L
    }
}
