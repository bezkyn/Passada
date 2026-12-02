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

package de.tadris.fitness.ui.passada

import androidx.compose.foundation.layout.RowScope
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import de.tadris.fitness.BuildConfig
import de.tadris.fitness.Instance
import de.tadris.fitness.R
import de.tadris.fitness.ui.components.IconTile
import de.tadris.fitness.ui.components.PassadaCard
import de.tadris.fitness.ui.components.PassadaLabel
import de.tadris.fitness.ui.components.SkewShape
import de.tadris.fitness.ui.dashboard.PassadaBottomBar
import de.tadris.fitness.ui.dashboard.PassadaTab
import de.tadris.fitness.ui.dashboard.PassadaTopBar
import de.tadris.fitness.ui.theme.Brand
import de.tadris.fitness.ui.theme.PassadaTheme
import de.tadris.fitness.ui.theme.PassadaType
import de.tadris.fitness.ui.theme.ThemeSetting

/** Grupo com rótulo em caixa alta e cartão de linhas. */
@Composable
fun SettingsGroupP(label: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        PassadaLabel(label, Modifier.padding(start = 4.dp))
        PassadaCard(Modifier.fillMaxWidth(), contentPadding = 0.dp, content = content)
    }
}

/** Linha da proposta: ícone em bloco colorido, título, valor ou seta (ou interruptor). */
@Composable
fun SettingsRowP(
    icon: Int?,
    tint: Color,
    title: String,
    value: String? = null,
    last: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
    external: Boolean = false,
    onClick: () -> Unit,
) {
    val pc = PassadaTheme.colors
    Column {
        Row(
            Modifier.fillMaxWidth().height(54.dp).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (icon != null) IconTile(painterResource(icon), tint, size = 32.dp)
            Text(title, style = MaterialTheme.typography.bodyLarge, color = pc.ink, modifier = Modifier.weight(1f), maxLines = 1)
            when {
                trailing != null -> trailing()
                value != null -> Text(value, style = MaterialTheme.typography.bodyMedium, color = pc.muted, maxLines = 1)
                else -> Icon(painterResource(if (external) R.drawable.ph_out else R.drawable.ph_caret_right), null, tint = pc.faint, modifier = Modifier.size(16.dp))
            }
        }
        if (!last) HorizontalDivider(Modifier.padding(start = if (icon != null) 58.dp else 14.dp), color = pc.line)
    }
}

