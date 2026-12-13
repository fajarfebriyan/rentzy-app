package com.rentzy.database

import androidx.room.immediateTransaction
import androidx.room.useWriterConnection

/** Erases all user-entered records; an interface so callers can be tested without a database. */
fun interface DataWiper {
    suspend fun wipe()
}

/**
 * Erases every row the user has entered (the "Hapus semua data" action). Runs in a
 * single write transaction, children before parents so foreign keys never block it:
 * either everything is gone or nothing is.
 */
class LocalDataWiper(private val db: RentzyDatabase) : DataWiper {
    override suspend fun wipe() {
        db.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                db.paymentDao().deleteAll()
                db.billDao().deleteAll()
                db.expenseDao().deleteAll()
                db.leaseDao().deleteAll()
                db.unitDao().deleteAll()
                db.tenantDao().deleteAll()
                db.propertyDao().deleteAll()
                db.rentalTypeDao().deleteAll()
            }
        }
    }
}
