package com.example.quran.core.prayer.place

import com.example.quran.core.prayer.model.Coordinates
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * A place that is added by hand in front of the list, with the words that find it and are never shown (Mecca for Makkah).
 */
class HandPlace(val place: PrayerPlace, val searchWords: List<String> = emptyList())

/**
 * The city list and the search in it. The list is one text file made by Code/Development/Places/make_cities.py (GeoNames, see the head of the file): a [countries] block of
 * `CODE<TAB>name` lines, then a [places] block of `name<TAB>CODE<TAB>latitude<TAB>longitude<TAB>time zone<TAB>search words` lines, biggest city first, the last column only where
 * there is something in it. Anything that does not fit stops the reading with the line, because a list that is read half would show a wrong place without a word.
 */
class PlaceIndex private constructor(private val entries: List<Entry>) {
    // The folded texts are made once, a search is a pass over them with no allocation per place.
    private class Entry(val place: PrayerPlace, val name: String, val searchWords: List<String>, val nameWords: List<String>, val country: String, val countryWords: List<String>)

    /** Every place of the list, the hand-made ones first and then the cities, biggest first. */
    val places: List<PrayerPlace> = entries.map { it.place }

    /** Every time zone that a place of the list uses, sorted: what the typed time zone can be completed from. */
    val zoneIds: List<String> by lazy { places.map { it.zoneId }.distinct().sorted() }

    /**
     * The places whose name or search word begins like [query], then those with a word of the name that does, then those whose country begins like it or has such a word,
     * at most [limit]. Inside a group the order of the list stays (the holy cities, then the biggest city first). Letters are compared without capitals and without accents.
     * An empty query finds nothing: the page shows the list only when asked.
     */
    fun search(query: String, limit: Int = DEFAULT_LIMIT): List<PrayerPlace> {
        val wanted = fold(query)
        if (wanted.isEmpty()) return emptyList()
        val groups = List(RANKS) { ArrayList<PrayerPlace>() }
        for (entry in entries) {
            val rank = when {
                entry.name.startsWith(wanted) || entry.searchWords.any { it.startsWith(wanted) } -> 0
                entry.nameWords.any { it.startsWith(wanted) } -> 1
                entry.country.startsWith(wanted) || entry.countryWords.any { it.startsWith(wanted) } -> 2
                else -> continue
            }
            groups[rank].add(entry.place)
            // The first group is complete as soon as it is full: the later groups only matter while it is not.
            if (groups[0].size >= limit) break
        }
        return groups.flatten().take(limit)
    }

    /** A geographical hint for a saved device point. A distant city would be misleading. */
    fun nearbyCity(point: Coordinates): PrayerPlace? {
        val rad = PI / 180
        val latitude = point.latitude * rad
        // Haversine increases up to the antipode. Compare directly against a radius of 25 km.
        val limit = sin(25.0 / (2 * 6371)).pow(2)
        fun haversine(other: Coordinates): Double =
            sin((other.latitude * rad - latitude) / 2).pow(2) + cos(latitude) * cos(other.latitude * rad) *
                sin((other.longitude - point.longitude) * rad / 2).pow(2)
        return places.minByOrNull { haversine(it.coordinates) }?.takeIf { haversine(it.coordinates) <= limit }
    }

    companion object {
        const val DEFAULT_LIMIT = 30
        private const val RANKS = 3
        private const val COUNTRIES = "[countries]"
        private const val PLACES = "[places]"

        /** The index of the text of the list, with the [first] places in front of it. */
        fun parse(text: String, first: List<HandPlace> = emptyList()): PlaceIndex {
            val countries = HashMap<String, String>()
            val cities = ArrayList<HandPlace>()
            var section: String? = null
            text.lineSequence().forEachIndexed { index, line ->
                if (line.isBlank() || line.startsWith("#")) return@forEachIndexed
                val where = "Line ${index + 1} of the city list"
                if (line.startsWith("[")) {
                    require(line == COUNTRIES || line == PLACES) { "$where is the section '$line', the list has $COUNTRIES and $PLACES" }
                    section = line
                    return@forEachIndexed
                }
                val parts = line.split('\t')
                when (section) {
                    COUNTRIES -> {
                        require(parts.size == 2 && parts[0].length == 2 && parts[1].isNotBlank()) { "$where is not a country line (CODE<TAB>name): '$line'" }
                        require(countries.put(parts[0], parts[1]) == null) { "$where repeats the country ${parts[0]}" }
                    }
                    PLACES -> cities.add(city(parts, countries, where, line))
                    else -> throw IllegalArgumentException("$where comes before the $COUNTRIES or $PLACES section: '$line'")
                }
            }
            require(cities.isNotEmpty()) { "The city list has no place in its $PLACES section" }
            return PlaceIndex((first + cities).map(::entryOf))
        }

        private fun city(parts: List<String>, countries: Map<String, String>, where: String, line: String): HandPlace {
            require(parts.size == 5 || parts.size == 6) { "$where has ${parts.size} columns, a place has five (name, country, latitude, longitude, time zone) and a sixth of search words: '$line'" }
            val country = requireNotNull(countries[parts[1]]) { "$where names the country ${parts[1]}, which the $COUNTRIES block does not have" }
            val latitude = requireNotNull(parts[2].toDoubleOrNull()) { "$where has the latitude '${parts[2]}', which is not a number" }
            val longitude = requireNotNull(parts[3].toDoubleOrNull()) { "$where has the longitude '${parts[3]}', which is not a number" }
            val place = PrayerPlace(parts[0], country, Coordinates(latitude, longitude), parts[4])
            return HandPlace(place, parts.getOrNull(5)?.split(',')?.filter { it.isNotBlank() }.orEmpty())
        }

        private fun entryOf(source: HandPlace): Entry {
            val place = source.place
            val country = fold(place.country.orEmpty())
            return Entry(place, fold(place.name), source.searchWords.map(::fold), words(place.name), country, words(country))
        }

        private fun words(text: String): List<String> = fold(text).split(' ', '-', '(', ')', ',', '\'').filter { it.isNotEmpty() }

        // Lower case without accents, the letters of the places of the world that come with one. The list itself is plain ASCII, a reader types what the keyboard has.
        internal fun fold(text: String): String = buildString {
            for (character in text.trim().lowercase()) append(ACCENTS[character] ?: character)
        }

        private val ACCENTS: Map<Char, Char> = buildMap {
            for ((plain, accented) in listOf(
                'a' to "àáâãäåāăą", 'c' to "çćčĉċ", 'd' to "ďđ", 'e' to "èéêëēĕėęě", 'g' to "ĝğġģ", 'i' to "ìíîïĩīĭįı", 'l' to "ĺļľłŀ",
                'n' to "ñńņňŉ", 'o' to "òóôõöøōŏő", 'r' to "ŕŗř", 's' to "śŝşšș", 't' to "ţťŧț", 'u' to "ùúûüũūŭůűų", 'y' to "ýÿŷ", 'z' to "źżž",
            )) accented.forEach { put(it, plain) }
        }
    }
}
