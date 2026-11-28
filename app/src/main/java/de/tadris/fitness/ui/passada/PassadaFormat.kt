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

import android.content.Context
import de.tadris.fitness.Instance
import de.tadris.fitness.R
import de.tadris.fitness.data.Workout
import java.util.Calendar
import java.util.Date

const val DAY_MS = 24L * 60 * 60 * 1000

fun startOfDay(t: Long): Long = Calendar.getInstance().apply {
    timeInMillis = t
    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
}.timeInMillis

/** Segunda-feira 00:00 da semana de [t] (semana começa na segunda, como na proposta). */
fun startOfWeek(t: Long): Long {
    val c = Calendar.getInstance().apply { timeInMillis = startOfDay(t) }
    val dow = c.get(Calendar.DAY_OF_WEEK) // domingo = 1
    val back = if (dow == Calendar.SUNDAY) 6 else dow - Calendar.MONDAY
    c.add(Calendar.DAY_OF_YEAR, -back)
    return c.timeInMillis
}

/** "Hoje, 18:11", "Ontem, 07:30" ou "Sex, 27 nov · 18:11". */
fun friendlyWhen(context: Context, start: Long): String {
    val utils = Instance.getInstance(context).userDateTimeUtils
    val time = utils.formatTime(Date(start))
    val today = startOfDay(System.currentTimeMillis())
    return when {
        start >= today -> context.getString(R.string.today) + ", " + time
        start >= today - DAY_MS -> context.getString(R.string.yesterday) + ", " + time
        else -> utils.format(Date(start), "EEE, d MMM").replaceFirstChar { it.uppercase() } + " · " + time
    }
}

/** "Caminhada · 2º dia": tipo + primeira linha do comentário (que funciona como nome). */
fun workoutTitle(context: Context, w: Workout): String {
    val type = w.getWorkoutType(context).title
    val name = w.comment?.lineSequence()?.firstOrNull()?.trim()?.takeIf { it.isNotEmpty() }
    return if (name != null) "$type · $name" else type
}

/** "51 min" ou "1 h 12 min". */
fun shortDuration(ms: Long): String {
    val totalMin = (ms / 60000).toInt()
    val h = totalMin / 60
    val m = totalMin % 60
    return if (h > 0) "$h h ${m} min" else "$m min"
}
