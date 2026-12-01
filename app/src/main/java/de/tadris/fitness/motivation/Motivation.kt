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

import de.tadris.fitness.data.Workout
import de.tadris.fitness.data.WorkoutTypeManager
import de.tadris.fitness.ui.passada.DAY_MS
import de.tadris.fitness.ui.passada.startOfDay
import de.tadris.fitness.ui.passada.startOfWeek
import java.util.Calendar
import kotlin.math.abs

/** Tipos de recorde pessoal. Tempos em ms; distância e subida em metros. */
enum class RecordKind(val distance: Int = 0, val isTime: Boolean = true) {
    BEST_1K(1_000), BEST_5K(5_000), BEST_10K(10_000), BEST_HALF(21_097),
    LONGEST(isTime = false), ASCENT(isTime = false);

    /** Para tempos, menor é melhor; para distância e subida, maior é melhor. */
    fun better(a: Double, b: Double) = if (isTime) a < b else a > b
}

/** Um recorde batido: valor novo, valor anterior (se havia) e a atividade que bateu. */
data class RecordEvent(
    val kind: RecordKind,
    val typeId: String,
    val value: Double,
    val previous: Double?,
    val workoutId: Long,
    val date: Long,
)

data class StreakInfo(
    /** Semanas seguidas com pelo menos uma atividade (contando a atual, se já tiver). */
    val current: Int,
    val best: Int,
    val thisWeekActive: Boolean,
    /** Últimas 8 semanas, da mais antiga para a atual. */
    val recentWeeks: List<Boolean>,
)

/** Como medir o progresso de uma conquista. */
enum class AchievementMetric { WORKOUTS, TOTAL_KM, STREAK_WEEKS, SINGLE_KM, SINGLE_ASCENT, RUN_5K_MINUTES, EARLY_START, CHALLENGE }

data class AchievementDef(val id: String, val metric: AchievementMetric, val target: Double)

data class AchievementState(
    val def: AchievementDef,
    val unlockedAt: Long?,
    val unlockedBy: Long?,
    /** 0..1 */
    val progress: Float,
) {
    val unlocked get() = unlockedAt != null
}

data class RouteComparison(
    /** 1 = melhor tempo. */
    val position: Int,
    val total: Int,
    /** Atividades no mesmo percurso, da mais rápida para a mais lenta. */
    val ranking: List<Workout>,
)

data class YearReview(
    val year: Int,
    val distance: Double,
    val count: Int,
    val activeMs: Long,
    val kcal: Double,
    val ascent: Double,
    /** Calendar.MONTH (0 = janeiro) ou null. */
    val bestMonth: Int?,
    val bestMonthDistance: Double,
    val monthDistances: List<Double>,
    val longest: Workout?,
    val favoriteTypeId: String?,
    val favoriteTypeCount: Int,
    val bestStreak: Int,
    val activeDays: Int,
)

data class MotivationSnapshot(
    val workouts: List<Workout> = emptyList(),
    val efforts: Map<Long, WorkoutEffort> = emptyMap(),
    val weekDistance: Double = 0.0,
    val weekCount: Int = 0,
    val weekActiveMs: Long = 0,
    val weeklyGoal: Int = 0,
    val streak: StreakInfo = StreakInfo(0, 0, false, List(8) { false }),
    val monthDistance: Double = 0.0,
    val monthlyChallenge: Int = 0,
    val homeTypeId: String? = null,
    /** Recorde atual de cada tipo, por tipo de atividade. */
    val records: Map<String, List<RecordEvent>> = emptyMap(),
    val recordTimeline: List<RecordEvent> = emptyList(),
    val achievements: List<AchievementState> = emptyList(),
) {
    val homeRecords: List<RecordEvent> get() = homeTypeId?.let { records[it] }.orEmpty()
    val unlockedCount get() = achievements.count { it.unlocked }
}

object Motivation {

