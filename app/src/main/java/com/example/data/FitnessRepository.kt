package com.example.data

import kotlinx.coroutines.flow.Flow

class FitnessRepository(private val fitnessDao: FitnessDao) {

    fun getDailyLog(dateStr: String): Flow<DailyLog?> = fitnessDao.getDailyLog(dateStr)

    suspend fun getDailyLogSync(dateStr: String): DailyLog? = fitnessDao.getDailyLogSync(dateStr)

    suspend fun insertDailyLog(log: DailyLog) = fitnessDao.insertDailyLog(log)

    fun getWorkoutsForDate(dateStr: String): Flow<List<Workout>> = fitnessDao.getWorkoutsForDate(dateStr)

    fun getAllWorkouts(): Flow<List<Workout>> = fitnessDao.getAllWorkouts()

    suspend fun insertWorkout(workout: Workout) = fitnessDao.insertWorkout(workout)

    suspend fun deleteWorkout(id: Int) = fitnessDao.deleteWorkout(id)

    fun getWeightLogs(): Flow<List<WeightLog>> = fitnessDao.getWeightLogs()

    suspend fun insertWeightLog(weightLog: WeightLog) = fitnessDao.insertWeightLog(weightLog)

    suspend fun deleteWeightLog(id: Int) = fitnessDao.deleteWeightLog(id)

    fun getRecentDailyLogs(limit: Int): Flow<List<DailyLog>> = fitnessDao.getRecentDailyLogs(limit)

    fun getExerciseSetsForDate(dateStr: String): Flow<List<WorkoutExerciseSet>> = fitnessDao.getExerciseSetsForDate(dateStr)

    suspend fun insertExerciseSet(set: WorkoutExerciseSet) = fitnessDao.insertExerciseSet(set)

    suspend fun deleteExerciseSet(id: Int) = fitnessDao.deleteExerciseSet(id)

    fun getAllExerciseNames(): Flow<List<String>> = fitnessDao.getAllExerciseNames()
}
