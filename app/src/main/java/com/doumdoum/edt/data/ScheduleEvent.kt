package com.doumdoum.edt.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "events")
data class ScheduleEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subject: String = "",
    val room: String = "",
    val teacher: String = "",
    val startTime: Long,
    val endTime: Long,
    val isExam: Boolean = false,
    val colorIndex: Int = 0,
    val soundUri: String? = null
)
