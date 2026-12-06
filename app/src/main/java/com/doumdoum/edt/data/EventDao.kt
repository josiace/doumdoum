package com.doumdoum.edt.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface EventDao {

    @Query("SELECT * FROM events ORDER BY startTime ASC")
    fun observeAll(): Flow<List<ScheduleEvent>>

    @Query("SELECT * FROM events WHERE startTime >= :from ORDER BY startTime ASC")
    suspend fun upcoming(from: Long): List<ScheduleEvent>

    @Query(
        "SELECT * FROM events WHERE startTime < :end AND endTime > :start " +
            "AND (:excludeId = 0 OR id != :excludeId) ORDER BY startTime ASC"
    )
    suspend fun overlapping(start: Long, end: Long, excludeId: Long): List<ScheduleEvent>

    @Query("SELECT * FROM events WHERE id = :id")
    suspend fun getById(id: Long): ScheduleEvent?

    @Insert
    suspend fun insert(event: ScheduleEvent): Long

    @Update
    suspend fun update(event: ScheduleEvent)

    @Delete
    suspend fun delete(event: ScheduleEvent)
}
