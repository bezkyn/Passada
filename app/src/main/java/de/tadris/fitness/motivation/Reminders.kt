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

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import de.tadris.fitness.Instance
import de.tadris.fitness.R
import de.tadris.fitness.ui.passada.DAY_MS
import de.tadris.fitness.ui.passada.startOfDay
import de.tadris.fitness.ui.passada.startOfWeek
import java.util.Calendar

/**
 * Lembretes locais (sem servidor): hora de treinar, sequência em risco e meta de passos.
 * Cada lembrete agenda só o próximo disparo; o receptor confere a condição, avisa e reagenda.
 */
object Reminders {

    const val CHANNEL = "reminders"
    const val ACTION_TRAIN = "app.passada.action.REMINDER_TRAIN"
    const val ACTION_STREAK = "app.passada.action.REMINDER_STREAK"
    const val ACTION_STEPS = "app.passada.action.REMINDER_STEPS"

    private const val STREAK_DAY = Calendar.SATURDAY
    private const val STREAK_MINUTES = 18 * 60
    private const val STEPS_MINUTES = 19 * 60
    const val STEPS_MARGIN = 2_000

    fun scheduleAll(context: Context) {
        val prefs = Instance.getInstance(context).userPreferences
        val now = System.currentTimeMillis()
        val trainDays = parseDays(prefs.reminderTrainDays)
        set(context, ACTION_TRAIN, if (prefs.reminderTrainEnabled && trainDays.isNotEmpty()) nextTime(now, trainDays, prefs.reminderTrainMinutes) else null)
        set(context, ACTION_STREAK, if (prefs.reminderStreakEnabled) nextTime(now, setOf(STREAK_DAY), STREAK_MINUTES) else null)
        set(context, ACTION_STEPS, if (prefs.reminderStepsEnabled) nextTime(now, (1..7).toSet(), STEPS_MINUTES) else null)
    }

    fun parseDays(value: String): Set<Int> = value.split(',').mapNotNull { it.trim().toIntOrNull() }.filter { it in 1..7 }.toSet()

    /** Próximo horário (depois de [now]) num dos [days] (Calendar.DAY_OF_WEEK) às [minutes]. */
    fun nextTime(now: Long, days: Set<Int>, minutes: Int): Long? {
        if (days.isEmpty()) return null
        val c = Calendar.getInstance().apply { timeInMillis = startOfDay(now) }
        repeat(8) {
            val candidate = (c.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, minutes / 60)
                set(Calendar.MINUTE, minutes % 60)
            }
            if (candidate.get(Calendar.DAY_OF_WEEK) in days && candidate.timeInMillis > now + 30_000) return candidate.timeInMillis
            c.add(Calendar.DAY_OF_YEAR, 1)
        }
        return null
    }

    private fun pending(context: Context, action: String): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).setAction(action)
        return PendingIntent.getBroadcast(context, action.hashCode(), intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun set(context: Context, action: String, time: Long?) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = pending(context, action)
        am.cancel(pi)
        if (time != null) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pi)
    }

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL, context.getString(R.string.reminders_channel), NotificationManager.IMPORTANCE_DEFAULT)
            channel.description = context.getString(R.string.reminders_channel_description)
            context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    /** Confere a condição do lembrete e mostra a notificação se fizer sentido. */
    fun handle(context: Context, action: String) {
        val instance = Instance.getInstance(context)
        val prefs = instance.userPreferences
        val dao = instance.db.workoutDao()
        val now = System.currentTimeMillis()
        val workouts = dao.getWorkouts().filter { it.end > 0 }
        when (action) {
            ACTION_TRAIN -> {
                if (!prefs.reminderTrainEnabled) return
                val today = startOfDay(now)
                if (workouts.any { it.start >= today }) return
                val weekStart = startOfWeek(now)
                val weekDistance = workouts.filter { it.start >= weekStart }.sumOf { it.distance }
                val goal = prefs.weeklyGoalMeters
                val text = if (goal > 0 && weekDistance < goal) {
                    context.getString(R.string.reminder_train_text_goal, instance.distanceUnitUtils.getDistance((goal - weekDistance).toInt()))
                } else context.getString(R.string.reminder_train_text)
                notify(context, 1, context.getString(R.string.reminder_train_title), text)
            }
            ACTION_STREAK -> {
                if (!prefs.reminderStreakEnabled) return
                val streak = Motivation.streak(workouts, now)
                if (streak.thisWeekActive || streak.current == 0) return
                notify(
                    context, 2,
                    context.resources.getQuantityString(R.plurals.reminder_streak_title, streak.current, streak.current),
                    context.getString(R.string.reminder_streak_text),
                )
            }
            ACTION_STEPS -> {
                if (!prefs.reminderStepsEnabled || !prefs.stepTrackingEnabled) return
                val today = startOfDay(now)
                val steps = instance.db.stepDao().getStepsBetween(today, today + DAY_MS)
                val missing = prefs.dailyStepGoal - steps
                if (missing <= STEPS_MARGIN) return
                notify(context, 3, context.getString(R.string.reminder_steps_title), context.getString(R.string.reminder_steps_text, missing))
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun notify(context: Context, id: Int, title: String, text: String) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        createChannel(context)
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
        val contentIntent = launch?.let { PendingIntent.getActivity(context, 100 + id, it, PendingIntent.FLAG_IMMUTABLE) }
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setColor(0xFFFF4B3E.toInt())
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()
        runCatching { manager.notify(2000 + id, notification) }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val app = context.applicationContext
        val pending = goAsync()
        Thread {
            try {
                if (action.startsWith("app.passada.action.REMINDER_")) runCatching { Reminders.handle(app, action) }
                Reminders.scheduleAll(app)
            } finally {
                pending.finish()
            }
        }.start()
    }
}
