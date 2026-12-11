package com.example.quran.core.scene

/**
 * What moves in the picture of a scene, whatever the hour is (Project_Manag/Docs/Design/Home/backdrop_Layers.md): nothing, clouds in the sky, leaves, rain or snow that fall, fireflies, or
 * a breeze in the trees. [overcast] is how grey the weather makes the sky (rain and snow bring their own sky: grey, a dim sun, heavy clouds and no stars); [needsSky] movements need a picture
 * with a sky and [needsSway] ones need something that sways ([ScenePicture.offers]). The reader can also let the movement stand still ([com.example.quran.core.home.HomeSettings.moving]), and a phone that asks for less
 * motion always does.
 */
enum class SceneMovement(
    val label: String,
    val line: String,
    val overcast: Float = 0f,
    val needsSky: Boolean = false,
    val needsSway: Boolean = false,
) {
    None("None", "The picture stands still"),
    Clouds("Clouds", "Soft clouds drift across the sky", needsSky = true),
    Leaves("Falling leaves", "Leaves come down slowly over the picture"),
    Rain("Rain", "A grey sky, and rain falls over the picture", overcast = 1f),
    Snow("Snow", "A grey sky, and snow falls over the picture", overcast = 0.75f),
    Fireflies("Fireflies", "Small lights drift through the picture, brightest at night"),
    Breeze("Breeze", "Trees, palms and plants sway in the wind", needsSway = true),
}
