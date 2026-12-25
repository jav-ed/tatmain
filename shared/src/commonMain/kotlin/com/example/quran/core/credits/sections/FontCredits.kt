package com.example.quran.core.credits.sections

import com.example.quran.core.credits.CreditEntry
import com.example.quran.core.credits.CreditNotice
import com.example.quran.core.credits.CreditSection

/** Quranic/Urdu fonts are credited. Latin interface faces stay internal under the owner's thanks rule and font-download contract. */
internal fun fontCredits() = CreditSection("fonts", "The fonts", listOf(
    CreditEntry(
        id = "font:amiri-quran", name = "Amiri Quran font", providerId = "amiri",
        facts = listOf("Copyright 2010-2022 The Amiri Project Authors, designed by Khaled Hosny."),
        notice = CreditNotice("License: SIL Open Font License 1.1."), address = "github.com/aliftype/amiri",
    ),
    CreditEntry(
        id = "font:noto-nastaliq-urdu", name = "Noto Nastaliq Urdu font", providerId = "noto-nastaliq",
        facts = listOf("Copyright 2022 The Noto Project Authors. It sets the Urdu translation in Nastaliq."),
        notice = CreditNotice("License: SIL Open Font License 1.1."), address = "github.com/notofonts/nastaliq",
    ),
    CreditEntry(
        id = "font:uthmanic-hafs", name = "Uthmanic Hafs font", providerId = "king-fahd",
        facts = listOf("King Fahd Glorious Quran Printing Complex, Al Madinah Al Munawwarah, version 0.09."),
        notice = CreditNotice("It may be used and copied free of cost, and it may not be sold or changed."),
    ),
    CreditEntry(
        id = "font:indopak-nastaleeq", name = "Hafs Nastaleeq font", providerId = "king-fahd",
        facts = listOf("King Fahd Glorious Quran Printing Complex, Al Madinah Al Munawwarah, Hafs Nastaleeq, version 1.0. Used for names and headings in the Indo-Pak style."),
        notice = CreditNotice("It may be used and copied free of cost, and it may not be sold or changed."),
    ),
    CreditEntry(
        // Every name below and the sentence about the permission are a condition of it (Quran_Resources: Project_Manag/Docs/External/Permissions/Granted/quran_Wbw.md), copied from the README of the package: never shorten them.
        id = INDO_PAK_CREDIT, name = "AlQuran Neo font and its Indo-Pak text", providerId = "quranwbw",
        facts = listOf(
            "The Indo-Pak text of the Quran (Madinah version, IndoPak v5.4) with the font made for it, by Ayman Siddiqui and R. Siddiqua of QuranWBW.com.",
            "Prior permission was obtained to use the original, unmodified Quran text and font, restricted to displaying the Quran text only.",
            "Copyright: Ayman Siddiqui. Al-Qalam and Ghandhara Software. King Fahd Glorious Quran Printing Complex (KFGQPC). All rights remain with their respective owners.",
            "Sources of the Quran text: King Fahd Glorious Quran Printing Complex (KFGQPC), TypeMyBook.com (Ata Rafi), InPage Quran Publishing Resources.",
            "Font development: Ayman Siddiqui and R. Siddiqua, Al-Qalam Font Project, Ghandhara Software, King Fahd Glorious Quran Printing Complex (KFGQPC).",
            "Verification and quality assurance: Hafiz Muhammad Zain Viqar, Content Lead at Deen App, and his team of Huffaz: Hafiz Muavia bin Muhammad Haneef, Hafiz Ali Ahmed bin Aftab Ahmed, Hafiz Abdul Rehman bin Ramzan.",
            "Special thanks: Abdul Majeed Khan, Arif Karim, Shakir-ul-Qadree and Jawad (Al Qalam Quran Majeed font), and all contributors who directly or indirectly assisted in the digitization, preservation, verification, testing and enhancement of the Quran text and its typography.",
        ),
        notice = CreditNotice("It may not be sold, changed or given on without these credits."), address = "quranwbw.com",
    ),
))

internal const val INDO_PAK_CREDIT = "font:alquran-neo"
