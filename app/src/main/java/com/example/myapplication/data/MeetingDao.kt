package com.example.myapplication.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MeetingDao {

    @Query("SELECT * FROM meeting ORDER BY startTime ASC")
    fun getAllMeetingsFlow(): Flow<List<Meeting>> // Flow do Live update w Compose

    @Query("SELECT * FROM meeting ORDER BY startTime ASC")
    suspend fun getAllMeetingsList(): List<Meeting>
    @Query("SELECT * FROM meeting WHERE id = :id LIMIT 1")
    suspend fun getById(id: Int): Meeting?  // Pobranie po ID, używane do usuwania po zakończeniu

    @Insert
    suspend fun insert(meeting: Meeting): Long

    @Update
    suspend fun update(meeting: Meeting)

    @Delete
    suspend fun delete(meeting: Meeting)

    @Query("DELETE FROM meeting WHERE endTime < :now")
    suspend fun deletePastMeetings(now: Long)
}
