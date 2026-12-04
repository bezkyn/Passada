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
package de.tadris.fitness

import de.tadris.fitness.data.RouteSample
import de.tadris.fitness.data.WorkoutPause
import de.tadris.fitness.util.SportsMath
import de.tadris.fitness.util.SportsMath.GpsVerdict
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Testes dos cálculos corrigidos na auditoria (GPS-01, CALC-01, CALC-03, CALC-06). */
class SportsMathTest {

    // ~111 m por milésimo de grau de latitude
    private fun sample(t: Long, lat: Double, lon: Double = 0.0, ele: Double = 0.0) =
        RouteSample(workoutId = 1, timestamp = t, relativeTime = t, latitude = lat, longitude = lon,
            elevation = ele, elevationMSL = ele, speed = 0.0, pressure = -1f)

    // ---- GPS-01 ----

    @Test
    fun lowAccuracyPointIsRejected() {
        val v = SportsMath.judgeGpsPoint(40f, 20.0, 5_000, 10, 500, 8.0)
        assertEquals(GpsVerdict.LOW_ACCURACY, v)
    }

    @Test
    fun impossibleJumpIsRejected() {
        // 500 m em 1 s caminhando
        val v = SportsMath.judgeGpsPoint(5f, 500.0, 1_000, 10, 500, SportsMath.maxPlausibleSpeed("walking"))
        assertEquals(GpsVerdict.IMPOSSIBLE_JUMP, v)
    }

    @Test
    fun longGapAfterSignalLossIsAccepted() {
        // 2 km em 5 min sem sinal: plausível, não é salto
        val v = SportsMath.judgeGpsPoint(5f, 2_000.0, 300_000, 10, 500, 8.0)
        assertEquals(GpsVerdict.ACCEPT, v)
    }

    @Test
    fun normalPointIsAccepted() {
        assertEquals(GpsVerdict.ACCEPT, SportsMath.judgeGpsPoint(6f, 15.0, 5_000, 10, 500, 8.0))
        assertEquals(GpsVerdict.ACCEPT, SportsMath.judgeGpsPoint(null, null, null, 10, 500, 8.0))
        assertEquals(GpsVerdict.TOO_CLOSE, SportsMath.judgeGpsPoint(6f, 5.0, 5_000, 10, 500, 8.0))
    }

    @Test
    fun noisyStandstillAddsAlmostNoDistance() {
        // Parado com ruído de até 40 m de precisão: todos os pontos ruins são descartados
        var accepted = 0
        repeat(60) { i ->
            val acc = if (i % 2 == 0) 40f else 45f
            if (SportsMath.judgeGpsPoint(acc, 18.0, 5_000, 10, 500, 8.0) == GpsVerdict.ACCEPT) accepted++
        }
        assertEquals(0, accepted)
    }

    // ---- CALC-01 ----

    @Test
    fun distanceSkipsManualPause() {
        val a = sample(0, 0.000)
        val b = sample(10_000, 0.001)            // ~111 m
        val c = sample(100_000, 0.019)           // depois da pausa, ~2 km adiante
        val d = sample(110_000, 0.020)           // ~111 m
        val pause = WorkoutPause(workoutId = 1, startDate = 20_000, endDate = 90_000, userInitiated = true)
        val withPause = SportsMath.distance(listOf(a, b, c, d), listOf(pause))
        val withoutPause = SportsMath.distance(listOf(a, b, c, d), emptyList())
        assertEquals(222.0, withPause, 3.0)
        assertTrue(withoutPause > 2_000)
    }

    @Test
    fun autoPauseDistanceStillCounts() {
        val a = sample(0, 0.000)
        val b = sample(60_000, 0.001)
        val auto = WorkoutPause(workoutId = 1, startDate = 10_000, endDate = 50_000, userInitiated = false)
        assertEquals(111.0, SportsMath.distance(listOf(a, b), listOf(auto)), 2.0)
    }

    // ---- CALC-03 / CALC-06 ----

    @Test
    fun noiseDoesNotCountAsAscent() {
        val values = List(200) { i -> 800.0 + if (i % 2 == 0) 0.9 else -0.9 }
        val (ascent, descent) = SportsMath.ascentDescent(values)
        assertEquals(0.0, ascent, 0.001)
        assertEquals(0.0, descent, 0.001)
    }

    @Test
    fun realClimbIsCounted() {
        val values = List(101) { i -> 100.0 + i } // sobe 100 m
        val (ascent, _) = SportsMath.ascentDescent(values)
        assertEquals(100.0, ascent, 0.001) // confirmada a subida, ela conta inteira
    }

    @Test
    fun gpsNoiseBelowTenMetersIsIgnored() {
        // altitude de GPS oscilando até ±4,5 m (9 m de pico a pico) em terreno plano
        val values = List(300) { i -> 600.0 + 3 * kotlin.math.sin(i / 3.0) + if (i % 2 == 0) 1.5 else -1.5 }
        val (ascent, descent) = SportsMath.ascentDescent(values, SportsMath.ASCENT_BAND_GPS_M)
        assertEquals(0.0, ascent, 0.001)
        assertEquals(0.0, descent, 0.001)
    }

    @Test
    fun gpsClimbAboveTenMetersCountsFully() {
        val up = List(31) { i -> 100.0 + i }          // sobe 30 m
        val down = List(31) { i -> 130.0 - i }        // desce 30 m
        val (ascent, descent) = SportsMath.ascentDescent(up + down, SportsMath.ASCENT_BAND_GPS_M)
        assertEquals(30.0, ascent, 0.001)
        assertEquals(30.0, descent, 0.001)
    }

    @Test
    fun smallHillsBelowGpsThresholdAreIgnored() {
        // morrinhos de 6 m: com barômetro contam, só com GPS não
        val values = List(200) { i -> 50.0 + 3 * kotlin.math.sin(i / 10.0) }
        assertTrue(SportsMath.ascentDescent(values, SportsMath.ASCENT_BAND_M).first > 15.0)
        assertEquals(0.0, SportsMath.ascentDescent(values, SportsMath.ASCENT_BAND_GPS_M).first, 0.001)
    }

    @Test
    fun bandDependsOnPressure() {
        assertEquals(2.0, SportsMath.ascentBand(hasPressure = true), 0.0)
        assertEquals(10.0, SportsMath.ascentBand(hasPressure = false), 0.0)
    }

    @Test
    fun liveTrackerMatchesFinalCalculation() {
        val values = List(300) { i -> 50.0 + 20 * kotlin.math.sin(i / 15.0) }
        val tracker = SportsMath.AscentTracker()
        values.forEach { tracker.add(it) }
        val (ascent, descent) = SportsMath.ascentDescent(values)
        assertEquals(ascent, tracker.ascent, 1e-9)
        assertEquals(descent, tracker.descent, 1e-9)
    }

    @Test
    fun smoothingNeverProducesNaN() {
        assertEquals(listOf(10.0), SportsMath.smooth(listOf(10.0), 7))
        assertTrue(SportsMath.smooth(emptyList(), 7).isEmpty())
        val two = SportsMath.smooth(listOf(10.0, 20.0), 7)
        assertEquals(listOf(15.0, 15.0), two)
        assertFalse(SportsMath.smooth(List(15) { it.toDouble() }, 7).any { it.isNaN() })
    }

    @Test
    fun smoothingIsSymmetric() {
        // Rampa: a média centrada de uma reta é a própria reta no meio
        val ramp = List(21) { it.toDouble() }
        assertEquals(10.0, SportsMath.smooth(ramp, 5)[10], 1e-9)
    }
}
