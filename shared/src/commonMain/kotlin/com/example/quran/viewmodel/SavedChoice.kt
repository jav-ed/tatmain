package com.example.quran.viewmodel

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * A group of choices that is kept apart from the app's state because it does not need the Quran and changes with a tap on a page of its own (the prayer times, the call to prayer,
 * the home, the calendar). A change shows at once and is saved, in the order the changes came.
 */
class SavedChoice<T>(initial: T, private val scope: CoroutineScope, private val save: suspend (T) -> Unit) {
    private val _state = MutableStateFlow(initial)
    val state: StateFlow<T> = _state.asStateFlow()
    private val _saved = MutableStateFlow(initial)
    val saved: StateFlow<T> = _saved.asStateFlow()
    private val writes = Mutex()

    /** Sets what was read from the file at launch. It is not written back. */
    fun load(saved: T) {
        _state.value = saved
        _saved.value = saved
    }

    /** Applies a change and saves the result. */
    fun update(change: (T) -> T) {
        val updated = change(_state.value)
        _state.value = updated
        // Resource protections retain the previous disk choice until its replacement is actually committed.
        scope.launch { writes.withLock { save(updated); _saved.value = updated } }
    }
}