    val ACHIEVEMENTS = listOf(
        AchievementDef("first", AchievementMetric.WORKOUTS, 1.0),
        AchievementDef("workouts_10", AchievementMetric.WORKOUTS, 10.0),
        AchievementDef("workouts_50", AchievementMetric.WORKOUTS, 50.0),
        AchievementDef("workouts_100", AchievementMetric.WORKOUTS, 100.0),
        AchievementDef("km_100", AchievementMetric.TOTAL_KM, 100.0),
        AchievementDef("km_500", AchievementMetric.TOTAL_KM, 500.0),
        AchievementDef("km_1000", AchievementMetric.TOTAL_KM, 1000.0),
        AchievementDef("streak_4", AchievementMetric.STREAK_WEEKS, 4.0),
        AchievementDef("streak_12", AchievementMetric.STREAK_WEEKS, 12.0),
        AchievementDef("streak_26", AchievementMetric.STREAK_WEEKS, 26.0),
        AchievementDef("single_10k", AchievementMetric.SINGLE_KM, 10.0),
        AchievementDef("half_marathon", AchievementMetric.SINGLE_KM, 21.097),
        AchievementDef("ascent_500", AchievementMetric.SINGLE_ASCENT, 500.0),
        AchievementDef("run_5k_30", AchievementMetric.RUN_5K_MINUTES, 30.0),
        AchievementDef("early_bird", AchievementMetric.EARLY_START, 1.0),
        AchievementDef("challenge", AchievementMetric.CHALLENGE, 1.0),
    )

    /** Tipos de corrida (o recorde "5 km abaixo de 30 min" só vale para corrida). */
    private val RUN_TYPES = setOf(WorkoutTypeManager.WORKOUT_TYPE_ID_RUNNING)

    fun compute(
        workoutsDesc: List<Workout>,
        efforts: Map<Long, WorkoutEffort>,
        weeklyGoal: Int,
        monthlyChallenge: Int,
        now: Long = System.currentTimeMillis(),
    ): MotivationSnapshot {
        val finished = workoutsDesc.filter { it.end > 0 }
        val weekStart = startOfWeek(now)
        val week = finished.filter { it.start >= weekStart && it.start < weekStart + 7 * DAY_MS }
        val monthStart = startOfMonth(now)
        val timeline = recordTimeline(finished, efforts)
        val current = timeline.groupBy { it.typeId }.mapValues { (_, events) ->
            RecordKind.entries.mapNotNull { k -> events.lastOrNull { it.kind == k } }
        }
        return MotivationSnapshot(
            workouts = workoutsDesc,
            efforts = efforts,
            weekDistance = week.sumOf { it.distance },
            weekCount = week.size,
            weekActiveMs = week.sumOf { it.activeDuration },
            weeklyGoal = weeklyGoal,
            streak = streak(finished, now),
            monthDistance = finished.filter { it.start >= monthStart }.sumOf { it.distance },
            monthlyChallenge = monthlyChallenge,
            homeTypeId = homeType(finished, now),
            records = current,
            recordTimeline = timeline,
            achievements = achievements(finished, efforts, monthlyChallenge),
        )
    }

    // ---------------- Recordes ----------------

    /** Todos os recordes batidos, em ordem cronológica, por tipo de atividade. */
    fun recordTimeline(workouts: List<Workout>, efforts: Map<Long, WorkoutEffort>): List<RecordEvent> {
        val out = mutableListOf<RecordEvent>()
        val best = mutableMapOf<Pair<String, RecordKind>, Double>()
        for (w in workouts.sortedBy { it.start }) {
            val e = efforts[w.id]
            for (kind in RecordKind.entries) {
                val v: Double = when (kind) {
                    RecordKind.LONGEST -> w.distance.takeIf { it >= 100 }
                    RecordKind.ASCENT -> e?.ascent?.takeIf { it >= 10 }
                    else -> e?.best?.get(kind.distance)?.toDouble()
                } ?: continue
                val key = w.workoutTypeId to kind
                val prev = best[key]
                if (prev == null || kind.better(v, prev)) {
                    best[key] = v
                    out += RecordEvent(kind, w.workoutTypeId, v, prev, w.id, w.start)
                }
            }
        }
        return out
    }

    /** Recordes que esta atividade bateu (só quando já havia uma marca anterior). */
    fun recordsSetBy(snapshot: MotivationSnapshot, workoutId: Long): List<RecordEvent> =
        snapshot.recordTimeline.filter { it.workoutId == workoutId && it.previous != null }