/** Perfil e ajustes (proposta, página 33). */
@Composable
fun PassadaProfileScreen(
    onTab: (PassadaTab) -> Unit,
    onNewActivity: () -> Unit,
    onProfile: () -> Unit,
    onRecording: () -> Unit,
    onMap: () -> Unit,
    onSteps: () -> Unit,
    onAppearance: () -> Unit,
    onWorkoutTypes: () -> Unit,
    onBackup: () -> Unit,
    onAbout: () -> Unit,
    onAchievements: () -> Unit = {},
    onYearReview: () -> Unit = {},
    onReminders: () -> Unit = {},
    onSetup: () -> Unit = {},
    onShoes: () -> Unit = {},
    onGuided: () -> Unit = {},
    onRoutes: () -> Unit = {},
    onHealth: () -> Unit = {},
) {
    val context = LocalContext.current
    val pc = PassadaTheme.colors
    val prefs = remember { Instance.getInstance(context).userPreferences }
    val units = stringArrayResource(R.array.pref_unit_systems)
    val unitValues = stringArrayResource(R.array.pref_unit_system_values)
    val unitName = units.getOrNull(unitValues.indexOf(prefs.distanceUnitSystemId)) ?: units.first()
    val m = prefs.measurements
    var systemColors by remember { mutableStateOf(prefs.useSystemColors) }

    Scaffold(
        containerColor = pc.bg,
        topBar = { PassadaTopBar(stringResource(R.string.nav_profile)) },
        bottomBar = { PassadaBottomBar(PassadaTab.PROFILE, onTab, onNewActivity) },
    ) { padding ->
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PassadaCard(Modifier.fillMaxWidth(), onClick = onProfile, contentPadding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    de.tadris.fitness.ui.onboarding.ProfileAvatar(48.dp, RoundedCornerShape(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(prefs.profileName.ifBlank { stringResource(R.string.your_profile) }, style = MaterialTheme.typography.titleMedium, color = pc.ink)
                        Text(stringResource(R.string.profile_summary, m.weight, (m.stepLength * 100).toInt(), unitName.lowercase()), style = MaterialTheme.typography.bodySmall, color = pc.muted, maxLines = 1)
                    }
                    Icon(painterResource(R.drawable.ph_caret_right), null, tint = pc.faint, modifier = Modifier.size(16.dp))
                }
            }
            SettingsGroupP(stringResource(R.string.group_motivation)) {
                SettingsRowP(R.drawable.ph_trophy_duo, pc.energy, stringResource(R.string.achievements), onClick = onAchievements)
                SettingsRowP(R.drawable.ph_medal_duo, pc.coralText, stringResource(R.string.year_review), onClick = onYearReview)
                SettingsRowP(R.drawable.ph_bell_ringing_duo, pc.time, stringResource(R.string.reminders), onClick = onReminders)
                SettingsRowP(R.drawable.ph_timer, pc.energy, stringResource(R.string.guided_title), onClick = onGuided)
                SettingsRowP(R.drawable.ph_path, pc.limeText, stringResource(R.string.routes_title), onClick = onRoutes)
                SettingsRowP(R.drawable.ph_user_bold, pc.coralText, stringResource(R.string.onb_redo), last = true, onClick = onSetup)
            }
            SettingsGroupP(stringResource(R.string.group_recording_map)) {
                SettingsRowP(R.drawable.ph_record_duo, pc.coralText, stringResource(R.string.preferencesRecordingTitle), onClick = onRecording)
                SettingsRowP(R.drawable.ph_steps_duo, pc.limeText, stringResource(R.string.stepTrackingTitle), onClick = onSteps)
                SettingsRowP(R.drawable.ph_map_duo, pc.altitude, stringResource(R.string.map_style), stringResource(R.string.map_style_default), onClick = onMap)
                SettingsRowP(R.drawable.ph_download_duo, pc.time, stringResource(R.string.offline_maps), last = true, onClick = onMap)
            }
            SettingsGroupP(stringResource(R.string.group_appearance)) {
                SettingsRowP(R.drawable.ph_theme_duo, pc.ink, stringResource(R.string.theme), themeName(prefs.themeSetting), onClick = onAppearance)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    SettingsRowP(R.drawable.ph_palette_duo, pc.speed, stringResource(R.string.pref_use_system_colors), last = true, trailing = {
                        PassadaSwitch(systemColors) {
                            systemColors = it; prefs.useSystemColors = it; (context as? Activity)?.recreate()
                        }
                    }) { systemColors = !systemColors; prefs.useSystemColors = systemColors; (context as? Activity)?.recreate() }
                }
            }
            SettingsGroupP(stringResource(R.string.group_data)) {
                SettingsRowP(R.drawable.ph_sneaker_duo, pc.limeText, stringResource(R.string.shoes), onClick = onShoes)
                SettingsRowP(R.drawable.ph_run_duo, pc.coralText, stringResource(R.string.customWorkoutTypesTitle), onClick = onWorkoutTypes)
                SettingsRowP(R.drawable.ph_heartbeat, pc.coralText, stringResource(R.string.hc_title), onClick = onHealth)
                SettingsRowP(R.drawable.ph_database_duo, pc.time, stringResource(R.string.preferencesBackupTitle), onClick = onBackup)
                SettingsRowP(R.drawable.ph_info_duo, pc.muted, stringResource(R.string.about_passada), "v${BuildConfig.VERSION_NAME}", last = true, onClick = onAbout)
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
fun themeName(setting: String): String = stringResource(
    when (setting) {
        ThemeSetting.LIGHT -> R.string.light_theme
        ThemeSetting.OLED -> R.string.oled_short
        ThemeSetting.GLASS -> R.string.glass_theme
        ThemeSetting.SYSTEM -> R.string.system_theme
        else -> R.string.dark_theme
    }
)

@Composable
fun PassadaSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    Switch(
        checked = checked, onCheckedChange = onChange,
        colors = SwitchDefaults.colors(
            checkedTrackColor = Brand.Coral, checkedThumbColor = Color.White, checkedBorderColor = Brand.Coral,
            uncheckedTrackColor = PassadaTheme.colors.s2, uncheckedThumbColor = Color.White, uncheckedBorderColor = PassadaTheme.colors.s2,
        ),
    )
}

/** Aparência e unidades (proposta, página 34): prévias de tema e dados do corpo. */
@Composable
fun AppearanceScreen(onBack: () -> Unit, onProfile: () -> Unit, onInterface: () -> Unit) {
    val context = LocalContext.current
    val pc = PassadaTheme.colors
    val prefs = remember { Instance.getInstance(context).userPreferences }
    var theme by remember { mutableStateOf(prefs.themeSetting) }
    val units = stringArrayResource(R.array.pref_unit_systems)
    val unitValues = stringArrayResource(R.array.pref_unit_system_values)
    val m = prefs.measurements
    fun apply(v: String) {
        theme = v; prefs.themeSetting = v
        de.tadris.fitness.util.FitoTrackThemes(context).updateDarkModeSetting()
        (context as? Activity)?.recreate()
    }

    Scaffold(containerColor = pc.bg, topBar = { PassadaTopBar(stringResource(R.string.appearance_units), onBack = onBack) }) { padding ->
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            PassadaLabel(stringResource(R.string.theme), Modifier.padding(start = 4.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemePreview(stringResource(R.string.glass_theme), Color(0xFF0E1116), Color(0x24FFFFFF), Color(0xFFF4F6F8), theme == ThemeSetting.GLASS, glass = true) { apply(ThemeSetting.GLASS) }
                ThemePreview(stringResource(R.string.dark_theme), Color(0xFF0E1116), Color(0xFF191D24), Color(0xFFF4F6F8), theme == ThemeSetting.DARK) { apply(ThemeSetting.DARK) }
                ThemePreview(stringResource(R.string.light_theme), Color(0xFFF4F6F8), Color.White, Color(0xFF0E1116), theme == ThemeSetting.LIGHT) { apply(ThemeSetting.LIGHT) }
                ThemePreview(stringResource(R.string.oled_short), Color.Black, Color(0xFF111318), Color(0xFFF4F6F8), theme == ThemeSetting.OLED) { apply(ThemeSetting.OLED) }
            }
            PassadaCard(Modifier.fillMaxWidth(), contentPadding = 0.dp) {
                SettingsRowP(null, pc.ink, stringResource(R.string.follow_system), last = true, trailing = {
                    PassadaSwitch(theme == ThemeSetting.SYSTEM) { apply(if (it) ThemeSetting.SYSTEM else ThemeSetting.GLASS) }
                }) { apply(if (theme == ThemeSetting.SYSTEM) ThemeSetting.GLASS else ThemeSetting.SYSTEM) }
            }
            PassadaLabel(stringResource(R.string.units_and_body), Modifier.padding(start = 4.dp))
            PassadaCard(Modifier.fillMaxWidth(), contentPadding = 0.dp) {
                SettingsRowP(null, pc.ink, stringResource(R.string.unit_system), units.getOrNull(unitValues.indexOf(prefs.distanceUnitSystemId)) ?: units.first(), onClick = onInterface)
                SettingsRowP(null, pc.ink, stringResource(R.string.weight), "${m.weight} kg", onClick = onProfile)
                SettingsRowP(null, pc.ink, stringResource(R.string.step_length), "${(m.stepLength * 100).toInt()} cm", onClick = onProfile)
                SettingsRowP(null, pc.ink, stringResource(R.string.language_p), stringResource(R.string.language_current), last = true, onClick = onInterface)
            }
        }
    }
}

@Composable
private fun RowScope.ThemePreview(name: String, bg: Color, surface: Color, ink: Color, selected: Boolean, glass: Boolean = false, onClick: () -> Unit) {
    val pc = PassadaTheme.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f).clickable(role = Role.RadioButton, onClick = onClick)) {
        Box(
            Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(16.dp)).background(bg)
                .then(if (glass) Modifier.background(androidx.compose.ui.graphics.Brush.radialGradient(listOf(Brand.Coral.copy(alpha = 0.55f), Color.Transparent), center = androidx.compose.ui.geometry.Offset(160f, 0f), radius = 260f))
                    .background(androidx.compose.ui.graphics.Brush.radialGradient(listOf(Brand.Lime.copy(alpha = 0.3f), Color.Transparent), center = androidx.compose.ui.geometry.Offset(220f, 420f), radius = 240f)) else Modifier)
                .border(2.dp, if (selected) Brand.Coral else pc.line, RoundedCornerShape(16.dp)).padding(10.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(44.dp, 8.dp).clip(SkewShape(12f, 1.dp)).background(ink))
                Box(Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(8.dp)).background(surface)) {
                    Box(Modifier.align(Alignment.CenterEnd).size(26.dp, 44.dp).clip(SkewShape(16f, 0.dp)).background(Brand.Coral))
                }
                Box(Modifier.fillMaxWidth().height(30.dp).clip(RoundedCornerShape(8.dp)).background(surface))
            }
            Box(Modifier.align(Alignment.BottomCenter).size(32.dp, 14.dp).clip(SkewShape(10f, 3.dp)).background(Brand.Coral))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(16.dp).clip(CircleShape).border(2.dp, if (selected) Brand.Coral else pc.faint, CircleShape), contentAlignment = Alignment.Center) {
                if (selected) Box(Modifier.size(8.dp).clip(CircleShape).background(Brand.Coral))
            }
            Text(name, style = MaterialTheme.typography.labelLarge, color = pc.ink)
        }
    }
}

