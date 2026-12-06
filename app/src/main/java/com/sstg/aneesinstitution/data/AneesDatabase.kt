package com.sstg.aneesinstitution.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        StudentEntity::class,
        SubjectEntity::class,
        LessonEntity::class,
        QuestionProgressEntity::class,
        AttendanceEntity::class,
        DailyClassRecordEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AneesDatabase : RoomDatabase() {
    abstract fun aneesDao(): AneesDao

    companion object {
        @Volatile
        private var INSTANCE: AneesDatabase? = null

        fun getDatabase(context: Context): AneesDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AneesDatabase::class.java,
                    "anees_institution_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
