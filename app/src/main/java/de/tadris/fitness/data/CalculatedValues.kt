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

import de.tadris.fitness.util.SportsMath
import android.content.Context
import kotlin.math.max
import kotlin.math.min

class CalculatedValues(private val data: WorkoutData) {

    constructor(context: Context, workout: Workout) : this(
        WorkoutData.fromWorkout(
            context,
            workout
        )
    )

    companion object {
        const val ROUNDED_ELEVATION_WINDOW = 5
    }

    val topSpeed by lazy { data.samples.maxOf { it.speed } }
    val minElevationMSL by lazy { data.samples.minOf { it.elevationMSL } }
    val maxElevationMSL by lazy { data.samples.maxOf { it.elevationMSL } }
    val maxFrequency by lazy { data.repetitionSamples.maxOf { it.frequency } }
    val ascentDescent by lazy { getAscentAndDescent() }
    val ascent by lazy { ascentDescent.first }
    val descent by lazy { ascentDescent.second }

    val maxHeartRate by lazy { data.heartRateSamples.maxOfOrNull { it.heartRate } }
    val averageHeartRate by lazy { if(data.hasHRData) data.heartRateSamples.averageBy { it.heartRate.toDouble() } else null }

    val averageIntensity by lazy { if(data.hasRepetitions) data.repetitionSamples.averageBy { it.intensity } else 0.0 }
    val maxIntensity by lazy { if(data.hasRepetitions) data.repetitionSamples.maxOf { it.intensity } else 0.0 }

    /** Com barômetro o limiar é 2 m; só com GPS é 10 m, porque a altitude do GPS oscila muito. */
    fun getAscentAndDescent(): Pair<Double, Double> =
        SportsMath.ascentDescent(getRoundedElevationsMSL(), SportsMath.ascentBand(data.samples.any { it.pressure != -1f }))

    fun getRoundedElevationsMSL(): List<Double> =
        SportsMath.smooth(data.samples.map { it.elevationMSL }, ROUNDED_ELEVATION_WINDOW)

    private inline fun <T> List<T>.averageBy(selector: (T) -> Double) = sumOf(selector) / size

}