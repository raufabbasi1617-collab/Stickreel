package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [StickVideoEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class StickDatabase : RoomDatabase() {
    abstract fun stickVideoDao(): StickVideoDao

    companion object {
        @Volatile
        private var instance: StickDatabase? = null

        fun getInstance(context: Context): StickDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    StickDatabase::class.java,
                    "stickreel.db",
                ).build().also { instance = it }
            }
        }
    }
}
