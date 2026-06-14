package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedLoanDao {
    @Query("SELECT * FROM saved_loans ORDER BY timestamp DESC")
    fun getAllSavedLoans(): Flow<List<SavedLoan>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLoan(loan: SavedLoan)

    @Delete
    suspend fun deleteLoan(loan: SavedLoan)

    @Query("DELETE FROM saved_loans WHERE id = :id")
    suspend fun deleteLoanById(id: Int)
}
