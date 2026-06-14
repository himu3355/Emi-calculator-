package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_loans")
data class SavedLoan(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val principal: Double,
    val interestRate: Double,
    val tenureYears: Int,
    val taxRate: Double,
    val currency: String,
    val timestamp: Long = System.currentTimeMillis(),
    val userEmail: String? = null,
    val syncStatus: String = "SYNCED" // "SYNCED", "PENDING", "DELETED"
)

