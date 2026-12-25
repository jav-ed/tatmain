package com.example.quran.core.design.typography

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.example.quran.core.model.text.ArabicScript
import com.example.quran.resources.Res
import com.example.quran.resources.alquran_neo_indopak
import com.example.quran.resources.amiri_quran
import com.example.quran.resources.kfgqpc_hafs_nastaleeq
import com.example.quran.resources.kfgqpc_uthmanic_hafs
import org.jetbrains.compose.resources.Font

/**
 * The Arabic styles the reader can choose between (features R5 and R18): a font and the [script] it is made for. A font only changes how the imported text
 * looks, never what it says, but a script is a text of its own, so a style is always the pair and a font can never meet the wrong text
 * ([Decisions](Project_Manag/Docs/Decisions/arabic_Scripts.md)). Licenses: Quran_Resources: Project_Manag/Docs/Internal/Categories/Fonts/quranic_Register.md
 */
enum class ArabicFont(val displayName: String, val script: ArabicScript) {
    /** Amiri Quran, SIL Open Font License: the Naskh face made for Quranic text. */
    AmiriQuran("Amiri Quran", ArabicScript.Madani),

    /** KFGQPC Uthmanic Script Hafs from the King Fahd Complex: the look of the Madinah Mushaf. Used unmodified. */
    UthmanicHafs("Uthmanic Hafs", ArabicScript.Madani),

    /** AlQuran Neo by QuranWBW.com, made for its own Indo-Pak text. Used unmodified, and by its permission for that text only: never for a name, a dua, a title or another text. */
    AlQuranNeo("AlQuran Neo", ArabicScript.IndoPakSigns),
    ;

    /** The style for the Madani text wherever that is what a page shows whatever the reader reads in (the search results): a font never meets a text it was not made for. */
    val madani: ArabicFont get() = if (script == ArabicScript.Madani) this else AmiriQuran

    companion object {
        val choices: List<ArabicFont> = entries

        // Devices from before 2026-12-03 may still store the retired style. Unknown names remain errors.
        fun fromSaved(name: String): ArabicFont = if (name == "HafsNastaleeq") AlQuranNeo else valueOf(name)
    }
}

/** The Compose font family for a choice. Loading a font resource needs a composition, hence @Composable. */
@Composable
fun ArabicFont.family(): FontFamily = when (this) {
    ArabicFont.AmiriQuran -> FontFamily(Font(Res.font.amiri_quran))
    ArabicFont.UthmanicHafs -> FontFamily(Font(Res.font.kfgqpc_uthmanic_hafs))
    ArabicFont.AlQuranNeo -> FontFamily(Font(Res.font.alquran_neo_indopak))
}

/** AlQuran Neo stays with its own edition. Names and headings use a separate typeface. */
@Composable
fun ArabicFont.wordsFamily(): FontFamily =
    if (this == ArabicFont.AlQuranNeo) FontFamily(Font(Res.font.kfgqpc_hafs_nastaleeq)) else family()
