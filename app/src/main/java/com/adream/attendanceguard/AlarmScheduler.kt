package com.adream.attendanceguard

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.work.BackoffPolicy
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object AlarmScheduler {
    const val EXTRA_ID = "checkpoint_id"
    const val EXTRA_TRIGGER_AT = "trigger_at"
    const val ACTION_CHECK = "com.adream.attendanceguard.action.CHECK"
    const val ACTION_SNOOZE = "com.adream.attendanceguard.action.SNOOZE"
    const val ACTION_STOP = "com.adream.attendanceguard.action.STOP"

    fun scheduleAll(context: Context) {
        CheckPointStore(context).all().filter { it.enabled }.forEach { scheduleNext(context, it) }
    }

    fun scheduleNext(context: Context, checkPoint: CheckPoint) {
        if (!checkPoint.enabled) {
            cancel(context, checkPoint.id)
            return
        }
        val workdayCalendar = if (checkPoint.repeatMode == RepeatMode.WORKDAYS) {
            HolidayCalendarStore(context).current()
        } else {
            null
        }
        val triggerAt = ScheduleTime.nextTrigger(
            hour = checkPoint.hour,
            minute = checkPoint.minute,
            shouldRun = { date -> workdayCalendar?.isWorkday(date) ?: true },
        )
        val intent = Intent(context, CheckAlarmReceiver::class.java).apply {
            action = ACTION_CHECK
            data = Uri.parse("attendanceguard://checkpoint/${checkPoint.id}/daily")
            putExtra(EXTRA_ID, checkPoint.id)
            putExtra(EXTRA_TRIGGER_AT, triggerAt)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode(checkPoint.id, 0),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val canUseExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        if (canUseExact) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }
    }

    fun snooze(context: Context, id: Long, minutes: Int = 10) {
        val triggerAt = System.currentTimeMillis() + minutes * 60_000L
        val intent = Intent(context, CheckAlarmReceiver::class.java).apply {
            action = ACTION_SNOOZE
            data = Uri.parse("attendanceguard://checkpoint/$id/snooze")
            putExtra(EXTRA_ID, id)
            putExtra(EXTRA_TRIGGER_AT, triggerAt)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode(id, 1),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val canUseExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        if (canUseExact) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }
    }

    fun cancel(context: Context, id: Long) {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        for ((action, suffix, requestSuffix) in listOf(
            Triple(ACTION_CHECK, "daily", 0),
            Triple(ACTION_SNOOZE, "snooze", 1),
        )) {
            val intent = Intent(context, CheckAlarmReceiver::class.java).apply {
                this.action = action
                data = Uri.parse("attendanceguard://checkpoint/$id/$suffix")
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode(id, requestSuffix),
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }
    }

    fun enqueueCheck(context: Context, id: Long, triggerAt: Long) {
        val data = Data.Builder()
            .putLong(EXTRA_ID, id)
            .putLong(EXTRA_TRIGGER_AT, triggerAt)
            .build()
        val request = OneTimeWorkRequestBuilder<CheckWorker>()
            .setInputData(data)
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 2, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork("attendance-check-$id", ExistingWorkPolicy.REPLACE, request)
    }

    private fun requestCode(id: Long, suffix: Int): Int = ((id xor (id ushr 32)).toInt() and 0x3fffffff) * 2 + suffix
}