    /** Tipo mais usado nos últimos 90 dias entre as atividades com distância. */
    private fun homeType(workouts: List<Workout>, now: Long): String? {
        val withDistance = workouts.filter { it.distance > 0 }
        val recent = withDistance.filter { it.start > now - 90 * DAY_MS }.ifEmpty { withDistance }
        return recent.groupingBy { it.workoutTypeId }.eachCount().maxByOrNull { it.value }?.key
    }

    // ---------------- Sequência ----------------

    fun streak(workouts: List<Workout>, now: Long): StreakInfo {
        val weeks = workouts.map { startOfWeek(it.start) }.toSortedSet()
        val thisWeek = startOfWeek(now)
        val active = thisWeek in weeks
        var cursor = if (active) thisWeek else previousWeek(thisWeek)
        var current = 0
        while (cursor in weeks) {
            current++
            cursor = previousWeek(cursor)
        }
        var best = 0
        var run = 0
        var last: Long? = null
        for (w in weeks) {
            run = if (last != null && previousWeek(w) == last) run + 1 else 1
            if (run > best) best = run
            last = w
        }
        val recent = MutableList(8) { false }
        var c = thisWeek
        for (i in 7 downTo 0) {
            recent[i] = c in weeks
            c = previousWeek(c)
        }
        return StreakInfo(current, maxOf(best, current), active, recent)
    }

    private fun previousWeek(weekStart: Long) = startOfWeek(weekStart - DAY_MS)

    // ---------------- Conquistas ----------------

    fun achievements(workouts: List<Workout>, efforts: Map<Long, WorkoutEffort>, monthlyChallenge: Int): List<AchievementState> {
        val sorted = workouts.sortedBy { it.start }
        val unlocked = mutableMapOf<String, Pair<Long, Long>>()
        val values = mutableMapOf<AchievementMetric, Double>()

        var count = 0
        var totalKm = 0.0
        var maxSingleKm = 0.0
        var maxAscent = 0.0
        var best5kMin = Double.MAX_VALUE
        var early = 0.0
        var challenge = 0.0
        val weeks = sortedSetOf<Long>()
        val monthTotals = mutableMapOf<Long, Double>()
        var bestStreak = 0

        for (w in sorted) {
            count++
            totalKm += w.distance / 1000
            maxSingleKm = maxOf(maxSingleKm, w.distance / 1000)
            efforts[w.id]?.let { e ->
                maxAscent = maxOf(maxAscent, e.ascent)
                if (w.workoutTypeId in RUN_TYPES) e.best[5_000]?.let { best5kMin = minOf(best5kMin, it / 60_000.0) }
            }
            val hour = Calendar.getInstance().apply { timeInMillis = w.start }.get(Calendar.HOUR_OF_DAY)
            if (hour < 6) early = 1.0
            val ws = startOfWeek(w.start)
            weeks += ws
            var streak = 0
            var cursor = ws
            while (cursor in weeks) { streak++; cursor = previousWeek(cursor) }
            bestStreak = maxOf(bestStreak, streak)
            if (monthlyChallenge > 0) {
                val m = startOfMonth(w.start)
                val total = (monthTotals[m] ?: 0.0) + w.distance
                monthTotals[m] = total
                if (total >= monthlyChallenge) challenge = 1.0
            }

            values[AchievementMetric.WORKOUTS] = count.toDouble()
            values[AchievementMetric.TOTAL_KM] = totalKm
            values[AchievementMetric.STREAK_WEEKS] = bestStreak.toDouble()
            values[AchievementMetric.SINGLE_KM] = maxSingleKm
            values[AchievementMetric.SINGLE_ASCENT] = maxAscent
            values[AchievementMetric.RUN_5K_MINUTES] = best5kMin
            values[AchievementMetric.EARLY_START] = early
            values[AchievementMetric.CHALLENGE] = challenge

            for (def in ACHIEVEMENTS) {
                if (def.id in unlocked) continue
                if (reached(def, values[def.metric])) unlocked[def.id] = w.start to w.id
            }
        }

        return ACHIEVEMENTS.map { def ->
            val u = unlocked[def.id]
            val v = values[def.metric]
            val progress = when {
                u != null -> 1f
                v == null -> 0f
                def.metric == AchievementMetric.RUN_5K_MINUTES -> if (v == Double.MAX_VALUE) 0f else (def.target / v).toFloat().coerceIn(0f, 0.99f)
                else -> (v / def.target).toFloat().coerceIn(0f, 0.99f)
            }
            AchievementState(def, u?.first, u?.second, progress)
        }
    }

