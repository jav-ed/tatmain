import com.example.quran.core.prayer.times.PrayerTimes as OurTimes
import com.example.quran.core.prayer.times.PrayerTimesUnavailable
import com.example.quran.core.prayer.model.CalculationMethod as OurMethod
import com.example.quran.core.prayer.model.Coordinates as OurCoordinates
import com.example.quran.core.prayer.model.Madhab as OurMadhab
import com.example.quran.core.time.CalendarDay
import kotlinx.datetime.*
import kotlin.time.Instant

// Our own method table (core/prayer) in the format of Eval.kt, one line per (Aladhan method id, place, day), so compare.py and fetch_aladhan.py can put it against Aladhan:
//   uv run fetch_aladhan.py out/ours_out.txt   (only fetches what is not cached yet)
//   uv run compare.py out/ours_out.txt
// The ids are Aladhan's (https://api.aladhan.com/v1/methods). The first line of each pair is the method's name in our table.
private val ourMethods: Map<Int, OurMethod> = mapOf(
    0 to OurMethod.Jafari, 1 to OurMethod.Karachi, 2 to OurMethod.NorthAmerica, 3 to OurMethod.MuslimWorldLeague, 4 to OurMethod.UmmAlQura, 5 to OurMethod.Egyptian,
    7 to OurMethod.Tehran, 8 to OurMethod.GulfRegion, 9 to OurMethod.Kuwait, 10 to OurMethod.Qatar, 11 to OurMethod.Singapore, 12 to OurMethod.FranceUoif,
    13 to OurMethod.Turkey, 14 to OurMethod.Russia, 15 to OurMethod.MoonsightingCommittee, 16 to OurMethod.Dubai, 17 to OurMethod.Jakim, 18 to OurMethod.Tunisia,
    19 to OurMethod.Algeria, 20 to OurMethod.Kemenag, 21 to OurMethod.Morocco, 22 to OurMethod.Portugal, 23 to OurMethod.Jordan,
)

fun ours() {
    val year = 2026
    for ((id, method) in ourMethods) {
        for (madhab in listOf(OurMadhab.SHAFI, OurMadhab.HANAFI)) {
            if (madhab == OurMadhab.HANAFI && id != 3) continue
            val params = method.parameters.copy(madhab = madhab)
            for (p in places) {
                val zone = TimeZone.of(p.zone)
                for (m in listOf(3, 6, 12)) {
                    val first = LocalDate(year, m, 1)
                    for (d in 1..first.daysUntil(first.plus(1, DateTimeUnit.MONTH))) {
                        val label = "$id|${method.name}${if (madhab == OurMadhab.HANAFI) "-hanafi" else ""}|${p.name}|$year-${m.toString().padStart(2, '0')}-${d.toString().padStart(2, '0')}"
                        try {
                            val t = OurTimes(OurCoordinates(p.lat, p.lon), CalendarDay(year, m, d), params)
                            fun f(s: Long): String { val l = Instant.fromEpochSeconds(s).toLocalDateTime(zone); return "%02d:%02d".format(l.hour, l.minute) }
                            println("$label|${f(t.fajr)}|${f(t.sunrise)}|${f(t.dhuhr)}|${f(t.asr)}|${f(t.maghrib)}|${f(t.isha)}")
                        } catch (e: PrayerTimesUnavailable) {
                            println("$label|ERROR|PrayerTimesUnavailable")
                        }
                    }
                }
            }
        }
    }
}
