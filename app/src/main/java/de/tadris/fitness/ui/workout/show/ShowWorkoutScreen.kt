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

package de.tadris.fitness.ui.workout.show

import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.background
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.draw.clip
import de.tadris.fitness.ui.theme.PhIcons

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.tadris.fitness.Instance
import de.tadris.fitness.R
import de.tadris.fitness.data.Workout
import de.tadris.fitness.data.WorkoutTypeManager
import de.tadris.fitness.data.preferences.UserMeasurements
import de.tadris.fitness.ui.components.SectionHeader
import de.tadris.fitness.ui.map.WorkoutMap
import de.tadris.fitness.ui.sections.SectionListModel
import de.tadris.fitness.ui.sections.SectionListPresenter
import de.tadris.fitness.ui.sections.SectionListView
import de.tadris.fitness.ui.theme.spacing
import de.tadris.fitness.ui.workout.diagram.FrequencyConverter
import de.tadris.fitness.ui.workout.diagram.HeartRateConverter
import de.tadris.fitness.ui.workout.diagram.HeightConverter
import de.tadris.fitness.ui.workout.diagram.IntensityConverter
import de.tadris.fitness.ui.workout.diagram.SpeedConverter
import de.tadris.fitness.ui.workout.diagram.WorkoutDiagram
import de.tadris.fitness.util.osm.OAuthAuthentication
import de.tadris.fitness.util.unit.UnitUtils
import java.util.Date
import kotlin.math.roundToInt

