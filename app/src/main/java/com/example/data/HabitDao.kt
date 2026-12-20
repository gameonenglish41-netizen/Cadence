package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits WHERE archived = 0 ORDER BY sortOrder ASC, id ASC")
    fun observeActiveHabits(): Flow<List<HabitEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(habit: HabitEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabits(habits: List<HabitEntity>)

    @Update
    suspend fun updateHabit(habit: HabitEntity)

    @Query("DELETE FROM habits WHERE id = :habitId")
    suspend fun deleteHabitById(habitId: Long)

    @Query("SELECT * FROM habit_logs WHERE epochDay >= :sinceEpochDay ORDER BY epochDay ASC")
    fun observeLogsSince(sinceEpochDay: Long): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND epochDay = :epochDay LIMIT 1")
    suspend fun getLog(habitId: Long, epochDay: Long): HabitLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLog(log: HabitLogEntity)

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND epochDay = :epochDay")
    suspend fun deleteLog(habitId: Long, epochDay: Long)

    @Query("SELECT COUNT(*) FROM habits WHERE archived = 0")
    suspend fun countActiveHabits(): Int
}

@Dao
interface WaterDao {
    @Query("SELECT * FROM water_logs WHERE epochDay >= :sinceEpochDay ORDER BY timestampMillis DESC")
    fun observeLogsSince(sinceEpochDay: Long): Flow<List<WaterLogEntity>>

    @Query("SELECT * FROM water_logs WHERE epochDay = :epochDay ORDER BY timestampMillis DESC")
    fun observeLogsForDay(epochDay: Long): Flow<List<WaterLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWaterLog(log: WaterLogEntity): Long

    @Query("DELETE FROM water_logs WHERE id = :logId")
    suspend fun deleteWaterLogById(logId: Long)

    @Delete
    suspend fun deleteWaterLog(log: WaterLogEntity)

    @Query("SELECT * FROM water_logs WHERE epochDay = :epochDay ORDER BY timestampMillis DESC LIMIT 1")
    suspend fun getLatestForDay(epochDay: Long): WaterLogEntity?
}
