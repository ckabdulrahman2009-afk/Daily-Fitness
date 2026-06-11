package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface FitnessDao {

    @Query("SELECT * FROM daily_logs WHERE dateStr = :dateStr")
    fun getDailyLog(dateStr: String): Flow<DailyLog?>

    @Query("SELECT * FROM daily_logs WHERE dateStr = :dateStr")
    suspend fun getDailyLogSync(dateStr: String): DailyLog?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyLog(log: DailyLog)

    @Query("SELECT * FROM workouts WHERE dateStr = :dateStr ORDER BY timestamp DESC")
    fun getWorkoutsForDate(dateStr: String): Flow<List<Workout>>

    @Query("SELECT * FROM workouts ORDER BY timestamp DESC")
    fun getAllWorkouts(): Flow<List<Workout>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkout(workout: Workout)

    @Query("DELETE FROM workouts WHERE id = :id")
    suspend fun deleteWorkout(id: Int)

    @Query("SELECT * FROM weight_logs ORDER BY timestamp ASC")
    fun getWeightLogs(): Flow<List<WeightLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeightLog(weightLog: WeightLog)

    @Query("DELETE FROM weight_logs WHERE id = :id")
    suspend fun deleteWeightLog(id: Int)

    @Query("SELECT * FROM daily_logs ORDER BY dateStr DESC LIMIT :limit")
    fun getRecentDailyLogs(limit: Int): Flow<List<DailyLog>>

    @Query("SELECT * FROM workout_exercise_sets WHERE dateStr = :dateStr ORDER BY timestamp ASC")
    fun getExerciseSetsForDate(dateStr: String): Flow<List<WorkoutExerciseSet>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExerciseSet(set: WorkoutExerciseSet)

    @Query("DELETE FROM workout_exercise_sets WHERE id = :id")
    suspend fun deleteExerciseSet(id: Int)

    @Query("SELECT DISTINCT exerciseName FROM workout_exercise_sets ORDER BY exerciseName ASC")
    fun getAllExerciseNames(): Flow<List<String>>
}
