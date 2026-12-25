package com.example.quran.feature.welcome

import androidx.compose.ui.test.*
import com.example.quran.FlowTest
import com.example.quran.core.data.QuranRepository
import com.example.quran.core.design.signature.WelcomeScene
import com.example.quran.core.model.words.BrandName
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.navigation.parseStartRoute
import com.example.quran.testing.ReadingText
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class SignatureFlowTest : FlowTest() {
    @Test
    fun aboutRemembersTheArtworkAndKeepsTheReflectionSeparateFromTheSelectedTranslation() {
        val store = newStore()
        val repo = QuranRepository(ReadingText.shared)
        val (arabic, german) = runBlocking {
            store.saveSettings(ReadingSettings(translationId = "de.aburida"))
            val metadata = repo.loadMetadata()
            repo.loadQuran(metadata, repo.readingPack(metadata)).arabic.ayah(BrandName.AYAH) to
                repo.loadTranslation("de.aburida").passages.ayah(BrandName.AYAH)
        }
        runApp(store, ready = "About", reducedMotion = true, startRoutes = parseStartRoute("settings:topics")) {
            onNode(hasSetTextAction()).performTextInput("welcome")
            assertShown("Replay welcome · Still water")
            onNodeWithText("The name Tatmain").performScrollTo().performClick()
            assertShown("In bloom")
            assertShown(arabic)
            assertShown("Our reflection")
            assertMissing(german)
            assertNotDescribed("Pause animation")
            assertNotDescribed("Replay welcome")
            onNodeWithText("Still water").assertIsSelected()
            onNodeWithText("In bloom").performClick()
            onNodeWithText("In bloom").assertIsSelected()
            assertShown("comforts the soul.", substring = true)
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) {
                runBlocking { store.load() }.settings.welcomeScene == WelcomeScene.Garden
            }
            systemBack()
            assertShown("Replay welcome · In bloom")
            onNodeWithText("The name Tatmain").performScrollTo().performClick()
            onNodeWithText("In bloom").assertIsSelected()
            assertMissing("Skip")
        }
        val saved = runBlocking { store.load() }
        assertEquals(true, saved.welcomed)
        assertEquals("de.aburida", saved.settings.translationId)
    }
}
