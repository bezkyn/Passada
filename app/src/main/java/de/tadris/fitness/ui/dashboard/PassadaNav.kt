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

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import de.tadris.fitness.R
import de.tadris.fitness.data.WorkoutType
import de.tadris.fitness.ui.components.IconTile
import de.tadris.fitness.ui.components.SkewShape
import de.tadris.fitness.ui.theme.Brand
import de.tadris.fitness.ui.theme.PassadaTheme
import de.tadris.fitness.ui.theme.PassadaType
import de.tadris.fitness.util.Icon as WorkoutIcon

/** Destinos da barra inferior. */
enum class PassadaTab { HOME, STATS, STEPS, PROFILE }

/**
 * Barra inferior do Passada: 4 destinos e o botão central de nova atividade
 * (paralelogramo coral inclinado).
 */
@Composable
fun PassadaBottomBar(
    selected: PassadaTab,
    onSelect: (PassadaTab) -> Unit,
    onNewActivity: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 0.dp,
    ) {
        Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().height(72.dp).padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NavItem(painterResource(R.drawable.ic_home), stringResource(R.string.nav_home), selected == PassadaTab.HOME) { onSelect(PassadaTab.HOME) }
                NavItem(painterResource(R.drawable.ic_bar_chart), stringResource(R.string.nav_stats), selected == PassadaTab.STATS) { onSelect(PassadaTab.STATS) }
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    val label = stringResource(R.string.new_activity)
                    Box(
                        modifier = Modifier
                            .size(width = 60.dp, height = 46.dp)
                            .clip(SkewShape(10f, 10.dp))
                            .background(Brand.Coral)
                            .semantics { contentDescription = label }
                            .clickable(role = Role.Button, onClick = onNewActivity),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(painterResource(R.drawable.ph_plus), contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                    }
                }
                NavItem(painterResource(R.drawable.ic_steps), stringResource(R.string.nav_steps), selected == PassadaTab.STEPS) { onSelect(PassadaTab.STEPS) }
                NavItem(painterResource(R.drawable.ic_person), stringResource(R.string.nav_profile), selected == PassadaTab.PROFILE) { onSelect(PassadaTab.PROFILE) }
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.NavItem(
    painter: Painter,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val color = if (selected) PassadaTheme.colors.coralText else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Box(
            modifier = Modifier
                .size(width = 52.dp, height = 28.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (selected) PassadaTheme.colors.coral.copy(alpha = 0.16f) else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painter, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
        }
        Text(label, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1)
    }
}

/** Folha "Nova atividade": gravar (último tipo em destaque), adicionar manualmente ou importar GPX. */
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
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        Column(modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.new_activity).uppercase(), style = PassadaType.title1, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(2.dp))
            if (lastWorkoutType != null) {
                BigActionButton(
                    text = stringResource(R.string.new_activity_record_type, lastWorkoutType.title),
                    icon = painterResource(WorkoutIcon.getIcon(lastWorkoutType.icon)),
                    onClick = { onRecordLast(lastWorkoutType) },
                )
                SheetRow(painterResource(R.drawable.ic_record_24dp), PassadaTheme.colors.coralText, stringResource(R.string.new_activity_record_other), stringResource(R.string.new_activity_record_other_sub), onRecord)
            } else {
                BigActionButton(stringResource(R.string.recordWorkout), painterResource(R.drawable.ic_record_24dp), onRecord)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            SheetRow(painterResource(R.drawable.ic_edit), PassadaTheme.colors.speed, stringResource(R.string.enterWorkout), stringResource(R.string.new_activity_manual_sub), onEnterWorkout)
            SheetRow(painterResource(R.drawable.ic_storage), PassadaTheme.colors.time, stringResource(R.string.importWorkout), stringResource(R.string.new_activity_import_sub), onImport)
        }
    }
}

/** Botão principal coral, texto condensado em caixa alta. */
@Composable
fun BigActionButton(text: String, icon: Painter?, onClick: () -> Unit, modifier: Modifier = Modifier, container: Color = Brand.Coral, content: Color = Color.White) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(container)
            .clickable(role = Role.Button, onClick = onClick),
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
private fun SheetRow(icon: Painter, tint: Color, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconTile(icon, tint, size = 42.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(painterResource(R.drawable.ic_arrow_right), contentDescription = null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(16.dp))
    }
}
