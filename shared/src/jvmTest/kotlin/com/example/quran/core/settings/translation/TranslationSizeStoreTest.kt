package com.example.quran.core.settings.translation

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.core.settings.SettingsStore
import com.example.quran.core.settings.withTranslationMovedUp
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** Benefit 8/10: protects upgrade behavior and rejects corrupt persisted sizes; it never reads Quran text. */
class TranslationSizeStoreTest {
    private fun dataStore() = PreferenceDataStoreFactory.create(produceFile = {
        File.createTempFile("translation-sizes", ".preferences_pb").apply { delete(); deleteOnExit() }
    })

    @Test
    fun anOlderFileKeepsFollowingTheSharedSize() = runBlocking {
        val store = SettingsStore(dataStore())
        store.saveSettings(ReadingSettings(translationSize = 21f))
        val sizes = store.translationSizes.load()
        assertEquals(emptyMap(), sizes.overrides)
        assertEquals(21f, sizes.sizeFor("de.aburida", store.load().settings.translationSize))
    }

    @Test
    fun readingSettingsAndOrderChangesDoNotOverwriteSourceSizes() = runBlocking {
        val store = SettingsStore(dataStore())
        val chosen = AdditionalTranslationSizes(mapOf("de.aburida" to 19f, "ur.jalandhry" to 25f))
        store.translationSizes.save(chosen)
        val settings = ReadingSettings(extraTranslationIds = listOf("de.aburida", "ur.jalandhry"))
        store.saveSettings(settings.withTranslationMovedUp("de.aburida"))
        assertEquals(chosen, store.translationSizes.load())
        store.saveSettings(ReadingSettings())
        store.saveSettings(settings)
        assertEquals(chosen, store.translationSizes.load())
    }

    @Test
    fun resettingOneSourceKeepsTheOtherAndAnEmptyChoiceStaysEmpty() = runBlocking {
        val store = TranslationSizeStore(dataStore())
        val sizes = AdditionalTranslationSizes(mapOf("de.aburida" to 19f, "ur.jalandhry" to 25f))
        store.save(sizes.followingSharedSize("de.aburida"))
        assertEquals(mapOf("ur.jalandhry" to 25f), store.load().overrides)
        assertEquals(23f, store.load().sizeFor("de.aburida", 23f))
        store.save(AdditionalTranslationSizes())
        assertEquals(AdditionalTranslationSizes(), store.load())
    }

    @Test
    fun malformedRowsAndDuplicateSourcesStopLoading() = runBlocking {
        for (encoded in listOf("de.aburida", "de.aburida\t19\textra", "de.aburida\t19\nde.aburida\t21", "de.aburida\tnonsense")) {
            val data = dataStore()
            data.edit { it[stringPreferencesKey("additional_translation_sizes_v1")] = encoded }
            assertFailsWith<IllegalStateException>(encoded) { TranslationSizeStore(data).load() }
        }
    }

    @Test
    fun invalidIdsNonFiniteAndOutOfRangeValuesStopLoading() = runBlocking {
        for (encoded in listOf("\t19", "bad id\t19", "de.aburida\tNaN", "de.aburida\tInfinity", "de.aburida\t12", "de.aburida\t29")) {
            val data = dataStore()
            data.edit { it[stringPreferencesKey("additional_translation_sizes_v1")] = encoded }
            assertFailsWith<IllegalArgumentException>(encoded) { TranslationSizeStore(data).load() }
        }
    }

    @Test
    fun pinchingScalesOnlyVisibleCustomSizesAndKeepsTheirBounds() {
        val sizes = AdditionalTranslationSizes(mapOf("de.aburida" to 19f, "ur.jalandhry" to 25f))
        val zoomed = sizes.zoomed(listOf("de.aburida", "en.sahih"), 2f)
        assertEquals(mapOf("de.aburida" to 28f, "ur.jalandhry" to 25f), zoomed.overrides)
        assertEquals(13f, zoomed.zoomed(listOf("de.aburida"), 0.1f).overrides["de.aburida"])
        assertFailsWith<IllegalArgumentException> { sizes.zoomed(listOf("de.aburida"), Float.NaN) }
    }
}
