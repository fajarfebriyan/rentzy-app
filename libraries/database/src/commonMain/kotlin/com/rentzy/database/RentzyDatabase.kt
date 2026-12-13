package com.rentzy.database

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.TypeConverters
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.rentzy.baseclass.coroutine.platformIoDispatcher
import com.rentzy.database.dao.BillDao
import com.rentzy.database.dao.ExpenseDao
import com.rentzy.database.dao.LeaseDao
import com.rentzy.database.dao.PaymentDao
import com.rentzy.database.dao.PropertyDao
import com.rentzy.database.dao.RentalTypeDao
import com.rentzy.database.dao.TenantDao
import com.rentzy.database.dao.UnitDao
import com.rentzy.database.entity.BillEntity
import com.rentzy.database.entity.ExpenseEntity
import com.rentzy.database.entity.LeaseEntity
import com.rentzy.database.entity.PaymentEntity
import com.rentzy.database.entity.PropertyEntity
import com.rentzy.database.entity.RentalTypeEntity
import com.rentzy.database.entity.TenantEntity
import com.rentzy.database.entity.UnitEntity

@Database(
    entities = [
        PropertyEntity::class,
        UnitEntity::class,
        RentalTypeEntity::class,
        TenantEntity::class,
        LeaseEntity::class,
        BillEntity::class,
        PaymentEntity::class,
        ExpenseEntity::class,
    ],
    version = RentzyDatabase.VERSION,
    exportSchema = true,
)
@TypeConverters(RentzyConverters::class)
@ConstructedBy(RentzyDatabaseConstructor::class)
abstract class RentzyDatabase : RoomDatabase() {
    abstract fun propertyDao(): PropertyDao
    abstract fun unitDao(): UnitDao
    abstract fun rentalTypeDao(): RentalTypeDao
    abstract fun tenantDao(): TenantDao
    abstract fun leaseDao(): LeaseDao
    abstract fun billDao(): BillDao
    abstract fun paymentDao(): PaymentDao
    abstract fun expenseDao(): ExpenseDao

    companion object {
        const val DB_FILE_NAME = "rentzy.db"

        /**
         * Current schema version. Bumping it REQUIRES a matching migration in
         * [RentzyMigrations.ALL] — released installs hold real user data with no
         * server copy, so there is no destructive fallback for them.
         */
        const val VERSION = 3
    }
}

/**
 * Room KMP generates the platform `actual` for this object at compile time
 * (via [ConstructedBy]); no hand-written actual is required.
 */
@Suppress("NO_ACTUAL_FOR_EXPECT", "KotlinNoActualForExpect")
expect object RentzyDatabaseConstructor : RoomDatabaseConstructor<RentzyDatabase> {
    override fun initialize(): RentzyDatabase
}

/** Finalizes a platform-provided [builder] into a ready [RentzyDatabase]. */
fun buildRentzyDatabase(builder: RoomDatabase.Builder<RentzyDatabase>): RentzyDatabase =
    builder
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(platformIoDispatcher)
        .addMigrations(*RentzyMigrations.ALL)
        // Only pre-release dev schemas may be wiped; anything from the first public
        // release on must migrate (a missing migration fails loudly instead of erasing data).
        .fallbackToDestructiveMigrationFrom(true, *RentzyMigrations.PRE_RELEASE_VERSIONS)
        .build()
