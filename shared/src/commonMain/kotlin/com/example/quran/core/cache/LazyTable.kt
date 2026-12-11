package com.example.quran.core.cache

/**
 * One value for each whole number from [first] to [last], made the first time that number is asked for and kept until the table itself is dropped. It is the cheapest cache there is: an array, no key to
 * hash, no entry object, and it cannot grow past its range, so it needs neither a budget nor a clearing. Use it when the numbers are a small known range (the ayat of a surah, at most 286) and the same few values are
 * asked for again and again while making one costs more than a lookup (the text of the numbers of a ruler, laid out for every frame it is drawn in).
 *
 * Like every cache of this app it is made on the device, when something needs it: the source holds the code that makes the values and no value, the package holds none either, and the table starts empty
 * and fills as the screen is used (Project_Manag/Docs/Architecture/device_Caches.md says when a cache is worth having at all, and which shapes exist). It is for one thread, the one that draws. How long it
 * lives is the caller's choice: `remember(inputs)` ties it to what its values are made from, so when an input changes there is a new, empty table and never a stale value. A number outside the range is
 * a mistake of the caller and stops with a message that names it; there is no default value.
 */
class LazyTable<V : Any>(val first: Int, val last: Int, private val make: (Int) -> V) {
    init {
        require(last >= first) { "A table for the numbers $first..$last is empty: the last number must not be below the first" }
    }

    private val values = arrayOfNulls<Any>(last - first + 1)

    operator fun get(number: Int): V {
        require(number in first..last) { "The table was asked for number $number, outside its range $first..$last" }
        val index = number - first
        // The array holds Any because a generic array cannot be made here; only `make` puts something into it, and it makes a V.
        @Suppress("UNCHECKED_CAST")
        return (values[index] ?: make(number).also { values[index] = it }) as V
    }
}
