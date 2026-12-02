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
package de.tadris.fitness.util

import de.tadris.fitness.data.RouteSample
import de.tadris.fitness.data.WorkoutPause
import de.tadris.fitness.data.WorkoutTypeManager
import kotlin.math.max
import kotlin.math.min

/**
 * Cálculos esportivos puros (sem Android), usados na gravação, na finalização e na edição,
 * para que todos cheguem ao mesmo número. Cobertos por testes unitários.
 */
object SportsMath {

    /** Faixa de tolerância da subida: variações menores que isso são ruído. */
    const val ASCENT_BAND_M = 2.0

    /** Pontos com precisão pior que isso (metros) são descartados. */
    const val MAX_ACCURACY_M = 25f

    /** Velocidade máxima plausível (m/s) por tipo de atividade; acima disso o ponto é um salto. */
    fun maxPlausibleSpeed(workoutTypeId: String?): Double = when (workoutTypeId) {
        WorkoutTypeManager.WORKOUT_TYPE_ID_WALKING,
        WorkoutTypeManager.WORKOUT_TYPE_ID_HIKING -> 8.0          // ~29 km/h
        WorkoutTypeManager.WORKOUT_TYPE_ID_RUNNING,
        WorkoutTypeManager.WORKOUT_TYPE_ID_TREADMILL -> 13.0      // ~47 km/h
        WorkoutTypeManager.WORKOUT_TYPE_ID_ROWING,
        WorkoutTypeManager.WORKOUT_TYPE_ID_SWIMMING -> 10.0
        WorkoutTypeManager.WORKOUT_TYPE_ID_INLINE_SKATING,
        WorkoutTypeManager.WORKOUT_TYPE_ID_SKATEBOARDING -> 20.0
        WorkoutTypeManager.WORKOUT_TYPE_ID_CYCLING -> 30.0        // ~108 km/h (descidas)
        else -> 50.0
    }

    enum class GpsVerdict { ACCEPT, TOO_CLOSE, LOW_ACCURACY, IMPOSSIBLE_JUMP }

    /**
     * Decide se um novo ponto de GPS entra no percurso.
     * @param accuracy precisão em metros, ou null se o aparelho não informou
     * @param distanceFromLast distância até o último ponto aceito (m), ou null se é o primeiro
     * @param timeFromLastMs tempo desde o último ponto aceito (ms), ou null se é o primeiro
     */
    fun judgeGpsPoint(
        accuracy: Float?,
        distanceFromLast: Double?,
        timeFromLastMs: Long?,
        minDistance: Int,
        minTimeMs: Int,
        maxSpeed: Double,
    ): GpsVerdict {
        if (accuracy != null && accuracy > MAX_ACCURACY_M) return GpsVerdict.LOW_ACCURACY
        if (distanceFromLast == null || timeFromLastMs == null) return GpsVerdict.ACCEPT
        if (distanceFromLast < minDistance || timeFromLastMs < minTimeMs) return GpsVerdict.TOO_CLOSE
        val speed = distanceFromLast / (timeFromLastMs / 1000.0)
        // Salto impossível só vale para intervalos curtos; depois de perder o sinal por minutos,
        // o usuário pode legitimamente ter ido longe.
        if (timeFromLastMs < 60_000 && speed > maxSpeed) return GpsVerdict.IMPOSSIBLE_JUMP
        return GpsVerdict.ACCEPT
    }

    /**
     * Distância do percurso sem a reta entre o último ponto antes de uma pausa manual
     * e o primeiro ponto depois dela (o usuário pode ter se deslocado pausado).
     */
    fun distance(samples: List<RouteSample>, pauses: List<WorkoutPause>): Double {
        if (samples.size < 2) return 0.0
        val manual = pauses.filter { it.userInitiated }
        var sum = 0.0
        for (i in 1..samples.lastIndex) {
            val a = samples[i - 1]
            val b = samples[i]
            if (manual.any { it.startDate >= a.timestamp && it.endDate <= b.timestamp }) continue
            sum += a.toLatLong().vincentyDistance(b.toLatLong())
        }
        return sum
    }

    /** Média móvel centrada de [window] pontos para cada lado (a janela inclui as duas pontas). */
    fun smooth(values: List<Double>, window: Int): List<Double> {
        if (values.isEmpty()) return values
        return List(values.size) { index ->
            val from = max(index - window, 0)
            val to = min(index + window, values.lastIndex)
            var s = 0.0
            for (j in from..to) s += values[j]
            s / (to - from + 1)
        }
    }

    /** Subida e descida com faixa de tolerância (histerese) para ignorar o ruído da altitude. */
    fun ascentDescent(values: List<Double>, band: Double = ASCENT_BAND_M): Pair<Double, Double> {
        val tracker = AscentTracker(band)
        values.forEach { tracker.add(it) }
        return tracker.ascent to tracker.descent
    }

    /** Versão incremental de [ascentDescent], para a gravação ao vivo. */
    class AscentTracker(private val band: Double = ASCENT_BAND_M) {
        var ascent = 0.0
            private set
        var descent = 0.0
            private set
        private var reference = Double.NaN

        fun add(elevation: Double) {
            if (elevation.isNaN()) return
            if (reference.isNaN()) {
                reference = elevation
                return
            }
            when {
                elevation > reference + band -> {
                    ascent += elevation - (reference + band)
                    reference = elevation - band
                }
                elevation < reference - band -> {
                    descent += (reference - band) - elevation
                    reference = elevation + band
                }
            }
        }
    }
}
