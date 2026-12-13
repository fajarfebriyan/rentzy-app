package com.rentzy.database

import androidx.room.migration.Migration

/**
 * Schema migrations for [RentzyDatabase].
 *
 * Version [FIRST_RELEASED_VERSION] shipped to the Play Store, so every later schema
 * change needs a `Migration(n, n + 1)` here (write the SQL by diffing
 * `schemas/com.rentzy.database.RentzyDatabase/<n>.json` against `<n+1>.json`).
 * `RentzyMigrationsTest` fails if a step is missing.
 */
object RentzyMigrations {

    /** The schema version of the first public release (1.0). */
    const val FIRST_RELEASED_VERSION = 3

    /** Dev-only schemas that never reached users; still wiped on upgrade. */
    val PRE_RELEASE_VERSIONS: IntArray = (1 until FIRST_RELEASED_VERSION).toList().toIntArray()

    val ALL: Array<Migration> = arrayOf(
        // Add Migration(3, 4) { connection -> connection.execSQL("...") } here.
    )
}
