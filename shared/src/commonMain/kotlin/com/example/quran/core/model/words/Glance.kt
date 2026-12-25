package com.example.quran.core.model.words

/**
 * What a feature says about itself on its line of the main menu: a quiet line of words under its name ([caption]), a figure at the end of the line ([figure]: a time, a day,
 * a count), and for something that fills up over the day how far it has got ([progress], 0 to 1). Each is null when the feature has nothing to say, and the line then shows
 * only its name. The features never import each other or the menu, so each feature makes its own glance and the app hands it to the menu
 * (Project_Manag/Docs/Design/Navigation/linker_Navigation.md).
 */
data class Glance(val caption: String? = null, val figure: String? = null, val progress: Float? = null) {
    init {
        require(progress == null || progress in 0f..1f) { "The progress of a glance is a share from 0 to 1, $progress was given" }
    }
}
