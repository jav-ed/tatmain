package com.example.quran.core.credits.sections

import com.example.quran.core.credits.CreditEntry
import com.example.quran.core.credits.CreditNotice
import com.example.quran.core.credits.CreditSection
import com.example.quran.core.design.icons.LucideLicense
import com.example.quran.core.prayer.AdhanLicense

/** Adhan's MIT notice travels with the code. GeoNames attribution says what we changed, as CC BY requires. */
internal fun prayerCredits() = CreditSection("prayer", "The prayer times", listOf(
    CreditEntry(
        id = "prayer:adhan", name = "Prayer times from Adhan", providerId = "batoul-apps",
        facts = listOf("The calculation of the prayer times is the Adhan library, taken over into the code of this app and changed in the ways its files say. Its formulas are from Astronomical Algorithms by Jean Meeus."),
        notice = CreditNotice("License: MIT.", AdhanLicense.MIT, moreLabel = "Read the Adhan license", lessLabel = "Hide the Adhan license"), address = "github.com/batoulapps/adhan-kotlin",
    ),
    CreditEntry(
        id = "prayer:geonames", name = "The cities of the world", providerId = "geonames",
        facts = listOf("The cities you can search for are the places of GeoNames with more than 15,000 people and every capital. We kept the name, the country, the point and the time zone of each, and changed some names and countries ourselves."),
        notice = CreditNotice("License: Creative Commons Attribution 4.0 (creativecommons.org/licenses/by/4.0). The changes are marked."), address = "geonames.org",
    ),
))

internal fun softwareCredits() = CreditSection("software", "The software", listOf(
    CreditEntry(
        id = "software:runtime", name = "Software libraries", providerId = "software",
        facts = listOf(
            "The app is built with free software.",
            "Kotlin, kotlinx.coroutines and kotlinx.serialization, and Compose Multiplatform (JetBrains).",
            "The AndroidX libraries for the settings file, screens that survive a turn of the phone, navigation and the audio player (Google).",
            "XmlUtil (Paul de Vrieze), which reads the Tanzil translation files.",
            "SQLDelight and its contributors, which keeps the reader's own data in a database on the phone, and SQLite, which is in the public domain.",
        ),
        notice = CreditNotice("License of each one: Apache License 2.0."),
    ),
    CreditEntry(
        id = "software:compose-unstyled", name = "Compose Unstyled", providerId = "compose-unstyled",
        facts = listOf("Compose Unstyled helps with text size, settings choices, collection names and confirmation dialogs."),
        notice = CreditNotice("License: MIT.", COMPOSE_UNSTYLED_LICENSE, moreLabel = "Read the MIT license", lessLabel = "Hide the MIT license"),
        address = "github.com/composablehorizons/compose-unstyled",
    ),
    CreditEntry(
        id = "software:lucide", name = "Icons from Lucide", providerId = "lucide",
        facts = listOf("The icons are from the Lucide project, drawn into the app as they are published."),
        notice = CreditNotice(
            "License: ISC, and MIT for the icons that come from Feather.",
            listOf(LucideLicense.ISC, "These icons come from the Feather project and keep its license: ${LucideLicense.featherIconsUsed.joinToString(", ")}.", LucideLicense.MIT).joinToString("\n\n"),
            moreLabel = "Read the licenses", lessLabel = "Hide the licenses",
        ),
        address = "lucide.dev",
    ),
))
