package com.example.quran.core.fonts

import com.example.quran.core.design.typography.LatinFont
import com.example.quran.core.settings.ReadingSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import com.example.quran.resources.Res
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** 8/10: an omitted licence must prevent installation, and a new unavailable choice must fail before settings persistence. */
class FontCatalogTest {
    private val catalog = runBlocking { Res.readBytes("files/downloads/fonts.txt").decodeToString() }

    @Test
    fun thePackagedRuntimeCatalogueUsesImmutableServiceUrlsRatherThanUpstreamUrls() {
        // 8/10: checks the build-generated resource the app actually reads, guarding against an upstream/default URL leaking into a release.
        for (entry in FontCatalog.parse(catalog)) for (file in entry.pack.files) {
            assertTrue(file.url.endsWith("/objects/${file.sha256}/${file.path.substringAfterLast('/')}"))
            assertTrue(!file.url.startsWith("https://raw.githubusercontent.com/"))
            assertTrue(!file.url.startsWith("https://fonts.googleapis.com/"))
        }
    }

    @Test
    fun removingAnOriginalNoticeIsRejected() {
        val withoutNotice = catalog.lines().filterNot { it.startsWith("Lora|notice|") }.joinToString("\n")
        assertFailsWith<IllegalArgumentException> { FontCatalog.parse(withoutNotice) }
    }

    @Test
    fun choosingAnUnavailableFaceFailsBeforeItCanBeSaved() {
        val library = FontLibrary(null, CoroutineScope(SupervisorJob() + Dispatchers.Unconfined))
        val settings = ReadingSettings()
        val failure = assertFailsWith<IllegalStateException> { library.choosing(settings, settings.copy(interfaceFont = LatinFont.Literata)) }
        assertTrue(failure.message!!.contains("Literata"))
        assertTrue(failure.message!!.contains("not installed"))
    }
}
