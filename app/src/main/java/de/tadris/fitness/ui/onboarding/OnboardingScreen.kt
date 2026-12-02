/*
 * Copyright (c) 2026 Stride
 *
 * This file is part of Stride.
 *
 * Stride is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     Stride is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package de.tadris.fitness.ui.onboarding

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import de.tadris.fitness.Instance
import de.tadris.fitness.R
import de.tadris.fitness.data.WorkoutTypeManager
import de.tadris.fitness.motivation.Reminders
import de.tadris.fitness.steps.StepTrackingService
import de.tadris.fitness.ui.components.PassadaCard
import de.tadris.fitness.ui.components.PassadaLabel
import de.tadris.fitness.ui.components.PassadaTag
import de.tadris.fitness.ui.components.SkewShape
import de.tadris.fitness.ui.components.diagonalAccent
import de.tadris.fitness.ui.dashboard.BigActionButton
import de.tadris.fitness.ui.passada.PassadaSwitch
import de.tadris.fitness.ui.theme.Brand
import de.tadris.fitness.ui.theme.PassadaTheme
import de.tadris.fitness.ui.theme.PassadaType
import de.tadris.fitness.util.DataManager
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

private const val STEPS = 5

/** Tipos oferecidos como atividade principal: id, nome e ícone. */
private val MAIN_TYPES = listOf(
    Triple(WorkoutTypeManager.WORKOUT_TYPE_ID_WALKING, R.string.onb_walk, R.drawable.act_walk),
    Triple(WorkoutTypeManager.WORKOUT_TYPE_ID_RUNNING, R.string.onb_run, R.drawable.act_run),
    Triple(WorkoutTypeManager.WORKOUT_TYPE_ID_CYCLING, R.string.onb_bike, R.drawable.act_bike),
    Triple(WorkoutTypeManager.WORKOUT_TYPE_ID_HIKING, R.string.onb_hike, R.drawable.act_hiking),
)

/** Meta semanal sugerida (km) pela atividade principal e pela frequência atual. */
fun suggestWeeklyKm(typeId: String, frequency: Int): Int {
    val base = when (typeId) {
        WorkoutTypeManager.WORKOUT_TYPE_ID_RUNNING -> listOf(8, 15, 25, 40)
        WorkoutTypeManager.WORKOUT_TYPE_ID_CYCLING -> listOf(30, 50, 100, 150)
        WorkoutTypeManager.WORKOUT_TYPE_ID_HIKING -> listOf(5, 10, 20, 30)
        else -> listOf(5, 10, 20, 30)
    }
    return base[frequency.coerceIn(0, 3)]
}

/** Comprimento do passo (m) estimado pela altura (cm): cerca de 41,5% da altura. */
fun stepLengthFromHeight(cm: Int): Float = (cm * 0.415f / 100f).coerceIn(0.4f, 1.2f)

/** Frequência cardíaca máxima estimada pela idade (fórmula de Tanaka). */
fun maxHeartRate(age: Int): Int = (208 - 0.7 * age).toInt()

/**
 * Primeiro acesso em 6 telas: boas-vindas, sobre você (com foto), atividade, metas,
 * permissões e pronto. Tudo opcional; cada "Continuar" já salva o que foi preenchido.
 */
