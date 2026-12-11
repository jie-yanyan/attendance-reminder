package com.adream.attendanceguard

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

class CheckWorker(
    context: Context,
    parameters: WorkerParameters,
) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        val id = inputData.getLong(AlarmScheduler.EXTRA_ID, -1L)
        val triggerAt = inputData.getLong(AlarmScheduler.EXTRA_TRIGGER_AT, System.currentTimeMillis())
        val store = CheckPointStore(applicationContext)
        val checkPoint = store.find(id) ?: return Result.success()

        val records = try {
            withContext(Dispatchers.IO) { AttendanceApi.query(store.employeeId) }
        } catch (error: IOException) {
            return if (runAttemptCount < 2) {
                Result.retry()
            } else {
                AlarmNotifier.showUnknown(applicationContext, checkPoint, "网络异常，已重试仍无法确认")
                Result.success()
            }
        } catch (error: Exception) {
            AlarmNotifier.showUnknown(applicationContext, checkPoint, error.message ?: "查询失败")
            return Result.success()
        }

        return when (RecordMatcher.evaluate(records, triggerAt, checkPoint.lookbackMinutes)) {
            RecordMatcher.Result.MATCH -> {
                AlarmNotifier.showPassed(applicationContext, checkPoint)
                Result.success()
            }
            RecordMatcher.Result.MISS -> {
                AlarmNotifier.showMissed(applicationContext, checkPoint)
                Result.success()
            }
            RecordMatcher.Result.UNKNOWN -> {
                AlarmNotifier.showUnknown(applicationContext, checkPoint, "记录时间或检查范围无法确认")
                Result.success()
            }
        }
    }
}
