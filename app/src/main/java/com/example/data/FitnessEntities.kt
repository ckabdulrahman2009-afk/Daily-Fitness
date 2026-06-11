package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_logs")
data class DailyLog(
    @PrimaryKey val dateStr: String, // format "YYYY-MM-DD"
    val waterMl: Int = 0,
    val caloriesConsumed: Int = 0,
    val note: String = ""
)

@Entity(tableName = "workouts")
data class Workout(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val dateStr: String, // format "YYYY-MM-DD"
    val name: String,
    val category: String, // "Strength", "Cardio", "Yoga", "Mindfulness", "Custom"
    val durationMinutes: Int,
    val caloriesBurned: Int,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "weight_logs")
data class WeightLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val dateStr: String, // format "YYYY-MM-DD"
    val weightKg: Double,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "workout_exercise_sets")
data class WorkoutExerciseSet(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val dateStr: String, // format "YYYY-MM-DD"
    val exerciseName: String,
    val setNumber: Int,
    val reps: Int,
    val weightKg: Double,
    val timestamp: Long = System.currentTimeMillis()
)