@Composable
fun OnboardingScreen(
    onFinish: (recordNow: Boolean, mainTypeId: String) -> Unit,
    onRestoreBackup: () -> Unit,
    restored: Boolean = false,
    onRestoredHandled: () -> Unit = {},
) {
    val context = LocalContext.current
    val prefs = remember { Instance.getInstance(context).userPreferences }
    val pc = PassadaTheme.colors
    var step by rememberSaveable { mutableIntStateOf(0) }

    var name by rememberSaveable { mutableStateOf(prefs.profileName) }
    var birth by rememberSaveable { mutableStateOf(prefs.birthDate) }
    var height by rememberSaveable { mutableStateOf(if (prefs.heightCm > 0) prefs.heightCm.toString() else "") }
    var weight by rememberSaveable { mutableStateOf(prefs.userWeight.toString()) }
    var sex by rememberSaveable { mutableStateOf(prefs.biologicalSex) }
    var mainType by rememberSaveable { mutableStateOf(prefs.mainActivityTypeId) }
    var frequency by rememberSaveable { mutableIntStateOf(prefs.weeklyFrequency) }
    var weeklyKm by rememberSaveable { mutableIntStateOf(-1) }
    var stepGoal by rememberSaveable { mutableIntStateOf(prefs.dailyStepGoal.coerceIn(1_000, 50_000)) }
    var remind by rememberSaveable { mutableStateOf(true) }
    var days by rememberSaveable { mutableStateOf("2,4,6") }
    var minutes by rememberSaveable { mutableIntStateOf(6 * 60 + 30) }

    fun saveAbout() {
        prefs.profileName = name.trim()
        prefs.birthDate = birth
        height.toIntOrNull()?.takeIf { it in 100..250 }?.let { prefs.heightCm = it; prefs.stepLength = stepLengthFromHeight(it) }
        weight.toIntOrNull()?.takeIf { it in 25..300 }?.let { prefs.setWeight(it) }
        prefs.biologicalSex = sex
    }

    fun saveActivity() {
        prefs.mainActivityTypeId = mainType
        prefs.weeklyFrequency = frequency
    }

    fun saveGoals() {
        prefs.weeklyGoalMeters = weeklyKm.coerceAtLeast(0) * 1000
        prefs.dailyStepGoal = stepGoal
        prefs.reminderTrainEnabled = remind
        prefs.reminderTrainDays = days
        prefs.reminderTrainMinutes = minutes
        Reminders.scheduleAll(context)
    }

    fun finish(record: Boolean) {
        prefs.onboardingDone = true
        prefs.firstStart = false
        Reminders.scheduleAll(context)
        onFinish(record, mainType)
    }

    BackHandler(enabled = step > 0) { step-- }

    // Voltou de uma restauração de backup: recarrega o que veio do backup e segue para "Sobre você".
    androidx.compose.runtime.LaunchedEffect(restored) {
        if (restored) {
            name = prefs.profileName
            weight = prefs.userWeight.toString()
            if (prefs.heightCm > 0) height = prefs.heightCm.toString()
            android.widget.Toast.makeText(context, R.string.onb_restored, android.widget.Toast.LENGTH_LONG).show()
            step = 1
            onRestoredHandled()
        }
    }

    Box(Modifier.fillMaxSize().background(pc.bg)) {
        when (step) {
            0 -> Welcome(onStart = { step = 1 }, onRestore = onRestoreBackup)
            1 -> StepFrame(1, stringResource(R.string.onb_about_title), stringResource(R.string.onb_about_text), onBack = { step = 0 }, onSkip = { step = 2 }, onNext = { saveAbout(); step = 2 }) {
                PhotoPicker()
                InputField(stringResource(R.string.onb_name), name, KeyboardType.Text, hint = stringResource(R.string.onb_name_hint)) { name = it.take(30) }
                DateField(stringResource(R.string.onb_birth), birth) { birth = it }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    InputField(stringResource(R.string.onb_height), height, KeyboardType.Number, unit = "cm", modifier = Modifier.weight(1f)) { height = it.filter(Char::isDigit).take(3) }
                    InputField(stringResource(R.string.weight), weight, KeyboardType.Number, unit = "kg", modifier = Modifier.weight(1f)) { weight = it.filter(Char::isDigit).take(3) }
                }
                PassadaLabel(stringResource(R.string.onb_sex))
                Chips(
                    listOf("f" to stringResource(R.string.onb_sex_f), "m" to stringResource(R.string.onb_sex_m), "" to stringResource(R.string.onb_sex_none)),
                    sex,
                ) { sex = it }
            }
            2 -> StepFrame(2, stringResource(R.string.onb_activity_title), stringResource(R.string.onb_activity_text), onBack = { step = 1 }, onSkip = { step = 3 }, onNext = { saveActivity(); step = 3 }) {
                MAIN_TYPES.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { (id, label, icon) ->
                            ActivityCard(stringResource(label), icon, mainType == id, Modifier.weight(1f)) { mainType = id }
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                PassadaLabel(stringResource(R.string.onb_frequency))
                Chips(
                    listOf("0" to stringResource(R.string.onb_freq_0), "1" to "1–2", "2" to "3–4", "3" to stringResource(R.string.onb_freq_3)),
                    if (frequency >= 0) frequency.toString() else "",
                ) { frequency = it.toInt() }
            }
            3 -> {
                androidx.compose.runtime.LaunchedEffect(Unit) {
                    if (weeklyKm < 0) weeklyKm = if (frequency >= 0) suggestWeeklyKm(mainType, frequency) else prefs.weeklyGoalMeters / 1000
                }
                StepFrame(3, stringResource(R.string.onb_goals_title), stringResource(R.string.onb_goals_text), onBack = { step = 2 }, onSkip = { step = 4 }, onNext = { saveGoals(); step = 4 }) {
                    GoalsStep(
                        weeklyKm = weeklyKm, onWeekly = { weeklyKm = it.coerceIn(0, 999) },
                        suggested = frequency >= 0,
                        stepGoal = stepGoal, onStepGoal = { stepGoal = it.coerceIn(1000, 50_000) },
                        remind = remind, onRemind = { remind = it },
                        days = days, onDays = { days = it },
                        minutes = minutes, onMinutes = { minutes = it },
                    )
                }
            }
            4 -> StepFrame(4, stringResource(R.string.onb_perm_title), stringResource(R.string.onb_perm_text), onBack = { step = 3 }, onSkip = { step = 5 }, onNext = { step = 5 }, secondary = stringResource(R.string.onb_not_now)) {
                PermissionsStep()
            }
            else -> Done(
                name = prefs.profileName,
                mainType = mainType,
                weeklyKm = prefs.weeklyGoalMeters / 1000,
                onRecord = { finish(true) },
                onHome = { finish(false) },
            )
        }
    }
}

