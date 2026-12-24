package quran.build

import org.gradle.api.GradleException

/** Where we hold a text of QuranEnc: its address names it by their key and version, `…/csv/tagalog_rwwad_v1.1.4-csv.1.csv`, and the file is kept under the key. */
object QuranEncFile {
    fun of(address: String): String {
        val key = Regex("""/csv/([a-z_]+)_v[\d.]+-csv\.\d+\.csv$""").find(address)?.groupValues?.get(1)
            ?: throw GradleException("This is not the address of a text of QuranEnc: $address")
        return "Translations/QuranEnc/$key.csv"
    }
}
