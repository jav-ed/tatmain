package com.example.quran.feature.settings

import androidx.compose.ui.test.ExperimentalTestApi
import com.example.quran.FlowTest
import com.example.quran.core.audio.Reciters
import com.example.quran.core.settings.DEFAULT_RECITER_ID
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import kotlin.test.Test

/** The details under the reciter choice (A13) follow the chosen reciter, on the page of all reading choices. */
@OptIn(ExperimentalTestApi::class)
class ReciterDetailsFlowTest : FlowTest() {
    @Test
    fun theDetailsFollowTheChosenReciter() {
        runApp(newStore(), ready = "How you read", startRoutes = parseStartRoute("settings")) {
            // The default reciter (Ahmad Al Nufais) is a voice of MP3Quran, which names the recitation. The row opens the page of the reciters.
            assertShown("Recitation and style: Rewayat Hafs A'n Assem - Murattal")
            assertShown("Audio: 96 to 192 kbps")
            assertShown("From: MP3Quran.net")
            assertShown(Reciters.byId(DEFAULT_RECITER_ID).name)
        }

        // A voice of Al Quran Cloud names no recitation, so the page says so.
        val husary = newStore()
        runBlocking { husary.saveSettings(ReadingSettings(reciterId = Reciters.Husary.id)) }
        runApp(husary, ready = "How you read", startRoutes = parseStartRoute("settings")) {
            assertShown("Recitation and style: its source does not say")
            assertShown("Audio: 64 kbps")
            assertShown("From: Al Quran Cloud")
        }

        val store = newStore()
        runBlocking { store.saveSettings(ReadingSettings(reciterId = Reciters.RaadAlKurdi.id)) }
        runApp(store, ready = "How you read", startRoutes = parseStartRoute("settings")) {
            assertShown("Recitation and style: Rewayat Hafs A'n Assem - Murattal")
            assertShown("Audio: mostly 128 kbps, some files between 96 and 320 kbps")
            assertShown("From: MP3Quran.net")
            assertMissing("Audio: 64 kbps")
        }
    }
}
