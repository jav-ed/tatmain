package com.example.quran.core.design.icons

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The generated Lucide icons: each one draws something, and no icon is listed that no screen uses (the app carries only
 * what it uses, see Project_Manag/Docs/Decisions/ui_Helpers.md). To look at them all, run this test with the system
 * property `quran.icons.png` set to a file path: it writes a contact sheet there.
 */
@OptIn(ExperimentalTestApi::class, ExperimentalLayoutApi::class)
@org.junit.experimental.categories.Category(com.example.quran.testing.UiTests::class)
class LucideIconsTest {
    private val icons: Map<String, ImageVector> = LucideIcons::class.java.methods
        .filter { it.name.startsWith("get") && it.returnType == ImageVector::class.java && it.parameterCount == 0 }
        .associate { it.name.removePrefix("get") to it.invoke(LucideIcons) as ImageVector }

    @Test
    fun everyIconDrawsSomethingOnWhite() = runSkikoComposeUiTest(size = Size(64f, 64f), density = Density(1f)) {
        for ((name, icon) in icons) {
            setContent { Box(Modifier.size(64.dp).background(Color.White), contentAlignment = Alignment.Center) { LucideIcon(icon, Color.Black, size = 48.dp) } }
            val bitmap = onRoot().captureToImage().asSkiaBitmap()
            val dark = (0 until 64).sumOf { y -> (0 until 64).count { x -> (bitmap.getColor(x, y) and 0xFF) < 128 } }
            assertTrue(dark > 60, "The icon $name draws only $dark dark pixels")
        }
    }

    @Test
    fun theIconsAreTinted() = runSkikoComposeUiTest(size = Size(64f, 64f), density = Density(1f)) {
        setContent { Box(Modifier.size(64.dp).background(Color.White), contentAlignment = Alignment.Center) { LucideIcon(LucideIcons.X, Color(0xFF00AA00), size = 48.dp) } }
        val bitmap = onRoot().captureToImage().asSkiaBitmap()
        val greens = (0 until 64).sumOf { y -> (0 until 64).count { x -> bitmap.getColor(x, y).let { (it shr 8 and 0xFF) > 120 && (it shr 16 and 0xFF) < 60 } } }
        assertTrue(greens > 30, "The cross is not drawn in the colour it was given ($greens green pixels)")
    }

    @Test
    fun everyListedIconIsUsedByAScreen() {
        // The backup pages live in the Android app and draw the same icons, imported there as Icons.
        val sources = listOf("src/commonMain/kotlin", "../androidApp/src/main/kotlin").asSequence()
            .onEach { check(File(it).isDirectory) { "No sources at $it, the test must run from the shared module folder" } }
            .flatMap { File(it).walkTopDown() }
            .filter { it.isFile && it.extension == "kt" && it.parentFile.name != "icons" }
            .joinToString("\n") { it.readText() }
        assertTrue(sources.contains("LucideIcons."), "The test did not find the sources, it must run from the shared module folder")
        val unused = icons.keys.filter { !Regex("""Icons\.$it\b""").containsMatchIn(sources) }
        assertEquals(emptyList(), unused, "These icons are listed in icons_Used.txt but no screen uses them: remove them and run lucide_to_imagevector.py")
    }

    @Test
    fun contactSheetOnRequest() {
        val target = System.getProperty("quran.icons.png") ?: return
        runSkikoComposeUiTest(size = Size(720f, 420f), density = Density(1f)) {
            setContent {
                FlowRow(Modifier.fillMaxSize().background(Color.White).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    for ((name, icon) in icons.toSortedMap()) {
                        Column(Modifier.size(96.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            LucideIcon(icon, Color.Black, size = 48.dp)
                            BasicText(name)
                        }
                    }
                }
            }
            waitForIdle()
            File(target).writeBytes(Image.makeFromBitmap(onRoot().captureToImage().asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)!!.bytes)
        }
    }
}
