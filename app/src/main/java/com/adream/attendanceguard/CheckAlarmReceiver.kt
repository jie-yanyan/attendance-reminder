package com.adream.attendanceguard

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class CheckAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(AlarmScheduler.EXTRA_ID, -1L)
        when (intent.action) {
            AlarmScheduler.ACTION_CHECK -> {
                val checkPoint = CheckPointStore(context).find(id) ?: return
                if (checkPoint.enabled) {
                    AlarmScheduler.scheduleNext(context, checkPoint)
                    AlarmScheduler.enqueueCheck(
                        context,
                        id,
                        intent.getLongExtra(AlarmScheduler.EXTRA_TRIGGER_AT, System.currentTimeMillis()),
                    )
                }
            }
            AlarmScheduler.ACTION_SNOOZE -> {
                AlarmNotifier.cancel(context, id)
                AlarmRingtone.stop()
                AlarmScheduler.enqueueCheck(context, id, System.currentTimeMillis())
            }
            AlarmScheduler.ACTION_STOP -> {
                AlarmNotifier.cancel(context, id)
                AlarmRingtone.stop()
            }
        }
    }
}
