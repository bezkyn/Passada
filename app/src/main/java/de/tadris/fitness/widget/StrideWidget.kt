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
package de.tadris.fitness.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
import de.tadris.fitness.Instance
import de.tadris.fitness.R
import de.tadris.fitness.motivation.Motivation
import de.tadris.fitness.ui.passada.DAY_MS
import de.tadris.fitness.ui.passada.startOfDay
import de.tadris.fitness.ui.passada.startOfWeek
import java.text.NumberFormat

/** Widget da tela inicial: meta da semana (ou km da semana), sequência e passos de hoje. */
class StrideWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        Thread {
            try {
                render(context.applicationContext, manager, ids)
            } finally {
                pending.finish()
            }
        }.start()
    }

    companion object {

        /** Pede para todos os widgets se atualizarem (chamar fora da thread principal). */
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, StrideWidget::class.java))
            if (ids.isNotEmpty()) runCatching { render(context, manager, ids) }
        }

        private fun render(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val instance = Instance.getInstance(context)
            val prefs = instance.userPreferences
            val units = instance.distanceUnitUtils
            val now = System.currentTimeMillis()
            val workouts = instance.db.workoutDao().getWorkouts().filter { it.end > 0 }
            val weekStart = startOfWeek(now)
            val week = workouts.filter { it.start >= weekStart }.sumOf { it.distance }.toInt()
            val goal = prefs.weeklyGoalMeters
            val streak = Motivation.streak(workouts, now)
            val today = startOfDay(now)
            val steps = if (prefs.stepTrackingEnabled) instance.db.stepDao().getStepsBetween(today, today + DAY_MS) else -1

            val details = buildList {
                if (streak.current > 0) add(context.resources.getQuantityString(R.plurals.widget_streak, streak.current, streak.current))
                if (steps >= 0) add(context.getString(R.string.widget_steps, NumberFormat.getIntegerInstance().format(steps)))
            }.joinToString(" · ").ifEmpty { context.getString(R.string.widget_empty) }

            val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
            val click = launch?.let { PendingIntent.getActivity(context, 7, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT) }

            for (id in ids) {
                val views = RemoteViews(context.packageName, R.layout.widget_stride)
                if (goal > 0) {
                    views.setTextViewText(R.id.widget_label, context.getString(R.string.weekly_goal))
                    views.setTextViewText(R.id.widget_value, units.getDistanceWithoutUnit(week, true, 1) + " / " + units.getDistance(goal))
                    views.setProgressBar(R.id.widget_progress, 1000, ((week.toDouble() / goal) * 1000).toInt().coerceIn(0, 1000), false)
                } else {
                    views.setTextViewText(R.id.widget_label, context.getString(R.string.this_week))
                    views.setTextViewText(R.id.widget_value, units.getDistance(week))
                    views.setProgressBar(R.id.widget_progress, 1000, 0, false)
                }
                views.setTextViewText(R.id.widget_details, details)
                if (click != null) views.setOnClickPendingIntent(R.id.widget_root, click)
                manager.updateAppWidget(id, views)
            }
        }
    }
}
