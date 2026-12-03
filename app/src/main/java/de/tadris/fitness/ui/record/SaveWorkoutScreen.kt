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

package de.tadris.fitness.ui.record

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import de.tadris.fitness.ui.theme.glassBackdrop
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import de.tadris.fitness.Instance
import de.tadris.fitness.R
import de.tadris.fitness.data.Workout
import de.tadris.fitness.ui.components.MetricNumber
import de.tadris.fitness.ui.components.PassadaTag
import de.tadris.fitness.ui.dashboard.BigActionButton
import de.tadris.fitness.ui.passada.RouteThumbnail
import de.tadris.fitness.ui.theme.Brand
import de.tadris.fitness.ui.theme.PassadaTheme
import de.tadris.fitness.ui.theme.PassadaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Concluir e salvar (proposta, página 29): comemoração, mapa, 3 números, nome, tipo e comentário.
 * O nome e o comentário vão para o campo de comentário da atividade (nome na 1ª linha).
 */
@Composable
fun SaveWorkoutScreen(onSave: (String) -> Unit, onDiscard: () -> Unit) {
    val context = LocalContext.current
    val pc = PassadaTheme.colors
    val instance = Instance.getInstance(context)
    val workout by produceState<Workout?>(null) {
        repeat(30) { // a atividade é salva pelo serviço logo após parar
            val w = withContext(Dispatchers.IO) { instance.db.workoutDao().getLastWorkout() }
            if (w != null && System.currentTimeMillis() - w.end < 10 * 60 * 1000) { value = w; return@produceState }
            delay(200)
        }
    }
    var name by rememberSaveable { mutableStateOf("") }
    var comment by rememberSaveable { mutableStateOf("") }
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    val units = instance.distanceUnitUtils
    val type = workout?.getWorkoutType(context)

    BackHandler { onSave(listOf(name.trim(), comment.trim()).filter { it.isNotEmpty() }.joinToString("\n")) }

    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text(stringResource(R.string.deleteWorkout)) },
            text = { Text(stringResource(R.string.deleteWorkoutMessage)) },
            confirmButton = { TextButton(onClick = { confirmDiscard = false; onDiscard() }) { Text(stringResource(R.string.delete)) } },
            dismissButton = { TextButton(onClick = { confirmDiscard = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    // Esta tela fica por cima da gravação: no Vidro (fundo transparente) precisa de fundo opaco próprio
    val screenBg = if (pc.glass) Modifier.glassBackdrop() else Modifier.background(pc.bg)
    Column(
        Modifier.fillMaxSize().then(screenBg)
            // não deixa toques passarem para os botões da gravação por baixo
            .pointerInput(Unit) { detectTapGestures { } }
            .statusBarsPadding().navigationBarsPadding()
    ) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            PassadaTag(stringResource(R.string.completed), icon = painterResource(R.drawable.ph_check_fat))
            Text(
                stringResource(R.string.completed_title, (type?.title ?: "").lowercase()).uppercase(),
                style = PassadaType.title1, color = pc.ink,
            )
            workout?.let { w ->
                if (w.distance > 0) RouteThumbnail(workoutId = w.id, height = 130.dp, cornerRadius = 16.dp)
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    SummaryStat(if (w.distance > 0) units.getDistance(w.distance.toInt()) else "—", stringResource(R.string.workoutDistance).lowercase(), Modifier.weight(1f))
                    SummaryStat(units.getHourMinuteSecondTime(w.activeDuration).removePrefix("0:"), stringResource(R.string.time).lowercase(), Modifier.weight(1f))
                    SummaryStat(if (w.distance > 0) units.getPace(w.averagePaceActive).substringBefore(' ') else "—", stringResource(R.string.pace_per_km), Modifier.weight(1f))
                }
                de.tadris.fitness.ui.motivation.WorkoutHighlights(w.id)
            }
            Field(stringResource(R.string.field_name), name, stringResource(R.string.field_name_hint, type?.title ?: ""), R.drawable.ph_pencil) { name = it }
            Field(stringResource(R.string.field_type), type?.title ?: "", null, R.drawable.ph_walk, readOnly = true) {}
            Field(stringResource(R.string.comment), comment, stringResource(R.string.field_comment_hint), R.drawable.ph_chat) { comment = it }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                stringResource(R.string.discard),
                style = MaterialTheme.typography.titleSmall, color = pc.coralText,
                modifier = Modifier.width(110.dp).height(54.dp).clip(RoundedCornerShape(14.dp)).background(pc.s1)
                    .border(1.dp, pc.line, RoundedCornerShape(14.dp)).clickable(role = Role.Button) { confirmDiscard = true }
                    .padding(top = 16.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            BigActionButton(
                stringResource(R.string.save), painterResource(R.drawable.ph_floppy_fill),
                { onSave(listOf(name.trim(), comment.trim()).filter { it.isNotEmpty() }.joinToString("\n")) },
                Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SummaryStat(value: String, label: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        MetricNumber(value, style = PassadaType.numberL)
        Text(label, style = MaterialTheme.typography.labelSmall, color = PassadaTheme.colors.muted)
    }
}

@Composable
private fun Field(label: String, value: String, hint: String?, icon: Int, readOnly: Boolean = false, onChange: (String) -> Unit) {
    val pc = PassadaTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = pc.muted)
        Row(
            Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(12.dp)).background(pc.s1).border(1.dp, pc.line, RoundedCornerShape(12.dp)).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(painterResource(icon), null, tint = pc.muted, modifier = Modifier.size(18.dp))
            BasicTextField(
                value = value, onValueChange = onChange, readOnly = readOnly, singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = pc.ink),
                cursorBrush = SolidColor(Brand.Coral),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    if (value.isEmpty() && hint != null) Text(hint, style = MaterialTheme.typography.bodyLarge, color = pc.faint)
                    inner()
                },
            )
        }
    }
}
