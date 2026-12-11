package com.example.quran.feature.settings

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The system's own backup of the Android app keeps the settings and the reader's database and leaves out the recitations (the privacy page says so).
 * Without the rules the recitations put the app over the 25 MB quota of the cloud backup, so no backup was made at all. This fails the day the
 * rules are removed or stop leaving out the folder of the recitations, which is `getExternalFilesDir` in QuranApplication.kt.
 */
class BackupRulesTest {
    // The tests run from the shared module folder, the Android app sits beside it.
    private val android = File("../androidApp/src/main")

    @Test
    fun theManifestPointsToBothRulesFiles() {
        val manifest = File(android, "AndroidManifest.xml").readText()
        assertTrue("android:fullBackupContent=\"@xml/backup_rules\"" in manifest, "the rules for Android 11 and older are missing")
        assertTrue("android:dataExtractionRules=\"@xml/data_extraction_rules\"" in manifest, "the rules for Android 12 and newer are missing")
    }

    @Test
    fun bothRulesFilesLeaveOutTheFolderOnSharedStorage() {
        for (name in listOf("backup_rules.xml", "data_extraction_rules.xml")) {
            val rules = File(android, "res/xml/$name").readText().lines().filterNot { it.trim().startsWith("<!--") }.joinToString("\n")
            assertTrue("<exclude domain=\"external\" path=\".\" />" in rules, "$name does not leave out the app's folder on shared storage, where the recitations are")
        }
    }
}
