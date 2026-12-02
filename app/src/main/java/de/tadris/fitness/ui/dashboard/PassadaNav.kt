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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import de.tadris.fitness.R
import de.tadris.fitness.data.WorkoutType
import de.tadris.fitness.data.WorkoutTypeManager
import de.tadris.fitness.ui.components.IconTile
import de.tadris.fitness.ui.components.SkewShape
import de.tadris.fitness.ui.theme.Brand
import de.tadris.fitness.ui.theme.PassadaTheme
import de.tadris.fitness.ui.theme.PassadaType
import de.tadris.fitness.util.Icon as WorkoutIcon

/** Destinos fixos da barra inferior (proposta, página 19). */
enum class PassadaTab { HOME, STATS, HISTORY, PROFILE }

/** Barra inferior: Início, Estatísticas, + (paralelogramo coral), Histórico, Perfil. */
@Composable
fun PassadaBottomBar(
    selected: PassadaTab?,
    onSelect: (PassadaTab) -> Unit,
    onNewActivity: () -> Unit,
) {
    val glass = PassadaTheme.colors.glass
    // Vidro: barra flutuante em pílula translúcida; demais temas: barra cheia
    val outer = if (glass) Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 14.dp).padding(bottom = 10.dp) else Modifier
    Surface(
        modifier = outer,
        color = if (glass) Color(0xB31A1F29) else PassadaTheme.colors.s1,
        shape = if (glass) androidx.compose.foundation.shape.RoundedCornerShape(34.dp) else androidx.compose.ui.graphics.RectangleShape,
        border = if (glass) androidx.compose.foundation.BorderStroke(1.dp, PassadaTheme.colors.line) else null,
    ) {
        Column {
            if (!glass) HorizontalDivider(color = PassadaTheme.colors.line)
            Row(
                modifier = Modifier.fillMaxWidth().then(if (glass) Modifier else Modifier.navigationBarsPadding()).height(if (glass) 68.dp else 76.dp).padding(horizontal = 6.dp).padding(bottom = if (glass) 0.dp else 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NavItem(R.drawable.ic_home, R.drawable.ph_house_fill, stringResource(R.string.nav_home), selected == PassadaTab.HOME) { onSelect(PassadaTab.HOME) }
                NavItem(R.drawable.ic_bar_chart, R.drawable.ph_chart_bar_fill, stringResource(R.string.nav_stats), selected == PassadaTab.STATS) { onSelect(PassadaTab.STATS) }
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    val label = stringResource(R.string.new_activity)
                    Box(
                        modifier = Modifier
                            .size(width = 58.dp, height = 46.dp)
                            .shadow(10.dp, SkewShape(10f), ambientColor = Brand.Coral, spotColor = Brand.Coral)
                            .clip(SkewShape(10f))
                            .background(Brand.Coral)
                            .semantics { contentDescription = label }
                            .clickable(role = Role.Button, onClick = onNewActivity),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(painterResource(R.drawable.ph_plus_bold), contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                    }
                }
                NavItem(R.drawable.ic_history, R.drawable.ph_history_fill, stringResource(R.string.nav_history), selected == PassadaTab.HISTORY) { onSelect(PassadaTab.HISTORY) }
                ProfileNavItem(stringResource(R.string.nav_profile), selected == PassadaTab.PROFILE) { onSelect(PassadaTab.PROFILE) }
            }
        }
    }
}

@Composable
private fun RowScope.NavItem(icon: Int, iconSelected: Int, label: String, selected: Boolean, onClick: () -> Unit) {
    val color = if (selected) PassadaTheme.colors.coralText else PassadaTheme.colors.muted
    Column(
        modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).clickable(role = Role.Tab, onClick = onClick).padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(painterResource(if (selected) iconSelected else icon), contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1)
    }
}

/** Aba Perfil: mostra a foto de perfil, se houver; senão, o ícone de pessoa. */
@Composable
private fun RowScope.ProfileNavItem(label: String, selected: Boolean, onClick: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val version by de.tadris.fitness.ui.onboarding.ProfilePhoto.version.collectAsState()
    val hasPhoto = androidx.compose.runtime.remember(version) { de.tadris.fitness.ui.onboarding.ProfilePhoto.exists(context) }
    if (!hasPhoto) {
        NavItem(R.drawable.ic_person, R.drawable.ph_user_fill, label, selected, onClick)
        return
    }
    val color = if (selected) PassadaTheme.colors.coralText else PassadaTheme.colors.muted
    Column(
        modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).clickable(role = Role.Tab, onClick = onClick).padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Box(
            Modifier.size(24.dp).clip(androidx.compose.foundation.shape.CircleShape)
                .border(if (selected) 2.dp else 0.dp, if (selected) PassadaTheme.colors.coral else Color.Transparent, androidx.compose.foundation.shape.CircleShape)
        ) {
            de.tadris.fitness.ui.onboarding.ProfileAvatar(24.dp, androidx.compose.foundation.shape.CircleShape)
        }
        Text(label, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1)
    }
}

/** Botão de ícone quadrado com borda (topo das telas, proposta). */
@Composable
fun SquareIconButton(painter: Painter, contentDescription: String?, onClick: () -> Unit, modifier: Modifier = Modifier, size: androidx.compose.ui.unit.Dp = 40.dp) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(PassadaTheme.colors.s1)
            .border(BorderStroke(1.dp, PassadaTheme.colors.line), RoundedCornerShape(12.dp))
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription }
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painter, contentDescription = null, tint = PassadaTheme.colors.ink, modifier = Modifier.size(20.dp))
    }
}

