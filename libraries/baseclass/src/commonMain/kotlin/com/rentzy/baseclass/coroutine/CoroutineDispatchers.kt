package com.rentzy.baseclass.coroutine

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

/**
 * Abstraction over the coroutine dispatchers so they can be swapped for a test
 * dispatcher in unit tests. Inject this instead of referencing [Dispatchers] directly.
 */
interface CoroutineDispatchers {
    val main: CoroutineDispatcher
    val io: CoroutineDispatcher
    val default: CoroutineDispatcher
    val unconfined: CoroutineDispatcher
}

/**
 * The platform's IO dispatcher. `Dispatchers.IO` only exists on the JVM/Android,
 * so iOS falls back to [Dispatchers.Default].
 */
expect val platformIoDispatcher: CoroutineDispatcher

class DefaultCoroutineDispatchers : CoroutineDispatchers {
    override val main: CoroutineDispatcher = Dispatchers.Main
    override val io: CoroutineDispatcher = platformIoDispatcher
    override val default: CoroutineDispatcher = Dispatchers.Default
    override val unconfined: CoroutineDispatcher = Dispatchers.Unconfined
}
