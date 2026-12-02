package de.tadris.fitness.ui.passada

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.tadris.fitness.R
import de.tadris.fitness.ui.components.PassadaCard
import de.tadris.fitness.ui.dashboard.BigActionButton
import de.tadris.fitness.ui.theme.Brand
import de.tadris.fitness.ui.theme.PassadaTheme
import de.tadris.fitness.update.AppUpdater
import kotlinx.coroutines.launch
import java.io.File

private sealed class UpdateUi {
    object Idle : UpdateUi()
    object Checking : UpdateUi()
    object Latest : UpdateUi()
    object Error : UpdateUi()
    data class Available(val release: AppUpdater.Release) : UpdateUi()
    data class Downloading(val progress: Float) : UpdateUi()
    data class Ready(val file: File) : UpdateUi()
}

/** Atualizações pelo GitHub, no Sobre: opção automática (ligada por padrão) e busca manual. */
@Composable
fun UpdateCard() {
    if (!AppUpdater.available) return
    val context = LocalContext.current
    val pc = PassadaTheme.colors
    val scope = rememberCoroutineScope()
    var auto by remember { mutableStateOf(AppUpdater.isAuto(context)) }
    var ui by remember { mutableStateOf<UpdateUi>(UpdateUi.Idle) }

    fun install(file: File, ask: () -> Unit) {
        when (AppUpdater.install(context, file, fromUser = true)) {
            AppUpdater.InstallResult.Started -> ui = UpdateUi.Idle
            AppUpdater.InstallResult.NeedsPermission -> { ui = UpdateUi.Ready(file); ask() }
            is AppUpdater.InstallResult.Failed -> ui = UpdateUi.Error
        }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        (ui as? UpdateUi.Ready)?.let { r -> if (context.packageManager.canRequestPackageInstalls()) install(r.file) {} }
    }
    fun askPermission() {
        permission.launch(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")))
    }

    fun check() {
        ui = UpdateUi.Checking
        scope.launch {
            ui = runCatching { AppUpdater.latest() }.fold(
                onSuccess = { r -> if (r != null && AppUpdater.isNewer(r.version)) UpdateUi.Available(r) else UpdateUi.Latest },
                onFailure = { UpdateUi.Error },
            )
        }
    }

    fun download(release: AppUpdater.Release) {
        ui = UpdateUi.Downloading(0f)
        scope.launch {
            runCatching { AppUpdater.download(context, release) { p -> ui = UpdateUi.Downloading(p) } }
                .onSuccess { install(it, ::askPermission) }
                .onFailure { ui = UpdateUi.Error }
        }
    }

    SettingsGroupP(stringResource(R.string.update_section)) {
        SettingsRowP(R.drawable.ph_download_duo, pc.time, stringResource(R.string.update_auto), trailing = {
            PassadaSwitch(auto) { auto = it; AppUpdater.setAuto(context, it) }
        }) { auto = !auto; AppUpdater.setAuto(context, auto) }
        Text(
            stringResource(R.string.update_auto_hint),
            style = MaterialTheme.typography.bodySmall, color = pc.muted,
            modifier = Modifier.padding(start = 58.dp, end = 14.dp, bottom = 10.dp),
        )
        val status = when (val s = ui) {
            UpdateUi.Checking -> stringResource(R.string.update_checking)
            UpdateUi.Latest -> stringResource(R.string.update_latest)
            UpdateUi.Error -> stringResource(R.string.update_error)
            is UpdateUi.Available -> stringResource(R.string.update_available_title, s.release.version)
            is UpdateUi.Downloading -> stringResource(R.string.update_downloading, (s.progress * 100).toInt())
            else -> null
        }
        SettingsRowP(R.drawable.ph_arrow_up_right, pc.limeText, stringResource(R.string.update_check), status, last = ui !is UpdateUi.Available && ui !is UpdateUi.Downloading && ui !is UpdateUi.Ready) {
            if (ui !is UpdateUi.Checking && ui !is UpdateUi.Downloading) check()
        }
        when (val s = ui) {
            is UpdateUi.Available -> Column(Modifier.padding(14.dp)) {
                BigActionButton(stringResource(R.string.update_install, s.release.version), painterResource(R.drawable.ph_download_duo), { download(s.release) }, Modifier.fillMaxWidth())
            }
            is UpdateUi.Downloading -> LinearProgressIndicator(
                progress = { s.progress }, color = Brand.Coral, trackColor = pc.line,
                modifier = Modifier.fillMaxWidth().padding(14.dp),
            )
            is UpdateUi.Ready -> Column(Modifier.padding(14.dp)) {
                BigActionButton(stringResource(R.string.update_needs_permission), null, { askPermission() }, Modifier.fillMaxWidth())
            }
            else -> Unit
        }
    }
}
