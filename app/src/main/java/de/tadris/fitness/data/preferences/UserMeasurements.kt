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

package de.tadris.fitness.data.preferences

import android.content.Context
import de.tadris.fitness.Instance

/**
 * @property weight Weight in kg
 * @property stepLength Step length in m
 */
data class UserMeasurements(
    val weight: Int,
    val stepLength: Float,
    /** Idade em anos (null = não informada). */
    val age: Int? = null,
    /** Altura em cm (null = não informada). */
    val heightCm: Int? = null,
    /** "f", "m" ou "" (não informado). */
    val sex: String = "",
) {

    /**
     * Fator que corrige o MET padrão (3,5 ml/kg/min de repouso) pelo metabolismo de repouso
     * desta pessoa (Mifflin-St Jeor), quando idade e altura são conhecidas. Sem esses dados, 1.
     */
    val metCorrection: Double
        get() {
            val a = age ?: return 1.0
            val h = heightCm ?: return 1.0
            if (weight <= 0 || a !in 10..100 || h !in 100..250) return 1.0
            val sexTerm = when (sex) { "m" -> 5.0; "f" -> -161.0; else -> -78.0 }
            val rmrKcalPerDay = 10.0 * weight + 6.25 * h - 5.0 * a + sexTerm
            // kcal/dia -> ml de O2 por kg por minuto (1 L de O2 ≈ 5 kcal)
            val rmrMlKgMin = rmrKcalPerDay / 1440.0 / 5.0 * 1000.0 / weight
            if (rmrMlKgMin <= 0) return 1.0
            return (3.5 / rmrMlKgMin).coerceIn(0.7, 1.3)
        }


    companion object {

        val DEFAULT = UserMeasurements(80, 0.8f) // e.g. for testing

        @JvmStatic
        fun from(context: Context) = Instance.getInstance(context).userPreferences.measurements

    }

}