package com.example.quran.viewmodel.prayer

import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.core.prayer.PrayerSettingsStore
import com.example.quran.core.prayer.model.PrayerAdjustments
import com.example.quran.core.prayer.place.PrayerPlace
import com.example.quran.core.prayer.place.saved.PrayerPlaces
import com.example.quran.core.prayer.place.saved.SavedPrayerPlace
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Serializes place/profile changes with shared settings, so rapid taps cannot restore an older selection or overwrite another place's minutes. */
class PrayerChoices(private val store: PrayerSettingsStore, private val source: PrayerPlaces, private val scope: CoroutineScope) {
    private val current = MutableStateFlow(PrayerSettings())
    val state = current.asStateFlow()
    private val records = MutableStateFlow<List<SavedPrayerPlace>>(emptyList())
    val places = records.asStateFlow()
    private val mutex = Mutex()
    private var loaded = false

    suspend fun load() {
        check(!loaded) { "Prayer choices were loaded twice" }
        val settings = migratePrayerPlace(store.load(source), source, store)
        records.value = source.all()
        current.value = settings
        loaded = true
    }

    fun update(change: (PrayerSettings) -> PrayerSettings) = enqueue {
        val before = current.value
        val updated = change(before)
        check(updated.place == before.place && updated.savedPlaceId == before.savedPlaceId) { "Use saved-place selection to change the prayer location" }
        if (updated.adjustments != before.adjustments) {
            val id = checkNotNull(before.savedPlaceId) { "Choose a saved prayer place before changing its minutes" }
            val record = live(id)
            source.update(id, record.label, updated.adjustments)
        }
        persist(updated)
    }

    fun add(place: PrayerPlace) = enqueue {
        // Picking an already saved point selects its existing profile and retains the reader's label and minutes.
        val existing = source.all().firstOrNull { it.place.coordinates == place.coordinates && it.place.zoneId == place.zoneId }
        val initial = if (records.value.isEmpty() && current.value.place == null) current.value.adjustments else PrayerAdjustments()
        val saved = existing ?: source.create(place, initial)
        persist(current.value.copy(place = saved.place, adjustments = saved.adjustments, savedPlaceId = saved.id))
    }

    fun select(id: String) = enqueue {
        val selected = live(id)
        persist(current.value.copy(place = selected.place, adjustments = selected.adjustments, savedPlaceId = selected.id))
    }

    fun rename(id: String, label: String) = enqueue {
        val before = live(id)
        source.update(id, label, before.adjustments)
        records.value = source.all()
    }

    fun remove(id: String) = enqueue {
        live(id)
        // Clear the reference first, so interruption can never leave DataStore pointing at a removed record.
        if (current.value.savedPlaceId == id) persist(current.value.copy(place = null, adjustments = PrayerAdjustments(), savedPlaceId = null))
        source.remove(id)
        records.value = source.all()
    }

    private suspend fun live(id: String): SavedPrayerPlace = checkNotNull(source.find(id)) { "Saved prayer place is missing or removed: id=$id" }

    private suspend fun persist(settings: PrayerSettings) {
        store.save(settings)
        records.value = source.all()
        current.value = settings
    }

    private fun enqueue(action: suspend () -> Unit) = scope.launch {
        mutex.withLock {
            check(loaded) { "Prayer choices cannot change before loading" }
            action()
        }
    }
}
