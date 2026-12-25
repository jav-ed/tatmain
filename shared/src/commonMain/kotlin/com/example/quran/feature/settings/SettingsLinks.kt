package com.example.quran.feature.settings

/**
 * Where the settings page leads: one way to each page it opens, made where the features are wired together (features do not import each other). [openDownloads] is null where this platform
 * cannot download: the page then has no such row, and [openCall] is null where this phone cannot make a call to prayer.
 */
class SettingsLinks(
    val openTopic: (SettingsTopic) -> Unit,
    val openLanguage: () -> Unit,
    val openAllReading: () -> Unit,
    val openDownloads: (() -> Unit)?,
    val openCall: (() -> Unit)?,
    val openBackup: () -> Unit,
    val openCalendar: () -> Unit,
    val openPrayer: () -> Unit,
    val openHome: () -> Unit,
    val openSignature: () -> Unit,
    val openCredits: () -> Unit,
    val openTextCheck: () -> Unit,
    val openPrivacy: () -> Unit,
    val openMistakes: () -> Unit,
    val openContact: () -> Unit,
    val openWidgets: (() -> Unit)? = null,
    /** Something on the phone has a newer version, which the row of the downloads says. */
    val updatesWait: Boolean = false,
)