/** Sobre (proposta, página 35). */
@Composable
fun PassadaAboutScreen(onBack: () -> Unit, onAdvanced: () -> Unit) {
    val context = LocalContext.current
    val pc = PassadaTheme.colors
    fun open(url: String) = runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    var showContributors by remember { mutableStateOf(false) }
    val contributors = stringArrayResource(R.array.contributors)

    Scaffold(containerColor = pc.bg, topBar = { PassadaTopBar(stringResource(R.string.aboutTitle), onBack = onBack) }) { padding ->
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Image(painterResource(R.drawable.logo_combined), null, Modifier.size(84.dp).clip(RoundedCornerShape(22.dp)))
                Text(stringResource(R.string.app_name).uppercase(), style = PassadaType.title1.copy(fontSize = PassadaType.title1.fontSize * 1.15f), color = pc.ink)
                Text(stringResource(R.string.about_version_line, BuildConfig.VERSION_NAME), style = MaterialTheme.typography.bodySmall, color = pc.muted)
            }
            UpdateCard()
            PassadaCard(Modifier.fillMaxWidth(), contentPadding = 0.dp) {
                SettingsRowP(R.drawable.ph_code, pc.muted, stringResource(R.string.aboutSourceCode), external = true) { open(context.getString(R.string.urlRepository)) }
                SettingsRowP(R.drawable.ph_shield, pc.muted, stringResource(R.string.aboutPrivacyPolicy), external = true) { open(context.getString(R.string.urlPrivacy)) }
                SettingsRowP(R.drawable.ph_list, pc.muted, stringResource(R.string.aboutChangelog), external = true) { open(context.getString(R.string.urlChangelog)) }
                SettingsRowP(R.drawable.ic_bug_report, pc.muted, stringResource(R.string.aboutReportBug), external = true) { open(context.getString(R.string.urlBugReport)) }
                SettingsRowP(R.drawable.ph_translate, pc.muted, stringResource(R.string.aboutHelpTranslating), external = true, last = true) { open(context.getString(R.string.urlWeblate)) }
            }
            PassadaCard(Modifier.fillMaxWidth(), contentPadding = 14.dp, onClick = { showContributors = !showContributors }) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(painterResource(R.drawable.ph_fork), null, tint = pc.coralText, modifier = Modifier.size(20.dp))
                    Text(stringResource(R.string.about_credit), style = MaterialTheme.typography.bodyMedium, color = pc.muted)
                }
                if (showContributors) {
                    Spacer(Modifier.height(10.dp))
                    Text((listOf(stringResource(R.string.authorName)) + contributors).joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = pc.muted)
                }
            }
            PassadaCard(Modifier.fillMaxWidth(), contentPadding = 0.dp) {
                SettingsRowP(R.drawable.ph_user_bold, pc.coralText, stringResource(R.string.passadaMaintainer), stringResource(R.string.about_maintainer_role)) { open(context.getString(R.string.urlPassadaMaintainer)) }
                SettingsRowP(R.drawable.ph_bug_duo, pc.energy, stringResource(R.string.advanced_options), last = true, onClick = onAdvanced)
            }
            Text(
                stringResource(R.string.about_third_party),
                style = MaterialTheme.typography.bodySmall, color = pc.faint,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
            )
            Spacer(Modifier.width(1.dp))
        }
    }
}