    private fun reached(def: AchievementDef, value: Double?): Boolean {
        if (value == null) return false
        return if (def.metric == AchievementMetric.RUN_5K_MINUTES) value < def.target else value >= def.target
    }

    /** Conquistas liberadas por esta atividade. */
    fun achievementsUnlockedBy(snapshot: MotivationSnapshot, workoutId: Long) =
        snapshot.achievements.filter { it.unlockedBy == workoutId }

    // ---------------- Mesmo percurso ----------------

    private const val SAME_POINT_M = 200.0
    private const val SAME_MID_M = 300.0

    fun compareRoute(snapshot: MotivationSnapshot, workoutId: Long): RouteComparison? {
        val target = snapshot.workouts.firstOrNull { it.id == workoutId } ?: return null
        val te = snapshot.efforts[workoutId]?.takeIf { it.hasRoute } ?: return null
        if (target.distance < 300) return null
        val same = snapshot.workouts.filter { w ->
            if (w.end <= 0 || w.workoutTypeId != target.workoutTypeId) return@filter false
            if (w.id == target.id) return@filter true
            val e = snapshot.efforts[w.id]?.takeIf { it.hasRoute } ?: return@filter false
            abs(w.distance - target.distance) <= target.distance * 0.1 &&
                EffortStore.haversine(e.startLat, e.startLon, te.startLat, te.startLon) <= SAME_POINT_M &&
                EffortStore.haversine(e.endLat, e.endLon, te.endLat, te.endLon) <= SAME_POINT_M &&
                EffortStore.haversine(e.midLat, e.midLon, te.midLat, te.midLon) <= SAME_MID_M
        }
        if (same.size < 2) return null
        val ranking = same.sortedBy { it.activeDuration }
        return RouteComparison(ranking.indexOfFirst { it.id == workoutId } + 1, ranking.size, ranking)
    }

    // ---------------- Retrospectiva ----------------

    fun years(workouts: List<Workout>): List<Int> =
        workouts.filter { it.end > 0 }.map { yearOf(it.start) }.distinct().sortedDescending()

    fun yearReview(snapshot: MotivationSnapshot, year: Int): YearReview {
        val list = snapshot.workouts.filter { it.end > 0 && yearOf(it.start) == year }
        val months = MutableList(12) { 0.0 }
        for (w in list) months[Calendar.getInstance().apply { timeInMillis = w.start }.get(Calendar.MONTH)] += w.distance
        val bestMonthIndex = months.indices.maxByOrNull { months[it] }?.takeIf { months[it] > 0 }
        val fav = list.groupingBy { it.workoutTypeId }.eachCount().maxByOrNull { it.value }
        return YearReview(
            year = year,
            distance = list.sumOf { it.distance },
            count = list.size,
            activeMs = list.sumOf { it.activeDuration },
            kcal = list.sumOf { it.kcal },
            ascent = list.sumOf { snapshot.efforts[it.id]?.ascent ?: 0.0 },
            bestMonth = bestMonthIndex,
            bestMonthDistance = bestMonthIndex?.let { months[it] } ?: 0.0,
            monthDistances = months,
            longest = list.filter { it.distance > 0 }.maxByOrNull { it.distance },
            favoriteTypeId = fav?.key,
            favoriteTypeCount = fav?.value ?: 0,
            bestStreak = streak(list, list.maxOfOrNull { it.start } ?: 0L).best,
            activeDays = list.map { startOfDay(it.start) }.distinct().size,
        )
    }

    fun yearOf(t: Long) = Calendar.getInstance().apply { timeInMillis = t }.get(Calendar.YEAR)

    fun startOfMonth(t: Long): Long = Calendar.getInstance().apply {
        timeInMillis = startOfDay(t)
        set(Calendar.DAY_OF_MONTH, 1)
    }.timeInMillis

    /** Dias que faltam no mês, contando hoje. */
    fun daysLeftInMonth(now: Long = System.currentTimeMillis()): Int {
        val c = Calendar.getInstance().apply { timeInMillis = now }
        return c.getActualMaximum(Calendar.DAY_OF_MONTH) - c.get(Calendar.DAY_OF_MONTH) + 1
    }
}
