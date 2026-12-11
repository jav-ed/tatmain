package com.example.quran.core.dua

/** One category of the duas section ("Forgiveness and mercy"). The [title] is the provider's name for it, shown as the file gives it. */
data class DuaCategory(val id: String, val title: String) {
    init {
        requireDuaId("category", id)
        require(title.isNotBlank()) { "The category $id has no title" }
    }
}

private val ID_SHAPE = Regex("[a-z0-9]+(-[a-z0-9]+)*")

/** An id is the key of a route and of a saved dua, so it has one shape: lower case words joined by dashes. */
internal fun requireDuaId(what: String, id: String) {
    require(ID_SHAPE.matches(id)) { "The $what id \"$id\" is not lower case words joined by dashes" }
}
