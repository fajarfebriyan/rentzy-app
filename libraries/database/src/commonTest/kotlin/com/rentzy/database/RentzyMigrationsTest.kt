package com.rentzy.database

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RentzyMigrationsTest {

    @Test
    fun every_schema_bump_after_the_first_release_has_a_migration() {
        val steps = RentzyMigrations.ALL.map { it.startVersion to it.endVersion }.toSet()
        for (from in RentzyMigrations.FIRST_RELEASED_VERSION until RentzyDatabase.VERSION) {
            assertTrue(
                (from to from + 1) in steps,
                "Missing Migration($from, ${from + 1}): released installs would fail to open the database",
            )
        }
    }

    @Test
    fun released_versions_are_never_wiped() {
        val wiped = RentzyMigrations.PRE_RELEASE_VERSIONS.toList()
        assertEquals((1 until RentzyMigrations.FIRST_RELEASED_VERSION).toList(), wiped)
        assertTrue(wiped.none { it >= RentzyMigrations.FIRST_RELEASED_VERSION })
    }
}
