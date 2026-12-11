package com.example.quran.core.dua

import com.example.quran.core.model.SavedPassage

/**
 * One dua of the section. The [title] is the words the section gives it, [categoryId] the category it stands in. Two kinds, kept apart because their text comes from different places
 * (Project_Manag/Docs/Dua/plan.md); and one more question that is asked of every dua whatever its kind, whose choice it is ([origin]):
 */
sealed interface Dua {
    val id: String
    val categoryId: String
    val title: String

    /** A provider's list or ours. No dua is built without saying it, see [Origin]. */
    val origin: Origin

    /**
     * A dua that is made of ayat of the Quran: one passage, or several the provider groups under one name ("Duas for forgiveness"). It holds only the [passages]: the Arabic and the
     * translation are read from the Quran text of the reader, exactly as imported, so no Quran text is ever stored with the duas (Project_Manag/Docs/Decisions/quran_Text_Boundary.md).
     */
    data class FromQuran(
        override val id: String,
        override val categoryId: String,
        override val title: String,
        val passages: List<SavedPassage>,
        override val origin: Origin,
    ) : Dua {
        init {
            checkHeader(id, categoryId, title)
            require(passages.isNotEmpty()) { "The dua $id has no passage of the Quran" }
        }
    }

    /**
     * A dua of the Sunnah. [arabic] and [translation] are kept exactly as the chosen source gives them (never trimmed or changed), [source] says where to look it up, and [count] how many
     * times it is said, or null where the hadith names no number: the reader then counts freely and the app invents none. The translation is optional: a source we may show only in Arabic
     * is shown in Arabic. For a dua of ours ([Origin.Ours]) the [translation] is our own plain meaning and never a translation of the hadith, and the [virtue] is our short line on what the
     * hadith named in [source] says the dua is worth; both are the owner's to read. A provider's dua has no virtue.
     */
    data class FromSunnah(
        override val id: String,
        override val categoryId: String,
        override val title: String,
        val arabic: String,
        val translation: String?,
        val virtue: String?,
        val source: DuaSource,
        val count: Int?,
        override val origin: Origin,
    ) : Dua {
        init {
            checkHeader(id, categoryId, title)
            require(arabic.isNotBlank()) { "The dua $id has no Arabic wording" }
            require(translation == null || translation.isNotBlank()) { "The dua $id has an empty translation" }
            require(virtue == null || virtue.isNotBlank()) { "The dua $id has an empty line on its worth" }
            require(count == null || count >= 1) { "The dua $id is said $count times, it must be 1 or more" }
        }
    }
}

private fun checkHeader(id: String, categoryId: String, title: String) {
    requireDuaId("dua", id)
    requireDuaId("category", categoryId)
    require(title.isNotBlank()) { "The dua $id has no title" }
}
