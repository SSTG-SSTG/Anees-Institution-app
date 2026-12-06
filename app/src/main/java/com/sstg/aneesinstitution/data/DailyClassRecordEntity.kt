package com.sstg.aneesinstitution.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_class_records")
data class DailyClassRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val date: String, // YYYY-MM-DD
    val summary: String,
    val homework: String
)
