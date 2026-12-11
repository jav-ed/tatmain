import com.batoulapps.adhan2.*
import com.batoulapps.adhan2.data.DateComponents
import kotlinx.datetime.*
import java.io.File

// Reads out/published_cases.tsv (file|method|madhab|lat|lon|tz|date) and prints file|date|fajr|sunrise|dhuhr|asr|maghrib|isha in local time.
fun published() {
    for (line in File("out/published_cases.tsv").readLines()) {
        val (file, method, madhab, lat, lon, tz, date) = line.split("|")
        val m = when (method) {
            "Turkey" -> CalculationMethod.TURKEY; "Qatar" -> CalculationMethod.QATAR; "Dubai" -> CalculationMethod.DUBAI
            "Kuwait" -> CalculationMethod.KUWAIT; "MoonsightingCommittee" -> CalculationMethod.MOON_SIGHTING_COMMITTEE
            "UmmAlQura" -> CalculationMethod.UMM_AL_QURA; "Singapore" -> CalculationMethod.SINGAPORE
            else -> error("method $method is not mapped")
        }
        val params = m.parameters.copy(madhab = if (madhab == "Hanafi") Madhab.HANAFI else Madhab.SHAFI, highLatitudeRule = HighLatitudeRule.MIDDLE_OF_THE_NIGHT)
        val d = LocalDate.parse(date)
        val t = PrayerTimes(Coordinates(lat.toDouble(), lon.toDouble()), DateComponents(d.year, d.month.number, d.day), params)
        val zone = TimeZone.of(tz)
        fun f(i: kotlin.time.Instant): String { val l = i.toLocalDateTime(zone); return "%02d:%02d".format(l.hour, l.minute) }
        println("$file|$date|${f(t.fajr)}|${f(t.sunrise)}|${f(t.dhuhr)}|${f(t.asr)}|${f(t.maghrib)}|${f(t.isha)}")
    }
}
private operator fun <T> List<T>.component6() = this[5]
private operator fun <T> List<T>.component7() = this[6]
