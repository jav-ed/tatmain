package com.example.quran.core.scene

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey

/** Keep the original rain keys and field order. An absent key predates that effect's controls. */
internal class AtmospherePreferences(scope: String) {
    private val rain = stringPreferencesKey("${scope}_rain")
    private val snow = stringPreferencesKey("${scope}_snow")
    private val fireflies = stringPreferencesKey("${scope}_fireflies")
    private val falling = stringPreferencesKey("${scope}_falling")
    private val petals = stringPreferencesKey("${scope}_petals")
    private val leaves = stringPreferencesKey("${scope}_leaves")

    fun read(saved: Preferences) = AtmosphereSettings(
        rain = saved[rain]?.let { RainSettings.decode(it) } ?: RainSettings.Steady,
        snow = saved[snow]?.let {
            val (amount, size, wind, speed) = percentages(snow.name, it)
            SnowSettings(amount, size, wind, speed)
        } ?: SnowSettings.Steady,
        fireflies = saved[fireflies]?.let {
            val (amount, glow, movement, pulse) = percentages(fireflies.name, it)
            FireflySettings(amount, glow, movement, pulse)
        } ?: FireflySettings.Glowing,
        falling = saved[falling]?.let { raw ->
            requireNotNull(FallingKind.entries.find { it.name == raw }) { "Unknown falling effect in ${falling.name} '$raw'" }
        } ?: FallingKind.Leaves,
        petals = saved[petals]?.let { raw ->
            val palette = requireNotNull(PetalPalette.entries.find { it.name == raw.substringBefore(',') }) {
                "Unknown petal palette in saved ${petals.name} '$raw'"
            }
            val (amount, size, wind, speed) = percentages(petals.name, raw.substringAfter(','))
            PetalSettings(palette, amount, size, wind, speed)
        } ?: PetalSettings(),
        leaves = saved[leaves]?.let { raw ->
            val palette = requireNotNull(LeafPalette.entries.find { it.name == raw.substringBefore(',') }) {
                "Unknown leaf palette in saved ${leaves.name} '$raw'"
            }
            val (amount, size, wind, speed) = percentages(leaves.name, raw.substringAfter(','))
            LeafSettings(palette, amount, size, wind, speed)
        } ?: LeafSettings(),
    )

    fun write(saved: MutablePreferences, tuning: AtmosphereSettings) {
        saved[rain] = tuning.rain.encode()
        saved[snow] = with(tuning.snow) { "$amount,$size,$wind,$speed" }
        saved[falling] = tuning.falling.name
        saved[petals] = with(tuning.petals) { "${palette.name},$amount,$size,$wind,$speed" }
        saved[leaves] = with(tuning.leaves) { "${palette.name},$amount,$size,$wind,$speed" }
        saved[fireflies] = with(tuning.fireflies) { "$amount,$glow,$movement,$pulse" }
    }

    fun clear(saved: MutablePreferences) {
        saved.remove(rain)
        saved.remove(snow)
        saved.remove(fireflies)
        saved.remove(falling)
        saved.remove(petals)
        saved.remove(leaves)
    }
}

private fun percentages(key: String, raw: String): List<Int> {
    val parts = raw.split(',')
    require(parts.size == 4) { "Saved $key needs four percentages, got '$raw'" }
    return parts.map { requireNotNull(it.toIntOrNull()) { "Invalid number '$it' in saved $key '$raw'" } }
}
