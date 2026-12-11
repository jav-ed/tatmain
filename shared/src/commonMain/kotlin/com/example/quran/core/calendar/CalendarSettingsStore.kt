package com.example.quran.core.calendar

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.quran.core.calendar.count.HijriCount
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * The choices of the Islamic calendar (the way of counting, the adjustment in days, the first day of the week) in the same small file as the reading choices, under keys of their own.
 * Nothing saved is the first launch and gives the defaults of [CalendarSettings]. Once anything is saved the whole block is there: a part of it or a name that no longer exists is
 * broken data and stops the load, like the other settings. The one exception is the calendar that leads, which came later: a file saved before it has the three older values and reads
 * as the default, the Hijri date first.
 */
class CalendarSettingsStore(private val dataStore: DataStore<Preferences>) {

    fun observe() = dataStore.data.map(::read).distinctUntilChanged()
    suspend fun load(): CalendarSettings = observe().first()

    private fun read(saved: Preferences): CalendarSettings {
        val present = ALL.count { it in saved }
        if (present == 0) return CalendarSettings()
        check(present == ALL.size) { "The saved calendar choices are incomplete ($present of ${ALL.size} values)" }
        return CalendarSettings(
            count = HijriCount.valueOf(saved[COUNT]!!),
            adjustmentDays = saved[ADJUSTMENT]!!,
            weekStart = WeekStart.valueOf(saved[WEEK_START]!!),
            // Migration for files saved before the lead was a choice: they read as the default.
            lead = saved[LEAD]?.let(DateLead::valueOf) ?: CalendarSettings().lead,
        )
    }

    suspend fun save(settings: CalendarSettings) {
        dataStore.edit { saved ->
            saved[COUNT] = settings.count.name
            saved[ADJUSTMENT] = settings.adjustmentDays
            saved[WEEK_START] = settings.weekStart.name
            saved[LEAD] = settings.lead.name
        }
    }

    private companion object {
        val COUNT = stringPreferencesKey("calendar_count")
        val ADJUSTMENT = intPreferencesKey("calendar_adjustment_days")
        val WEEK_START = stringPreferencesKey("calendar_week_start")
        val LEAD = stringPreferencesKey("calendar_lead")

        // The lead is not in this list on purpose: see the migration in load.
        val ALL = listOf(COUNT, ADJUSTMENT, WEEK_START)
    }
}