// ---------------- Telas ----------------

@Composable
private fun Welcome(onStart: () -> Unit, onRestore: () -> Unit) {
    val pc = PassadaTheme.colors
    Box(Modifier.fillMaxSize().diagonalAccent(stripeWidth = 150.dp, limeWidth = 14.dp, gap = 18.dp)) {
        Column(
            Modifier.statusBarsPadding().padding(start = 28.dp, end = 28.dp, top = 96.dp).widthIn(max = 260.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            androidx.compose.foundation.Image(painterResource(R.drawable.logo_small), null, Modifier.size(84.dp))
            Text("STRIDE", style = PassadaType.display.copy(fontSize = PassadaType.display.fontSize * 0.76f), color = pc.ink)
            Text(stringResource(R.string.share_tag_pulso).uppercase(), style = PassadaType.title1, color = pc.ink)
            Text(stringResource(R.string.onb_welcome_text), style = MaterialTheme.typography.bodyLarge, color = pc.muted)
        }
        Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            BigActionButton(stringResource(R.string.onb_start).uppercase(), null, onStart)
            SecondaryButton(stringResource(R.string.onb_restore), onRestore)
        }
    }
}

@Composable
private fun StepFrame(
    index: Int,
    title: String,
    text: String,
    onBack: () -> Unit,
    onSkip: () -> Unit,
    onNext: () -> Unit,
    secondary: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val pc = PassadaTheme.colors
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            de.tadris.fitness.ui.dashboard.SquareIconButton(painterResource(R.drawable.ph_caret_left), stringResource(R.string.actionBack), onBack)
            Text(stringResource(R.string.onb_step_of, index, STEPS), style = MaterialTheme.typography.bodySmall, color = pc.muted, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            Text(
                stringResource(R.string.onb_skip), style = MaterialTheme.typography.labelLarge, color = pc.coralText,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button, onClick = onSkip).padding(horizontal = 8.dp, vertical = 12.dp),
            )
        }
        Progress(index, Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(title.uppercase(), style = PassadaType.title1, color = pc.ink)
            Text(text, style = MaterialTheme.typography.bodyMedium, color = pc.muted)
            content()
        }
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            BigActionButton(stringResource(R.string.onb_continue).uppercase(), null, onNext)
            if (secondary != null) SecondaryButton(secondary, onSkip)
        }
    }
}

