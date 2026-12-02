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
package de.tadris.fitness.ui.gear

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.tadris.fitness.R
import de.tadris.fitness.data.Workout
import de.tadris.fitness.gear.Shoe
import de.tadris.fitness.gear.ShoeStats
import de.tadris.fitness.gear.ShoeStore
import de.tadris.fitness.gear.ShoesViewModel
import de.tadris.fitness.ui.components.PassadaCard
import de.tadris.fitness.ui.components.PassadaLabel
import de.tadris.fitness.ui.components.PassadaTag
import de.tadris.fitness.ui.dashboard.BigActionButton
import de.tadris.fitness.ui.dashboard.PassadaTopBar
import de.tadris.fitness.ui.motivation.SkewProgress
import de.tadris.fitness.ui.motivation.typeTitle
import de.tadris.fitness.ui.theme.PassadaTheme
import de.tadris.fitness.ui.theme.PassadaType
import java.util.Locale

private fun km(v: Double) = String.format(Locale.getDefault(), "%.0f", v)

/** Tênis: quilometragem de cada par, limite de troca e qual é o padrão de cada atividade. */
@Composable
fun ShoesScreen(onBack: () -> Unit) {
    val vm: ShoesViewModel = viewModel()
    val stats by vm.stats.collectAsStateWithLifecycle()
    val pc = PassadaTheme.colors
    var editing by remember { mutableStateOf<Shoe?>(null) }
    var creating by remember { mutableStateOf(false) }

    if (creating || editing != null) {
        ShoeDialog(shoe = editing, onDismiss = { creating = false; editing = null })
    }

    Scaffold(containerColor = pc.bg, topBar = { PassadaTopBar(stringResource(R.string.shoes), onBack = onBack) }) { padding ->
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.shoes_intro), style = MaterialTheme.typography.bodyMedium, color = pc.muted)
            stats.forEach { s -> ShoeCard(s) { editing = s.shoe } }
            BigActionButton(stringResource(R.string.shoes_add).uppercase(), painterResource(R.drawable.ph_plus_bold), { creating = true })
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
fun ShoeCard(s: ShoeStats, onClick: () -> Unit) {
    val context = LocalContext.current
    val pc = PassadaTheme.colors
    PassadaCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(s.shoe.name, style = MaterialTheme.typography.titleMedium, color = pc.ink)
                val defaults = s.shoe.defaultFor.joinToString(", ") { typeTitle(context, it) }
                Text(
                    when {
                        s.shoe.retired -> stringResource(R.string.shoes_retired)
                        defaults.isNotEmpty() -> stringResource(R.string.shoes_default_for, defaults)
                        else -> pluralStringResource(R.plurals.activities_count, s.workouts, s.workouts)
                    },
                    style = MaterialTheme.typography.bodySmall, color = pc.muted,
                )
            }
            if (s.nearLimit) PassadaTag(stringResource(R.string.shoes_replace))
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(km(s.km), style = PassadaType.numberL, color = pc.ink)
            Text(" / ${s.shoe.limitKm} KM", style = PassadaType.numberM, color = pc.muted, modifier = Modifier.padding(bottom = 2.dp))
        }
        Spacer(Modifier.height(8.dp))
        SkewProgress(s.fraction, color = if (s.nearLimit) pc.lime else pc.coral, height = 8.dp)
    }
}

