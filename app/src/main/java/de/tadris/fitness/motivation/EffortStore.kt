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

import android.content.Context
import de.tadris.fitness.data.CalculatedValues
import de.tadris.fitness.data.RouteSample
import de.tadris.fitness.data.Workout
import de.tadris.fitness.data.WorkoutDao
import de.tadris.fitness.data.WorkoutData
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Resumo de uma atividade com rota, calculado uma vez a partir das amostras de GPS:
 * melhores tempos em distâncias fixas, subida e pontos para reconhecer o mesmo percurso.
 */
@Serializable
data class WorkoutEffort(
    val workoutId: Long,
    /** Distância em metros -> melhor tempo ativo em ms para cobri-la. */
    val best: Map<Int, Long> = emptyMap(),
    val ascent: Double = 0.0,
    val startLat: Double = 0.0,
    val startLon: Double = 0.0,
    val midLat: Double = 0.0,
    val midLon: Double = 0.0,
    val endLat: Double = 0.0,
    val endLon: Double = 0.0,
    val hasRoute: Boolean = false,
    /** Muda quando a atividade é editada (fim ou distância), para refazer o cálculo. */
    val fingerprint: Long = 0,
    /** Versão do cálculo; ao mudar, o cache é refeito. */
    val version: Int = EffortStore.VERSION,
)

@Serializable
private data class EffortFile(val efforts: List<WorkoutEffort> = emptyList())

/** Cache em arquivo (filesDir/passada_efforts.json). Nada sai do aparelho. */
object EffortStore {

    const val VERSION = 1

    /** Distâncias com recorde de melhor tempo. */
    val DISTANCES = listOf(1_000, 5_000, 10_000, 21_097)

    private val json = Json { ignoreUnknownKeys = true }
    private val lock = Any()
    private var cache: MutableMap<Long, WorkoutEffort>? = null

    private fun file(context: Context) = File(context.filesDir, "passada_efforts.json")

    private fun load(context: Context): MutableMap<Long, WorkoutEffort> {
        cache?.let { return it }
        val map = runCatching {
            val f = file(context)
            if (f.exists()) json.decodeFromString(EffortFile.serializer(), f.readText()).efforts
                .filter { it.version == VERSION }
                .associateBy { it.workoutId }
            else emptyMap()
        }.getOrDefault(emptyMap()).toMutableMap()
        cache = map
        return map
    }

    private fun save(context: Context, map: Map<Long, WorkoutEffort>) {
        runCatching {
            file(context).writeText(json.encodeToString(EffortFile.serializer(), EffortFile(map.values.toList())))
        }
    }

    /**
     * Devolve o resumo de cada atividade, calculando as que faltam. Chamar fora da thread
     * principal: na primeira vez lê as amostras de todas as atividades com rota.
     */
    fun ensure(context: Context, dao: WorkoutDao, workouts: List<Workout>): Map<Long, WorkoutEffort> = synchronized(lock) {
        val map = load(context)
        var changed = false
        val ids = workouts.map { it.id }.toSet()
        if (map.keys.retainAll(ids)) changed = true
        for (w in workouts) {
            if (w.end <= 0L || map[w.id]?.fingerprint == fingerprint(w)) continue
            map[w.id] = compute(w, dao).copy(fingerprint = fingerprint(w))
            changed = true
        }
        if (changed) save(context, map)
        HashMap(map)
    }

    /** Recalcula uma atividade (por exemplo, depois de cortada ou editada). */
    fun invalidate(context: Context, workoutId: Long) = synchronized(lock) {
        val map = load(context)
        if (map.remove(workoutId) != null) save(context, map)
    }

    private fun fingerprint(w: Workout): Long = w.end * 31 + w.distance.toLong()

    private fun compute(workout: Workout, dao: WorkoutDao): WorkoutEffort {
        val samples = runCatching { dao.getAllSamplesOfWorkout(workout.id).toList() }.getOrDefault(emptyList())
        if (samples.size < 2) return WorkoutEffort(workout.id)
        val cum = DoubleArray(samples.size)
        for (i in 1 until samples.size) {
            cum[i] = cum[i - 1] + distance(samples[i - 1], samples[i])
        }
        val best = mutableMapOf<Int, Long>()
        for (d in DISTANCES) {
            if (cum.last() < d) continue
            bestTime(samples, cum, d.toDouble())?.let { best[d] = it }
        }
        val ascent = runCatching {
            CalculatedValues(WorkoutData(workout, samples, emptyList(), emptyList(), emptyList(), emptyList())).ascent
        }.getOrDefault(0.0).takeIf { !it.isNaN() } ?: 0.0
        val half = cum.last() / 2
        val mid = samples[cum.indexOfFirst { it >= half }.coerceAtLeast(0)]
        val first = samples.first()
        val last = samples.last()
        return WorkoutEffort(
            workoutId = workout.id,
            best = best,
            ascent = ascent,
            startLat = first.latitude, startLon = first.longitude,
            midLat = mid.latitude, midLon = mid.longitude,
            endLat = last.latitude, endLon = last.longitude,
            hasRoute = true,
        )
    }

    /** Menor tempo ativo para cobrir [target] metros em qualquer trecho (janela deslizante). */
    private fun bestTime(samples: List<RouteSample>, cum: DoubleArray, target: Double): Long? {
        var bestMs = Long.MAX_VALUE
        var i = 0
        for (j in 1 until samples.size) {
            while (i + 1 < j && cum[j] - cum[i + 1] >= target) i++
            val covered = cum[j] - cum[i]
            if (covered >= target) {
                val dt = samples[j].relativeTime - samples[i].relativeTime
                if (dt > 0) {
                    val scaled = (dt * target / covered).toLong()
                    if (scaled < bestMs) bestMs = scaled
                }
            }
        }
        return bestMs.takeIf { it != Long.MAX_VALUE }
    }

    private fun distance(a: RouteSample, b: RouteSample) = haversine(a.latitude, a.longitude, b.latitude, b.longitude)

    fun haversine(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val h = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return 2 * r * asin(sqrt(h.coerceIn(0.0, 1.0)))
    }
}
