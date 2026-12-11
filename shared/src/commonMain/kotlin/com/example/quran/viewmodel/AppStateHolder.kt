package com.example.quran.viewmodel

import com.example.quran.core.app.AppState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** The one state of the app, Loading and then Ready, and the ways the parts of the view model read and change it. */
class AppStateHolder {
    private val _state = MutableStateFlow<AppState>(AppState.Loading())
    val state: StateFlow<AppState> = _state.asStateFlow()

    /**
     * The loaded state. [what] is the sentence that begins the error ("Settings cannot change"): asking before the Quran is loaded is a bug of the caller, so it stops with
     * "[what] before the Quran is loaded" and is never answered with a default.
     */
    fun ready(what: String): AppState.Ready = _state.value as? AppState.Ready ?: error("$what before the Quran is loaded")

    /** The loaded state, or null while the Quran loads, for the work that is only worth doing once it is loaded. */
    fun readyOrNull(): AppState.Ready? = _state.value as? AppState.Ready

    /** Replaces the state: Ready once the Quran and the saved choices are read, then again with every change of what the screens draw. */
    fun show(state: AppState) {
        _state.value = state
    }

    /**
     * Changes the loaded state in one step. [change] may return the state it was given, which is how a result of a background load that is no longer wanted (the reader chose
     * another translation meanwhile) is dropped. A change that arrives while the app is still Loading is dropped too: there is nothing to change yet.
     */
    fun update(change: (AppState.Ready) -> AppState.Ready) {
        _state.update { current -> if (current is AppState.Ready) change(current) else current }
    }
}