@Composable
private fun Progress(done: Int, modifier: Modifier = Modifier) {
    val pc = PassadaTheme.colors
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(STEPS) { i ->
            Box(Modifier.weight(1f).height(6.dp).clip(SkewShape(16f, 2.dp)).background(if (i < done) pc.coral else pc.s2))
        }
    }
}

@Composable
private fun SecondaryButton(text: String, onClick: () -> Unit) {
    Text(
        text, style = MaterialTheme.typography.titleSmall, color = PassadaTheme.colors.muted, textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onClick).padding(vertical = 14.dp),
    )
}

// ---------------- Sobre você ----------------

@Composable
private fun PhotoPicker() {
    val context = LocalContext.current
    val pc = PassadaTheme.colors
    val scope = rememberCoroutineScope()
    var menu by remember { mutableStateOf(false) }
    var cameraUri by remember { mutableStateOf<android.net.Uri?>(null) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { ProfilePhoto.save(context, uri) }
    }
    val take = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uri = cameraUri
        if (ok && uri != null) scope.launch { ProfilePhoto.save(context, uri) }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Box {
            Box(Modifier.size(88.dp).clip(RoundedCornerShape(26.dp)).border(2.dp, pc.line, RoundedCornerShape(26.dp)).clickable(role = Role.Button) { menu = true }) {
                ProfileAvatar(88.dp, RoundedCornerShape(26.dp))
            }
            Box(
                Modifier.align(Alignment.BottomEnd).offset(x = 6.dp, y = 6.dp).size(36.dp).clip(SkewShape(8f, 11.dp))
                    .background(Brand.Coral).clickable(role = Role.Button) { menu = true },
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(R.drawable.ph_camera), stringResource(R.string.onb_photo), tint = Color.White, modifier = Modifier.size(18.dp))
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text(stringResource(R.string.share_bg_camera)) }, onClick = {
                    menu = false
                    runCatching {
                        val file = DataManager.createSharableFile(context, "perfil_${System.currentTimeMillis()}.jpg")
                        val uri = DataManager.provide(context, file)
                        cameraUri = uri
                        take.launch(uri)
                    }
                })
                DropdownMenuItem(text = { Text(stringResource(R.string.share_bg_gallery)) }, onClick = {
                    menu = false
                    pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                })
                if (ProfilePhoto.exists(context)) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.onb_photo_remove)) }, onClick = { menu = false; ProfilePhoto.delete(context) })
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.onb_photo), style = MaterialTheme.typography.titleSmall, color = pc.ink)
            Text(stringResource(R.string.onb_photo_text), style = MaterialTheme.typography.bodySmall, color = pc.muted)
        }
    }
}

@Composable
private fun InputField(
    label: String,
    value: String,
    keyboard: KeyboardType,
    modifier: Modifier = Modifier,
    unit: String? = null,
    hint: String? = null,
    onChange: (String) -> Unit,
) {
    val pc = PassadaTheme.colors
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        PassadaLabel(label)
        Row(
            Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(12.dp)).background(pc.s1)
                .border(1.dp, pc.line, RoundedCornerShape(12.dp)).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicTextField(
                value = value, onValueChange = onChange, singleLine = true,
                textStyle = PassadaType.numberM.copy(color = pc.ink),
                cursorBrush = SolidColor(Brand.Coral),
                keyboardOptions = KeyboardOptions(keyboardType = keyboard),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    if (value.isEmpty() && hint != null) Text(hint, style = MaterialTheme.typography.bodyLarge, color = pc.faint)
                    inner()
                },
            )
            if (unit != null) Text(unit, style = MaterialTheme.typography.labelLarge, color = pc.muted)
        }
    }
}

