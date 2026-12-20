package com.example.quran.core.settings

import com.example.quran.core.data.TanzilMetadataParser
import com.example.quran.core.model.AyahRef
import com.example.quran.core.personal.*
import com.example.quran.core.prayer.*
import com.example.quran.core.prayer.model.*
import com.example.quran.core.prayer.place.PrayerPlace
import com.example.quran.core.settings.portable.*
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.*

class PortableFileTest {
    private val metadata = TanzilMetadataParser.parse(
        File(System.getProperty("quran.assets.dir"), "Text/Tanzil/quran-data.xml").readBytes().decodeToString(throwOnInvalidSequence = true)
    )

    private fun store(): SettingsStore = createSettingsStore(
        File(kotlin.io.path.createTempDirectory("portable").toFile(), "test.preferences_pb").absolutePath
    )

    @Test fun settingsArePortableWithoutPrivateGroups() = runBlocking {
        val old = store()
        val data = createJvmPersonalData()
        val point = PrayerPlace("Private address", "Private country", Coordinates(52.5, 13.4), "Europe/Berlin")
        val saved = data.prayerPlaces.create(point, PrayerAdjustments(asr = 8))
        old.prayer.save(PrayerSettings(place = point, savedPlaceId = saved.id, clock = ClockStyle.Hours12))
        old.saveSettings(ReadingSettings(arabicSize = 36f))
        old.saveRecentSearches(listOf("Private search"))
        old.savePosition(AyahRef(36, 52))
        val settings = old.portableSettings(data.prayerPlaces)
        val file = PortableFile(1, 200, settings = settings, notifications = DeviceChoices("test", "test"))
        val encoded = file.encode()
        assertFalse(encoded.contains("Private"))
        assertFalse(encoded.contains(saved.id))
        assertFalse(encoded.contains("Europe/Berlin"))
        assertFalse(encoded.contains("last_ayah"))
        val recovered = PortableFile.decode(encoded)
        recovered.validate(metadata)
        val destination = store()
        val fresh = createJvmPersonalData()
        destination.savePosition(AyahRef(36, 37))
        destination.applyPortable(recovered.settings, null, null, null, fresh.prayerPlaces)
        assertEquals(36f, destination.load().settings.arabicSize)
        assertEquals(AyahRef(36, 37), destination.load().lastPosition)
        assertNull(destination.prayer.load(fresh.prayerPlaces).place)
        assertEquals(ClockStyle.Hours12, destination.prayer.load().clock)
        val places = old.portablePlaces(data.prayerPlaces)
        val active = places.includeIn(fresh.prayerPlaces)
        assertNotEquals(saved.id, active?.id)
        destination.applyPortable(null, AyahRef(36, 52), null, active, fresh.prayerPlaces)
        assertEquals(point, destination.prayer.load(fresh.prayerPlaces).place)
        assertEquals(8, destination.prayer.load(fresh.prayerPlaces).adjustments.asr)
        places.includeIn(fresh.prayerPlaces)
        assertEquals(1, fresh.prayerPlaces.all().size)
        assertEquals(AyahRef(36, 52), destination.load().lastPosition)
    }

    @Test fun rejectsUnknownAndInvalidFieldsBeforeWriting() = runBlocking {
        val source = store()
        val fields = source.portableSettings()
        fields.validate()
        val foreign = fields.copy(text = fields.text + ("recent_searches" to "hidden"))
        assertFails { foreign.validate() }
        val invalid = PortableFile(1, 1, position = "2:287")
        assertFails { invalid.validate(metadata) }
        assertFails { PortableFile(2, 1).validate(metadata) }
        assertFails { PortableFile(1, 1, places = PlacesCopy(emptyList(), 1)).validate(metadata) }
        assertNull(source.load().lastPosition)
    }
}