@Composable
fun ShowWorkoutScreen(
    id: Long,
    onBack: () -> Unit,
    onResumeWorkout: (Workout) -> Unit,
    onShowFullscreenMap: (Long) -> Unit = {},
    onShowDiagram: (Long, DiagramType) -> Unit = { _, _ -> },
    onEditStartEnd: (Long) -> Unit = {},
    onEditWorkout: (Long) -> Unit = {},
    onShareWorkout: (Long) -> Unit = {},
) {
    val context = LocalContext.current
    val vm: ShowWorkoutViewModel = viewModel(
        key = "workout_$id",
        factory = viewModelFactory {
            initializer {
                ShowWorkoutViewModel(
                    context.applicationContext as android.app.Application,
                    id,
                )
            }
        }
    )
    val state by vm.uiState.collectAsState()

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            vm.refresh()
        }
    }

    when (val s = state) {
        is WorkoutUiState.Loading -> Box(
            Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }

        is WorkoutUiState.Error -> Box(
            Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(s.message)
        }

        is WorkoutUiState.Success -> ShowWorkoutContent(
            state = s,
            onBack = onBack,
            onUpdateComment = { vm.updateComment(it) },
            onDelete = { vm.deleteWorkout(onBack) },
            onResumeWorkout = { onResumeWorkout(s.workout) },
            onShowFullscreenMap = { onShowFullscreenMap(s.workout.id) },
            onShowDiagram = { diagramType -> onShowDiagram(s.workout.id, diagramType) },
            onEditStartEnd = { onEditStartEnd(s.workout.id) },
            onEditWorkout = { onEditWorkout(s.workout.id) },
            onShareWorkout = { onShareWorkout(s.workout.id) },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShowWorkoutContent(
    state: WorkoutUiState.Success,
    onBack: () -> Unit,
    onUpdateComment: (String) -> Unit,
    onDelete: () -> Unit,
    onResumeWorkout: () -> Unit,
    onShowFullscreenMap: () -> Unit = {},
    onShowDiagram: (DiagramType) -> Unit = {},
    onEditStartEnd: () -> Unit = {},
    onEditWorkout: () -> Unit = {},
    onShareWorkout: () -> Unit = {},
) {
    val context = LocalContext.current
    val workout = state.workout
    val type = workout.getWorkoutType(context)
    val data = state.data
    val calculatedValues = state.calculatedValues

    val instance = remember { Instance.getInstance(context) }
    val distanceUnitUtils = remember { instance.distanceUnitUtils }
    val energyUnitUtils = remember { instance.energyUnitUtils }
    val dateTimeUtils = remember { instance.userDateTimeUtils }

    var showMenu by rememberSaveable { mutableStateOf(false) }
    var showCommentDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }
    var showResumeDialog by rememberSaveable { mutableStateOf(false) }
    var showOsmUploadDialog by rememberSaveable { mutableStateOf(false) }
    val gpxExport = rememberGpxExportState(data)

    val oauthLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) showOsmUploadDialog = true
    }

    val menuContent: @Composable () -> Unit = {
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        if (data.hasRouteData && state.isLastWorkout) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.resumeWorkout)) },
                                onClick = { showMenu = false; showResumeDialog = true }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.editWorkout)) },
                            onClick = { showMenu = false; onEditWorkout() }
                        )
                        if (data.hasRouteData) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.exportAsGpxFile)) },
                                onClick = {
                                    showMenu = false
                                    gpxExport.onExport()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.actionUploadToOSM)) },
                                onClick = {
                                    showMenu = false
                                    oauthLauncher.launch(
                                        Intent(
                                            context,
                                            OAuthAuthentication::class.java
                                        )
                                    )
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.editWorkoutStartEnd)) },
                                onClick = {
                                    showMenu = false
                                    onEditStartEnd()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.share)) },
                                onClick = { showMenu = false; onShareWorkout() }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.delete)) },
                            onClick = { showMenu = false; showDeleteDialog = true }
                        )
                    }
    }

    Scaffold(
        containerColor = de.tadris.fitness.ui.theme.PassadaTheme.colors.bg,
        topBar = {
            if (!data.hasRouteData) TopAppBar(
                title = { Text(type.title.uppercase(), style = de.tadris.fitness.ui.theme.PassadaType.title2) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            PhIcons.ArrowBack,
                            contentDescription = stringResource(R.string.actionBack)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(
                            PhIcons.MoreVert,
                            contentDescription = stringResource(R.string.more)
                        )
                    }
                    menuContent()
                }
            )
        }
    ) { innerPadding ->
        val pcD = de.tadris.fitness.ui.theme.PassadaTheme.colors
        var showMore by rememberSaveable { mutableStateOf(false) }
        val splits = androidx.compose.runtime.remember(data.samples) { computeSplits(data.samples, pauses = data.pauses) }
        // Passos: contados pelo pedômetro no horário da atividade; senão, estimados pela distância
        val stepsInfo by androidx.compose.runtime.produceState<Pair<Int, Boolean>?>(null, workout.id) {
            val typeId = workout.workoutTypeId
            val onFoot = typeId in setOf("walking", "running", "hiking", "treadmill") || type.title.contains("walk", true)
            if (!onFoot) { value = null; return@produceState }
            val inst = de.tadris.fitness.Instance.getInstance(context)
            val counted = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching { inst.db.stepDao().getStepsBetween(workout.start, workout.end) }.getOrDefault(0)
            }
            value = if (counted > 0) counted to false else {
                val stepLen = inst.userPreferences.measurements.stepLength.toDouble()
                if (workout.distance > 0 && stepLen > 0.2) (workout.distance / stepLen).toInt() to true else null
            }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = innerPadding.calculateBottomPadding(), top = if (data.hasRouteData) 0.dp else innerPadding.calculateTopPadding()),
        ) {
        if (data.hasRouteData) {
            Box(Modifier.fillMaxWidth().height(290.dp)) {
                WorkoutMap(data = data, modifier = Modifier.fillMaxSize().clickable { onShowFullscreenMap() })
                Row(
                    Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    de.tadris.fitness.ui.dashboard.SquareIconButton(painterResource(R.drawable.ph_caret_left), stringResource(R.string.actionBack), onBack)
                    Spacer(Modifier.weight(1f))
                    de.tadris.fitness.ui.dashboard.SquareIconButton(painterResource(R.drawable.ph_share), stringResource(R.string.share), onShareWorkout)
                    Box {
                        de.tadris.fitness.ui.dashboard.SquareIconButton(painterResource(R.drawable.ph_dots_three_vertical), stringResource(R.string.more), { showMenu = true })
                        menuContent()
                    }
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (data.hasRouteData) Modifier.offset(y = (-26).dp) else Modifier)
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .then(
                    if (pcD.glass) Modifier.background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(pcD.solid, pcD.solid.copy(alpha = 0f)), endY = 520f))
                    else Modifier.background(pcD.bg)
                )
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // ---- Cabeçalho, tags e 6 métricas (proposta, página 29) ----
            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                de.tadris.fitness.ui.components.IconTile(
                    painter = painterResource(de.tadris.fitness.util.Icon.getIcon(type.icon)),
                    tint = androidx.compose.ui.graphics.Color(type.color),
                    size = 46.dp,
                )
                Column(modifier = Modifier.padding(start = 12.dp)) {
                    Text(
                        text = de.tadris.fitness.ui.passada.workoutTitle(context, workout).uppercase(),
                        style = de.tadris.fitness.ui.theme.PassadaType.title2.copy(fontSize = de.tadris.fitness.ui.theme.PassadaType.title2.fontSize * 1.2f),
                        maxLines = 2,
                        modifier = Modifier.clickable { showCommentDialog = true },
                    )
                    Text(
                        text = dateTimeUtils.format(Date(workout.start), "EEE, d MMM yyyy").replaceFirstChar { it.uppercase() } + " · " +
                            stringResource(R.string.time_range, dateTimeUtils.formatTime(Date(workout.start)), dateTimeUtils.formatTime(Date(workout.end))),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            DetailTags(splits, if (data.hasRouteData && calculatedValues.ascent >= 1) distanceUnitUtils.getElevation(calculatedValues.ascent.roundToInt()) else null)
            run {
                val pc = de.tadris.fitness.ui.theme.PassadaTheme.colors
                val cards = buildList {
                    if (data.hasRouteData || !data.hasRepetitions) {
                        add(Triple(R.drawable.ph_path, pc.distance, stringResource(R.string.workoutDistance) to distanceUnitUtils.getDistance(workout.distance.toInt())))
                    } else {
                        add(Triple(R.drawable.ic_list, pc.distance, stringResource(R.string.workoutRepetitions) to workout.repetitions.toString()))
                    }
                    add(Triple(R.drawable.ph_timer, pc.time, stringResource(R.string.workoutDuration) to distanceUnitUtils.getHourMinuteSecondTime(workout.activeDuration)))
                    if (workout.distance > 0) {
                        add(Triple(R.drawable.ph_lightning, pc.pace, stringResource(R.string.workoutPace) to distanceUnitUtils.getPace(workout.averagePaceActive)))
                        add(Triple(R.drawable.ph_gauge, pc.speed, stringResource(R.string.avgSpeedInMotion) to distanceUnitUtils.getSpeed(workout.averageSpeedActive)))
                    }
                    add(Triple(R.drawable.ph_fire, pc.energy, stringResource(R.string.workoutBurnedEnergy) to energyUnitUtils.getEnergy(workout.energy)))
                    stepsInfo?.let { info ->
                        val label = stringResource(R.string.steps_label) + if (info.second) " · " + stringResource(R.string.estimated) else ""
                        add(Triple(R.drawable.ph_steps_duo, pc.limeText, label to java.text.NumberFormat.getIntegerInstance().format(info.first)))
                    }
                    if (data.hasRouteData) {
                        add(Triple(R.drawable.ph_mountains, pc.altitude, stringResource(R.string.workoutAscent) to distanceUnitUtils.getElevation(calculatedValues.ascent.roundToInt())))
                    }
                }
                cards.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { (icon, tint, lv) ->
                            de.tadris.fitness.ui.components.MetricCard(
                                painter = painterResource(icon),
                                tint = tint,
                                label = lv.first,
                                value = lv.second,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (pair.size == 1) androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                    }
                }
            }

            de.tadris.fitness.ui.motivation.WorkoutHighlights(workout.id)
            de.tadris.fitness.ui.gear.WorkoutShoeRow(workout)
            de.tadris.fitness.ui.routes.FavoriteRouteRow(workout, data.hasRouteData)
            if (data.hasHRData) HeartRateZonesCard(data.heartRateSamples)
            if (data.hasRouteData) {
                AltitudeCard(data.samples, distanceUnitUtils, calculatedValues.minElevationMSL, calculatedValues.maxElevationMSL, calculatedValues.ascent, calculatedValues.descent, workout.activeDuration)
                SpeedHistogramCard(data.samples, distanceUnitUtils, calculatedValues.topSpeed)
                SplitsCard(splits, distanceUnitUtils)
            }
            Text(
                text = stringResource(if (showMore) R.string.less_details else R.string.more_details).uppercase(),
                style = de.tadris.fitness.ui.theme.PassadaType.label,
                color = pcD.coralText,
                modifier = Modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp)).clickable { showMore = !showMore }.padding(12.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            if (showMore) {
            // Comment
            val commentText = if (!workout.comment.isNullOrEmpty())
                stringResource(R.string.comment) + ": " + workout.comment
            else
                stringResource(R.string.noComment)
            Text(
                text = commentText,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showCommentDialog = true }
                    .padding(vertical = 12.dp)
            )

            // Time
            SectionHeader(stringResource(R.string.workoutTime))
            KeyValueRow(
                stringResource(R.string.workoutDate),
                dateTimeUtils.formatDate(Date(workout.start))
            )
            KeyValueRow(
                stringResource(R.string.workoutDuration),
                distanceUnitUtils.getHourMinuteSecondTime(workout.activeDuration),
                stringResource(R.string.workoutPauseDuration),
                distanceUnitUtils.getHourMinuteSecondTime(workout.pauseDuration)
            )
            KeyValueRow(
                stringResource(R.string.workoutStartTime),
                dateTimeUtils.formatTime(Date(workout.start)),
                stringResource(R.string.workoutEndTime),
                dateTimeUtils.formatTime(Date(workout.end))
            )

            // Distance / Repetitions
            if (data.hasRouteData || !data.hasRepetitions) {
                KeyValueRow(
                    stringResource(R.string.workoutDistance),
                    distanceUnitUtils.getDistance(workout.distance.toInt()),
                    stringResource(R.string.workoutPace),
                    distanceUnitUtils.getPace(workout.averagePaceActive)
                )
                if(data.hasRepetitions){
                    val repetitionLabel = LocalResources.current.getQuantityString(type.repeatingExerciseNameOrDefault, workout.repetitions)
                    KeyValueRow(repetitionLabel, workout.repetitions.toString())
                }
            } else {
                KeyValueRow(
                    stringResource(R.string.workoutRepetitions),
                    workout.repetitions.toString(),
                    stringResource(R.string.workoutSets),
                    (state.data.pauses.size + 1).toString()
                )
                if (workout.workoutTypeId == WorkoutTypeManager.WORKOUT_TYPE_ID_TREADMILL) {
                    val measurements = UserMeasurements.from(context)
                    val estimatedDistance =
                        (measurements.stepLength * workout.repetitions).roundToInt()
                    val estimatedSpeed = estimatedDistance / (workout.activeDuration / 1000.0)
                    KeyValueRow(
                        stringResource(R.string.approxSymbol) + stringResource(R.string.workoutDistance),
                        distanceUnitUtils.getDistance(estimatedDistance),
                        stringResource(R.string.approxSymbol) + stringResource(R.string.workoutSpeed),
                        distanceUnitUtils.getSpeed(estimatedSpeed)
                    )
                }
            }


            // Speed
            if (data.hasRouteData) {
                SectionHeader(stringResource(R.string.workoutSpeed))
                KeyValueRow(
                    stringResource(R.string.avgSpeedInMotion),
                    distanceUnitUtils.getSpeed(workout.averageSpeedActive),
                    stringResource(R.string.avgSpeedTotalShort),
                    distanceUnitUtils.getSpeed(workout.averageSpeedTotal)
                )
                KeyValueRow(
                    stringResource(R.string.workoutTopSpeed),
                    distanceUnitUtils.getSpeed(calculatedValues.topSpeed)
                )
                WorkoutDiagram(
                    converter = SpeedConverter(context),
                    data = data,
                    workout = workout,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(MaterialTheme.spacing.mapHeight / 2),
                    onClick = { onShowDiagram(DiagramType.SPEED) }
                )
                SectionHeader(stringResource(R.string.histogram))
                SpeedHistogram(
                    data = data,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(MaterialTheme.spacing.mapHeight / 2)
                )
            }

            // Cadence
            if (data.hasRepetitions) {
                SectionHeader(stringResource(R.string.workoutCadence))
                if (data.repetitionSamples.isNotEmpty()) {
                    KeyValueRow(
                        stringResource(R.string.workoutAvgCadenceShort),
                        UnitUtils.round(
                            workout.averageFrequency,
                            2
                        ) + " " + UnitUtils.unitHertzShort,
                        stringResource(R.string.workoutMaxCadence),
                        UnitUtils.round(
                            calculatedValues.maxFrequency,
                            2
                        ) + " " + UnitUtils.unitHertzShort
                    )
                    WorkoutDiagram(
                        converter = FrequencyConverter(context),
                        data = data,
                        workout = workout,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(MaterialTheme.spacing.mapHeight / 2)
                    )
                } else {
                    KeyValueRow(
                        stringResource(R.string.workoutAvgCadenceShort),
                        UnitUtils.round(
                            workout.averageFrequency,
                            2
                        ) + " " + UnitUtils.unitHertzShort
                    )
                }
            }

            // Heart rate
            if (data.hasHRData) {
                SectionHeader(stringResource(R.string.workoutHeartRate))
                KeyValueRow(
                    stringResource(R.string.workoutAvgHeartRate),
                    calculatedValues.averageHeartRate?.roundToInt()
                        .toString() + " " + stringResource(R.string.unitHeartBeatsPerMinute),
                    stringResource(R.string.workoutMaxHeartRate),
                    (calculatedValues.maxHeartRate
                        ?: 0).toString() + " " + stringResource(R.string.unitHeartBeatsPerMinute)
                )
                WorkoutDiagram(
                    converter = HeartRateConverter(context),
                    data = data,
                    workout = workout,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(MaterialTheme.spacing.mapHeight / 2),
                    interactive = !data.hasRouteData, // show bpm instead of a map if we have no route data
                    onClick = if (data.hasRouteData) { { onShowDiagram(DiagramType.HEART_RATE) } } else null
                )
            }

            // Energy
            SectionHeader(stringResource(R.string.workoutBurnedEnergy))
            KeyValueRow(
                stringResource(R.string.workoutTotalEnergy),
                energyUnitUtils.getEnergy(workout.energy),
                stringResource(R.string.workoutEnergyConsumption),
                energyUnitUtils.getRelativeEnergy(workout.energy / (workout.activeDuration.toDouble() / 1000 / 60))
            )

            // Height
            if (data.hasRouteData) {
                SectionHeader(stringResource(R.string.height))
                KeyValueRow(
                    stringResource(R.string.workoutMinHeight),
                    distanceUnitUtils.getElevation(calculatedValues.minElevationMSL.roundToInt()),
                    stringResource(R.string.workoutMaxHeight),
                    distanceUnitUtils.getElevation(calculatedValues.maxElevationMSL.roundToInt())
                )
                KeyValueRow(
                    stringResource(R.string.workoutAscent),
                    distanceUnitUtils.getElevation(calculatedValues.ascent.roundToInt()),
                    stringResource(R.string.workoutDescent),
                    distanceUnitUtils.getElevation(calculatedValues.descent.roundToInt())
                )
                WorkoutDiagram(
                    converter = HeightConverter(context),
                    data = data,
                    workout = workout,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(MaterialTheme.spacing.mapHeight / 2),
                    onClick = { onShowDiagram(DiagramType.HEIGHT) }
                )
                SectionHeader(stringResource(R.string.sections))
                AndroidView(
                    factory = { ctx ->
                        val listView = SectionListView(ctx)
                        val listModel = SectionListModel(data)
                        SectionListPresenter(listView, listModel)
                        listView
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Intensity
            if (data.hasIntensityData && data.repetitionSamples.isNotEmpty()) {
                SectionHeader(stringResource(R.string.workoutIntensity))
                KeyValueRow(
                    stringResource(R.string.workoutAvgIntensityShort),
                    UnitUtils.round(calculatedValues.averageIntensity, 2),
                    stringResource(R.string.workoutMaxIntensity),
                    UnitUtils.round(calculatedValues.maxIntensity, 2)
                )
                WorkoutDiagram(
                    converter = IntensityConverter(context),
                    data = data,
                    workout = workout,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(MaterialTheme.spacing.mapHeight / 2)
                )
            }

            Spacer(Modifier.height(MaterialTheme.spacing.defaultFull))
            }
        }
        }
    }

    // Comment dialog
    if (showCommentDialog) {
        var commentText by rememberSaveable { mutableStateOf(workout.comment ?: "") }
        AlertDialog(
            onDismissRequest = { showCommentDialog = false },
            title = { Text(stringResource(R.string.enterComment).uppercase()) },
            text = {
                OutlinedTextField(
                    value = commentText,
                    onValueChange = { commentText = it },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateComment(commentText)
                    showCommentDialog = false
                }) { Text(stringResource(R.string.okay)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showCommentDialog = false
                }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    // Delete dialog
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.deleteWorkout).uppercase()) },
            text = { Text(stringResource(R.string.deleteWorkoutMessage)) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    onDelete()
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    // Resume dialog
    if (showResumeDialog) {
        AlertDialog(
            onDismissRequest = { showResumeDialog = false },
            title = { Text(stringResource(R.string.resumeWorkout).uppercase()) },
            text = { Text(stringResource(R.string.resumeWorkoutConfirmation)) },
            confirmButton = {
                TextButton(onClick = {
                    showResumeDialog = false
                    onResumeWorkout()
                }) { Text(stringResource(R.string.actionResume)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showResumeDialog = false
                }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    // OSM upload dialog
    if (showOsmUploadDialog) {
        OsmUploadDialog(
            workout = workout,
            samples = data.samples,
            onDismiss = { showOsmUploadDialog = false },
        )
    }
}

