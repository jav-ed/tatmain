package com.example.quran.feature.prayer.call.voices

import com.example.quran.core.download.model.joinedWithAnd
import com.example.quran.core.prayer.adhan.AdhanVoice
import com.example.quran.core.prayer.call.CallKind
import com.example.quran.core.prayer.call.CallSettings
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.feature.prayer.PrayerNames

/*
 * What choosing a voice means, apart from any screen: for which prayers a voice can be used, what each prayer has now, and the one change that uses a voice for some prayers. A voice is
 * reviewed for the prayers of its recording (a Fajr voice is not for Dhuhr and the other way round), so there is no voice for all five and "all" always means all it fits.
 */

/** The prayers this voice is reviewed for, in the order of the day. */
internal fun AdhanVoice.fits(): List<Prayer> = CallSettings.CALLED.filter { supports(it) }

/** The prayers that use this voice now. */
internal fun CallSettings.usingVoice(voice: AdhanVoice): List<Prayer> = voice.fits().filter { kindOf(it) == CallKind.Adhan && voiceIds[it] == voice.id }

/** What a prayer has now, in the words of the choose step: Off, a quiet notice or the name of its voice. A saved voice that the catalogue does not know is a hard error, as it is everywhere else. */
internal fun CallSettings.nowWords(prayer: Prayer, voices: List<AdhanVoice>): String = when (kindOf(prayer)) {
    CallKind.Off -> "Off"
    CallKind.Notice -> "Quiet notice"
    CallKind.Adhan -> {
        val id = checkNotNull(voiceIds[prayer]) { "$prayer plays an adhan but has no voice, ${this}" }
        checkNotNull(voices.firstOrNull { it.id == id }) { "Saved adhan '$id' for $prayer is absent from the reviewed catalogue" }.name
    }
}

/** The one change of this page: these prayers use this voice. A prayer the voice is not reviewed for is a hard error, never skipped. */
internal fun CallSettings.useVoice(voice: AdhanVoice, prayers: Collection<Prayer>): CallSettings {
    require(prayers.isNotEmpty()) { "A voice is used for at least one prayer" }
    prayers.forEach { require(voice.supports(it)) { "Adhan '${voice.id}' is not reviewed for $it" } }
    return prayers.fold(this) { settings, prayer -> settings.withVoice(prayer, voice.id) }
}

/** What the voice in hand is for, said once above its buttons: the prayers it fits, and that the prayer in front of the reader is not one of them. */
internal fun fitWords(voice: AdhanVoice, context: Prayer?): String {
    val fits = voice.fits()
    val names = fits.map { PrayerNames.title(it) }.joinedWithAnd()
    return if (context != null && context !in fits) "For $names, not ${PrayerNames.title(context)}" else "For $names"
}

/** What the pill of the player says about the voice in hand and the prayer in front of the reader. */
internal sealed interface BarUse {
    /** The prayer already has this voice. */
    data class InUse(val prayer: Prayer) : BarUse

    /** One press uses it for the prayer in front of the reader. */
    data class Offer(val prayer: Prayer) : BarUse

    /** There is no prayer in front of the reader, or the voice is not for it: the press asks which prayers. */
    data object Ask : BarUse
}

internal fun barUse(voice: AdhanVoice, context: Prayer?, settings: CallSettings): BarUse = when {
    context == null || !voice.supports(context) -> BarUse.Ask
    context in settings.usingVoice(voice) -> BarUse.InUse(context)
    else -> BarUse.Offer(context)
}

/** The prayers that are ticked when the step opens: the one in front of the reader if the voice fits it, otherwise, with none in front, every prayer it fits. */
internal fun startingTicks(voice: AdhanVoice, context: Prayer?): Set<Prayer> = when {
    context == null -> voice.fits().toSet()
    voice.supports(context) -> setOf(context)
    else -> emptySet()
}

/** The words of the foot of the step: what is chosen, and under it what that replaces. */
internal fun chosenWords(chosen: List<Prayer>, settings: CallSettings, voices: List<AdhanVoice>): Pair<String, String> = when (chosen.size) {
    0 -> "No prayer chosen" to "Tick the prayers this voice is for."
    1 -> PrayerNames.title(chosen.single()) to "Now: ${settings.nowWords(chosen.single(), voices)}"
    else -> "${chosen.size} prayers" to chosen.map { PrayerNames.title(it) }.joinedWithAnd()
}
