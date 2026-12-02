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
package de.tadris.fitness.motivation

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.tadris.fitness.Instance
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Recordes, metas, sequência e conquistas, recalculados sempre que o histórico muda. */
class MotivationViewModel(app: Application) : AndroidViewModel(app) {

    private val instance = Instance.getInstance(app)
    private val dao = instance.db.workoutDao()
    private val prefs = instance.userPreferences
    private val prefsVersion = MutableStateFlow(0)

    val snapshot: StateFlow<MotivationSnapshot?> = combine(dao.getWorkoutsFlow(), prefsVersion) { workouts, _ ->
        val efforts = EffortStore.ensure(app, dao, workouts)
        Motivation.compute(workouts, efforts, prefs.weeklyGoalMeters, prefs.monthlyChallengeMeters).also {
            runCatching { de.tadris.fitness.widget.StrideWidget.updateAll(app) }
            viewModelScope.launch(Dispatchers.IO) { runCatching { de.tadris.fitness.health.HealthSync.syncIfEnabled(app) } }
        }
    }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setWeeklyGoal(meters: Int) {
        prefs.weeklyGoalMeters = meters.coerceAtLeast(0)
        prefsVersion.value++
    }

    fun setMonthlyChallenge(meters: Int) {
        prefs.monthlyChallengeMeters = meters.coerceAtLeast(0)
        prefsVersion.value++
    }
}
