package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [SavedLoan::class], version = 2, exportSchema = false)
abstract class LoanDatabase : RoomDatabase() {
    abstract val savedLoanDao: SavedLoanDao

    companion object {
        @Volatile
        private var INSTANCE: LoanDatabase? = null

        fun getDatabase(context: Context): LoanDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    LoanDatabase::class.java,
                    "loan_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
