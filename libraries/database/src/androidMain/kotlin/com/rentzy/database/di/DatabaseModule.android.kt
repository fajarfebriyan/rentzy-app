package com.rentzy.database.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import com.rentzy.database.RentzyDatabase
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformDatabaseModule: Module = module {
    single<RoomDatabase.Builder<RentzyDatabase>> {
        val context: Context = androidContext()
        val dbFile = context.getDatabasePath(RentzyDatabase.DB_FILE_NAME)
        Room.databaseBuilder<RentzyDatabase>(
            context = context.applicationContext,
            name = dbFile.absolutePath,
        )
    }
}
