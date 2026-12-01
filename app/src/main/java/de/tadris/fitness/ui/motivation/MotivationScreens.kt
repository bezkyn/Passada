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

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.tadris.fitness.Instance
import de.tadris.fitness.R
import de.tadris.fitness.motivation.AchievementState
import de.tadris.fitness.motivation.Motivation
import de.tadris.fitness.motivation.MotivationViewModel
import de.tadris.fitness.motivation.RecordKind
import de.tadris.fitness.ui.components.PassadaCard
import de.tadris.fitness.ui.components.PassadaLabel
import de.tadris.fitness.ui.components.SectionTitle
import de.tadris.fitness.ui.components.SkewShape
import de.tadris.fitness.ui.components.diagonalAccent
import de.tadris.fitness.ui.dashboard.BigActionButton
import de.tadris.fitness.ui.dashboard.PassadaTopBar
import de.tadris.fitness.ui.passada.SettingsGroupP
import de.tadris.fitness.ui.passada.SettingsRowP
import de.tadris.fitness.ui.passada.shortDuration
import de.tadris.fitness.ui.theme.PassadaTheme
import de.tadris.fitness.ui.theme.PassadaType
import java.text.DateFormatSymbols
import java.util.Locale

/** Conquistas, metas, recordes por tipo e atalho para a retrospectiva e os lembretes. */
@Composable
fun AchievementsScreen(onBack: () -> Unit, onYearReview: () -> Unit, onReminders: () -> Unit) {
    val context = LocalContext.current
    val pc = PassadaTheme.colors
    val vm: MotivationViewModel = viewModel()
    val snapshot by vm.snapshot.collectAsStateWithLifecycle()
    val units = Instance.getInstance(context).distanceUnitUtils
    var editGoal by rememberSaveable { mutableStateOf(false) }
    var editChallenge by rememberSaveable { mutableStateOf(false) }
    var details by remember { mutableStateOf<AchievementState?>(null) }

    val snap = snapshot
    if (editGoal && snap != null) {
        DistanceGoalDialog(stringResource(R.string.weekly_goal), snap.weeklyGoal, listOf(10, 20, 30, 50),
            onConfirm = { vm.setWeeklyGoal(it); editGoal = false }, onDismiss = { editGoal = false })
    }
    if (editChallenge && snap != null) {
        DistanceGoalDialog(stringResource(R.string.monthly_challenge), snap.monthlyChallenge, listOf(30, 50, 100, 200),
            onConfirm = { vm.setMonthlyChallenge(it); editChallenge = false }, onDismiss = { editChallenge = false })
    }
    details?.let { d ->
        AlertDialog(
            onDismissRequest = { details = null },
            title = { Text(achievementTitle(d.def.id)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(achievementDescription(d))
                    Text(
                        if (d.unlockedAt != null) stringResource(R.string.achievement_unlocked_on, shortDate(context, d.unlockedAt))
                        else stringResource(R.string.achievement_progress, (d.progress * 100).toInt()),
                        color = pc.muted, style = MaterialTheme.typography.bodySmall,
                    )
                }
            },
            confirmButton = { TextButton(onClick = { details = null }) { Text(stringResource(R.string.okay)) } },
        )
    }

    Scaffold(
        containerColor = pc.bg,
        topBar = {
            PassadaTopBar(stringResource(R.string.achievements), onBack = onBack) {
                if (snap != null) {
                    Text(
                        stringResource(R.string.achievements_count, snap.unlockedCount, snap.achievements.size),
                        style = MaterialTheme.typography.bodyMedium, color = pc.muted,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
            }
        },
    ) { padding ->
        if (snap == null) return@Scaffold
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Retrospectiva do ano
            val year = Motivation.yearOf(System.currentTimeMillis())
            val review = remember(snap, year) { Motivation.yearReview(snap, year) }
            PassadaCard(Modifier.fillMaxWidth(), contentPadding = 0.dp, onClick = onYearReview) {
                Box(Modifier.fillMaxWidth().diagonalAccent(stripeWidth = 96.dp, limeWidth = 12.dp, gap = 18.dp)) {
                    Column(Modifier.padding(18.dp).widthIn(max = 220.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PassadaLabel(stringResource(R.string.year_review))
                        Text("$year", style = PassadaType.numberXL, color = pc.ink)
                        Text(
                            stringResource(
                                R.string.year_review_line,
                                units.getDistance(review.distance.toInt()),
                                pluralStringResource(R.plurals.activities_count, review.count, review.count),
                            ),
                            style = MaterialTheme.typography.bodyMedium, color = pc.muted,
                        )
                        Spacer(Modifier.size(4.dp))
                        BigActionButton(stringResource(R.string.year_review_open), null, onYearReview, Modifier.height(44.dp))
                    }
                }
            }

            // Metas
            SettingsGroupP(stringResource(R.string.goals)) {
                SettingsRowP(
                    R.drawable.ph_target_duo, pc.coralText, stringResource(R.string.weekly_goal),
                    if (snap.weeklyGoal > 0) units.getDistance(snap.weeklyGoal) else stringResource(R.string.goal_off),
                ) { editGoal = true }
                SettingsRowP(
                    R.drawable.ph_flag_duo, pc.limeText, stringResource(R.string.monthly_challenge),
                    if (snap.monthlyChallenge > 0) units.getDistance(snap.monthlyChallenge) else stringResource(R.string.goal_off),
                ) { editChallenge = true }
                SettingsRowP(R.drawable.ph_bell_ringing_duo, pc.time, stringResource(R.string.reminders), last = true, onClick = onReminders)
            }
            if (snap.monthlyChallenge > 0) ChallengeCard(snap.monthDistance, snap.monthlyChallenge, onClick = { editChallenge = true })

            // Medalhas
            SectionTitle(stringResource(R.string.achievements))
            snap.achievements.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { a -> AchievementTile(a, Modifier.weight(1f)) { details = a } }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }

            // Recordes por tipo
            if (snap.records.isNotEmpty()) {
                SectionTitle(stringResource(R.string.personal_records))
                val typeOrder = snap.records.keys.sortedByDescending { id -> snap.workouts.count { it.workoutTypeId == id } }
                typeOrder.forEach { typeId ->
                    val list = snap.records[typeId].orEmpty()
                    if (list.isEmpty()) return@forEach
                    SettingsGroupP(typeTitle(context, typeId)) {
                        val ordered = RecordKind.entries.mapNotNull { k -> list.firstOrNull { it.kind == k } }
                        ordered.forEachIndexed { i, r ->
                            RecordRow(
                                label = recordLabel(r.kind),
                                value = formatRecordValue(context, r.kind, r.value),
                                date = shortDate(context, r.date),
                                last = i == ordered.lastIndex,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.size(12.dp))
        }
    }
}

@Composable
private fun RecordRow(label: String, value: String, date: String, last: Boolean) {
    val pc = PassadaTheme.colors
    Column {
        Row(
            Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(label, style = MaterialTheme.typography.bodyLarge, color = pc.ink, modifier = Modifier.weight(1f), maxLines = 1)
            Text(date, style = MaterialTheme.typography.bodySmall, color = pc.muted, maxLines = 1)
            Text(value, style = PassadaType.numberM, color = pc.ink, maxLines = 1)
        }
        if (!last) androidx.compose.material3.HorizontalDivider(Modifier.padding(start = 14.dp), color = pc.line)
    }
}

@Composable
private fun AchievementTile(a: AchievementState, modifier: Modifier, onClick: () -> Unit) {
    val pc = PassadaTheme.colors
    val color = achievementColor(a.def.metric)
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .clip(shape)
            .background(if (a.unlocked) pc.s1 else pc.bg)
            .border(1.dp, pc.line, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier.size(52.dp).clip(SkewShape(8f, 14.dp)).background(if (a.unlocked) color else pc.s2),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(if (a.unlocked) achievementIcon(a.def.metric) else R.drawable.ph_lock_simple_fill),
                contentDescription = null,
                tint = if (a.unlocked) (if (color == pc.lime) pc.onLime else Color.White) else pc.faint,
                modifier = Modifier.size(24.dp),
            )
        }
        Text(
            achievementTitle(a.def.id), style = MaterialTheme.typography.labelLarge,
            color = if (a.unlocked) pc.ink else pc.muted, textAlign = TextAlign.Center, maxLines = 2,
        )
        if (!a.unlocked) {
            SkewProgress(a.progress, color = pc.faint, height = 4.dp)
        }
    }
}

/** Retrospectiva do ano: totais, mês mais ativo, maior atividade e o tipo favorito. */
@Composable
fun YearReviewScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val pc = PassadaTheme.colors
    val vm: MotivationViewModel = viewModel()
    val snapshot by vm.snapshot.collectAsStateWithLifecycle()
    val units = Instance.getInstance(context).distanceUnitUtils
    var selectedYear by rememberSaveable { mutableStateOf<Int?>(null) }

    Scaffold(containerColor = pc.bg, topBar = { PassadaTopBar(stringResource(R.string.year_review), onBack = onBack) }) { padding ->
        val snap = snapshot ?: return@Scaffold
        val years = remember(snap) { Motivation.years(snap.workouts) }
        val year = selectedYear ?: years.firstOrNull() ?: Motivation.yearOf(System.currentTimeMillis())
        val r = remember(snap, year) { Motivation.yearReview(snap, year) }
        val monthNames = remember { DateFormatSymbols.getInstance(Locale.getDefault()).shortMonths }
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (years.size > 1) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    years.take(5).forEach { y ->
                        val on = y == year
                        Box(
                            Modifier.clip(SkewShape(12f, 3.dp)).background(if (on) pc.coral else pc.s2)
                                .clickable { selectedYear = y }.padding(horizontal = 14.dp, vertical = 6.dp)
                        ) { Text("$y", style = PassadaType.tag, color = if (on) Color.White else pc.ink) }
                    }
                }
            }
            PassadaCard(Modifier.fillMaxWidth(), contentPadding = 0.dp) {
                Box(Modifier.fillMaxWidth().diagonalAccent(stripeWidth = 104.dp, limeWidth = 12.dp, gap = 20.dp)) {
                    Column(Modifier.padding(18.dp).widthIn(max = 230.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PassadaLabel(stringResource(R.string.year_review_your, year))
                        de.tadris.fitness.ui.components.MetricNumber(units.getDistance(r.distance.toInt()), style = PassadaType.numberXL)
                        Text(
                            pluralStringResource(R.plurals.activities_count, r.count, r.count) + " · " + shortDuration(r.activeMs),
                            style = MaterialTheme.typography.bodyMedium, color = pc.muted,
                        )
                    }
                }
            }
            if (r.count == 0) {
                Text(stringResource(R.string.year_review_empty), style = MaterialTheme.typography.bodyMedium, color = pc.muted)
                return@Column
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ReviewStat(stringResource(R.string.year_review_days), "${r.activeDays}", Modifier.weight(1f))
                ReviewStat(stringResource(R.string.year_review_streak), "${r.bestStreak}", Modifier.weight(1f))
                ReviewStat(stringResource(R.string.year_review_kcal), "${r.kcal.toInt()}", Modifier.weight(1f))
            }
            if (r.ascent >= 1) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ReviewStat(stringResource(R.string.record_ascent), units.getElevation(r.ascent.toInt()), Modifier.weight(1f))
                    r.longest?.let { ReviewStat(stringResource(R.string.record_longest), units.getDistance(it.distance.toInt()), Modifier.weight(1f)) }
                }
            }
            // Distância por mês
            PassadaCard(Modifier.fillMaxWidth()) {
                PassadaLabel(stringResource(R.string.year_review_months))
                r.bestMonth?.let {
                    Spacer(Modifier.size(4.dp))
                    Text(
                        stringResource(R.string.year_review_best_month, monthNames.getOrElse(it) { "" }, units.getDistance(r.bestMonthDistance.toInt())),
                        style = MaterialTheme.typography.titleSmall, color = pc.ink,
                    )
                }
                Spacer(Modifier.size(14.dp))
                val max = r.monthDistances.maxOrNull()?.takeIf { it > 0 } ?: 1.0
                Row(Modifier.fillMaxWidth().height(96.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.Bottom) {
                    r.monthDistances.forEachIndexed { i, d ->
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                Modifier.fillMaxWidth().height((4 + 70 * (d / max)).dp).clip(SkewShape(10f, 2.dp))
                                    .background(if (i == r.bestMonth) pc.coral else if (d > 0) pc.line else pc.s2)
                            )
                            Text(monthNames.getOrElse(i) { "" }.take(1).uppercase(), style = MaterialTheme.typography.labelSmall, color = pc.faint)
                        }
                    }
                }
            }
            r.favoriteTypeId?.let { fav ->
                PassadaCard(Modifier.fillMaxWidth()) {
                    PassadaLabel(stringResource(R.string.year_review_favorite))
                    Spacer(Modifier.size(4.dp))
                    Text(typeTitle(context, fav).uppercase(), style = PassadaType.title2, color = pc.ink)
                    Text(pluralStringResource(R.plurals.activities_count, r.favoriteTypeCount, r.favoriteTypeCount), style = MaterialTheme.typography.bodySmall, color = pc.muted)
                }
            }
            Spacer(Modifier.size(12.dp))
        }
    }
}

@Composable
private fun ReviewStat(label: String, value: String, modifier: Modifier) {
    PassadaCard(modifier, contentPadding = 12.dp) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = PassadaTheme.colors.muted, maxLines = 1)
        Spacer(Modifier.size(4.dp))
        de.tadris.fitness.ui.components.MetricNumber(value, style = PassadaType.numberL)
    }
}
