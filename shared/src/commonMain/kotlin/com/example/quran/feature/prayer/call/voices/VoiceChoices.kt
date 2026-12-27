package com.example.quran.feature.prayer.call.voices

import com.example.quran.core.prayer.model.PrayerNames
import com.example.quran.core.language.words.PrayerCallPageText
import com.example.quran.core.language.words.SharedStatesText
import com.example.quran.feature.prayer.call.CallPageWords
import com.example.quran.core.download.model.joinedWithAnd
import com.example.quran.core.prayer.adhan.AdhanVoice
import com.example.quran.core.prayer.call.CallKind
import com.example.quran.core.prayer.call.CallSettings
import com.example.quran.core.prayer.model.Prayer

// Bulk actions use only the reviewed prayers. The separate Fajr option always requires an explicit choice.
internal fun AdhanVoice.reviewedPrayers(): List<Prayer> = CallSettings.CALLED.filter { supports(it) }
internal fun AdhanVoice.fits(): List<Prayer> = CallSettings.CALLED.filter { canChooseFor(it) }

/** The prayers that use this voice now. */
internal fun CallSettings.usingVoice(voice: AdhanVoice): List<Prayer> = voice.fits().filter { kindOf(it) == CallKind.Adhan && voiceIds[it] == voice.id }

/** What a prayer has now, in the words of the choose step: Off, a quiet notice or the name of its voice. A saved voice that the catalogue does not know is a hard error, as it is everywhere else. */
internal fun CallSettings.nowWords(prayer: Prayer, voices: List<AdhanVoice>): String = when (kindOf(prayer)) {
    CallKind.Off -> SharedStatesText.off
    CallKind.Notice -> PrayerCallPageText.quietNotice
    CallKind.Adhan -> {
        val id = checkNotNull(voiceIds[prayer]) { "$prayer plays an adhan but has no voice, ${this}" }
        checkNotNull(voices.firstOrNull { it.id == id }) { "Saved adhan '$id' for $prayer is absent from the reviewed catalogue" }.name
    }
}

/** The one change of this page: these prayers use this voice. An ineligible prayer is a hard error, never skipped. */
internal fun CallSettings.useVoice(voice: AdhanVoice, prayers: Collection<Prayer>): CallSettings {
    require(prayers.isNotEmpty()) { "A voice is used for at least one prayer" }
    prayers.forEach { require(voice.canChooseFor(it)) { "Adhan '${voice.id}' is not reviewed for $it" } }
    return prayers.fold(this) { settings, prayer -> settings.withVoice(prayer, voice.id) }
}

/** What the voice in hand is for, said once above its buttons: the prayers it fits, and that the prayer in front of the reader is not one of them. */
internal fun fitWords(voice: AdhanVoice, context: Prayer?): String {
    if (voice.optionalForFajr(context)) return PrayerCallPageText.standardAdhan(CallPageWords.FAJR_NOTE)
    val fits = voice.reviewedPrayers()
    val names = fits.map { PrayerNames.title(it) }.joinedWithAnd()
    return if (context != null && context !in fits) PrayerCallPageText.forNot(names, PrayerNames.title(context)) else PrayerCallPageText.forPrayers(names)
}

/** Existing assignments stay checked. Only an unassigned prayer can be added in the picker. */
internal fun CallSettings.availablePrayers(voice: AdhanVoice): List<Prayer> =
    voice.fits() - usingVoice(voice).toSet()

/** Opening the library never opts anyone into multiple calls. Only preselect an explicit prayer. */
internal fun startingTicks(voice: AdhanVoice, context: Prayer?): Set<Prayer> = when {
    context == null -> emptySet()
    voice.canChooseFor(context) -> setOf(context)
    else -> emptySet()
}

/** The words of the foot of the step: what is chosen, and under it what that replaces. */
internal fun chosenWords(chosen: List<Prayer>, settings: CallSettings, voices: List<AdhanVoice>): Pair<String, String> = when (chosen.size) {
    0 -> PrayerCallPageText.noneChosen to PrayerCallPageText.tick
    1 -> PrayerNames.title(chosen.single()) to PrayerCallPageText.now(settings.nowWords(chosen.single(), voices))
    else -> PrayerCallPageText.prayerCount(chosen.size) to chosen.map { PrayerNames.title(it) }.joinedWithAnd()
}
