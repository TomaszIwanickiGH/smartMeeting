package com.example.myapplication.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

// Uwaga: zwiększ wersję przy zmianach w schemacie
@Database(entities = [Meeting::class], version = 1, exportSchema = false)
abstract class MeetingDatabase : RoomDatabase() {

    abstract fun meetingDao(): MeetingDao

    companion object {
        @Volatile
        private var INSTANCE: MeetingDatabase? = null

        fun getDatabase(context: Context): MeetingDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MeetingDatabase::class.java,
                    "meeting_database"
                )
                    .fallbackToDestructiveMigration() // usuwa starą bazę przy zmianie wersji
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