@Composable
private fun DateField(label: String, value: String, onChange: (String) -> Unit) {
    val context = LocalContext.current
    val pc = PassadaTheme.colors
    val shown = remember(value) {
        runCatching {
            val d = java.time.LocalDate.parse(value)
            java.time.format.DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.MEDIUM).format(d)
        }.getOrNull()
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        PassadaLabel(label)
        Row(
            Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(12.dp)).background(pc.s1)
                .border(1.dp, pc.line, RoundedCornerShape(12.dp))
                .clickable(role = Role.Button) {
                    val start = runCatching { java.time.LocalDate.parse(value) }.getOrNull() ?: java.time.LocalDate.now().minusYears(30)
                    DatePickerDialog(context, { _, y, m, d ->
                        onChange(String.format(Locale.ROOT, "%04d-%02d-%02d", y, m + 1, d))
                    }, start.year, start.monthValue - 1, start.dayOfMonth).apply {
                        datePicker.maxDate = System.currentTimeMillis()
                    }.show()
                }
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (shown != null) Text(shown, style = PassadaType.numberM, color = pc.ink)
            else Text(stringResource(R.string.onb_birth_hint), style = MaterialTheme.typography.bodyLarge, color = pc.faint)
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun Chips(options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    val pc = PassadaTheme.colors
    androidx.compose.foundation.layout.FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { (key, label) ->
            val on = key == selected
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = if (on) Color.White else pc.ink,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(if (on) pc.coral else pc.s1)
                    .border(1.dp, if (on) pc.coral else pc.line, RoundedCornerShape(50))
                    .clickable(role = Role.RadioButton) { onSelect(key) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            )
        }
    }
}

// ---------------- Atividade ----------------

@Composable
private fun ActivityCard(label: String, icon: Int, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val pc = PassadaTheme.colors
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier.height(96.dp).clip(shape)
            .background(if (selected) pc.coral.copy(alpha = 0.14f) else pc.s1)
            .border(if (selected) 2.dp else 1.dp, if (selected) pc.coral else pc.line, shape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    ) {
        Icon(painterResource(icon), null, tint = if (selected) pc.coralText else pc.ink, modifier = Modifier.size(28.dp))
        Text(label.uppercase(), style = PassadaType.title2, color = pc.ink)
    }
}

// ---------------- Metas ----------------

