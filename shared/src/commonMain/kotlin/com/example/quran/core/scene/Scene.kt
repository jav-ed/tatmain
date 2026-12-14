package com.example.quran.core.scene

/** The four choices that draw a scene (the home, the adhan screen): the picture, its light, where the sun and the moon stand and what moves. */
data class Scene(val picture: ScenePicture, val light: SceneLight, val place: BodyPlace, val movement: SceneMovement) {
    /** The same scene without its movement: what a scene draws for a reader who lets nothing move, and what a phone that asks for less motion gets. */
    fun still(): Scene = copy(movement = SceneMovement.None)
}

/** A finished look: a name, a line that says what it is and the four choices that make it, chosen together. The reader can still change each choice afterwards. */
class FinishedLook(val label: String, val line: String, val scene: Scene) {
    init {
        require(scene.picture.offers(scene.light) && scene.picture.offers(scene.movement)) { "The look '$label' asks a picture for a light or a movement it cannot show: $scene" }
    }
}

/** The looks the reader can start from, in the order of the page. The first is the starting choice of the home. */
val FINISHED_LOOKS: List<FinishedLook> = listOf(
    FinishedLook("Calm dunes", "Dunes, with the sun and the moon on the hour", Scene(ScenePicture.Dunes, SceneLight.SunAndMoon, BodyPlace.Behind, SceneMovement.None)),
    FinishedLook("Stillwater", "A mountain lake in a gentle breeze", Scene(ScenePicture.Stillwater, SceneLight.SunAndMoon, BodyPlace.Behind, SceneMovement.Breeze)),
    FinishedLook("Palms in the breeze", "Palms on a still pond, in a light breeze", Scene(ScenePicture.Oasis, SceneLight.SunAndMoon, BodyPlace.Behind, SceneMovement.Breeze)),
    FinishedLook("Stars and fireflies", "A tree, stars that turn through the night, and fireflies", Scene(ScenePicture.Tree, SceneLight.TurningSky, BodyPlace.Behind, SceneMovement.Fireflies)),
    FinishedLook("Autumn leaves", "A tree, and leaves that come down slowly", Scene(ScenePicture.Tree, SceneLight.SunAndMoon, BodyPlace.Behind, SceneMovement.Leaves)),
    FinishedLook("Rain on the olive tree", "A grey sky, and rain", Scene(ScenePicture.OliveTree, SceneLight.SunAndMoon, BodyPlace.Behind, SceneMovement.Rain)),
    FinishedLook("Snow on the plant", "A grey sky, and snow", Scene(ScenePicture.Plant, SceneLight.SunAndMoon, BodyPlace.Behind, SceneMovement.Snow)),
    FinishedLook("The shadow of the hour", "A sundial: its shadow turns with the day", Scene(ScenePicture.Sundial, SceneLight.SunAndMoon, BodyPlace.Behind, SceneMovement.None)),
    FinishedLook("Light through the lattice", "The light moves across the wall with the hour", Scene(ScenePicture.Lattice, SceneLight.SunAndMoon, BodyPlace.Behind, SceneMovement.None)),
)
