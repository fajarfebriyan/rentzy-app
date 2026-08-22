package com.rentzy.baseclass.viewmodel

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Base class for all ViewModels. Holds a single immutable [state] of type [S]
 * exposed as a [StateFlow], updated via [setState] using data-class `copy`.
 *
 * Extends the multiplatform [ViewModel] so [viewModelScope] and lifecycle
 * clearing work identically on Android and iOS.
 *
 * Observe from Compose with `viewModel.state.collectAsStateWithLifecycle()`.
 */
abstract class BaseViewModel<S>(initialState: S) : ViewModel() {

    private val _state = MutableStateFlow(initialState)
    val state: StateFlow<S> = _state.asStateFlow()

    /** The current state snapshot. */
    protected val currentState: S get() = _state.value

    /** Atomically updates the state by applying [reducer] to the current value. */
    protected fun setState(reducer: S.() -> S) {
        _state.update { it.reducer() }
    }
}
