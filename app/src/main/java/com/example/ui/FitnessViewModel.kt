package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class FitnessViewModel(private val repository: FitnessRepository) : ViewModel() {

    // Target values
    val waterGoalMl = 2500
    val calorieTargetKcal = 2200

    private val _selectedDate = MutableStateFlow(getTodayDateStr())
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    // Observe daily log for selected date
    @OptIn(ExperimentalCoroutinesApi::class)
    val dailyLogState: StateFlow<DailyLog?> = _selectedDate
        .flatMapLatest { date -> repository.getDailyLog(date) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Observe workouts for selected date
    @OptIn(ExperimentalCoroutinesApi::class)
    val workoutsState: StateFlow<List<Workout>> = _selectedDate
        .flatMapLatest { date -> repository.getWorkoutsForDate(date) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // All workouts for stats & streak
    val allWorkouts: StateFlow<List<Workout>> = repository.getAllWorkouts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Recent daily logs for streak computation
    val recentDailyLogs: StateFlow<List<DailyLog>> = repository.getRecentDailyLogs(30)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Weight logs state
    val weightLogsState: StateFlow<List<WeightLog>> = repository.getWeightLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Observe exercise sets for selected date
    @OptIn(ExperimentalCoroutinesApi::class)
    val exerciseSetsState: StateFlow<List<WorkoutExerciseSet>> = _selectedDate
        .flatMapLatest { date -> repository.getExerciseSetsForDate(date) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // All distinct exercise names logged
    val allExerciseNames: StateFlow<List<String>> = repository.getAllExerciseNames()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active streak calculated from activity dates
    val activeStreak: StateFlow<Int> = combine(recentDailyLogs, allWorkouts) { dailyLogs, workouts ->
        calculateStreak(dailyLogs, workouts)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Calendar utility methods
    fun getTodayDateStr(): String {
        val df = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return df.format(Calendar.getInstance().time)
    }

    fun selectDateOffset(offset: Int) {
        val currentStr = _selectedDate.value
        val df = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val cal = Calendar.getInstance()
        try {
            val date = df.parse(currentStr)
            if (date != null) cal.time = date
        } catch (_: Exception) {}
        cal.add(Calendar.DAY_OF_YEAR, offset)
        _selectedDate.value = df.format(cal.time)
    }

    fun selectDate(dateStr: String) {
        _selectedDate.value = dateStr
    }

    // Actions
    fun addWater(ml: Int) {
        viewModelScope.launch {
            val date = _selectedDate.value
            val currentLog = repository.getDailyLogSync(date) ?: DailyLog(dateStr = date)
            val updated = currentLog.copy(waterMl = (currentLog.waterMl + ml).coerceAtLeast(0))
            repository.insertDailyLog(updated)
        }
    }

    fun setWater(ml: Int) {
        viewModelScope.launch {
            val date = _selectedDate.value
            val currentLog = repository.getDailyLogSync(date) ?: DailyLog(dateStr = date)
            val updated = currentLog.copy(waterMl = ml.coerceAtLeast(0))
            repository.insertDailyLog(updated)
        }
    }

    fun addCalories(calories: Int) {
        viewModelScope.launch {
            val date = _selectedDate.value
            val currentLog = repository.getDailyLogSync(date) ?: DailyLog(dateStr = date)
            val updated = currentLog.copy(caloriesConsumed = (currentLog.caloriesConsumed + calories).coerceAtLeast(0))
            repository.insertDailyLog(updated)
        }
    }

    fun setCalories(calories: Int) {
        viewModelScope.launch {
            val date = _selectedDate.value
            val currentLog = repository.getDailyLogSync(date) ?: DailyLog(dateStr = date)
            val updated = currentLog.copy(caloriesConsumed = calories.coerceAtLeast(0))
            repository.insertDailyLog(updated)
        }
    }

    fun addWorkout(name: String, category: String, durationMin: Int, calBurned: Int) {
        viewModelScope.launch {
            val date = _selectedDate.value
            val workout = Workout(
                dateStr = date,
                name = name,
                category = category,
                durationMinutes = durationMin,
                caloriesBurned = calBurned
            )
            repository.insertWorkout(workout)
        }
    }

    fun deleteWorkout(workoutId: Int) {
        viewModelScope.launch {
            repository.deleteWorkout(workoutId)
        }
    }

    fun addWeightLog(weight: Double) {
        viewModelScope.launch {
            val date = _selectedDate.value
            val weightLog = WeightLog(
                dateStr = date,
                weightKg = weight
            )
            repository.insertWeightLog(weightLog)
        }
    }

    fun deleteWeightLog(id: Int) {
        viewModelScope.launch {
            repository.deleteWeightLog(id)
        }
    }

    fun saveNotes(note: String) {
        viewModelScope.launch {
            val date = _selectedDate.value
            val currentLog = repository.getDailyLogSync(date) ?: DailyLog(dateStr = date)
            val updated = currentLog.copy(note = note)
            repository.insertDailyLog(updated)
        }
    }

    fun addExerciseSet(exerciseName: String, setNumber: Int, reps: Int, weightKg: Double) {
        viewModelScope.launch {
            val date = _selectedDate.value
            val set = WorkoutExerciseSet(
                dateStr = date,
                exerciseName = exerciseName,
                setNumber = setNumber,
                reps = reps,
                weightKg = weightKg
            )
            repository.insertExerciseSet(set)
        }
    }

    fun deleteExerciseSet(setId: Int) {
        viewModelScope.launch {
            repository.deleteExerciseSet(setId)
        }
    }

    // Streak calculation helper
    private fun calculateStreak(logs: List<DailyLog>, workouts: List<Workout>): Int {
        val df = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val activeDates = mutableSetOf<String>()

        // A date is active if there is some recorded action
        logs.forEach { log ->
            if (log.waterMl > 0 || log.caloriesConsumed > 0 || log.note.isNotBlank()) {
                activeDates.add(log.dateStr)
            }
        }
        workouts.forEach { w ->
            activeDates.add(w.dateStr)
        }

        if (activeDates.isEmpty()) return 0

        var streak = 0
        val cal = Calendar.getInstance()
        var currentCheckStr = df.format(cal.time)

        // If today is not active, check if yesterday was active.
        if (!activeDates.contains(currentCheckStr)) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
            currentCheckStr = df.format(cal.time)
        }

        while (activeDates.contains(currentCheckStr)) {
            streak++
            cal.add(Calendar.DAY_OF_YEAR, -1)
            currentCheckStr = df.format(cal.time)
        }

        return streak
    }
}

class FitnessViewModelFactory(private val repository: FitnessRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(FitnessViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return FitnessViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