@Composable
private fun GoalsStep(
    weeklyKm: Int, onWeekly: (Int) -> Unit, suggested: Boolean,
    stepGoal: Int, onStepGoal: (Int) -> Unit,
    remind: Boolean, onRemind: (Boolean) -> Unit,
    days: String, onDays: (String) -> Unit,
    minutes: Int, onMinutes: (Int) -> Unit,
) {
    val context = LocalContext.current
    val pc = PassadaTheme.colors
    PassadaCard(Modifier.fillMaxWidth(), contentPadding = 0.dp) {
        Box(Modifier.fillMaxWidth().diagonalAccent(stripeWidth = 80.dp, limeWidth = 10.dp, gap = 14.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PassadaLabel(stringResource(R.string.weekly_goal))
                Stepper(value = "${weeklyKm.coerceAtLeast(0)}", unit = "KM", onMinus = { onWeekly(weeklyKm - if (weeklyKm > 20) 5 else 1) }, onPlus = { onWeekly(weeklyKm + if (weeklyKm >= 20) 5 else 1) })
                if (suggested) Text(stringResource(R.string.onb_goal_suggested), style = MaterialTheme.typography.labelMedium, color = pc.limeText)
            }
        }
    }
    PassadaCard(Modifier.fillMaxWidth()) {
        PassadaLabel(stringResource(R.string.onb_steps_goal))
        Spacer(Modifier.height(8.dp))
        Stepper(value = java.text.NumberFormat.getIntegerInstance().format(stepGoal), unit = null, onMinus = { onStepGoal(stepGoal - 1000) }, onPlus = { onStepGoal(stepGoal + 1000) })
    }
    PassadaCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.reminder_train), style = MaterialTheme.typography.titleSmall, color = pc.ink, modifier = Modifier.weight(1f))
            PassadaSwitch(remind, onRemind)
        }
        if (remind) {
            Spacer(Modifier.height(12.dp))
            val selected = Reminders.parseDays(days)
            val labels = stringResource(R.string.week_days_short).split(',')
            val order = listOf(Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY, Calendar.THURSDAY, Calendar.FRIDAY, Calendar.SATURDAY, Calendar.SUNDAY)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                order.forEachIndexed { i, d ->
                    val on = d in selected
                    Box(
                        Modifier.size(38.dp).clip(RoundedCornerShape(9.dp)).background(if (on) pc.coral else pc.s2)
                            .clickable(role = Role.Checkbox) { onDays((if (on) selected - d else selected + d).sorted().joinToString(",")) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(labels.getOrElse(i) { "" }.uppercase(), style = MaterialTheme.typography.labelLarge, color = if (on) Color.White else pc.muted)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            val time = remember(minutes) {
                val c = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, minutes / 60); set(Calendar.MINUTE, minutes % 60) }
                DateFormat.getTimeFormat(context).format(c.time)
            }
            Text(
                stringResource(R.string.reminder_train_summary, time),
                style = MaterialTheme.typography.bodySmall, color = pc.coralText,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button) {
                    TimePickerDialog(context, { _, h, m -> onMinutes(h * 60 + m) }, minutes / 60, minutes % 60, DateFormat.is24HourFormat(context)).show()
                }.padding(vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun Stepper(value: String, unit: String?, onMinus: () -> Unit, onPlus: () -> Unit) {
    val pc = PassadaTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        StepperButton("−", onMinus)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, style = PassadaType.numberXL.copy(fontSize = PassadaType.numberXL.fontSize * 0.85f), color = pc.ink)
            if (unit != null) Text(" $unit", style = PassadaType.numberM, color = pc.muted, modifier = Modifier.padding(bottom = 6.dp))
        }
        StepperButton("+", onPlus)
    }
}

@Composable
private fun StepperButton(symbol: String, onClick: () -> Unit) {
    val pc = PassadaTheme.colors
    Box(
        Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(pc.s2).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(symbol, style = PassadaType.title1, color = pc.ink) }
}

// ---------------- Permissões ----------------

private fun granted(context: Context, permission: String) =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

@Composable
private fun PermissionsStep() {
    val context = LocalContext.current
    val pc = PassadaTheme.colors
    var refresh by remember { mutableIntStateOf(0) }
    val location = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { refresh++ }
    val activity = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) runCatching { ContextCompat.startForegroundService(context, Intent(context, StepTrackingService::class.java)) }
        refresh++
    }
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh++ }

    val hasLocation = remember(refresh) { granted(context, Manifest.permission.ACCESS_FINE_LOCATION) || granted(context, Manifest.permission.ACCESS_COARSE_LOCATION) }
    val hasActivity = remember(refresh) { Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || granted(context, Manifest.permission.ACTIVITY_RECOGNITION) }
    val hasNotif = remember(refresh) { Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || granted(context, Manifest.permission.POST_NOTIFICATIONS) }

    PermissionRow(R.drawable.ph_map, stringResource(R.string.onb_perm_location), stringResource(R.string.onb_perm_location_text), hasLocation) {
        location.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }
    PermissionRow(R.drawable.ph_steps_duo, stringResource(R.string.onb_perm_activity), stringResource(R.string.onb_perm_activity_text), hasActivity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) activity.launch(Manifest.permission.ACTIVITY_RECOGNITION)
    }
    PermissionRow(R.drawable.ph_bell, stringResource(R.string.onb_perm_notif), stringResource(R.string.onb_perm_notif_text), hasNotif) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
        Icon(painterResource(R.drawable.ph_shield), null, tint = pc.limeText, modifier = Modifier.size(18.dp))
        Text(stringResource(R.string.onb_perm_private), style = MaterialTheme.typography.bodySmall, color = pc.muted)
    }
}

