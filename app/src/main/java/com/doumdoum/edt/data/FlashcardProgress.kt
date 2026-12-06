package com.doumdoum.edt.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "flashcard_progress")
data class FlashcardProgress(
    @PrimaryKey val questionId: Long,
    val examId: Long,
    val box: Int,
    val updatedAt: Long
)
