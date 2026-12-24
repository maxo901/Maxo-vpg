package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [VpnServerEntity::class, MozillaAccountEntity::class],
    version = 3,
    exportSchema = false
)
abstract class MaxoDatabase : RoomDatabase() {
    abstract fun serverDao(): VpnServerDao
    abstract fun mozillaAccountDao(): MozillaAccountDao

    companion object {
        @Volatile
        private var INSTANCE: MaxoDatabase? = null

        fun getInstance(context: Context): MaxoDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MaxoDatabase::class.java,
                    "maxo_vpn.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
