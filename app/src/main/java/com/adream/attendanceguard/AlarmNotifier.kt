package com.adream.attendanceguard

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

object AlarmNotifier {
    private const val ALARM_CHANNEL = "missed_attendance_alarm"
    private const val STATUS_CHANNEL = "attendance_check_status"

    fun createChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        val alarmChannel = NotificationChannel(ALARM_CHANNEL, "未打卡响铃", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "检查范围内没有考勤或签到记录时提醒"
            setSound(
                alarmSound,
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            enableVibration(true)
            lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
        }
        val statusChannel = NotificationChannel(STATUS_CHANNEL, "查询状态", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "网络或数据异常导致无法确认时提示，不作为未打卡"
        }
        manager.createNotificationChannels(listOf(alarmChannel, statusChannel))
    }

    fun showMissed(context: Context, checkPoint: CheckPoint) {
        val ringingIntent = Intent(context, RingingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(AlarmScheduler.EXTRA_ID, checkPoint.id)
            putExtra("name", checkPoint.displayName)
            putExtra("lookback", checkPoint.lookbackMinutes)
        }
        val fullScreen = PendingIntent.getActivity(
            context,
            notificationId(checkPoint.id),
            ringingIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stop = actionIntent(context, checkPoint.id, AlarmScheduler.ACTION_STOP, 10)
        val snooze = actionIntent(context, checkPoint.id, AlarmScheduler.ACTION_SNOOZE, 11)
        val notification = NotificationCompat.Builder(context, ALARM_CHANNEL)
            .setSmallIcon(R.drawable.ic_alarm)
            .setContentTitle("未检测到打卡记录")
            .setContentText("${checkPoint.displayName}：之前 ${checkPoint.lookbackMinutes} 分钟内无考勤或签到")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreen)
            .setFullScreenIntent(fullScreen, true)
            .addAction(R.drawable.ic_alarm, "停止响铃", stop)
            .addAction(R.drawable.ic_alarm, "10 分钟后重查", snooze)
            .build()
        NotificationManagerCompat.from(context).notify(notificationId(checkPoint.id), notification)
    }

    fun showPassed(context: Context, checkPoint: CheckPoint) {
        val detail = "${checkPoint.displayName}：之前 ${checkPoint.lookbackMinutes} 分钟内已检测到考勤或签到"
        val notification = NotificationCompat.Builder(context, STATUS_CHANNEL)
            .setSmallIcon(R.drawable.ic_alarm)
            .setContentTitle("打卡检查已通过")
            .setContentText(detail)
            .setStyle(NotificationCompat.BigTextStyle().bigText(detail))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(notificationId(checkPoint.id) + 1000, notification)
    }

    fun showUnknown(context: Context, checkPoint: CheckPoint, detail: String) {
        val notification = NotificationCompat.Builder(context, STATUS_CHANNEL)
            .setSmallIcon(R.drawable.ic_alarm)
            .setContentTitle("打卡状态未知")
            .setContentText("${checkPoint.displayName}：$detail")
            .setStyle(NotificationCompat.BigTextStyle().bigText("${checkPoint.displayName}：$detail\n本次不会按未打卡响铃。"))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(notificationId(checkPoint.id) + 1000, notification)
    }

    fun cancel(context: Context, id: Long) {
        NotificationManagerCompat.from(context).cancel(notificationId(id))
    }

    private fun actionIntent(context: Context, id: Long, action: String, suffix: Int): PendingIntent {
        val intent = Intent(context, CheckAlarmReceiver::class.java).apply {
            this.action = action
            data = Uri.parse("attendanceguard://notification/$id/$action")
            putExtra(AlarmScheduler.EXTRA_ID, id)
        }
        return PendingIntent.getBroadcast(
            context,
            notificationId(id) + suffix,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun notificationId(id: Long): Int = 20_000 + ((id xor (id ushr 32)).toInt() and 0x0fff)
}
