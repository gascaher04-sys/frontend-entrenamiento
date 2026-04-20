package com.example.biometricos.dominios

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "workouts")
data class Workout(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val type: String,
    val value: Float,
    val unit: String,
    val durationMinutes: Int,
    val date: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false
)

val mockWeeklyStats = listOf(
    Workout(type = "Running", value = 5f, unit = "km", durationMinutes = 25, date = "Lun", isSynced = true),
    Workout(type = "Running", value = 8f, unit = "km", durationMinutes = 40, date = "Mar", isSynced = true),
    Workout(type = "Cycling", value = 15f, unit = "km", durationMinutes = 45, date = "Mie", isSynced = true),
    Workout(type = "Running", value = 6f, unit = "km", durationMinutes = 30, date = "Jue", isSynced = true),
    Workout(type = "Running", value = 10f, unit = "km", durationMinutes = 50, date = "Vie", isSynced = true),
    Workout(type = "Cycling", value = 20f, unit = "km", durationMinutes = 60, date = "Sab", isSynced = true),
    Workout(type = "Running", value = 12f, unit = "km", durationMinutes = 65, date = "Dom", isSynced = true)
)
