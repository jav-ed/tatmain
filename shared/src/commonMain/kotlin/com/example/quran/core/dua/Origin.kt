package com.example.quran.core.dua

/**
 * Whose choice a dua is. [Provider] is a list we imported and do not edit (today the 101 duas of Quran.com); [Ours] is the app maker's own choice and plain words, with the Arabic wording pasted
 * by the owner (Project_Manag/Docs/Dua/Short_Duas/marking_Ours.md). There is no default anywhere, on purpose: whoever builds a [Dua] has to say, so ours can never pass as a provider's and a
 * provider's can never be edited as if it were ours. The origin says whose choice the dua is; where its text comes from is the kind of dua ([Dua.FromQuran], [Dua.FromSunnah]).
 */
enum class Origin(val label: String) {
    Provider("a dua of the provider's list"),
    Ours("a dua of ours"),
}
