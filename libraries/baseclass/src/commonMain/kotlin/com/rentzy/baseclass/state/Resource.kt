package com.rentzy.baseclass.state

/**
 * Wraps the state of an asynchronous value used across the app.
 *
 * Presentation state fields typically hold a [Resource] so the UI can render
 * loading / success / error / empty uniformly.
 */
sealed class Resource<out T> {
    /** No load has been requested yet. */
    data object Uninitialized : Resource<Nothing>()

    /** A load is in progress. */
    data object Loading : Resource<Nothing>()

    /** A successful load carrying [data]. */
    data class Success<T>(val data: T) : Resource<T>()

    /** A completed load that produced no data (e.g. empty list). */
    data object Empty : Resource<Nothing>()

    /** A failed load carrying the [throwable] cause. */
    data class Error(val throwable: Throwable) : Resource<Nothing>()
}

val Resource<*>.isLoading: Boolean get() = this is Resource.Loading

/** Returns the success payload, or `null` for any non-success state. */
fun <T> Resource<T>.dataOrNull(): T? = (this as? Resource.Success)?.data
