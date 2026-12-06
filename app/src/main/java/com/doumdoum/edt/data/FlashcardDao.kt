package com.doumdoum.edt.data

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert

@Dao
interface FlashcardDao {

    @Query("SELECT * FROM flashcard_progress WHERE examId = :examId")
    suspend fun forExam(examId: Long): List<FlashcardProgress>

    @Upsert
    suspend fun upsert(progress: FlashcardProgress)
}