@Composable
private fun ShoeDialog(shoe: Shoe?, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(shoe?.name ?: "") }
    var limit by remember { mutableStateOf((shoe?.limitKm ?: 700).toString()) }
    var start by remember { mutableStateOf(shoe?.startKm?.let { km(it) } ?: "0") }
    var defaults by remember { mutableStateOf(shoe?.defaultFor ?: setOf(de.tadris.fitness.data.WorkoutTypeManager.WORKOUT_TYPE_ID_RUNNING)) }
    var retired by remember { mutableStateOf(shoe?.retired ?: false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (shoe == null) R.string.shoes_add else R.string.shoes_edit)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(name, { name = it.take(40) }, label = { Text(stringResource(R.string.shoes_name)) }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(limit, { limit = it.filter(Char::isDigit).take(4) }, label = { Text(stringResource(R.string.shoes_limit)) }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(start, { start = it.filter(Char::isDigit).take(4) }, label = { Text(stringResource(R.string.shoes_start)) }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                PassadaLabel(stringResource(R.string.shoes_default_label))
                ShoeStore.FOOT_TYPES.forEach { t ->
                    Row(
                        Modifier.fillMaxWidth().clickable(role = Role.Checkbox) { defaults = if (t in defaults) defaults - t else defaults + t },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = t in defaults, onCheckedChange = null)
                        Text(typeTitle(context, t), modifier = Modifier.padding(start = 8.dp))
                    }
                }
                if (shoe != null) {
                    Row(Modifier.fillMaxWidth().clickable(role = Role.Checkbox) { retired = !retired }, verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = retired, onCheckedChange = null)
                        Text(stringResource(R.string.shoes_retire), modifier = Modifier.padding(start = 8.dp))
                    }
                    Text(
                        stringResource(R.string.delete), color = PassadaTheme.colors.coralText,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button) { ShoeStore.delete(context, shoe.id); onDismiss() }.padding(vertical = 8.dp),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isNotBlank()) {
                    ShoeStore.save(
                        context,
                        Shoe(
                            id = shoe?.id ?: System.currentTimeMillis(),
                            name = name.trim(),
                            limitKm = limit.toIntOrNull()?.takeIf { it > 0 } ?: 700,
                            startKm = start.toDoubleOrNull() ?: 0.0,
                            defaultFor = if (retired) emptySet() else defaults,
                            createdAt = shoe?.createdAt ?: System.currentTimeMillis(),
                            retired = retired,
                        ),
                    )
                }
                onDismiss()
            }) { Text(stringResource(R.string.okay)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Linha no detalhe da atividade: qual tênis foi usado, com troca por toque. */
@Composable
fun WorkoutShoeRow(workout: Workout) {
    if (workout.workoutTypeId !in ShoeStore.FOOT_TYPES) return
    val context = LocalContext.current
    val pc = PassadaTheme.colors
    val version by ShoeStore.flow(context).collectAsStateWithLifecycle()
    val shoes = remember(version) { ShoeStore.shoes(context).filter { !it.retired } }
    if (shoes.isEmpty()) return
    val current = remember(version, workout.id) { ShoeStore.shoeFor(context, workout) }
    var picking by remember { mutableStateOf(false) }
    if (picking) {
        AlertDialog(
            onDismissRequest = { picking = false },
            title = { Text(stringResource(R.string.shoes)) },
            text = {
                Column {
                    (shoes.map { it.id to it.name } + (0L to stringResource(R.string.shoes_none))).forEach { (id, n) ->
                        Text(
                            n, style = MaterialTheme.typography.bodyLarge,
                            color = if ((current?.id ?: 0L) == id) pc.coralText else pc.ink,
                            modifier = Modifier.fillMaxWidth().clickable { ShoeStore.assign(context, workout.id, id); picking = false }.padding(vertical = 12.dp),
                        )
                    }
                }
            },
            confirmButton = {},
        )
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(pc.s1).border(1.dp, pc.line, RoundedCornerShape(14.dp))
            .clickable(role = Role.Button) { picking = true }.padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(painterResource(R.drawable.ph_sneaker_duo), null, tint = pc.limeText, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f)) {
            PassadaLabel(stringResource(R.string.shoes))
            Text(current?.name ?: stringResource(R.string.shoes_none), style = MaterialTheme.typography.bodyLarge, color = pc.ink)
        }
        Icon(painterResource(R.drawable.ph_caret_right), null, tint = pc.faint, modifier = Modifier.size(16.dp))
    }
}
