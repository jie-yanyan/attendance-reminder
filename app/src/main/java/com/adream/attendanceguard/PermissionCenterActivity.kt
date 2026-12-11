package com.adream.attendanceguard

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton

class PermissionCenterActivity : AppCompatActivity() {
    private lateinit var container: LinearLayout

    private data class SettingItem(
        val title: String,
        val description: String,
        val status: String,
        val granted: Boolean?,
        val action: () -> Unit,
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_permission_center)
        container = findViewById(R.id.permissionContainer)
    }

    override fun onResume() {
        super.onResume()
        refreshItems()
    }

    private fun refreshItems() {
        container.removeAllViews()
        settingItems().forEach { item ->
            val view = layoutInflater.inflate(R.layout.item_permission_setting, container, false)
            view.findViewById<TextView>(R.id.permissionTitle).text = item.title
            view.findViewById<TextView>(R.id.permissionDescription).text = item.description
            view.findViewById<TextView>(R.id.permissionStatus).apply {
                text = item.status
                val color = when (item.granted) {
                    true -> R.color.success
                    false -> R.color.error
                    null -> R.color.muted
                }
                setTextColor(ContextCompat.getColor(this@PermissionCenterActivity, color))
            }
            view.findViewById<MaterialButton>(R.id.permissionAction).setOnClickListener {
                runCatching { item.action() }.onFailure { error ->
                    Log.w("AttendanceGuard", "权限设置操作失败：${item.title}", error)
                    Toast.makeText(this, "无法打开设置，请在应用详情中手动查找", Toast.LENGTH_LONG).show()
                }
            }
            container.addView(view)
        }
    }

    private fun settingItems(): List<SettingItem> {
        val notificationsAllowed = NotificationManagerCompat.from(this).areNotificationsEnabled() &&
            (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED)
        val fullScreenAllowed = Build.VERSION.SDK_INT < 34 ||
            getSystemService(NotificationManager::class.java).canUseFullScreenIntent()
        val exactAlarmAllowed = Build.VERSION.SDK_INT < 31 ||
            getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
        val batteryUnrestricted = getSystemService(PowerManager::class.java)
            .isIgnoringBatteryOptimizations(packageName)

        return listOf(
            SettingItem(
                "自启动",
                "允许开机后恢复每日检查。请在厂商的自启动、启动管理或关联启动页面允许本 App。",
                "需手动确认",
                null,
            ) { openAutoStart() },
            SettingItem(
                "省电策略：无限制",
                "允许系统在后台按时执行检查。设置后仍建议保持 App 未被强制停止。",
                if (batteryUnrestricted) "无限制" else "未设置无限制",
                batteryUnrestricted,
            ) { openBatterySettings() },
            SettingItem(
                "后台联网",
                "请允许后台数据或后台联网；开启流量节省程序时，也需要将本 App 加入放行列表。",
                "需手动确认",
                null,
            ) { openBackgroundDataSettings() },
            SettingItem(
                "通知权限",
                "用于发送检查通过、状态未知和未打卡提醒。",
                if (notificationsAllowed) "已允许" else "未允许",
                notificationsAllowed,
            ) { openNotificationSettings() },
            SettingItem(
                "全屏通知",
                "允许未打卡提醒在锁屏等场景下打开全屏响铃页面；亮屏时系统仍可能只显示横幅。",
                if (fullScreenAllowed) "已允许" else "未允许",
                fullScreenAllowed,
            ) { openFullScreenSettings() },
            SettingItem(
                "后台弹出界面",
                "部分品牌需要单独允许后台弹出界面，通常位于应用权限管理或其他权限中。",
                "需手动确认",
                null,
            ) { openBackgroundPopupSettings() },
            SettingItem(
                "锁屏显示",
                "请在通知或锁屏设置中允许本 App 显示提醒，并允许未打卡通知在锁屏上可见。",
                "需手动确认",
                null,
            ) { openLockScreenSettings() },
            SettingItem(
                "精确闹钟／闹钟和提醒",
                "用于按检查点指定的时间唤醒 App，避免系统合并或延迟普通闹钟。",
                if (exactAlarmAllowed) "已允许" else "未允许",
                exactAlarmAllowed,
            ) { openExactAlarmSettings() },
        )
    }

    private fun openAutoStart() {
        val candidates = listOf(
            componentIntent("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
            componentIntent("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
            componentIntent("com.hihonor.systemmanager", "com.hihonor.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
            componentIntent("com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity"),
            componentIntent("com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity"),
            componentIntent("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"),
            componentIntent("com.oneplus.security", "com.oneplus.security.chainlaunch.ChainLaunchAppListActivity"),
            appDetailsIntent(),
        )
        openCandidates(candidates)
    }

    private fun openBatterySettings() {
        openCandidates(
            listOf(
                Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, packageUri()),
                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
                appDetailsIntent(),
            ),
        )
    }

    private fun openBackgroundDataSettings() {
        openCandidates(
            listOf(
                Intent(Settings.ACTION_DATA_USAGE_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName),
                appDetailsIntent(),
                Intent(Settings.ACTION_WIRELESS_SETTINGS),
            ),
        )
    }

    private fun openNotificationSettings() {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 200)
            return
        }
        openCandidates(listOf(notificationSettingsIntent(), appDetailsIntent()))
    }

    private fun openFullScreenSettings() {
        val candidates = mutableListOf<Intent>()
        if (Build.VERSION.SDK_INT >= 34) {
            candidates += Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, packageUri())
        }
        candidates += notificationSettingsIntent()
        candidates += appDetailsIntent()
        openCandidates(candidates)
    }

    private fun openBackgroundPopupSettings() {
        val candidates = mutableListOf<Intent>()
        if (Build.MANUFACTURER.contains("xiaomi", ignoreCase = true)) {
            candidates += Intent("miui.intent.action.APP_OPEN_EDITOR")
                .putExtra("extra_package_name", packageName)
                .putExtra("extra_package_uid", applicationInfo.uid)
        }
        candidates += appDetailsIntent()
        candidates += notificationSettingsIntent()
        openCandidates(candidates)
    }

    private fun openLockScreenSettings() {
        openCandidates(listOf(notificationSettingsIntent(), appDetailsIntent()))
    }

    private fun openExactAlarmSettings() {
        val candidates = mutableListOf<Intent>()
        if (Build.VERSION.SDK_INT >= 31) {
            candidates += Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, packageUri())
        }
        candidates += appDetailsIntent()
        openCandidates(candidates)
    }

    private fun openCandidates(candidates: List<Intent>) {
        for ((index, intent) in candidates.withIndex()) {
            try {
                startActivity(intent)
                if (index > 0) {
                    Toast.makeText(this, "已打开其他设置页，请查找对应选项", Toast.LENGTH_LONG).show()
                }
                return
            } catch (error: Exception) {
                Log.w("AttendanceGuard", "无法打开设置页：${intent.action}", error)
            }
        }
        Toast.makeText(this, "无法自动打开系统设置，请在应用详情中手动查找", Toast.LENGTH_LONG).show()
    }

    private fun packageUri(): Uri = Uri.parse("package:$packageName")

    private fun appDetailsIntent(): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri())

    private fun notificationSettingsIntent(): Intent =
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)

    private fun componentIntent(packageName: String, className: String): Intent =
        Intent().setComponent(ComponentName(packageName, className))

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 200) refreshItems()
    }
}
