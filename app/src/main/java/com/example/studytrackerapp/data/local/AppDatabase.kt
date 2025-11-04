package com.example.studytrackerapp.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

@Database(entities = [StudySession::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun sessionDao(): StudySessionDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(context, AppDatabase::class.java, "study.db")
                    .fallbackToDestructiveMigration()
                    .addCallback(object : Callback() {
                        override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                            super.onCreate(db)
                            // Seed a few sessions so the list isn't empty on first run
                            CoroutineScope(Dispatchers.IO).launch {
                                get(context).sessionDao().insertAll(
                                    StudySession(
                                        subjectId = "1",
                                        subjectName = "Mathematics",
                                        dateEpochDay = LocalDate.now().minusDays(1).toEpochDay(),
                                        durationMinutes = 45, focusLevel = 4
                                    ),
                                    StudySession(
                                        subjectId = "2",
                                        subjectName = "Physics",
                                        dateEpochDay = LocalDate.now().toEpochDay(),
                                        durationMinutes = 60, focusLevel = 3
                                    ),
                                    StudySession(
                                        subjectId = "1",
                                        subjectName = "Mathematics",
                                        dateEpochDay = LocalDate.now().minusDays(3).toEpochDay(),
                                        durationMinutes = 30, focusLevel = 5
                                    )
                                )
                            }
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
