package com.example.quran.core.prayer.adhan

import com.example.quran.core.download.model.License
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.core.prayer.call.CallSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Benefit 8/10: wrong source/size/licence or a missed-call boundary must not silently become playable audio. Execution remains paused. */
class AdhanModelsTest {
    private fun row(id: String, license: String = "CC0", bytes: Int = 123, start: Int = 0, prayers: String = "DHUHR,ASR,MAGHRIB,ISHA", duration: Int = 150_000) = listOf(id, "Example voice", license, "Audio/Adhan/$id.ogg",
        "a".repeat(64), bytes.toString(), "https://assets.example.invalid/objects/${"a".repeat(64)}/$id.ogg",
        "objects/${"a".repeat(64)}/$id.ogg", "https://commons.wikimedia.org/wiki/File:Example", "Example author", start.toString(), prayers,
        "Example original title", "Example processing notice", duration.toString()).joinToString("|")

    @Test
    fun recordingRightsAndOriginalIdentitiesStayDistinctFromFajrSupport() {
        val voices = AdhanVoices.parse(row("first") + "\n" + row("second", "CC BY-SA 4.0") + "\n" + row("third", "CC BY 3.0"))
        assertEquals(listOf(License.CC0, License.CCBySa, License.CCBy), voices.map { it.pack.license })
        assertTrue(voices.all { it.supports(Prayer.DHUHR) })
        assertFalse(voices.any { it.supports(Prayer.FAJR) })
        assertFalse(voices.any { it.pack.provider.islamicInstitution })
        assertEquals("Downloads/adhan/first.ogg", voices.first().pack.files.single().path)
    }

    @Test
    fun duplicateUnreviewedOrUnboundedVoicesAreHardErrors() {
        assertFailsWith<IllegalArgumentException> { AdhanVoices.parse(row("same") + "\n" + row("same")) }
        assertFailsWith<IllegalStateException> { AdhanVoices.parse(row("unknown", "Unknown licence")) }
        assertFailsWith<IllegalArgumentException> { AdhanVoices.parse(row("large", bytes = 8_000_001)) }
        assertFailsWith<IllegalArgumentException> { AdhanVoices.parse(row("early", start = -1)) }
        assertFailsWith<IllegalArgumentException> { AdhanVoices.parse(row("late", start = 60_001)) }
        assertFailsWith<IllegalArgumentException> { AdhanVoices.parse(row("sunrise", prayers = "SUNRISE")) }
        assertFailsWith<IllegalArgumentException> { AdhanVoices.parse(row("duplicate", prayers = "FAJR,FAJR")) }
        assertFailsWith<IllegalArgumentException> { AdhanVoices.parse(row("blink", duration = 999)) }
        assertFailsWith<IllegalArgumentException> { AdhanVoices.parse(row("cut", start = 3900, duration = 3900)) }
    }

    @Test
    fun aVoiceFromAlAdhanIsHeldBySizeComesOnlyFromItsCdnAndThanksItWithTheMuezzin() {
        fun line(address: String = "https://cdn.aladhan.com/audio/adhans/a1.mp3", start: Int = 7900) =
            "aladhan-a1|Example name|Example muezzin|Example title|$address|3418938|213682|$start|DHUHR,ASR,MAGHRIB,ISHA"
        val voice = AlAdhanVoices.parse("# a head line\n" + line()).single()
        val file = voice.pack.files.single()
        assertEquals(null, file.sha256)
        assertEquals(3_418_938L, file.bytes)
        assertEquals("Downloads/adhan/aladhan-a1.mp3", file.path)
        assertEquals(listOf("AlAdhan", "Example muezzin"), voice.pack.thanked)
        assertTrue(voice.pack.provider.islamicInstitution)
        assertEquals(205_782, voice.lengthMs)
        assertFailsWith<IllegalArgumentException> { AlAdhanVoices.parse(line("https://example.com/a1.mp3")) }
        assertFailsWith<IllegalArgumentException> { AlAdhanVoices.parse(line(start = 213_682)) }
        assertFailsWith<IllegalArgumentException> { AlAdhanVoices.parse(line() + "\n" + line()) }
    }

    @Test
    fun fajrSupportAndOpeningBelongToTheExactRecording() {
        val voice = AdhanVoices.parse(row("fajr", start = 3900, prayers = "FAJR")).single()
        assertTrue(voice.supports(Prayer.FAJR))
        assertFalse(voice.supports(Prayer.DHUHR))
        assertEquals(3900, voice.startMs)
        // The reader hears the recording from its reviewed opening on, so its length is what is left after the opening.
        assertEquals(150_000, voice.durationMs)
        assertEquals(146_100, voice.lengthMs)
        assertEquals("Fajr", voice.pack.detail)
        AdhanVoices.requireChoices(CallSettings().withVoice(Prayer.FAJR, "fajr"), listOf(voice))
        assertFailsWith<IllegalStateException> { AdhanVoices.requireChoices(CallSettings().withVoice(Prayer.DHUHR, "fajr"), listOf(voice)) }
        assertFailsWith<IllegalStateException> { AdhanVoices.requireChoices(CallSettings().withVoice(Prayer.FAJR, "unknown"), listOf(voice)) }
        requireAdhanStartPosition(3900, 3900, 248_000)
        requireAdhanStartPosition(3900, 4150, 248_000)
        assertFailsWith<IllegalStateException> { requireAdhanStartPosition(3900, 0, 248_000) }
        assertFailsWith<IllegalStateException> { requireAdhanStartPosition(3900, 4151, 248_000) }
        assertFailsWith<IllegalStateException> { requireAdhanStartPosition(3900, 3900, 3900) }
    }

    @Test
    fun aCallHasOneMinuteToStartAndNeverCatchesUpAfterThat() {
        requireTimelyAdhan(1_000, 998)
        requireTimelyAdhan(1_000, 1_060)
        assertFailsWith<IllegalStateException> { requireTimelyAdhan(1_000, 997) }
        assertFailsWith<IllegalStateException> { requireTimelyAdhan(1_000, 1_061) }
    }
}
