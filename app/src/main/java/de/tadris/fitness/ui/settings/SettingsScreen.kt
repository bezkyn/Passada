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

package de.tadris.fitness.ui.settings

import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.clickable
import de.tadris.fitness.ui.theme.PhIcons

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import de.tadris.fitness.ui.components.StrideTopAppBar as TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import de.tadris.fitness.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onNavigateToProfile: () -> Unit = {},
    onNavigateToInterfaceSettings: () -> Unit = {},
    onNavigateToRecordingSettings: () -> Unit = {},
    onNavigateToStepTracking: () -> Unit = {},
    onNavigateToBackupSettings: () -> Unit = {},
    onNavigateToWorkoutTypes: () -> Unit = {},
    onNavigateToDebugSettings: () -> Unit = {},
    onNavigateToAbout: () -> Unit = {},
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings).uppercase()) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = PhIcons.ArrowBack,
                            contentDescription = null,
                        )
                    }
                },
            )
        },
    ) { padding ->
        val pc = de.tadris.fitness.ui.theme.PassadaTheme.colors
        LazyColumn(
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                top = padding.calculateTopPadding() + 4.dp,
                bottom = padding.calculateBottomPadding() + 24.dp,
                start = 16.dp, end = 16.dp,
            ),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
        ) {
            item { SettingsGroupLabel(stringResource(R.string.settings_group_you)) }
            item {
                SettingsGroup {
                    SettingsRow(R.drawable.ic_person, pc.coralText, stringResource(R.string.preferencesProfileTitle), stringResource(R.string.preferencesProfileSummary), onNavigateToProfile)
                    SettingsRow(R.drawable.ic_palette, pc.speed, stringResource(R.string.preferencesUserInterfaceTitle), stringResource(R.string.preferencesUserInterfaceSummary), onNavigateToInterfaceSettings, last = true)
                }
            }
            item { SettingsGroupLabel(stringResource(R.string.settings_group_recording)) }
            item {
                SettingsGroup {
                    SettingsRow(R.drawable.ic_record_24dp, pc.coralText, stringResource(R.string.preferencesRecordingTitle), stringResource(R.string.preferencesRecordingSummary), onNavigateToRecordingSettings)
                    SettingsRow(R.drawable.ic_steps, pc.limeText, stringResource(R.string.stepTrackingTitle), stringResource(R.string.stepTrackingDescription), onNavigateToStepTracking)
                    SettingsRow(R.drawable.ic_walk, pc.altitude, stringResource(R.string.customWorkoutTypesTitle), null, onNavigateToWorkoutTypes, last = true)
                }
            }
            item { SettingsGroupLabel(stringResource(R.string.settings_group_data)) }
            item {
                SettingsGroup {
                    SettingsRow(R.drawable.ic_database, pc.time, stringResource(R.string.preferencesBackupTitle), stringResource(R.string.preferencesBackupSummary), onNavigateToBackupSettings)
                    SettingsRow(R.drawable.ic_info, pc.muted, stringResource(R.string.aboutTitle), null, onNavigateToAbout)
                    SettingsRow(R.drawable.ic_bug_report, pc.energy, stringResource(R.string.preferencesDebugTitle), null, onNavigateToDebugSettings, last = true)
                }
            }
        }
    }
}


@Composable
private fun SettingsGroupLabel(text: String) {
    de.tadris.fitness.ui.components.PassadaLabel(text, modifier = Modifier.padding(start = 6.dp, top = 10.dp))
}

@Composable
private fun SettingsGroup(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    de.tadris.fitness.ui.components.PassadaCard(modifier = Modifier.fillMaxWidth(), contentPadding = 0.dp, content = content)
}

/** Linha de ajuste: ícone em bloco colorido, título, resumo e seta. */
@Composable
private fun SettingsRow(
    icon: Int,
    tint: androidx.compose.ui.graphics.Color,
    title: String,
    supporting: String?,
    onClick: () -> Unit,
    last: Boolean = false,
) {
    androidx.compose.foundation.layout.Column {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
        ) {
            de.tadris.fitness.ui.components.IconTile(painterResource(icon), tint, size = 36.dp)
            androidx.compose.foundation.layout.Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                if (supporting != null) {
                    Text(supporting, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                }
            }
            Icon(painterResource(R.drawable.ic_arrow_right), contentDescription = null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(16.dp))
        }
        if (!last) androidx.compose.material3.HorizontalDivider(modifier = Modifier.padding(start = 62.dp), color = MaterialTheme.colorScheme.outlineVariant)
    }
}
