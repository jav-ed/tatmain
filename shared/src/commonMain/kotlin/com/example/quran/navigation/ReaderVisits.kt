package com.example.quran.navigation

import androidx.navigation3.runtime.NavKey
import com.example.quran.core.model.AyahRef

/**
 * The reader keeps the route it was opened with while it follows the recitation or the reader's finger into other surahs. Opened at 112 and gone on to 114, its route still says 112. Navigation keeps
 * the state of a page by its route, so asking for 112 again brought back the page as it was left, at 114, and the tap or the link seemed to do nothing. Every opening of a place that lies in the stack
 * already is therefore a new [Reader.visit] with a page of its own.
 */
internal fun List<NavKey>.freshVisit(route: Route): Route {
    if (route !is Reader) return route
    val earlier = filterIsInstance<Reader>().filter { it.copy(visit = 0) == route.copy(visit = 0) }
    return route.copy(visit = earlier.maxOfOrNull { it.visit + 1 } ?: 0)
}

internal fun MutableList<NavKey>.goOnTo(route: Route) {
    add(freshVisit(route))
}

/** The page on top gives its place to [route]. The visit is counted while the old page still lies there, or the new one would get its state. */
internal fun MutableList<NavKey>.replaceTopWith(route: Route) {
    val next = freshVisit(route)
    removeLastOrNull()
    add(next)
}

/** Whether the reader on top is at [place] now. [position] is where it really is, its route only says where it was opened. */
internal fun List<NavKey>.readerIsAt(place: LinkedPlace, position: AyahRef?): Boolean =
    lastOrNull() is Reader && position == AyahRef(place.surah, place.ayah) && place.lastAyah == place.ayah
