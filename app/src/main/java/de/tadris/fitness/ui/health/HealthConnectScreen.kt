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
package de.tadris.fitness.ui.health

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import de.tadris.fitness.R
import de.tadris.fitness.health.HealthSync
import de.tadris.fitness.ui.components.PassadaCard
import de.tadris.fitness.ui.components.PassadaTag
import de.tadris.fitness.ui.dashboard.BigActionButton
import de.tadris.fitness.ui.dashboard.PassadaTopBar
import de.tadris.fitness.ui.passada.PassadaSwitch
import de.tadris.fitness.ui.theme.PassadaTheme
import de.tadris.fitness.ui.theme.PassadaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Health Connect: liga o envio de atividades e passos para a central de saúde do Android. */
@Composable
fun HealthConnectScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val pc = PassadaTheme.colors
    val scope = rememberCoroutineScope()
    val available = remember { HealthSync.isAvailable(context) }
    val needsInstall = remember { HealthSync.needsInstall(context) }
    var granted by remember { mutableStateOf(false) }
    var enabled by remember { mutableStateOf(HealthSync.isEnabled(context)) }
    var syncing by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }

    LaunchedEffect(refresh) { if (available) granted = HealthSync.hasPermissions(context) }

    fun syncNow() {
        syncing = true
        scope.launch {
            val n = withContext(Dispatchers.IO) { HealthSync.sync(context) }
            syncing = false
            Toast.makeText(context, context.getString(R.string.hc_synced, n), Toast.LENGTH_SHORT).show()
        }
    }

    val permissions = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) { result ->
        granted = result.containsAll(HealthSync.PERMISSIONS)
        if (granted) {
            enabled = true
            HealthSync.setEnabled(context, true)
            syncNow()
        }
        refresh++
    }

    Scaffold(containerColor = pc.bg, topBar = { PassadaTopBar(stringResource(R.string.hc_title), onBack = onBack) }) { padding ->
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.hc_intro), style = MaterialTheme.typography.bodyMedium, color = pc.muted)
            PassadaCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(painterResource(R.drawable.ph_heartbeat), null, tint = pc.coralText, modifier = Modifier.size(26.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.hc_title).uppercase(), style = PassadaType.title2, color = pc.ink)
                        Text(
                            stringResource(
                                when {
                                    !available && needsInstall -> R.string.hc_status_install
                                    !available -> R.string.hc_status_unavailable
                                    granted -> R.string.hc_status_connected
                                    else -> R.string.hc_status_not_connected
                                }
                            ),
                            style = MaterialTheme.typography.bodySmall, color = pc.muted,
                        )
                    }
                    if (available && granted) PassadaTag(stringResource(R.string.onb_allowed))
                }
            }
            when {
                !available && needsInstall -> BigActionButton(stringResource(R.string.hc_install).uppercase(), null, {
                    val uri = Uri.parse("market://details?id=com.google.android.apps.healthdata&url=healthconnect%3A%2F%2Fonboarding")
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri).setPackage("com.android.vending")) }
                })
                !available -> Unit
                !granted -> BigActionButton(stringResource(R.string.hc_connect).uppercase(), null, { permissions.launch(HealthSync.PERMISSIONS) })
                else -> {
                    PassadaCard(Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(R.string.hc_auto), style = MaterialTheme.typography.titleSmall, color = pc.ink)
                                Text(stringResource(R.string.hc_auto_text), style = MaterialTheme.typography.bodySmall, color = pc.muted)
                            }
                            PassadaSwitch(enabled) { enabled = it; HealthSync.setEnabled(context, it) }
                        }
                    }
                    BigActionButton(stringResource(if (syncing) R.string.hc_syncing else R.string.hc_sync_now).uppercase(), null, { if (!syncing) syncNow() })
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.hc_what), style = MaterialTheme.typography.bodySmall, color = pc.muted)
        }
    }
}
