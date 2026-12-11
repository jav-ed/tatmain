import com.batoulapps.adhan2.*
import com.batoulapps.adhan2.data.DateComponents
import kotlinx.datetime.*
import kotlin.time.Instant

// One line per (method, place, day): method|place|yyyy-mm-dd|fajr|sunrise|dhuhr|asr|maghrib|isha (local HH:mm), or ERROR with the reason.
data class Place(val name: String, val lat: Double, val lon: Double, val zone: String)

val places = listOf(
    Place("Makkah", 21.4225, 39.8262, "Asia/Riyadh"),
    Place("Cairo", 30.0444, 31.2357, "Africa/Cairo"),
    Place("London", 51.5074, -0.1278, "Europe/London"),
    Place("Jakarta", -6.2088, 106.8456, "Asia/Jakarta"),
    Place("Sydney", -33.8688, 151.2093, "Australia/Sydney"),
    Place("NewYork", 40.7128, -74.0060, "America/New_York"),
    Place("Istanbul", 41.0082, 28.9784, "Europe/Istanbul"),
    Place("Berlin", 52.52, 13.405, "Europe/Berlin"),
)

// Aladhan method id -> parameters in Adhan. Custom angles use OTHER, which is the library's own way for a method it lacks.
fun custom(fajr: Double, isha: Double = 0.0, interval: Int = 0) =
    CalculationParameters(fajrAngle = fajr, ishaAngle = isha, ishaInterval = interval)

val methods: Map<Int, Pair<String, CalculationParameters>> = mapOf(
    1 to ("Karachi" to CalculationMethod.KARACHI.parameters),
    2 to ("ISNA" to CalculationMethod.NORTH_AMERICA.parameters),
    3 to ("MWL" to CalculationMethod.MUSLIM_WORLD_LEAGUE.parameters),
    4 to ("Makkah" to CalculationMethod.UMM_AL_QURA.parameters),
    5 to ("Egypt" to CalculationMethod.EGYPTIAN.parameters),
    8 to ("Gulf" to custom(19.5, interval = 90)),
    9 to ("Kuwait" to CalculationMethod.KUWAIT.parameters),
    10 to ("Qatar" to CalculationMethod.QATAR.parameters),
    11 to ("Singapore" to CalculationMethod.SINGAPORE.parameters),
    12 to ("France" to custom(12.0, 12.0)),
    13 to ("Turkey" to CalculationMethod.TURKEY.parameters),
    14 to ("Russia" to custom(16.0, 15.0)),
    15 to ("Moonsighting" to CalculationMethod.MOON_SIGHTING_COMMITTEE.parameters),
    16 to ("Dubai" to CalculationMethod.DUBAI.parameters),
    17 to ("JAKIM" to custom(20.0, 18.0)),
    18 to ("Tunisia" to custom(18.0, 18.0)),
    19 to ("Algeria" to custom(18.0, 17.0)),
    20 to ("Kemenag" to custom(20.0, 18.0)),
    21 to ("Morocco" to custom(19.0, 17.0)),
)

fun main(args: Array<String>) {
    if (args.firstOrNull() == "equivalence") { equivalence(); return }
    if (args.firstOrNull() == "golden") { golden(); return }
    if (args.firstOrNull() == "ours") { ours(); return }
    if (args.firstOrNull() == "highlat") { highLat(); return }
    if (args.firstOrNull() == "published") { published(); return }
    val months = listOf(3, 6, 12)
    val year = 2026
    for ((id, mp) in methods) {
        val (mname, base) = mp
        for (madhab in listOf(Madhab.SHAFI, Madhab.HANAFI)) {
            if (madhab == Madhab.HANAFI && id != 3) continue
            val params = base.copy(madhab = madhab)
            for (p in places) {
                val zone = TimeZone.of(p.zone)
                for (m in months) {
                    val first = LocalDate(year, m, 1)
                    val days = first.daysUntil(first.plus(1, DateTimeUnit.MONTH))
                    for (d in 1..days) {
                        val label = "$id|$mname${if (madhab == Madhab.HANAFI) "-hanafi" else ""}|${p.name}|$year-${m.toString().padStart(2, '0')}-${d.toString().padStart(2, '0')}"
                        try {
                            val t = PrayerTimes(Coordinates(p.lat, p.lon), DateComponents(year, m, d), params)
                            fun f(i: Instant): String { val l = i.toLocalDateTime(zone); return "%02d:%02d".format(l.hour, l.minute) }
                            println("$label|${f(t.fajr)}|${f(t.sunrise)}|${f(t.dhuhr)}|${f(t.asr)}|${f(t.maghrib)}|${f(t.isha)}")
                        } catch (e: Exception) {
                            println("$label|ERROR|${e::class.simpleName}")
                        }
                    }
                }
            }
        }
    }
}
