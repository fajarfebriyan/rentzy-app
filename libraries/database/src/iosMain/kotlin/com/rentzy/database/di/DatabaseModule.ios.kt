package com.rentzy.database.di

import androidx.room.Room
import androidx.room.RoomDatabase
import com.rentzy.database.RentzyDatabase
import kotlinx.cinterop.ExperimentalForeignApi
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

actual val platformDatabaseModule: Module = module {
    single<RoomDatabase.Builder<RentzyDatabase>> {
        val dbFilePath = documentDirectory() + "/" + RentzyDatabase.DB_FILE_NAME
        Room.databaseBuilder<RentzyDatabase>(name = dbFilePath)
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun documentDirectory(): String {
    val documentDirectory = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = false,
        error = null,
    )
    return requireNotNull(documentDirectory?.path)
}
