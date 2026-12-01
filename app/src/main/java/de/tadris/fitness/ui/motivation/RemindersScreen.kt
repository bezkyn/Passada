/*
 * Copyright (c) 2026 Passada
 *
 * This file is part of Passada, based on FitoTrack.
 *
 * Passada is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     Passada is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package de.tadris.fitness.ui.motivation

import android.Manifest
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import de.tadris.fitness.Instance
import de.tadris.fitness.R
import de.tadris.fitness.motivation.Reminders
import de.tadris.fitness.ui.components.PassadaCard
import de.tadris.fitness.ui.components.PassadaLabel
import de.tadris.fitness.ui.dashboard.PassadaTopBar
import de.tadris.fitness.ui.passada.PassadaSwitch
import de.tadris.fitness.ui.passada.SettingsGroupP
import de.tadris.fitness.ui.passada.SettingsRowP
import de.tadris.fitness.ui.theme.PassadaTheme
import java.util.Calendar
import java.util.Locale

/** Lembretes locais: hora de treinar, sequência em risco e meta de passos. Abre pelo sino do Início. */
@Composable
fun RemindersScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val pc = PassadaTheme.colors
    val prefs = remember { Instance.getInstance(context).userPreferences }
    var train by remember { mutableStateOf(prefs.reminderTrainEnabled) }
    var days by remember { mutableStateOf(Reminders.parseDays(prefs.reminderTrainDays)) }
    var minutes by remember { mutableStateOf(prefs.reminderTrainMinutes) }
    var streak by remember { mutableStateOf(prefs.reminderStreakEnabled) }
    var steps by remember { mutableStateOf(prefs.reminderStepsEnabled) }
    var pendingEnable by remember { mutableStateOf<(() -> Unit)?>(null) }

    fun apply() {
        prefs.reminderTrainEnabled = train
        prefs.reminderTrainDays = days.sorted().joinToString(",")
        prefs.reminderTrainMinutes = minutes
        prefs.reminderStreakEnabled = streak
        prefs.reminderStepsEnabled = steps
        Reminders.scheduleAll(context)
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) pendingEnable?.invoke()
        pendingEnable = null
    }

    /** Liga um lembrete, pedindo a permissão de notificação antes (Android 13+). */
    fun enable(action: () -> Unit) {
        val needs = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needs) {
            pendingEnable = { action(); apply() }
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            action(); apply()
        }
    }

    val timeText = remember(minutes) {
        val c = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, minutes / 60); set(Calendar.MINUTE, minutes % 60)
        }
        DateFormat.getTimeFormat(context).format(c.time)
    }

    Scaffold(containerColor = pc.bg, topBar = { PassadaTopBar(stringResource(R.string.reminders), onBack = onBack) }) { padding ->
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(stringResource(R.string.reminders_intro), style = MaterialTheme.typography.bodyMedium, color = pc.muted)

            // Hora de treinar
            PassadaCard(Modifier.fillMaxWidth(), contentPadding = 0.dp) {
                ReminderSwitchRow(
                    title = stringResource(R.string.reminder_train),
                    subtitle = stringResource(R.string.reminder_train_summary, timeText),
                    checked = train,
                ) { on -> if (on) enable { train = true } else { train = false; apply() } }
                if (train) {
                    HorizontalDivider(color = pc.line)
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        PassadaLabel(stringResource(R.string.reminder_days))
                        DayPicker(days) { d ->
                            days = if (d in days) days - d else days + d
                            apply()
                        }
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(pc.s2)
                                .clickable(role = Role.Button) {
                                    TimePickerDialog(context, { _, h, m -> minutes = h * 60 + m; apply() },
                                        minutes / 60, minutes % 60, DateFormat.is24HourFormat(context)).show()
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(stringResource(R.string.reminder_time), style = MaterialTheme.typography.bodyLarge, color = pc.ink, modifier = Modifier.weight(1f))
                            Text(timeText, style = de.tadris.fitness.ui.theme.PassadaType.numberM, color = pc.ink)
                        }
                    }
                }
            }

            PassadaCard(Modifier.fillMaxWidth(), contentPadding = 0.dp) {
                ReminderSwitchRow(
                    title = stringResource(R.string.reminder_streak),
                    subtitle = stringResource(R.string.reminder_streak_summary),
                    checked = streak,
                ) { on -> if (on) enable { streak = true } else { streak = false; apply() } }
                HorizontalDivider(color = pc.line)
                ReminderSwitchRow(
                    title = stringResource(R.string.reminder_steps),
                    subtitle = if (prefs.stepTrackingEnabled) stringResource(R.string.reminder_steps_summary, Reminders.STEPS_MARGIN)
                    else stringResource(R.string.reminder_steps_needs_tracking),
                    checked = steps,
                ) { on -> if (on) enable { steps = true } else { steps = false; apply() } }
            }

            SettingsGroupP(stringResource(R.string.notifications)) {
                SettingsRowP(R.drawable.ph_bell, pc.muted, stringResource(R.string.system_notification_settings), last = true, external = true) {
                    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    runCatching { context.startActivity(intent) }
                }
            }
        }
    }
}

@Composable
private fun ReminderSwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val pc = PassadaTheme.colors
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Switch) { onChange(!checked) }.padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = pc.ink)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = pc.muted)
        }
        PassadaSwitch(checked, onChange)
    }
}

/** Dias da semana a partir de segunda (Calendar.MONDAY = 2 ... Calendar.SUNDAY = 1). */
@Composable
private fun DayPicker(selected: Set<Int>, onToggle: (Int) -> Unit) {
    val pc = PassadaTheme.colors
    val labels = stringResource(R.string.week_days_short).split(',')
    val order = listOf(Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY, Calendar.THURSDAY, Calendar.FRIDAY, Calendar.SATURDAY, Calendar.SUNDAY)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        order.forEachIndexed { i, day ->
            val on = day in selected
            Box(
                Modifier.size(38.dp).clip(RoundedCornerShape(8.dp)).background(if (on) pc.coral else pc.s2)
                    .clickable(role = Role.Checkbox) { onToggle(day) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    labels.getOrElse(i) { "" }.uppercase(Locale.getDefault()),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (on) Color.White else pc.muted,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
