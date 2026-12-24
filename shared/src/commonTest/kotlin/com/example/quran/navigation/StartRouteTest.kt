package com.example.quran.navigation

import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.design.gestures.FingerDirection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** The development start screens: what they open, with the way back underneath, and that a typo stops. */
class StartRouteTest {
    @Test
    fun readerOpensWithTheQuranPageUnderneathThenAllFeaturesAndTheHomeUnderThat() {
        assertEquals(listOf(HomePage, MainMenu, SurahList, Reader(2, 34)), parseStartRoute("reader:2:34"))
    }

    @Test
    fun theHomeIsAloneOnItsStackAndAllFeaturesIsPutOnTopOfItLater() {
        assertEquals(listOf(HomePage), parseStartRoute("home"))
    }

    @Test
    fun theCreditsOpenOneLevelOfTheirTreeAtATimeWithTheWayBackUnderneath() {
        val thanks = listOf(HomePage, MainMenu, SettingsPage, Credits)
        assertEquals(thanks + CreditGiverPage("download:Tanzil"), parseStartRoute("credits:giver:download:Tanzil"))
        val hub = thanks + CreditSourcesPage
        assertEquals(hub, parseStartRoute("credits:sources"))
        assertEquals(hub + CreditCategoryPage("fonts"), parseStartRoute("credits:fonts"))
        // A reciter is reached through the recitations, a photograph through the photographs and its reciter.
        assertEquals(hub + CreditCategoryPage("recitations") + CreditReciterPage("ar.husary"), parseStartRoute("credits:reciter:ar.husary"))
        assertEquals(
            hub + CreditCategoryPage("photographs") + CreditReciterPage("ar.husary") + PhotoCreditPage("ar.husary", "ar.husary.webp"),
            parseStartRoute("credits:photo:ar.husary:ar.husary.webp"),
        )
        // A photograph without its file is a typo, and a typo stops.
        assertFailsWith<IllegalStateException> { parseStartRoute("credits:photo:ar.husary") }
    }

    @Test
    fun pagesOpenWithTheirWayBack() {
        assertEquals(listOf(HomePage, MainMenu, SurahList), parseStartRoute("list"))
        assertEquals(listOf(HomePage, MainMenu, Welcome), parseStartRoute("welcome"))
        assertEquals(listOf(HomePage, MainMenu), parseStartRoute("menu"))
        assertEquals(listOf(HomePage, MainMenu, SettingsPage), parseStartRoute("settings:topics"))
        assertEquals(listOf(HomePage, MainMenu, SettingsPage, ReadingSettingsPage), parseStartRoute("settings"))
        assertEquals(listOf(HomePage, MainMenu, SavedAyahs), parseStartRoute("saved"))
        assertEquals(listOf(HomePage, MainMenu, SettingsPage, Credits), parseStartRoute("credits"))
        assertEquals(listOf(HomePage, MainMenu, SettingsPage, Privacy), parseStartRoute("privacy"))
        assertEquals(listOf(HomePage, MainMenu, SettingsPage, Contact), parseStartRoute("contact"))
        assertEquals(listOf(HomePage, MainMenu, SettingsPage, DownloadsPage), parseStartRoute("downloads"))
        assertEquals(listOf(HomePage, MainMenu, SettingsPage, DownloadsPage, DownloadKindPage(AssetKind.Translation)), parseStartRoute("downloads:translations"))
        assertEquals(listOf(HomePage, MainMenu, SettingsPage, RecitersPage), parseStartRoute("reciters"))
        assertEquals(listOf(HomePage, MainMenu, SettingsPage, RecitersPage, ReciterPage("ar.husary")), parseStartRoute("reciter:ar.husary"))
        assertEquals(listOf(HomePage, MainMenu, SettingsPage, HomeSettingsPage), parseStartRoute("settings:home"))
        assertEquals(listOf(HomePage, MainMenu, SettingsPage, HomeSettingsPage, HomePicturePage()), parseStartRoute("settings:home:picture"))
        assertEquals(listOf(HomePage, MainMenu, SettingsPage, HomeSettingsPage, HomeSlidePage(FingerDirection.Left)), parseStartRoute("settings:home:left"))
        // The recitations are the reciters page, not a list of their own.
        assertEquals(listOf(HomePage, MainMenu, SettingsPage, DownloadsPage, RecitersPage), parseStartRoute("downloads:recitations"))
    }

    @Test
    fun aTypoStopsInsteadOfOpeningTheHome() {
        assertFailsWith<IllegalArgumentException> { parseStartRoute("reder:2:34") }
        assertFailsWith<IllegalArgumentException> { parseStartRoute("reader:x:34") }
        assertFailsWith<IllegalArgumentException> { parseStartRoute("") }
        // Fonts are a download kind since 2026-10-25, so the typo of a kind is one that no kind has.
        assertFailsWith<IllegalArgumentException> { parseStartRoute("downloads:icons") }
        assertFailsWith<IllegalArgumentException> { parseStartRoute("settings:home:sideways") }
        // A reciter that does not exist stops with the reciters' own message, not with the home screen.
        assertFailsWith<IllegalStateException> { parseStartRoute("reciter:nobody") }
    }
}
