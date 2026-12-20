package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val description: String = "",
    val frequency: String = HabitFrequency.DAILY.name,
    val targetPerPeriod: Int = 1,
    val unitLabel: String = "time",
    val iconKey: String = "leaf",
    val colorKey: String = "emerald",
    val sortOrder: Int = 0,
    val archived: Boolean = false,
    val createdEpochDay: Long
)

@Entity(
    tableName = "habit_logs",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["habitId", "epochDay"], unique = true),
        Index(value = ["epochDay"])
    ]
)
data class HabitLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val habitId: Long,
    val epochDay: Long,
    val count: Int
)

@Entity(
    tableName = "water_logs",
    indices = [Index(value = ["epochDay"])]
)
data class WaterLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val epochDay: Long,
    val amountMl: Int,
    val label: String = "Water",
    val timestampMillis: Long = System.currentTimeMillis()
)

enum class HabitFrequency(val displayName: String, val shortLabel: String) {
    DAILY("Daily", "Daily"),
    WEEKLY("Weekly", "Weekly");

    companion object {
        fun fromName(raw: String): HabitFrequency =
            entries.firstOrNull { it.name == raw } ?: DAILY
    }
}
