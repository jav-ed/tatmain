package com.example.quran.core.settings

/**
 * The marks the reader can show between and under the ayat (feature R10), each one a place the metadata knows:
 * where a prostration is made and where a juz, a hizb quarter, a manzil, a ruku or a Mushaf page begins. They are our own
 * labels beside the text, so showing or hiding them never touches the Quran text.
 */
enum class ReaderMark(val displayName: String, val description: String) {
    Sajdah("Prostration", "Where a prostration of recitation is made."),
    Juz("Juz", "Where each of the thirty parts begins."),
    Hizb("Hizb quarters", "Where each quarter of a hizb begins: four to a hizb, two hizbs to a juz."),
    Manzil("Manzil", "Where each of the seven stations begins, the parts for reading the Quran in a week."),
    Ruku("Ruku", "Where each ruku begins, a section of a few ayat."),
    Page("Page", "Where each page of the Mushaf begins."),
}
