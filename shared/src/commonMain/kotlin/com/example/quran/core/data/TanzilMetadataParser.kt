package com.example.quran.core.data

import com.example.quran.core.language.words.SharedPlacesText
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.model.RevelationPlace
import com.example.quran.core.model.Sajdah
import com.example.quran.core.model.SurahInfo
import nl.adaptivity.xmlutil.EventType
import nl.adaptivity.xmlutil.XmlReader
import nl.adaptivity.xmlutil.xmlStreaming

/**
 * Reads Tanzil's quran-data.xml. Every element is empty and carries its data in attributes:
 * `<sura index ayas start name tname ename type order rukus/>` and, for the places where something begins,
 * `<juz|quarter|manzil|ruku|page|sajda index sura aya/>` (a sajda also has `type`).
 *
 * The XML library decodes entities, so a name is never mangled. A missing attribute, an element out of order
 * or an unknown value stops the app with an error: the metadata is the base of every list in the app.
 */
object TanzilMetadataParser {
    fun parse(xml: String): QuranMetadata {
        val surahs = mutableListOf<SurahInfo>()
        val juz = mutableListOf<AyahRef>()
        val quarters = mutableListOf<AyahRef>()
        val manzils = mutableListOf<AyahRef>()
        val rukus = mutableListOf<AyahRef>()
        val pages = mutableListOf<AyahRef>()
        val sajdahs = mutableListOf<Sajdah>()

        val reader = xmlStreaming.newReader(xml)
        while (reader.hasNext()) {
            if (reader.next() != EventType.START_ELEMENT) continue
            val attributes = reader.attributes()
            when (reader.localName) {
                "sura" -> surahs += surahFrom(attributes, expectedNumber = surahs.size + 1)
                "juz" -> juz += startFrom(attributes, expectedIndex = juz.size + 1)
                "quarter" -> quarters += startFrom(attributes, expectedIndex = quarters.size + 1)
                "manzil" -> manzils += startFrom(attributes, expectedIndex = manzils.size + 1)
                "ruku" -> rukus += startFrom(attributes, expectedIndex = rukus.size + 1)
                "page" -> pages += startFrom(attributes, expectedIndex = pages.size + 1)
                "sajda" -> sajdahs += sajdahFrom(attributes, expectedIndex = sajdahs.size + 1)
            }
        }
        return QuranMetadata(surahs, juz, quarters, manzils, rukus, pages, sajdahs)
    }

    private fun XmlReader.attributes(): Map<String, String> =
        (0 until attributeCount).associate { getAttributeLocalName(it) to getAttributeValue(it) }

    private fun Map<String, String>.required(name: String): String =
        this[name] ?: error("Metadata element has no '$name' attribute: $this")

    private fun Map<String, String>.requiredInt(name: String): Int =
        required(name).toIntOrNull() ?: error("Metadata attribute '$name' is not a number: $this")

    private fun surahFrom(attributes: Map<String, String>, expectedNumber: Int): SurahInfo {
        val number = attributes.requiredInt("index")
        require(number == expectedNumber) { "Surah $number found where surah $expectedNumber was expected" }
        return SurahInfo(
            number = number,
            ayahCount = attributes.requiredInt("ayas"),
            arabicName = attributes.required("name"),
            transliteratedName = attributes.required("tname"),
            englishName = attributes.required("ename"),
            revelationPlace = RevelationPlace.valueOf(attributes.required("type")),
            revelationOrder = attributes.requiredInt("order"),
            rukuCount = attributes.requiredInt("rukus"),
        )
    }

    private fun startFrom(attributes: Map<String, String>, expectedIndex: Int): AyahRef {
        val index = attributes.requiredInt("index")
        require(index == expectedIndex) { "Entry $index found where entry $expectedIndex was expected" }
        return AyahRef(attributes.requiredInt("sura"), attributes.requiredInt("aya"))
    }

    private fun sajdahFrom(attributes: Map<String, String>, expectedIndex: Int): Sajdah {
        val start = startFrom(attributes, expectedIndex)
        val obligatory = when (val type = attributes.required("type")) {
            SharedPlacesText.obligatory -> true
            SharedPlacesText.recommended -> false
            else -> error("Unknown sajdah type '$type'")
        }
        return Sajdah(start, obligatory)
    }
}
