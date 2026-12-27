package com.example.quran.core.credits.sections

import com.example.quran.core.credits.CreditEntry
import com.example.quran.core.credits.CreditNotice
import com.example.quran.core.credits.CreditSection
import com.example.quran.core.design.icons.LucideLicense
import com.example.quran.core.language.words.SettingsThanksText
import com.example.quran.core.prayer.AdhanLicense

/** Adhan's MIT notice travels with the code. GeoNames attribution says what we changed, as CC BY requires. */
internal fun prayerCredits() = CreditSection("prayer", SettingsThanksText.thePrayerTimes, listOf(
    CreditEntry(
        id = "prayer:adhan", name = SettingsThanksText.prayerTimesFrom, providerId = "batoul-apps",
        facts = listOf(SettingsThanksText.prayerTimesHow),
        notice = CreditNotice(SettingsThanksText.licenceMit, AdhanLicense.MIT, moreLabel = SettingsThanksText.readAdhanLicence, lessLabel = SettingsThanksText.hideAdhanLicence), address = "github.com/batoulapps/adhan-kotlin",
    ),
    CreditEntry(
        id = "prayer:geonames", name = SettingsThanksText.cities, providerId = "geonames",
        facts = listOf(SettingsThanksText.citiesHow),
        notice = CreditNotice(SettingsThanksText.citiesLicence), address = "geonames.org",
    ),
))

internal fun softwareCredits() = CreditSection("software", SettingsThanksText.software, listOf(
    CreditEntry(
        id = "software:runtime", name = SettingsThanksText.libraries, providerId = "software",
        facts = listOf(
            SettingsThanksText.freeSoftware,
            SettingsThanksText.kotlin,
            SettingsThanksText.androidx,
            SettingsThanksText.xmlUtil,
            SettingsThanksText.sqldelightHow,
        ),
        notice = CreditNotice(SettingsThanksText.licenceApache),
    ),
    CreditEntry(
        id = "software:compose-unstyled", name = "Compose Unstyled", providerId = "compose-unstyled",
        facts = listOf(SettingsThanksText.composeUnstyled),
        notice = CreditNotice(SettingsThanksText.licenceMit, COMPOSE_UNSTYLED_LICENSE, moreLabel = SettingsThanksText.readMit, lessLabel = SettingsThanksText.hideMit),
        address = "github.com/composablehorizons/compose-unstyled",
    ),
    CreditEntry(
        id = "software:lucide", name = SettingsThanksText.iconsFrom, providerId = "lucide",
        facts = listOf(SettingsThanksText.iconsHow),
        notice = CreditNotice(
            SettingsThanksText.iconsLicence,
            listOf(LucideLicense.ISC, SettingsThanksText.featherIcons(LucideLicense.featherIconsUsed.joinToString(", ")), LucideLicense.MIT).joinToString("\n\n"),
            moreLabel = SettingsThanksText.readLicences, lessLabel = SettingsThanksText.hideLicences,
        ),
        address = "lucide.dev",
    ),
))