/**
 * Folha "Nova atividade" (proposta, página 25): grade de tipos (os 4 principais primeiro,
 * os demais ao rolar), botão "Gravar <tipo>", adicionar manualmente e importar GPX.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewActivitySheet(
    lastWorkoutType: WorkoutType?,
    onDismiss: () -> Unit,
    onRecord: () -> Unit,
    onRecordLast: (WorkoutType) -> Unit,
    onEnterWorkout: () -> Unit,
    onImport: () -> Unit,
) {
    val context = LocalContext.current
    val pc = PassadaTheme.colors
    val main = listOf(
        WorkoutTypeManager.WORKOUT_TYPE_ID_WALKING, WorkoutTypeManager.WORKOUT_TYPE_ID_RUNNING,
        WorkoutTypeManager.WORKOUT_TYPE_ID_CYCLING, WorkoutTypeManager.WORKOUT_TYPE_ID_HIKING,
    )
    val types = remember {
        val all = WorkoutTypeManager.getInstance().getAllTypesSorted(context)
        all.filter { it.id in main }.sortedBy { main.indexOf(it.id) } + all.filter { it.id !in main }
    }
    val shortNames = mapOf(
        WorkoutTypeManager.WORKOUT_TYPE_ID_CYCLING to stringResource(R.string.type_short_cycling),
        WorkoutTypeManager.WORKOUT_TYPE_ID_HIKING to stringResource(R.string.type_short_hiking),
    )
    val accent = mapOf(
        WorkoutTypeManager.WORKOUT_TYPE_ID_WALKING to pc.limeText, WorkoutTypeManager.WORKOUT_TYPE_ID_RUNNING to pc.coralText,
        WorkoutTypeManager.WORKOUT_TYPE_ID_CYCLING to pc.time, WorkoutTypeManager.WORKOUT_TYPE_ID_HIKING to pc.altitude,
    )
    var selectedId by rememberSaveable { mutableStateOf(lastWorkoutType?.id ?: WorkoutTypeManager.WORKOUT_TYPE_ID_WALKING) }
    val selected = types.firstOrNull { it.id == selectedId } ?: types.firstOrNull()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = pc.sheet,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
    ) {
        Column(modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 26.dp)) {
            Text(stringResource(R.string.new_activity).uppercase(), style = PassadaType.title1.copy(fontSize = PassadaType.title2.fontSize * 1.2f), color = pc.ink)
            Spacer(Modifier.height(14.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(types, key = { it.id }) { t ->
                    val on = t.id == selected?.id
                    Column(
                        modifier = Modifier
                            .width(76.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (on) pc.coral.copy(alpha = 0.16f) else pc.s2)
                            .border(1.dp, if (on) pc.coral else Color.Transparent, RoundedCornerShape(14.dp))
                            .clickable { selectedId = t.id }
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(painterResource(WorkoutIcon.getIcon(t.icon)), contentDescription = null, tint = accent[t.id] ?: Color(t.color), modifier = Modifier.size(26.dp))
                        Text(shortNames[t.id] ?: t.title, style = MaterialTheme.typography.labelMedium, color = pc.ink, maxLines = 1)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            BigActionButton(
                text = stringResource(R.string.new_activity_record_type, selected?.title ?: ""),
                icon = painterResource(R.drawable.ic_record_24dp),
                onClick = { if (selected != null) onRecordLast(selected) else onRecord() },
            )
            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = pc.line)
            Spacer(Modifier.height(6.dp))
            SheetRow(painterResource(R.drawable.ph_manual_duo), pc.speed, stringResource(R.string.enterWorkout), stringResource(R.string.new_activity_manual_sub), onEnterWorkout)
            SheetRow(painterResource(R.drawable.ph_upload_duo), pc.time, stringResource(R.string.importWorkout), stringResource(R.string.new_activity_import_sub), onImport)
        }
    }
}

/** Botão principal coral, texto condensado em caixa alta. */
@Composable
fun BigActionButton(text: String, icon: Painter?, onClick: () -> Unit, modifier: Modifier = Modifier, container: Color = Brand.Coral, content: Color = Color.White) {
    Row(
        modifier = modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(14.dp)).background(container).clickable(role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text.uppercase(), style = PassadaType.title2, color = content, maxLines = 1)
    }
}

@Composable
fun SheetRow(icon: Painter, tint: Color, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconTile(icon, tint, size = 42.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = PassadaTheme.colors.ink)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = PassadaTheme.colors.muted)
        }
        Icon(painterResource(R.drawable.ph_caret_right), contentDescription = null, tint = PassadaTheme.colors.faint, modifier = Modifier.size(16.dp))
    }
}

/** Barra de topo da proposta: título condensado em caixa alta e ações quadradas à direita. */
@Composable
fun PassadaTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(PassadaTheme.colors.bg)
            .androidx_statusBars()
            .padding(start = if (onBack != null) 14.dp else 18.dp, end = 16.dp, top = 14.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (onBack != null) {
            SquareIconButton(painterResource(R.drawable.ph_caret_left), stringResource(R.string.actionBack), onBack)
        }
        Text(
            text = title.uppercase(),
            style = if (onBack != null) PassadaType.title2.copy(fontSize = PassadaType.title2.fontSize * 1.2f) else PassadaType.title1,
            color = PassadaTheme.colors.ink,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), content = actions)
    }
}

private fun Modifier.androidx_statusBars(): Modifier = this.then(Modifier.statusBarsPadding())
