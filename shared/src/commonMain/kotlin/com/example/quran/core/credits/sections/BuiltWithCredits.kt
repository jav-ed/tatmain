package com.example.quran.core.credits.sections

import com.example.quran.core.credits.CreditEntry
import com.example.quran.core.credits.CreditNotice
import com.example.quran.core.credits.CreditSection
import com.example.quran.core.design.icons.LucideLicense
import com.example.quran.core.language.words.SettingsAboutThanksText
import com.example.quran.core.prayer.AdhanLicense

/** Adhan's MIT notice travels with the code. GeoNames attribution says what we changed, as CC BY requires. */
internal fun prayerCredits() = CreditSection("prayer", SettingsAboutThanksText.thePrayerTimes, listOf(
    CreditEntry(
        id = "prayer:adhan", name = SettingsAboutThanksText.prayerTimesFrom, providerId = "batoul-apps",
        facts = listOf(SettingsAboutThanksText.prayerTimesHow),
        notice = CreditNotice(SettingsAboutThanksText.licenceMit, AdhanLicense.MIT, moreLabel = SettingsAboutThanksText.readAdhanLicence, lessLabel = SettingsAboutThanksText.hideAdhanLicence), address = "github.com/batoulapps/adhan-kotlin",
    ),
    CreditEntry(
        id = "prayer:geonames", name = SettingsAboutThanksText.cities, providerId = "geonames",
        facts = listOf(SettingsAboutThanksText.citiesHow),
        notice = CreditNotice(SettingsAboutThanksText.citiesLicence), address = "geonames.org",
    ),
))

internal fun softwareCredits() = CreditSection("software", SettingsAboutThanksText.software, listOf(
    CreditEntry(
        id = "software:runtime", name = SettingsAboutThanksText.libraries, providerId = "software",
        facts = listOf(
            SettingsAboutThanksText.freeSoftware,
            SettingsAboutThanksText.kotlin,
            SettingsAboutThanksText.androidx,
            SettingsAboutThanksText.xmlUtil,
            SettingsAboutThanksText.sqldelightHow,
        ),
        notice = CreditNotice(SettingsAboutThanksText.licenceApache),
    ),
    CreditEntry(
        id = "software:compose-unstyled", name = "Compose Unstyled", providerId = "compose-unstyled",
        facts = listOf(SettingsAboutThanksText.composeUnstyled),
        notice = CreditNotice(SettingsAboutThanksText.licenceMit, COMPOSE_UNSTYLED_LICENSE, moreLabel = SettingsAboutThanksText.readMit, lessLabel = SettingsAboutThanksText.hideMit),
        address = "github.com/composablehorizons/compose-unstyled",
    ),
    CreditEntry(
        id = "software:lucide", name = SettingsAboutThanksText.iconsFrom, providerId = "lucide",
        facts = listOf(SettingsAboutThanksText.iconsHow),
        notice = CreditNotice(
            SettingsAboutThanksText.iconsLicence,
            listOf(LucideLicense.ISC, SettingsAboutThanksText.featherIcons(LucideLicense.featherIconsUsed.joinToString(", ")), LucideLicense.MIT).joinToString("\n\n"),
            moreLabel = SettingsAboutThanksText.readLicences, lessLabel = SettingsAboutThanksText.hideLicences,
        ),
        address = "lucide.dev",
    ),
))