@Composable
private fun PermissionRow(icon: Int, title: String, text: String, ok: Boolean, onAllow: () -> Unit) {
    val pc = PassadaTheme.colors
    PassadaCard(Modifier.fillMaxWidth(), contentPadding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(pc.s2), contentAlignment = Alignment.Center) {
                Icon(painterResource(icon), null, tint = pc.ink, modifier = Modifier.size(22.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = pc.ink)
                Text(text, style = MaterialTheme.typography.bodySmall, color = pc.muted)
            }
            if (ok) {
                PassadaTag(stringResource(R.string.onb_allowed))
            } else {
                Text(
                    stringResource(R.string.onb_allow), style = MaterialTheme.typography.labelLarge, color = Color.White,
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(pc.coral).clickable(role = Role.Button, onClick = onAllow)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                )
            }
        }
    }
}

// ---------------- Pronto ----------------

@Composable
private fun Done(name: String, mainType: String, weeklyKm: Int, onRecord: () -> Unit, onHome: () -> Unit) {
    val context = LocalContext.current
    val pc = PassadaTheme.colors
    val prefs = remember { Instance.getInstance(context).userPreferences }
    val typeName = MAIN_TYPES.firstOrNull { it.first == mainType }?.let { stringResource(it.second) }
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Progress(STEPS, Modifier.padding(20.dp))
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(Modifier.size(118.dp).border(3.dp, pc.coral, RoundedCornerShape(34.dp)).padding(3.dp)) {
                ProfileAvatar(112.dp, RoundedCornerShape(31.dp))
            }
            PassadaTag(stringResource(R.string.onb_ready))
            Text(
                (if (name.isNotBlank()) stringResource(R.string.onb_lets_go_name, name.trim()) else stringResource(R.string.onb_lets_go)).uppercase(),
                style = PassadaType.title1.copy(fontSize = PassadaType.title1.fontSize * 1.3f), color = pc.ink, textAlign = TextAlign.Center,
            )
            val summary = buildList {
                if (typeName != null) add(stringResource(R.string.onb_summary_type, typeName.lowercase()))
                if (weeklyKm > 0) add(stringResource(R.string.onb_summary_goal, weeklyKm))
                if (prefs.reminderTrainEnabled) add(stringResource(R.string.onb_summary_reminder))
            }
            if (summary.isNotEmpty()) {
                Text(summary.joinToString(" · "), style = MaterialTheme.typography.bodyLarge, color = pc.muted, textAlign = TextAlign.Center)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DoneStat(stringResource(R.string.step_length), "${(prefs.stepLength * 100).toInt()} cm", Modifier.weight(1f))
                prefs.age?.let { DoneStat(stringResource(R.string.onb_max_hr), "${maxHeartRate(it)}", Modifier.weight(1f)) }
                if (weeklyKm > 0) DoneStat(stringResource(R.string.weekly_goal), "$weeklyKm km", Modifier.weight(1f))
            }
            Text(stringResource(R.string.onb_estimates_note), style = MaterialTheme.typography.labelSmall, color = pc.faint, textAlign = TextAlign.Center)
        }
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            BigActionButton(stringResource(R.string.onb_record_first).uppercase(), null, onRecord)
            SecondaryButton(stringResource(R.string.onb_go_home), onHome)
        }
    }
}

@Composable
private fun DoneStat(label: String, value: String, modifier: Modifier) {
    val pc = PassadaTheme.colors
    PassadaCard(modifier, contentPadding = 12.dp) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = pc.muted, maxLines = 1)
        Spacer(Modifier.height(4.dp))
        de.tadris.fitness.ui.components.MetricNumber(value, style = PassadaType.numberM)
    }
}
