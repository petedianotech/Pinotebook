package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [NoteEntity::class, TaskEntity::class, CategoryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class PinotebookDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    abstract fun taskDao(): TaskDao
    abstract fun categoryDao(): CategoryDao

    companion object {
        @Volatile
        private var INSTANCE: PinotebookDatabase? = null

        val DEFAULT_CATEGORIES = listOf(
            CategoryEntity(name = "Personal", colorHex = 0xFF38BDF8L, sortOrder = 0),
            CategoryEntity(name = "Work", colorHex = 0xFF818CF8L, sortOrder = 1),
            CategoryEntity(name = "Code", colorHex = 0xFF34D399L, sortOrder = 2),
            CategoryEntity(name = "Ideas", colorHex = 0xFFFBBF24L, sortOrder = 3),
            CategoryEntity(name = "Study", colorHex = 0xFFC084FCL, sortOrder = 4),
            CategoryEntity(name = "Errands", colorHex = 0xFFFB7185L, sortOrder = 5)
        )

        fun getInstance(context: Context): PinotebookDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PinotebookDatabase::class.java,
                    "pinotebook_local.db"
                )
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                getInstance(context).categoryDao().insertAll(DEFAULT_CATEGORIES)
                            }
                        }
                    })
                    .fallbackToDestructiveMigration(false)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
