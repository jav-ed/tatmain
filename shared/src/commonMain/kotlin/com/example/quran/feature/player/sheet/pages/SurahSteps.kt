package com.example.quran.feature.player.sheet.pages

import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.model.SurahInfo

/**
 * The surahs the player goes to in one touch from the one that plays: the one before and the one after. A step that has no surah is null, as at the ends of the Quran. The rest, the next of each
 * place of revelation and any surah, are in the sheet "Go to a surah".
 */
data class SurahSteps(val previous: SurahInfo?, val next: SurahInfo?) {
    companion object {
        fun of(metadata: QuranMetadata, surah: Int) = SurahSteps(
            previous = metadata.surahs.getOrNull(surah - 2),
            next = metadata.surahs.getOrNull(surah),
        )
    }
}
