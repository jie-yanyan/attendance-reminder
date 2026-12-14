package com.adream.attendanceguard

import android.app.Application

class AttendanceGuardApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AlarmNotifier.createChannels(this)
        HolidaySyncWorker.enqueue(this)
    }
}
