package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.AppUsage
import com.example.data.model.Challenge
import com.example.data.model.FocusSession
import com.example.data.model.UserProfile

@Database(
    entities = [FocusSession::class, AppUsage::class, Challenge::class, UserProfile::class],
    version = 1,
    exportSchema = false
)
abstract class BePresentDatabase : RoomDatabase() {

    abstract fun dao(): BePresentDao

    companion object {
        @Volatile
        private var INSTANCE: BePresentDatabase? = null

        fun getDatabase(context: Context): BePresentDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    BePresentDatabase::class.java,
                    "be_present_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
