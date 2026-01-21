package com.example.myapplication.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity
data class Meeting(
    @PrimaryKey(autoGenerate = true)
    val id: Int? = null,
    val title: String,
    val startTime: Long,
    val endTime: Long
)
