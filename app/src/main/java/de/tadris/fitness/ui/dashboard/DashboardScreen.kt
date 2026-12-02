/*
 * Copyright (c) 2026 Jannis Scheibe <jannis@tadris.de>
 *
 * This file is part of FitoTrack
 *
 * FitoTrack is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     FitoTrack is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package de.tadris.fitness.ui.dashboard

import de.tadris.fitness.ui.theme.glassScrollEdges
import de.tadris.fitness.ui.theme.PhIcons

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import android.hardware.Sensor
import android.hardware.SensorManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.tadris.fitness.Instance
import de.tadris.fitness.R
import de.tadris.fitness.ui.components.SectionTitle
import de.tadris.fitness.ui.theme.PassadaType
import de.tadris.fitness.data.Workout
import de.tadris.fitness.data.WorkoutType
import de.tadris.fitness.ui.steps.StepGoalDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onWorkoutClick: (Workout) -> Unit = {},
    onDeleteWorkout: (Workout) -> Unit = {},
    onRecord: () -> Unit = {},
    onRecordLast: (WorkoutType) -> Unit = {},
    onEnterWorkout: () -> Unit = {},
    onImport: () -> Unit = {},
    onSettings: () -> Unit = {},
    onStatistics: () -> Unit = {},
    onStepDetails: () -> Unit = {},
    onActiveMinuteStats: () -> Unit = {},
    onHistory: () -> Unit = {},
    onReminders: () -> Unit = {},
    onAchievements: () -> Unit = {},
    onShoes: () -> Unit = {},
) {
    val context = LocalContext.current
    val stepSensorSupported = remember(context) {
        (context.getSystemService(Context.SENSOR_SERVICE) as SensorManager)
            .getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null
    }
    val vm: DashboardViewModel = viewModel()
    val workouts by vm.workouts.collectAsStateWithLifecycle()
    val lastWorkoutType = remember(workouts) {
        workouts.firstOrNull()?.getWorkoutType(context)
            ?: Instance.getInstance(context).userPreferences.mainActivityTypeId.takeIf { it.isNotEmpty() }?.let {
                runCatching { de.tadris.fitness.data.WorkoutTypeManager.getInstance().getWorkoutTypeById(context, it) }.getOrNull()
            }
    }

    val todaySteps by vm.todaySteps.collectAsStateWithLifecycle()
    val stepGoal by vm.stepGoal.collectAsStateWithLifecycle()
    val todayActiveMinutes by vm.todayActiveMinutes.collectAsStateWithLifecycle()
    val todayDistanceMeters by vm.todayDistanceMeters.collectAsStateWithLifecycle()
    val weeklyStepChart by vm.weeklyStepChart.collectAsStateWithLifecycle()
    val weeklyWorkouts by vm.weeklyWorkouts.collectAsStateWithLifecycle()
    val stepTrackingPromptDismissed by vm.stepTrackingPromptDismissed.collectAsStateWithLifecycle()
    val motivationVm: de.tadris.fitness.motivation.MotivationViewModel = viewModel()
    val motivation by motivationVm.snapshot.collectAsStateWithLifecycle()
    val shoesVm: de.tadris.fitness.gear.ShoesViewModel = viewModel()
    val shoeStats by shoesVm.stats.collectAsStateWithLifecycle()
    var editGoal by rememberSaveable { mutableStateOf(false) }
    var editChallenge by rememberSaveable { mutableStateOf(false) }

    var fabExpanded by rememberSaveable { mutableStateOf(false) }
    var workoutToDelete by remember { mutableStateOf<Workout?>(null) }
    var showGoalDialog by rememberSaveable { mutableStateOf(false) }
    val userPreferences = Instance.getInstance(context).userPreferences
    var showFirstStartDialog by rememberSaveable {
        val isFirstStart = userPreferences.firstStart
        if (isFirstStart) userPreferences.firstStart = false
        mutableStateOf(isFirstStart)
    }

    if (showGoalDialog) {
        StepGoalDialog(
            currentGoal = stepGoal,
            onConfirm = { goal ->
                vm.setDailyStepGoal(goal)
                showGoalDialog = false
            },
            onDismiss = { showGoalDialog = false },
        )
    }

    if (editGoal) {
        de.tadris.fitness.ui.motivation.DistanceGoalDialog(
            title = stringResource(R.string.weekly_goal),
            currentMeters = userPreferences.weeklyGoalMeters,
            presetsKm = listOf(10, 20, 30, 50),
            onConfirm = { motivationVm.setWeeklyGoal(it); editGoal = false },
            onDismiss = { editGoal = false },
        )
    }
    if (editChallenge) {
        de.tadris.fitness.ui.motivation.DistanceGoalDialog(
            title = stringResource(R.string.monthly_challenge),
            currentMeters = userPreferences.monthlyChallengeMeters,
            presetsKm = listOf(30, 50, 100, 200),
            onConfirm = { motivationVm.setMonthlyChallenge(it); editChallenge = false },
            onDismiss = { editChallenge = false },
        )
    }

    if (showFirstStartDialog) {
        FirstStartDialog(
            onSettings = { showFirstStartDialog = false; onSettings() },
            onDismiss = { showFirstStartDialog = false },
        )
    }

    if (workoutToDelete != null) {
        AlertDialog(
            onDismissRequest = { workoutToDelete = null },
            title = { Text(stringResource(R.string.deleteWorkout).uppercase()) },
            text = { Text(stringResource(R.string.deleteWorkoutMessage)) },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteWorkout(workoutToDelete!!)
                    workoutToDelete = null
                }) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { workoutToDelete = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (fabExpanded) {
        NewActivitySheet(
            lastWorkoutType = lastWorkoutType,
            onDismiss = { fabExpanded = false },
            onRecord = { fabExpanded = false; onRecord() },
            onRecordLast = { type -> fabExpanded = false; onRecordLast(type) },
            onEnterWorkout = { fabExpanded = false; onEnterWorkout() },
            onImport = { fabExpanded = false; onImport() },
        )
    }

    Scaffold(
        containerColor = de.tadris.fitness.ui.theme.PassadaTheme.colors.bg,
        topBar = {
            PassadaTopBar(
                title = stringResource(R.string.app_name),
                actions = {
                    SquareIconButton(
                        painter = painterResource(R.drawable.ph_bell),
                        contentDescription = stringResource(R.string.reminders),
                        onClick = onReminders,
                    )
                },
            )
        },
        bottomBar = {
            PassadaBottomBar(
                selected = PassadaTab.HOME,
                onSelect = { tab ->
                    when (tab) {
                        PassadaTab.HOME -> Unit
                        PassadaTab.STATS -> onStatistics()
                        PassadaTab.HISTORY -> onHistory()
                        PassadaTab.PROFILE -> onSettings()
                    }
                },
                onNewActivity = { fabExpanded = true },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.glassScrollEdges(innerPadding),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding() + 6.dp,
                bottom = innerPadding.calculateBottomPadding() + 16.dp,
                start = 16.dp,
                end = 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val stepsItem: androidx.compose.foundation.lazy.LazyListScope.() -> Unit = {
                // Pedômetro do dia (ou convite para ativar)
                if (vm.stepTrackingEnabled) {
                    item {
                        PassadaStepsCard(
                            todaySteps = todaySteps,
                            stepGoal = stepGoal,
                            todayActiveMinutes = todayActiveMinutes,
                            todayDistanceMeters = todayDistanceMeters,
                            weekly = weeklyStepChart,
                            onClick = onStepDetails,
                            onGoalClick = { showGoalDialog = true },
                        )
                    }
                } else if (stepSensorSupported && !stepTrackingPromptDismissed) {
                    item {
                        PassadaStepsPrompt(onEnable = onStepDetails, onDismiss = { vm.dismissStepTrackingPrompt() })
                    }
                }
            }
            if (workouts.isEmpty()) {
                stepsItem()
                item { EmptyDashboard(onRecord = { fabExpanded = true }, onImport = onImport) }
            } else {
                item {
                    ThisWeekCard(
                        allWorkouts = workouts,
                        weeklyGoal = motivation?.weeklyGoal ?: userPreferences.weeklyGoalMeters,
                        onClick = { editGoal = true },
                    )
                }
                shoeStats.filter { it.nearLimit }.forEach { s ->
                    item(key = "shoe-${s.shoe.id}") { de.tadris.fitness.ui.gear.ShoeCard(s, onClick = onShoes) }
                }
                motivation?.let { m ->
                    item { de.tadris.fitness.ui.motivation.StreakCard(m.streak) }
                    val typeId = m.homeTypeId
                    if (typeId != null && m.homeRecords.isNotEmpty()) {
                        item {
                            SectionTitle(stringResource(R.string.personal_records_of, de.tadris.fitness.ui.motivation.typeTitle(context, typeId))) {
                                Text(
                                    text = stringResource(R.string.see_all),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = de.tadris.fitness.ui.theme.PassadaTheme.colors.coralText,
                                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onAchievements).padding(4.dp),
                                )
                            }
                        }
                        item { de.tadris.fitness.ui.motivation.RecordsRow(typeId, m.homeRecords) }
                    }
                    if (m.monthlyChallenge > 0) {
                        item {
                            de.tadris.fitness.ui.motivation.ChallengeCard(
                                monthDistance = m.monthDistance,
                                challenge = m.monthlyChallenge,
                                onClick = { editChallenge = true },
                            )
                        }
                    }
                }
                stepsItem()
                item {
                    SectionTitle(stringResource(R.string.recent_activities)) {
                        Text(
                            text = stringResource(R.string.see_history),
                            style = MaterialTheme.typography.labelLarge,
                            color = de.tadris.fitness.ui.theme.PassadaTheme.colors.coralText,
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onHistory).padding(4.dp),
                        )
                    }
                }
                items(workouts.take(10), key = { it.id }) { workout ->
                    WorkoutListItem(
                        workout = workout,
                        onClick = { onWorkoutClick(workout) },
                        onLongClick = { workoutToDelete = workout },
                    )
                }
            }
        }
    }
}

/** Primeiro uso: convite para gravar ou importar, em vez de uma lista vazia. */
@Composable
private fun EmptyDashboard(onRecord: () -> Unit, onImport: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 32.dp, start = 12.dp, end = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(140.dp)
                .clip(RoundedCornerShape(38.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.logo_monochrome),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(120.dp),
            )
        }
        Text(
            text = stringResource(R.string.empty_title).uppercase(),
            style = PassadaType.title1,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.empty_text),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        BigActionButton(stringResource(R.string.record_now), painterResource(R.drawable.ic_record_24dp), onRecord)
        OutlinedButton(onClick = onImport, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(14.dp)) {
            Icon(painterResource(R.drawable.ic_storage), contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.importWorkout))
        }
    }
}
