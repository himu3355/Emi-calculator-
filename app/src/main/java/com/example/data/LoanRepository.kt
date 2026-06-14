package com.example.data

import kotlinx.coroutines.flow.Flow

class LoanRepository(private val dao: SavedLoanDao) {
    val allSavedLoans: Flow<List<SavedLoan>> = dao.getAllSavedLoans()

    fun getLoansForUser(email: String): Flow<List<SavedLoan>> = dao.getLoansForUser(email)

    fun getGuestLoans(): Flow<List<SavedLoan>> = dao.getGuestLoans()

    suspend fun getPendingLoansForUser(email: String): List<SavedLoan> = dao.getPendingLoansForUser(email)

    suspend fun markAsSynced(ids: List<Int>) = dao.markAsSynced(ids)

    suspend fun clearUserLoans(email: String) = dao.clearUserLoans(email)

    suspend fun insertLoan(loan: SavedLoan) {
        dao.insertLoan(loan)
    }

    suspend fun deleteLoan(loan: SavedLoan) {
        dao.deleteLoan(loan)
    }

    suspend fun deleteLoanById(id: Int) {
        dao.deleteLoanById(id)
    }
}

