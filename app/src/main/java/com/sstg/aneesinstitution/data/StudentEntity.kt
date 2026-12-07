package com.sstg.aneesinstitution.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "students")
data class StudentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val studentClass: String,
    val school: String,
    val parentName: String,
    val parentPhone: String,
    val joiningDate: String,
    val gender: String = "Male",
    val medium: String = "English Medium",
    val board: String = "SB", // SB or CBSE
    val groupName: String = "None",
    val admissionDate: String = "2026-09-27",
    val monthlyFee: Double = 500.0,
    val isFeePaid: Boolean = false,
    val lastPaidMonth: String = "2026-09",
    val paymentHistory: Map<String, String> = emptyMap(), // "YYYY-MM" -> "Cash" / "GPay"
    val receiptHistory: Map<String, String> = emptyMap(), // "YYYY-MM" -> "84920"
    val notes: String = ""
)
