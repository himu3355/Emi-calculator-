package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedLoanDao {
    @Query("SELECT * FROM saved_loans ORDER BY timestamp DESC")
    fun getAllSavedLoans(): Flow<List<SavedLoan>>

    @Query("SELECT * FROM saved_loans WHERE userEmail = :email ORDER BY timestamp DESC")
    fun getLoansForUser(email: String): Flow<List<SavedLoan>>

    @Query("SELECT * FROM saved_loans WHERE userEmail IS NULL ORDER BY timestamp DESC")
    fun getGuestLoans(): Flow<List<SavedLoan>>

    @Query("SELECT * FROM saved_loans WHERE userEmail = :email AND syncStatus = 'PENDING'")
    suspend fun getPendingLoansForUser(email: String): List<SavedLoan>

    @Query("UPDATE saved_loans SET syncStatus = 'SYNCED' WHERE id IN (:ids)")
    suspend fun markAsSynced(ids: List<Int>)

    @Query("DELETE FROM saved_loans WHERE userEmail = :email")
    suspend fun clearUserLoans(email: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLoan(loan: SavedLoan)

    @Delete
    suspend fun deleteLoan(loan: SavedLoan)

    @Query("DELETE FROM saved_loans WHERE id = :id")
    suspend fun deleteLoanById(id: Int)
}

