package com.rentzy.database.di

import com.rentzy.database.RentzyDatabase
import com.rentzy.database.SampleDataSeeder
import com.rentzy.database.buildRentzyDatabase
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * Common database wiring. Depends on [platformDatabaseModule] to supply the
 * platform-specific [androidx.room.RoomDatabase.Builder].
 */
val databaseModule = module {
    single { buildRentzyDatabase(get()) }

    single { get<RentzyDatabase>().propertyDao() }
    single { get<RentzyDatabase>().unitDao() }
    single { get<RentzyDatabase>().rentalTypeDao() }
    single { get<RentzyDatabase>().tenantDao() }
    single { get<RentzyDatabase>().leaseDao() }
    single { get<RentzyDatabase>().billDao() }
    single { get<RentzyDatabase>().paymentDao() }
    single { get<RentzyDatabase>().expenseDao() }

    single { SampleDataSeeder(get(), get(), get(), get(), get(), get(), get(), get()) }
}

/** Provides the platform-specific [androidx.room.RoomDatabase.Builder]. */
expect val platformDatabaseModule: Module
