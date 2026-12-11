import com.batoulapps.adhan2.CalculationMethod as UpMethod
import com.batoulapps.adhan2.Coordinates as UpCoordinates
import com.batoulapps.adhan2.HighLatitudeRule as UpRule
import com.batoulapps.adhan2.Madhab as UpMadhab
import com.batoulapps.adhan2.PrayerTimes as UpTimes
import com.batoulapps.adhan2.data.DateComponents
import com.batoulapps.adhan2.model.Rounding as UpRounding
import com.batoulapps.adhan2.model.Shafaq as UpShafaq

// Prints the lines of the regression grid of core/prayer's commonTest (PrayerTimesGoldenTest): the six times that Adhan's own code gives (MIT licence, so its output
// may be kept in our repo) in UTC, for places and methods that exercise every branch. Run it again and paste the output when the grid is meant to change.
private data class Golden(val name: String, val lat: Double, val lon: Double, val y: Int, val m: Int, val d: Int, val method: UpMethod, val madhab: UpMadhab = UpMadhab.SHAFI,
                          val rule: UpRule? = null, val rounding: UpRounding? = null, val shafaq: UpShafaq = UpShafaq.GENERAL)

private fun camel(name: String) = name.split("_").joinToString("") { it.lowercase().replaceFirstChar(Char::uppercase) }

fun golden() {
    val cases = listOf(
        Golden("Makkah", 21.4225, 39.8262, 2026, 3, 21, UpMethod.UMM_AL_QURA),
        Golden("Makkah", 21.4225, 39.8262, 2026, 6, 21, UpMethod.UMM_AL_QURA),
        Golden("Makkah", 21.4225, 39.8262, 2026, 12, 21, UpMethod.UMM_AL_QURA, rounding = UpRounding.NONE),
        Golden("Cairo", 30.0444, 31.2357, 2026, 3, 21, UpMethod.EGYPTIAN),
        Golden("Cairo", 30.0444, 31.2357, 2026, 9, 5, UpMethod.EGYPTIAN, madhab = UpMadhab.HANAFI),
        Golden("Jakarta", -6.2088, 106.8456, 2026, 3, 21, UpMethod.MUSLIM_WORLD_LEAGUE),
        Golden("Jakarta", -6.2088, 106.8456, 2026, 6, 21, UpMethod.MUSLIM_WORLD_LEAGUE, madhab = UpMadhab.HANAFI),
        Golden("Sydney", -33.8688, 151.2093, 2026, 6, 21, UpMethod.KARACHI),
        Golden("Sydney", -33.8688, 151.2093, 2026, 12, 21, UpMethod.KARACHI),
        Golden("NewYork", 40.7128, -74.0060, 2026, 3, 21, UpMethod.NORTH_AMERICA),
        Golden("NewYork", 40.7128, -74.0060, 2026, 11, 1, UpMethod.NORTH_AMERICA),
        Golden("Istanbul", 41.0082, 28.9784, 2026, 6, 21, UpMethod.TURKEY),
        Golden("Singapore", 1.3521, 103.8198, 2026, 3, 21, UpMethod.SINGAPORE),
        Golden("Dubai", 25.2048, 55.2708, 2026, 9, 23, UpMethod.DUBAI),
        Golden("Kuwait", 29.3759, 47.9774, 2026, 1, 15, UpMethod.KUWAIT),
        Golden("Doha", 25.2854, 51.5310, 2026, 1, 15, UpMethod.QATAR),
        Golden("London", 51.5074, -0.1278, 2026, 6, 21, UpMethod.MUSLIM_WORLD_LEAGUE),
        Golden("London", 51.5074, -0.1278, 2026, 6, 21, UpMethod.MUSLIM_WORLD_LEAGUE, rule = UpRule.MIDDLE_OF_THE_NIGHT),
        Golden("London", 51.5074, -0.1278, 2026, 6, 21, UpMethod.MUSLIM_WORLD_LEAGUE, rule = UpRule.TWILIGHT_ANGLE),
        Golden("London", 51.5074, -0.1278, 2026, 12, 21, UpMethod.MUSLIM_WORLD_LEAGUE),
        Golden("London", 51.5074, -0.1278, 2026, 6, 21, UpMethod.MOON_SIGHTING_COMMITTEE),
        Golden("London", 51.5074, -0.1278, 2026, 6, 21, UpMethod.MOON_SIGHTING_COMMITTEE, shafaq = UpShafaq.AHMER),
        Golden("London", 51.5074, -0.1278, 2026, 6, 21, UpMethod.MOON_SIGHTING_COMMITTEE, shafaq = UpShafaq.ABYAD),
        Golden("London", 51.5074, -0.1278, 2026, 12, 21, UpMethod.MOON_SIGHTING_COMMITTEE),
        Golden("Sydney", -33.8688, 151.2093, 2026, 6, 21, UpMethod.MOON_SIGHTING_COMMITTEE),
        Golden("Oslo", 59.9139, 10.7522, 2026, 6, 21, UpMethod.MOON_SIGHTING_COMMITTEE),
        Golden("Oslo", 59.9139, 10.7522, 2026, 6, 21, UpMethod.MUSLIM_WORLD_LEAGUE),
        Golden("Oslo", 59.9139, 10.7522, 2026, 12, 21, UpMethod.MUSLIM_WORLD_LEAGUE, rule = UpRule.SEVENTH_OF_THE_NIGHT),
        Golden("Anadyr", 64.7337, 177.5155, 2026, 3, 21, UpMethod.MUSLIM_WORLD_LEAGUE),
        Golden("Taveuni", -16.85, -179.95, 2026, 3, 21, UpMethod.MUSLIM_WORLD_LEAGUE),
        Golden("Kiritimati", 1.8721, -157.4278, 2028, 2, 29, UpMethod.MUSLIM_WORLD_LEAGUE),
    )
    for (c in cases) {
        val params = c.method.parameters.copy(madhab = c.madhab, highLatitudeRule = c.rule, rounding = c.rounding ?: c.method.parameters.rounding, shafaq = c.shafaq)
        val t = UpTimes(UpCoordinates(c.lat, c.lon), DateComponents(c.y, c.m, c.d), params)
        val expr = buildString {
            append("CalculationMethod.${camel(c.method.name.replace("MOON_SIGHTING", "MOONSIGHTING"))}.parameters")
            val parts = buildList {
                if (c.madhab != UpMadhab.SHAFI) add("madhab = Madhab.${c.madhab.name}")
                c.rule?.let { add("highLatitudeRule = HighLatitudeRule.${it.name}") }
                c.rounding?.let { add("rounding = Rounding.${it.name}") }
                if (c.shafaq != UpShafaq.GENERAL) add("shafaq = Shafaq.${c.shafaq.name}")
            }
            if (parts.isNotEmpty()) append(".copy(${parts.joinToString(", ")})")
        }
        val times = listOf(t.fajr, t.sunrise, t.dhuhr, t.asr, t.maghrib, t.isha).joinToString(" ") { it.toString() }
        println("        golden(\"${c.name}\", ${c.lat}, ${c.lon}, CalendarDay(${c.y}, ${c.m}, ${c.d}), $expr,\n            \"$times\"),")
    }
}
