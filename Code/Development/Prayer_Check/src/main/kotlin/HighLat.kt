import com.batoulapps.adhan2.*
import com.batoulapps.adhan2.data.DateComponents
import kotlinx.datetime.*

// High latitude rules against Aladhan's latitudeAdjustmentMethod: 1 = middle of the night, 2 = one seventh, 3 = angle based.
// Output: rule|place|date|fajr|isha or the exception Adhan throws.
fun highLat() {
    val rules = mapOf(1 to HighLatitudeRule.MIDDLE_OF_THE_NIGHT, 2 to HighLatitudeRule.SEVENTH_OF_THE_NIGHT, 3 to HighLatitudeRule.TWILIGHT_ANGLE)
    val cities = listOf(Place("London", 51.5074, -0.1278, "Europe/London"), Place("Berlin", 52.52, 13.405, "Europe/Berlin"),
        Place("Oslo", 59.9139, 10.7522, "Europe/Oslo"), Place("Tromso", 69.6492, 18.9553, "Europe/Oslo"))
    for ((id, rule) in rules) for (p in cities) for (m in listOf(3, 6, 12)) {
        val zone = TimeZone.of(p.zone)
        val first = LocalDate(2026, m, 1)
        for (d in 1..first.daysUntil(first.plus(1, DateTimeUnit.MONTH))) {
            val label = "$id|${p.name}|2026-${m.toString().padStart(2, '0')}-${d.toString().padStart(2, '0')}"
            try {
                val t = PrayerTimes(Coordinates(p.lat, p.lon), DateComponents(2026, m, d), CalculationMethod.MUSLIM_WORLD_LEAGUE.parameters.copy(highLatitudeRule = rule))
                fun f(i: kotlin.time.Instant): String { val l = i.toLocalDateTime(zone); return "%02d:%02d".format(l.hour, l.minute) }
                println("$label|${f(t.fajr)}|${f(t.isha)}")
            } catch (e: Exception) { println("$label|ERROR|${e::class.simpleName}") }
        }
    }
}
