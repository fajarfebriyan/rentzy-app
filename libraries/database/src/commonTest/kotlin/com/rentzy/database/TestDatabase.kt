package com.rentzy.database

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers

/** A throwaway in-memory [RentzyDatabase] for DAO tests. Call [RentzyDatabase.close] when done. */
fun newTestDatabase(): RentzyDatabase =
    Room.inMemoryDatabaseBuilder<RentzyDatabase>()
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.Default)
        .build()
