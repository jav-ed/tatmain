// ORIGIN: ours. The choice, the titles and the plain words here are the app maker's own, not a provider's.
// The Arabic wording is the phrase as the named hadith gives it: pasted by the owner, never typed or changed by an agent.
// Rules and the register: Project_Manag/Docs/Dua/Short_Duas/marking_Ours.md
package com.example.quran.core.dua.ours

import com.example.quran.core.dua.Dua
import com.example.quran.core.dua.DuaCategory

/** What a build does with a row the owner has not checked yet: a test build shows it (marked as a draft), a public build stops, see [OwnDuaRules]. */
enum class Drafts { Allowed, Refused }

/**
 * The short duas of ours, read from their own file and checked on their own before they are joined with a provider's list. Every dua here is stamped [com.example.quran.core.dua.Origin.Ours].
 * [drafts] are the ids of the rows the owner has not checked yet, so that a test build can mark them: a dua itself does not carry a status.
 */
class OwnDuas(val category: DuaCategory, val duas: List<Dua.FromSunnah>, val drafts: Set<String>)
