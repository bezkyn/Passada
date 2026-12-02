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

package de.tadris.fitness.data

import android.content.Context
import de.tadris.fitness.Instance

class WorkoutCutter(
    context: Context,
    data: WorkoutData,
    private val startSample: RouteSample?,
    private val endSample: RouteSample?,
) : AbstractWorkoutSaver(context, data) {

    override fun save() {
        // Tudo numa transação: uma falha no meio não deixa o corte pela metade (auditoria PERF-02)
        Instance.getInstance(context).db.runInTransaction {
            if (startSample != null) {
                cutStart(startSample)
            }
            if (endSample != null) {
                cutEnd(endSample)
            }

            // Mantém as pausas gravadas, só recortadas ao novo intervalo (auditoria CALC-05)
            clipPauses()
            calculateRelativeTimes() // Update relative time as start time and pauses might have changed
            calculateAggregatedValues() // Recalculate data

            updateWorkoutAndSamples()
        }
    }

    private fun clipPauses() {
        val start = workout.start
        val end = workout.end
        pauses = pauses
            .filter { it.endDate > start && it.startDate < end }
            .map { it.copy(startDate = maxOf(it.startDate, start), endDate = minOf(it.endDate, end)) }
            .filter { it.duration > 0 }
    }

    private fun cutStart(startSample: RouteSample) {
        val cutoff = startSample.timestamp

        deleteSamples(routeSamples.filter { it.timestamp < cutoff })
        deleteHrSamples(hrSamples.filter { it.timestamp < cutoff })
        deleteEvents(events.filter { it.timestamp < cutoff })
        deleteRepetitionSamples(repetitionSamples.filter { it.timestamp < cutoff })

        workout = workout.copy(start = cutoff)
    }

    private fun cutEnd(endSample: RouteSample) {
        val cutoff = endSample.timestamp

        deleteSamples(routeSamples.filter { it.timestamp > cutoff })
        deleteHrSamples(hrSamples.filter { it.timestamp > cutoff })
        deleteEvents(events.filter { it.timestamp > cutoff })
        deleteRepetitionSamples(repetitionSamples.filter { it.timestampEnd > cutoff })

        workout = workout.copy(end = cutoff)
    }

    private fun deleteSamples(samples: List<RouteSample>) {
        val dao = Instance.getInstance(context).db.workoutDao()
        for(sample in samples){
            dao.deleteSample(sample)
        }
        val removed = samples.toHashSet(); routeSamples = routeSamples.filter { it !in removed }
    }

    private fun deleteHrSamples(samples: List<HeartRateSample>) {
        val dao = Instance.getInstance(context).db.workoutDao()
        for (sample in samples) {
            dao.deleteSample(sample)
        }
        val removed = samples.toHashSet(); hrSamples = hrSamples.filter { it !in removed }
    }

    private fun deleteEvents(removedEvents: List<WorkoutEvent>) {
        val dao = Instance.getInstance(context).db.workoutDao()
        for (event in removedEvents) {
            dao.deleteWorkoutEvent(event)
        }
        val removed = removedEvents.toHashSet(); events = events.filter { it !in removed }
    }

    private fun deleteRepetitionSamples(samples: List<RepetitionSample>) {
        val dao = Instance.getInstance(context).db.workoutDao()
        for (sample in samples) {
            dao.deleteSample(sample)
        }
        val removed = samples.toHashSet(); repetitionSamples = repetitionSamples.filter { it !in removed }
    }

}