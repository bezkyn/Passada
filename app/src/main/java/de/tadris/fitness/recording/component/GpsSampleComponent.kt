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

package de.tadris.fitness.recording.component

import de.tadris.fitness.util.SportsMath
import android.location.Location
import de.tadris.fitness.data.RouteSample
import de.tadris.fitness.recording.RecorderService
import de.tadris.fitness.recording.RecordingState
import de.tadris.fitness.recording.component.GpsComponent.Companion.locationToLatLong
import de.tadris.fitness.recording.event.LocationChangeEvent
import de.tadris.fitness.recording.event.PressureChangeEvent
import de.tadris.fitness.recording.event.RouteSampleEvent
import de.tadris.fitness.util.LocationUtils
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
import kotlin.math.abs

class GpsSampleComponent : RecorderServiceComponent {

    private var minDistance = 10
    private var maxSpeed = 50.0
    private var rejected = 0

    private lateinit var service: RecorderService
    private var lastSample: RouteSample? = null
    private var lastPressure: Float = -1f

    override fun register(service: RecorderService) {
        this.service = service
        minDistance = service.stateHolder.workoutType.minDistance
        maxSpeed = SportsMath.maxPlausibleSpeed(service.stateHolder.workoutType.id)
        EventBus.getDefault().register(this)
    }

    override fun unregister() {
        EventBus.getDefault().unregister(this)
        if (rejected > 0) de.tadris.fitness.util.WorkoutLogger.log("GpsSampleComponent", "Pontos de GPS descartados pelo filtro: $rejected")
    }

    @Subscribe
    fun onPressureChanged(e: PressureChangeEvent) {
        this.lastPressure = e.pressure
    }

    // Em segundo plano: a gravação no banco não roda mais na thread principal (auditoria PERF-01)
    @Subscribe(threadMode = ThreadMode.BACKGROUND)
    fun onLocationChanged(e: LocationChangeEvent) {
        val location = e.location
        val lastSample = this.lastSample
        // Filtro de qualidade: descarta pontos imprecisos e saltos impossíveis (auditoria GPS-01)
        val verdict = SportsMath.judgeGpsPoint(
            accuracy = if (location.hasAccuracy()) location.accuracy else null,
            distanceFromLast = lastSample?.let { abs(locationToLatLong(location).vincentyDistance(it.toLatLong())) },
            timeFromLastMs = lastSample?.let { abs(LocationUtils.getTimeFor(location) - it.timestamp) },
            minDistance = minDistance,
            minTimeMs = RecorderService.MIN_DURATION_DIFF,
            maxSpeed = maxSpeed,
        )
        if (verdict != SportsMath.GpsVerdict.ACCEPT) {
            if (verdict != SportsMath.GpsVerdict.TOO_CLOSE) rejected++
            return
        }

        if (service.stateHolder.state == RecordingState.RUNNING ||
            service.stateHolder.state == RecordingState.AUTO_PAUSE
        ) {
            val sample = createSampleFromLocation(location)
            saveSample(sample)
            EventBus.getDefault().post(RouteSampleEvent(sample))
            this.lastSample = sample
        }
    }

    private fun createSampleFromLocation(location: Location) = RouteSample(
        service.stateHolder.workoutId,
        0,
        LocationUtils.getTimeFor(location),
        service.stateHolder.relativeTime,
        location.latitude,
        location.longitude,
        location.altitude,
        0.0,
        location.speed.toDouble(),
        lastPressure
    )

    private fun saveSample(sample: RouteSample) {
        service.instance.db.workoutDao().insertSample(sample)
    }

}