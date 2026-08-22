package com.rentzy.baseclass.coroutine

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

// iOS/Native has no dedicated IO dispatcher; Default is the appropriate fallback.
actual val platformIoDispatcher: CoroutineDispatcher = Dispatchers.Default
