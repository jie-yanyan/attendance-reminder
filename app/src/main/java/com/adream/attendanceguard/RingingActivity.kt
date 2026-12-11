package com.adream.attendanceguard

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class RingingActivity : AppCompatActivity() {
    private var checkpointId: Long = -1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        setContentView(R.layout.activity_ringing)

        checkpointId = intent.getLongExtra(AlarmScheduler.EXTRA_ID, -1L)
        val name = intent.getStringExtra("name") ?: "打卡检查"
        val lookback = intent.getIntExtra("lookback", 0)
        findViewById<TextView>(R.id.ringingTitle).text = if (checkpointId == -1L) "响铃测试" else "未检测到打卡记录"
        findViewById<TextView>(R.id.ringingDetail).text = if (checkpointId == -1L) {
            "当前使用系统闹钟音频通道；点击停止即可结束测试。"
        } else {
            "$name\n之前 $lookback 分钟内没有考勤或签到记录"
        }
        findViewById<Button>(R.id.stopRinging).setOnClickListener { stopAndFinish() }
        findViewById<Button>(R.id.snoozeRinging).apply {
            if (checkpointId == -1L) {
                visibility = android.view.View.GONE
            } else {
                setOnClickListener {
                    AlarmScheduler.snooze(this@RingingActivity, checkpointId)
                    stopAndFinish()
                }
            }
        }
        AlarmRingtone.start(this)
    }

    private fun stopAndFinish() {
        AlarmRingtone.stop()
        AlarmNotifier.cancel(this, checkpointId)
        finish()
    }

    override fun onDestroy() {
        AlarmRingtone.stop()
        super.onDestroy()
    }
}
