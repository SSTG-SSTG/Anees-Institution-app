package com.sstg.aneesinstitution.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "question_progress")
data class QuestionProgressEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val studentId: Long,
    val lessonId: Long,
    val mark2Completed: Boolean = false,
    val mark3Completed: Boolean = false,
    val mark5Completed: Boolean = false
)
