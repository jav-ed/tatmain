package com.example.quran.feature.prayer.qibla

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.quran.core.prayer.place.LocateProblem
import com.example.quran.core.prayer.place.LocateResult

/** Navigation owns this memory. No coordinates, sensor, permission launcher or Activity enter saved state. */
internal class QiblaSession : ViewModel() {
    sealed interface Source {
        data object Saved : Source
        data object Interrupted : Source
        data object Expired : Source
        data class Failure(val problem: LocateProblem) : Source
        data class Reading(val fix: LocateResult.Found, val received: Long) : Source {
            fun remaining(now: Long): Long {
                val age = now - received
                return if (age in 0L until 300L) 300L - age else 0L
            }
        }
    }

    var source by mutableStateOf<Source>(Source.Saved)
        private set

    fun useSaved() { source = Source.Saved }

    // If the host disappears during a permission prompt, never resume guidance from a different city.
    fun startCheck() { source = Source.Interrupted }

    fun finishCheck(result: LocateResult, now: Long) {
        source = when (result) {
            is LocateResult.Found -> Source.Reading(result, now)
            is LocateResult.Failed -> Source.Failure(result.problem)
        }
    }

    fun checkExpiry(now: Long) {
        val reading = source as? Source.Reading ?: return
        if (reading.remaining(now) == 0L) expire(reading)
    }

    fun expire(reading: Source.Reading) {
        if (reading === source) source = Source.Expired
    }
}
