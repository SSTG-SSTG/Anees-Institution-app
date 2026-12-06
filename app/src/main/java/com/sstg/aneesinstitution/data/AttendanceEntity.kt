package com.sstg.aneesinstitution.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "attendance")
data class AttendanceEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val studentId: Long,
    val date: String, // YYYY-MM-DD
    val status: String // PRESENT, ABSENT, LEAVE
)
