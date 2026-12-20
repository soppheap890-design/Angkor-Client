package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        InstalledVersionEntity::class,
        InstalledModEntity::class,
        AccountEntity::class,
        JavaRuntimeEntity::class,
        LogEntryEntity::class,
        TouchButtonEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AngkorDatabase : RoomDatabase() {
    abstract fun angkorDao(): AngkorDao

    companion object {
        @Volatile
        private var INSTANCE: AngkorDatabase? = null

        fun getInstance(context: Context): AngkorDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AngkorDatabase::class.java,
                    "angkor_client.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { INSTANCE = it }
            }
        }
    }
}
