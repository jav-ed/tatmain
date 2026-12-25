package com.example.quran.core.settings

import com.example.quran.core.model.translation.TranslationChoice

/** The most translations shown under the Arabic at once: the chosen one and two more (feature R7). */
const val MAX_SHOWN_TRANSLATIONS = 3

/** The translations shown under the Arabic in the order they are shown: the chosen one first, then the more ones. */
val ReadingSettings.shownTranslationIds: List<String> get() = listOfNotNull(translationId) + extraTranslationIds

/** These settings with the translations in this order: the first becomes the chosen translation and the rest the more ones. No ids is no translation. */
fun ReadingSettings.withShownTranslations(ids: List<String>): ReadingSettings = copy(translationId = ids.firstOrNull(), extraTranslationIds = ids.drop(1))

/**
 * These settings without the translations that are not among [choices]: a downloaded translation that was taken off the phone cannot be shown any more.
 * The ones that remain keep their order, so the next one takes the place of a chosen one that went.
 */
fun ReadingSettings.withoutMissing(choices: List<TranslationChoice>): ReadingSettings {
    val known = choices.map { it.id }.toSet()
    val kept = shownTranslationIds.filter { it in known }
    return if (kept.size == shownTranslationIds.size) this else withShownTranslations(kept)
}

/**
 * The reader picks the translation to read in the picker (feature S1). No translation takes the more ones away too, because they hang on the
 * chosen one. A translation that was one of the more ones becomes the chosen one and is not shown twice.
 */
fun ReadingSettings.withChosenTranslation(id: String?): ReadingSettings =
    if (id == null) withShownTranslations(emptyList()) else withShownTranslations(listOf(id) + extraTranslationIds.filter { it != id })

/** One more translation at the end. Adding one that is shown already, or going past [MAX_SHOWN_TRANSLATIONS], is a mistake of the caller. */
fun ReadingSettings.withTranslationAdded(id: String): ReadingSettings {
    check(translationId != null) { "A translation cannot be added while none is chosen" }
    check(id !in shownTranslationIds) { "The translation $id is shown already" }
    check(shownTranslationIds.size < MAX_SHOWN_TRANSLATIONS) { "At most $MAX_SHOWN_TRANSLATIONS translations are shown" }
    return withShownTranslations(shownTranslationIds + id)
}

/** A shown translation taken out. The first one going makes the next one the chosen translation. */
fun ReadingSettings.withTranslationRemoved(id: String): ReadingSettings {
    check(id in shownTranslationIds) { "The translation $id is not shown" }
    return withShownTranslations(shownTranslationIds - id)
}

/** A shown translation one place earlier. The second one moving up takes the first place, so it becomes the chosen translation. */
fun ReadingSettings.withTranslationMovedUp(id: String): ReadingSettings {
    val order = shownTranslationIds
    val index = order.indexOf(id)
    check(index > 0) { "The translation $id cannot move up" }
    return withShownTranslations(order.toMutableList().apply { this[index] = this[index - 1]; this[index - 1] = id })
}
