package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.*
import com.example.ui.theme.ActiveGreen
import com.example.ui.theme.ActiveTeal
import com.example.ui.theme.EnergyOrange
import com.example.ui.theme.EnergyRed
import com.example.ui.theme.MyApplicationTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = FitnessDatabase.getDatabase(this)
        val repository = FitnessRepository(database.fitnessDao())
        val viewModel: FitnessViewModel by viewModels {
            FitnessViewModelFactory(repository)
        }

        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    FitnessDashboardScreen(viewModel)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FitnessDashboardScreen(viewModel: FitnessViewModel) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    // Observe active flows from viewModel
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val dailyLog by viewModel.dailyLogState.collectAsStateWithLifecycle()
    val workouts by viewModel.workoutsState.collectAsStateWithLifecycle()
    val activeStreak by viewModel.activeStreak.collectAsStateWithLifecycle()
    val weightLogs by viewModel.weightLogsState.collectAsStateWithLifecycle()
    val exerciseSets by viewModel.exerciseSetsState.collectAsStateWithLifecycle()

    // Calculate calories
    val totalCaloriesConsumed = dailyLog?.caloriesConsumed ?: 0
    val totalCaloriesBurned = workouts.sumOf { it.caloriesBurned }
    val netCalories = totalCaloriesConsumed - totalCaloriesBurned

    // Modal/Dialog states
    var showAddWorkoutDialog by remember { mutableStateOf(false) }
    var showAddWeightDialog by remember { mutableStateOf(false) }

    // Note controller
    var noteText by remember { mutableStateOf("") }
    LaunchedEffect(dailyLog?.note) {
        noteText = dailyLog?.note ?: ""
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Daily Fitness",
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                },
                actions = {
                    // Quick Active Streak Indicator with flame symbol
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .padding(end = 16.dp)
                            .background(
                                color = EnergyOrange.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(20.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("streak_badge")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalFireDepartment,
                            contentDescription = "Active Streak",
                            tint = EnergyOrange,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "$activeStreak Days",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = EnergyOrange
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp)
        ) {
            // 1. DATE PICKER & BROWSING BAR
            DateBrowsingBar(
                selectedDate = selectedDate,
                onDateOffset = { viewModel.selectDateOffset(it) }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 2. DYNAMIC SUMMARY SUMMARY METRICS BOARD
            DashboardSummaryCard(
                consumed = totalCaloriesConsumed,
                burned = totalCaloriesBurned,
                net = netCalories,
                target = viewModel.calorieTargetKcal,
                waterCurrentArr = dailyLog?.waterMl ?: 0,
                waterTarget = viewModel.waterGoalMl
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 3. WATER HYDRATION CONTROLLER
            HydrationTrackerCard(
                currentMl = dailyLog?.waterMl ?: 0,
                targetMl = viewModel.waterGoalMl,
                onAddWater = { viewModel.addWater(it) },
                onResetWater = { viewModel.setWater(0) }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 4. CALORIE NUTRITION LOGGER
            CalorieNutritionCard(
                currentCalories = totalCaloriesConsumed,
                targetCalories = viewModel.calorieTargetKcal,
                onAddCalories = { viewModel.addCalories(it) },
                onSetCalories = { viewModel.setCalories(it) }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 5. WORKOUT MANAGER SECTION
            WorkoutTrackerCard(
                workouts = workouts,
                onLogWorkout = { name, cat, dur, cal ->
                    viewModel.addWorkout(name, cat, dur, cal)
                    Toast.makeText(context, "Workout logged!", Toast.LENGTH_SHORT).show()
                },
                onDeleteWorkout = { viewModel.deleteWorkout(it) },
                onOpenWorkoutBuilder = { showAddWorkoutDialog = true }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 5b. SPECIFIC EXERCISES LOGS (SETS, REPS, WEIGHT)
            ExerciseSetsLoggerCard(
                exerciseSets = exerciseSets,
                onAddSet = { name, reps, weight ->
                    val currentSetsForExercise = exerciseSets.filter { it.exerciseName.equals(name, ignoreCase = true) }
                    val nextSetNumber = (currentSetsForExercise.maxOfOrNull { it.setNumber } ?: 0) + 1
                    viewModel.addExerciseSet(name, nextSetNumber, reps, weight)
                },
                onDeleteSet = { viewModel.deleteExerciseSet(it) }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 6. WEIGHT TRACKER WITH A SPARKLINE
            WeightTrackerCard(
                weightLogs = weightLogs,
                onOpenAddWeight = { showAddWeightDialog = true },
                onDeleteWeightLog = { viewModel.deleteWeightLog(it) }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 7. MINDFUL MOTIVATION & NOTES
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("notes_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.EditNote,
                            contentDescription = "Mindful thoughts",
                            tint = ActiveGreen,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Daily Mindful Log",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = noteText,
                        onValueChange = {
                            noteText = it
                            viewModel.saveNotes(it)
                        },
                        placeholder = {
                            Text(
                                "How did today go? Write goals, accomplishments, or mindful thoughts...",
                                fontSize = 14.sp
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .testTag("notes_input_field"),
                        textStyle = LocalTextStyle.current.copy(fontSize = 14.sp),
                        keyboardOptions = KeyboardOptions(
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { focusManager.clearFocus() }
                        ),
                        shape = RoundedCornerShape(16.dp)
                    )
                }
            }
        }
    }

    // Modal Builder Dialogs
    if (showAddWorkoutDialog) {
        AddWorkoutDialog(
            onDismiss = { showAddWorkoutDialog = false },
            onSave = { name, cat, dur, cal ->
                viewModel.addWorkout(name, cat, dur, cal)
                showAddWorkoutDialog = false
            }
        )
    }

    if (showAddWeightDialog) {
        AddWeightDialog(
            onDismiss = { showAddWeightDialog = false },
            onSave = { weight ->
                viewModel.addWeightLog(weight)
                showAddWeightDialog = false
            }
        )
    }
}

// 1. DATE BROWSING COMPONENT
@Composable
fun DateBrowsingBar(selectedDate: String, onDateOffset: (Int) -> Unit) {
    val displayDateStr = remember(selectedDate) {
        val df = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val outputFormat = SimpleDateFormat("EEEE, MMMM d", Locale.getDefault())
        val cal = Calendar.getInstance()
        val todayStr = df.format(cal.time)
        cal.add(Calendar.DAY_OF_YEAR, -1)
        val yesterdayStr = df.format(cal.time)

        when (selectedDate) {
            todayStr -> "Today"
            yesterdayStr -> "Yesterday"
            else -> {
                try {
                    val date = df.parse(selectedDate)
                    if (date != null) outputFormat.format(date) else selectedDate
                } catch (e: Exception) {
                    selectedDate
                }
            }
        }
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { onDateOffset(-1) },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("prev_date_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Previous Day",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = displayDateStr,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (displayDateStr != "Today" && displayDateStr != "Yesterday") {
                    Text(
                        text = selectedDate,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            }

            IconButton(
                onClick = { onDateOffset(1) },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("next_date_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Next Day",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

// 2. DYNAMIC SUMMARY RADIAL CARD
@Composable
fun DashboardSummaryCard(
    consumed: Int,
    burned: Int,
    net: Int,
    target: Int,
    waterCurrentArr: Int,
    waterTarget: Int
) {
    Card(
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Net Calorie Gauge on Left using custom Canvas
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(120.dp)
                    .weight(1f)
            ) {
                val fraction = remember(net, target) {
                    if (target > 0) (net.toFloat() / target.toFloat()).coerceIn(0f, 1f) else 0f
                }
                val arcProgress by animateFloatAsState(
                    targetValue = fraction,
                    animationSpec = tween(durationMillis = 800),
                    label = "netCalArc"
                )

                Canvas(modifier = Modifier.size(110.dp)) {
                    // Draw outer track ring
                    drawCircle(
                        color = Color.LightGray.copy(alpha = 0.2f),
                        style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                    )
                    // Draw active progress ring arc
                    drawArc(
                        color = ActiveGreen,
                        startAngle = -90f,
                        sweepAngle = arcProgress * 360f,
                        useCenter = false,
                        style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "$net",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Net kcal",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Metrics details on the right
            Column(
                modifier = Modifier.weight(1.2f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Consumed row
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.RestaurantMenu,
                        contentDescription = "Calories Consumed",
                        tint = ActiveGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Logged Food", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        Text("$consumed kcal", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }

                // Burned row
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.LocalActivity,
                        contentDescription = "Calories Burned",
                        tint = EnergyRed,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Active Burn", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        Text("$burned kcal", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = EnergyRed)
                    }
                }

                // Hydration Row
                val waterPercent = remember(waterCurrentArr, waterTarget) {
                    if (waterTarget > 0) (waterCurrentArr * 100) / waterTarget else 0
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.WaterDrop,
                        contentDescription = "Water Log",
                        tint = ActiveTeal,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Water intake", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        Text("$waterCurrentArr ml ($waterPercent%)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = ActiveTeal)
                    }
                }
            }
        }
    }
}

// 3. HYDRATION ENGINE
@Composable
fun HydrationTrackerCard(
    currentMl: Int,
    targetMl: Int,
    onAddWater: (Int) -> Unit,
    onResetWater: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("water_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(ActiveTeal.copy(alpha = 0.15f), circleShape())
                            .padding(6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WaterDrop,
                            contentDescription = "Water drop",
                            tint = ActiveTeal,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Hydration Tracker",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val fractionText = "$currentMl / $targetMl ml"
                        Text(
                            text = fractionText,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }

                // Reset button
                if (currentMl > 0) {
                    TextButton(
                        onClick = onResetWater,
                        colors = ButtonDefaults.textButtonColors(contentColor = Color.LightGray)
                    ) {
                        Text("Reset", fontSize = 11.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Dynamic Fills Glass Graphic
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.LightGray.copy(alpha = 0.1f)),
                contentAlignment = Alignment.BottomStart
            ) {
                val percentage = remember(currentMl, targetMl) {
                    if (targetMl > 0) (currentMl.toFloat() / targetMl.toFloat()).coerceIn(0f, 1f) else 0f
                }
                val fillProgress by animateFloatAsState(
                    targetValue = percentage,
                    animationSpec = tween(durationMillis = 600),
                    label = "waterFillArc"
                )

                // Fill background based on progress
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(fillProgress)
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(ActiveTeal, ActiveTeal.copy(alpha = 0.5f))
                            )
                        )
                )

                // Glass overlay details
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val txt = if (percentage >= 1f) "Goal Achieved! 🏆" else "Ready to drink?"
                    Text(
                        text = txt,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = if (percentage > 0.4f) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Increment Actions Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onAddWater(250) },
                    colors = ButtonDefaults.buttonColors(containerColor = ActiveTeal.copy(alpha = 0.15f), contentColor = ActiveTeal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("add_glass_250_btn")
                ) {
                    Icon(imageVector = Icons.Filled.LocalDining, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("+250ml", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                Button(
                    onClick = { onAddWater(500) },
                    colors = ButtonDefaults.buttonColors(containerColor = ActiveTeal.copy(alpha = 0.15f), contentColor = ActiveTeal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("add_bottle_500_btn")
                ) {
                    Icon(imageVector = Icons.Filled.LocalGasStation, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("+500ml", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }
}

// 4. DIET & CALORIE CONTROLLER
@Composable
fun CalorieNutritionCard(
    currentCalories: Int,
    targetCalories: Int,
    onAddCalories: (Int) -> Unit,
    onSetCalories: (Int) -> Unit
) {
    var customCalInput by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("calorie_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(ActiveGreen.copy(alpha = 0.15f), circleShape())
                        .padding(6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.RestaurantMenu,
                        contentDescription = "Nutrition Tracker",
                        tint = ActiveGreen,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Nutrition Logs",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Track intake vs target ($targetCalories kcal)",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Meal Preset Increments for Daily Tap
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val meals = listOf(
                    Triple("🍳 Breakfast", 350, "breakfast_btn"),
                    Triple("🍜 Lunch", 650, "lunch_btn"),
                    Triple("🥧 Dinner", 750, "dinner_btn"),
                    Triple("🍿 Snack", 200, "snack_btn")
                )

                meals.forEach { (name, caloriesVal, tag) ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                onAddCalories(caloriesVal)
                            }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(name, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            Text("+$caloriesVal k", fontSize = 10.sp, color = ActiveGreen)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Custom custom field adding
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = customCalInput,
                    onValueChange = { customCalInput = it },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Send
                    ),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            val value = customCalInput.toIntOrNull()
                            if (value != null && value > 0) {
                                onAddCalories(value)
                                customCalInput = ""
                                focusManager.clearFocus()
                            }
                        }
                    ),
                    placeholder = { Text("Custom kcal...", fontSize = 13.sp) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("custom_cal_input"),
                    shape = RoundedCornerShape(12.dp),
                    textStyle = LocalTextStyle.current.copy(fontSize = 13.sp)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    onClick = {
                        val value = customCalInput.toIntOrNull()
                        if (value != null && value > 0) {
                            onAddCalories(value)
                            customCalInput = ""
                            focusManager.clearFocus()
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("custom_cal_submit_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = ActiveGreen)
                ) {
                    Text("Add", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                if (currentCalories > 0) {
                    Spacer(modifier = Modifier.width(4.dp))
                    IconButton(
                        onClick = { onSetCalories(0) },
                        modifier = Modifier
                            .background(Color.LightGray.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                            .size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.RestartAlt,
                            contentDescription = "Reset calories",
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                }
            }
        }
    }
}

// 5. WORKOUT TRACKER SECTION
@Composable
fun WorkoutTrackerCard(
    workouts: List<Workout>,
    onLogWorkout: (String, String, Int, Int) -> Unit,
    onDeleteWorkout: (Int) -> Unit,
    onOpenWorkoutBuilder: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("workout_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(EnergyRed.copy(alpha = 0.15f), circleShape())
                            .padding(6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.DirectionsRun,
                            contentDescription = "Workout run",
                            tint = EnergyRed,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Exercises Logged",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${workouts.size} session(s) today",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                }

                // Add Workout manual button
                Button(
                    onClick = onOpenWorkoutBuilder,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EnergyRed),
                    modifier = Modifier
                        .height(38.dp)
                        .testTag("add_workout_trigger_btn")
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(2.dp))
                    Text("Add", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Fast Logging Quick Presets Row!
            Text(
                "Quick Add Presets:",
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                modifier = Modifier.padding(bottom = 6.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val presets = listOf(
                    Triple("🏃 Running", 30 to 350, "Cardio"),
                    Triple("🏋 Gym Lift", 45 to 220, "Strength"),
                    Triple("🧘 Yoga Mind", 25 to 110, "Yoga")
                )

                presets.forEach { (name, specs, cat) ->
                    OutlinedButton(
                        onClick = {
                            onLogWorkout(name, cat, specs.first, specs.second)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = EnergyRed),
                        border = BorderStroke(1.dp, EnergyRed.copy(alpha = 0.25f))
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(name, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${specs.first}m | ${specs.second}k", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Workouts logs representation
            if (workouts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Outlined.FitnessCenter,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f),
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "No exercises recorded today.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                        )
                    }
                }
            } else {
                workouts.forEach { workout ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .background(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.03f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .background(
                                        color = getCategoryColor(workout.category).copy(alpha = 0.15f),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                val ic = getCategoryIcon(workout.category)
                                Icon(
                                    imageVector = ic,
                                    contentDescription = null,
                                    tint = getCategoryColor(workout.category),
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Column {
                                Text(
                                    text = workout.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "${workout.category} • ${workout.durationMinutes} mins",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "-${workout.caloriesBurned} kcal",
                                fontWeight = FontWeight.Bold,
                                color = EnergyRed,
                                fontSize = 13.sp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            IconButton(
                                onClick = { onDeleteWorkout(workout.id) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete exercise",
                                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// 6. WEIGHT Companion SECTION WITH SPARKLINE
@Composable
fun WeightTrackerCard(
    weightLogs: List<WeightLog>,
    onOpenAddWeight: () -> Unit,
    onDeleteWeightLog: (Int) -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("weight_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(EnergyOrange.copy(alpha = 0.15f), circleShape())
                            .padding(6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Scale,
                            contentDescription = "Scales",
                            tint = EnergyOrange,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Daily Body Weight",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val lastWeightText = if (weightLogs.isNotEmpty()) "${weightLogs.last().weightKg} kg logged" else "No weights yet"
                        Text(
                            text = lastWeightText,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                }

                Button(
                    onClick = onOpenAddWeight,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EnergyOrange),
                    modifier = Modifier
                        .height(38.dp)
                        .testTag("add_weight_trigger_btn")
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(2.dp))
                    Text("Add", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Beautiful Canvas Sparkline
            if (weightLogs.size >= 2) {
                Text(
                    text = "Weekly progress trend line:",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp)
                        .background(
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.02f),
                            RoundedCornerShape(12.dp)
                        )
                        .padding(vertical = 8.dp, horizontal = 12.dp)
                ) {
                    // Render simple custom line chart inside
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val maxVal = weightLogs.maxOf { it.weightKg }.toFloat()
                        val minVal = weightLogs.minOf { it.weightKg }.toFloat()
                        val diff = (maxVal - minVal).coerceAtLeast(0.1f)

                        val segmentWidth = size.width / (weightLogs.size - 1)
                        val points = weightLogs.mapIndexed { idx, log ->
                            val x = idx * segmentWidth
                            // Inverse height ratio
                            val pct = (log.weightKg.toFloat() - minVal) / diff
                            val y = size.height - (pct * size.height)
                            Offset(x, y)
                        }

                        // Draw path lines
                        val path = Path()
                        path.moveTo(points.first().x, points.first().y)
                        for (i in 1 until points.size) {
                            path.lineTo(points[i].x, points[i].y)
                        }

                        drawPath(
                            path = path,
                            color = EnergyOrange,
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )

                        // Draw dot indicators
                        points.forEach { pt ->
                            drawCircle(
                                color = EnergyOrange,
                                radius = 4.dp.toPx(),
                                center = pt
                            )
                        }
                    }
                }
            }

            // Weight entries history list representation
            if (weightLogs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "No bodyweight records found. Type one to start tracking!",
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(10.dp))
                // Display up to last 3 entries
                weightLogs.takeLast(3).reversed().forEach { log ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .background(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.02f),
                                shape = RoundedCornerShape(10.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Timeline,
                                contentDescription = null,
                                tint = EnergyOrange,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${log.weightKg} kg",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "({$log.dateStr})",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                            )
                        }

                        IconButton(
                            onClick = { onDeleteWeightLog(log.id) },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Delete weight log",
                                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.5f),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// Dialog for adding custom workouts
@Composable
fun AddWorkoutDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, Int, Int) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Cardio") }
    var durationStr by remember { mutableStateOf("") }
    var caloriesStr by remember { mutableStateOf("") }

    val categoriesList = listOf("Cardio", "Strength", "Yoga", "Mindfulness", "Custom")

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Log Exercise Session",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )

                // Exercise name input
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Exercise Name / Description") },
                    placeholder = { Text("e.g., Treadmill, Benchpress") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                // Category select drop style pills
                Column {
                    Text(
                        "Category:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        categoriesList.forEach { cat ->
                            val isSelected = cat == category
                            Box(
                                modifier = Modifier
                                    .background(
                                        color = if (isSelected) EnergyRed else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { category = cat }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = cat,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Duration min
                    OutlinedTextField(
                        value = durationStr,
                        onValueChange = { durationStr = it },
                        label = { Text("Duration (mins)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Calories burned
                    OutlinedTextField(
                        value = caloriesStr,
                        onValueChange = { caloriesStr = it },
                        label = { Text("Burned (kcal)") },
                        placeholder = { Text("Est.") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                // Control panel buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = {
                            val dur = durationStr.toIntOrNull() ?: 15
                            val cal = caloriesStr.toIntOrNull() ?: (dur * 8) // Fallback estimator
                            val finalName = name.ifBlank { "$category Exercise" }
                            onSave(finalName, category, dur, cal)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EnergyRed),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Save Log", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// Dialog for adding user weight records
@Composable
fun AddWeightDialog(
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    var weightInput by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Record Body Weight",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )

                OutlinedTextField(
                    value = weightInput,
                    onValueChange = { weightInput = it },
                    label = { Text("Weight (kg)") },
                    placeholder = { Text("e.g. 74.5") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                // Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = {
                            val w = weightInput.toDoubleOrNull()
                            if (w != null && w > 0) {
                                onSave(w)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EnergyOrange),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Log Weight", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// Helper models color
@Composable
fun getCategoryColor(category: String): Color {
    return when (category) {
        "Cardio" -> EnergyRed
        "Strength" -> EnergyOrange
        "Yoga" -> ActiveGreen
        "Mindfulness" -> ActiveTeal
        else -> MaterialTheme.colorScheme.primary
    }
}

@Composable
fun getCategoryIcon(category: String): androidx.compose.ui.graphics.vector.ImageVector {
    return when (category) {
        "Cardio" -> Icons.AutoMirrored.Filled.DirectionsRun
        "Strength" -> Icons.Filled.FitnessCenter
        "Yoga" -> Icons.Filled.SelfImprovement
        "Mindfulness" -> Icons.Filled.Spa
        else -> Icons.Filled.SportsGymnastics
    }
}

@Composable
fun ExerciseSetsLoggerCard(
    exerciseSets: List<WorkoutExerciseSet>,
    onAddSet: (String, Int, Double) -> Unit,
    onDeleteSet: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var exerciseName by remember { mutableStateOf("") }
    var repsInput by remember { mutableStateOf("") }
    var weightInput by remember { mutableStateOf("") }

    val quickExercises = listOf("Bench Press", "Squat", "Deadlift", "Bicep Curl", "Shoulder Press")

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("exercise_sets_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(EnergyRed.copy(alpha = 0.15f), CircleShape)
                        .padding(6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.FitnessCenter,
                        contentDescription = "Workout sets",
                        tint = EnergyRed,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Strength Set Logger",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Log New Exercise Set:",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
            
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = exerciseName,
                onValueChange = { exerciseName = it },
                label = { Text("Exercise Name") },
                placeholder = { Text("e.g., Bench Press, Squat") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("exercise_name_input"),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickExercises.forEach { name ->
                    Box(
                        modifier = Modifier
                            .background(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { exerciseName = name }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = name,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = repsInput,
                    onValueChange = { repsInput = it },
                    label = { Text("Reps") },
                    placeholder = { Text("10") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("exercise_reps_input"),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                OutlinedTextField(
                    value = weightInput,
                    onValueChange = { weightInput = it },
                    label = { Text("Weight (kg)") },
                    placeholder = { Text("60") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("exercise_weight_input"),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                Button(
                    onClick = {
                        val reps = repsInput.toIntOrNull()
                        val weight = weightInput.toDoubleOrNull()
                        if (exerciseName.isNotBlank() && reps != null && weight != null) {
                            onAddSet(exerciseName.trim(), reps, weight)
                            repsInput = ""
                            weightInput = ""
                        }
                    },
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("log_set_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = EnergyRed),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Add", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (exerciseSets.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "No exercise sets logged for this day yet.",
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                    )
                }
            } else {
                Text(
                    text = "Today's Sets:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )

                Spacer(modifier = Modifier.height(8.dp))

                val groupedSets = exerciseSets.groupBy { it.exerciseName }
                groupedSets.forEach { (exName, sets) ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .background(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.02f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .padding(12.dp)
                    ) {
                        Text(
                            text = exName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        sets.forEach { set ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .background(EnergyRed.copy(alpha = 0.1f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${set.setNumber}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = EnergyRed
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "${set.reps} reps @ ${set.weightKg} kg",
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                                    )
                                }

                                IconButton(
                                    onClick = { onDeleteSet(set.id) },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Delete set",
                                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.5f),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun circleShape() = CircleShape
