package com.example.quran.core.scene

/** The four choices that draw a scene (the home, the adhan screen): the picture, its light, where the sun and the moon stand and what moves. */
data class Scene(val picture: ScenePicture, val light: SceneLight, val place: BodyPlace, val movement: SceneMovement) {
    /** The same scene without its movement: what a scene draws for a reader who lets nothing move, and what a phone that asks for less motion gets. */
    fun still(): Scene = copy(movement = SceneMovement.None)
}

/** A finished look: a name and the four choices that make it, chosen together. The reader can still change each choice afterwards. */
class FinishedLook(val label: String, val scene: Scene) {
    init {
        require(scene.picture.offers(scene.light) && scene.picture.offers(scene.movement)) { "The look '$label' asks a picture for a light or a movement it cannot show: $scene" }
    }
}

/** The looks the reader can start from, in the order of the page. The first is the starting choice of the home. */
val FINISHED_LOOKS: List<FinishedLook> = listOf(
    FinishedLook("Lake breeze", Scene(ScenePicture.Stillwater, SceneLight.SunAndMoon, BodyPlace.Behind, SceneMovement.Breeze)),
    FinishedLook("Calm dunes", Scene(ScenePicture.Dunes, SceneLight.SunAndMoon, BodyPlace.Behind, SceneMovement.None)),
    FinishedLook("Palms in the breeze", Scene(ScenePicture.Oasis, SceneLight.SunAndMoon, BodyPlace.Behind, SceneMovement.Breeze)),
    FinishedLook("Stars and fireflies", Scene(ScenePicture.Stillwater, SceneLight.TurningSky, BodyPlace.Behind, SceneMovement.Fireflies)),
    FinishedLook("Autumn leaves", Scene(ScenePicture.SunlitCourtyard, SceneLight.SunAndMoon, BodyPlace.Behind, SceneMovement.Leaves)),
    FinishedLook("Rain on the olive tree", Scene(ScenePicture.OliveTree, SceneLight.SunAndMoon, BodyPlace.Behind, SceneMovement.Rain)),
    FinishedLook("Snow on the lake", Scene(ScenePicture.Stillwater, SceneLight.SunAndMoon, BodyPlace.Behind, SceneMovement.Snow)),
    FinishedLook("Light in the grotto", Scene(ScenePicture.Grotto, SceneLight.SunAndMoon, BodyPlace.Behind, SceneMovement.None)),
    FinishedLook("Light through the lattice", Scene(ScenePicture.Lattice, SceneLight.SunAndMoon, BodyPlace.Behind, SceneMovement.None)),
)
