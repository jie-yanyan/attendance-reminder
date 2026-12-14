package com.adream.attendanceguard

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.TimePicker
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText

class MainActivity : AppCompatActivity() {
    private lateinit var store: CheckPointStore
    private lateinit var adapter: CheckPointAdapter
    private lateinit var emptyView: TextView
    private lateinit var countView: TextView
    private lateinit var permissionBanner: LinearLayout
    private lateinit var permissionText: TextView
    private lateinit var permissionButton: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        store = CheckPointStore(this)

        val employeeInput = findViewById<TextInputEditText>(R.id.employeeInput)
        employeeInput.setText(store.employeeId)
        findViewById<MaterialButton>(R.id.saveEmployee).setOnClickListener {
            val employeeId = employeeInput.text?.toString()?.trim().orEmpty()
            if (employeeId.isEmpty()) {
                employeeInput.error = "请输入员工号"
            } else {
                store.employeeId = employeeId
                Toast.makeText(this, "员工号已保存", Toast.LENGTH_SHORT).show()
            }
        }

        emptyView = findViewById(R.id.emptyView)
        countView = findViewById(R.id.checkpointCount)
        permissionBanner = findViewById(R.id.permissionBanner)
        permissionText = findViewById(R.id.permissionText)
        permissionButton = findViewById(R.id.permissionButton)

        adapter = CheckPointAdapter(
            onToggle = { checkPoint, enabled ->
                val updated = checkPoint.copy(enabled = enabled)
                store.upsert(updated)
                if (enabled) AlarmScheduler.scheduleNext(this, updated) else AlarmScheduler.cancel(this, updated.id)
            },
            onTest = {
                AlarmScheduler.enqueueCheck(this, it.id, System.currentTimeMillis())
                Toast.makeText(this, "已触发一次只读检查", Toast.LENGTH_SHORT).show()
            },
            onEdit = { showEditor(it) },
            onDelete = { confirmDelete(it) },
        )
        findViewById<RecyclerView>(R.id.checkpointList).apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = this@MainActivity.adapter
        }

        findViewById<MaterialButton>(R.id.addCheckpoint).setOnClickListener { showEditor(null) }
        findViewById<MaterialButton>(R.id.testRinging).setOnClickListener {
            startActivity(Intent(this, RingingActivity::class.java))
        }
        findViewById<MaterialButton>(R.id.permissionCenterButton).setOnClickListener {
            startActivity(Intent(this, PermissionCenterActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        refreshList()
        refreshPermissions()
    }

    private fun refreshList() {
        val items = store.all()
        adapter.submit(items)
        emptyView.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
        countView.text = "${items.size} 个"
    }

    private fun showEditor(existing: CheckPoint?) {
        val view = layoutInflater.inflate(R.layout.dialog_checkpoint, null)
        val nameInput = view.findViewById<EditText>(R.id.checkpointName)
        val lookbackInput = view.findViewById<EditText>(R.id.lookbackMinutes)
        val timePicker = view.findViewById<TimePicker>(R.id.timePicker)
        val repeatModeGroup = view.findViewById<RadioGroup>(R.id.repeatModeGroup)
        timePicker.setIs24HourView(true)
        timePicker.hour = existing?.hour ?: 8
        timePicker.minute = existing?.minute ?: 50
        repeatModeGroup.check(
            if (existing?.repeatMode == RepeatMode.WORKDAYS) R.id.repeatWorkdays else R.id.repeatDaily,
        )
        nameInput.setText(existing?.name.orEmpty())
        lookbackInput.setText((existing?.lookbackMinutes ?: 30).toString())

        val dialog = AlertDialog.Builder(this)
            .setTitle(if (existing == null) "添加检查点" else "编辑检查点")
            .setView(view)
            .setNegativeButton("取消", null)
            .setPositiveButton("保存", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val lookback = lookbackInput.text.toString().toIntOrNull()
                if (lookback == null || lookback !in 1..720) {
                    lookbackInput.error = "请输入 1–720 分钟"
                    return@setOnClickListener
                }
                val checkPoint = CheckPoint(
                    id = existing?.id ?: System.currentTimeMillis(),
                    name = nameInput.text.toString().trim(),
                    hour = timePicker.hour,
                    minute = timePicker.minute,
                    lookbackMinutes = lookback,
                    repeatMode = if (repeatModeGroup.checkedRadioButtonId == R.id.repeatWorkdays) {
                        RepeatMode.WORKDAYS
                    } else {
                        RepeatMode.DAILY
                    },
                    enabled = existing?.enabled ?: true,
                )
                store.upsert(checkPoint)
                AlarmScheduler.cancel(this, checkPoint.id)
                AlarmScheduler.scheduleNext(this, checkPoint)
                refreshList()
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    private fun confirmDelete(checkPoint: CheckPoint) {
        AlertDialog.Builder(this)
            .setTitle("删除检查点")
            .setMessage("确定删除“${checkPoint.displayName}”吗？对应闹钟也会取消。")
            .setNegativeButton("取消", null)
            .setPositiveButton("删除") { _, _ ->
                AlarmScheduler.cancel(this, checkPoint.id)
                AlarmNotifier.cancel(this, checkPoint.id)
                store.delete(checkPoint.id)
                refreshList()
            }
            .show()
    }

    private fun refreshPermissions() {
        val needsNotifications = Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        val needsExactAlarm = Build.VERSION.SDK_INT >= 31 &&
            !getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
        val needsFullScreen = Build.VERSION.SDK_INT >= 34 &&
            !getSystemService(NotificationManager::class.java).canUseFullScreenIntent()
        val requirements = buildList {
            if (needsNotifications) add("通知")
            if (needsExactAlarm) add("精确闹钟")
            if (needsFullScreen) add("全屏提醒")
        }
        permissionBanner.visibility = if (requirements.isEmpty()) View.GONE else View.VISIBLE
        if (requirements.isEmpty()) return
        permissionText.text = "请允许：${requirements.joinToString("、")}，否则可能无法按时响铃"
        permissionButton.setOnClickListener {
            when {
                needsNotifications -> requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 100)
                needsExactAlarm -> openSystemSettings(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                needsFullScreen -> openSystemSettings(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT)
            }
        }
    }

    private fun openSystemSettings(action: String) {
        val packageUri = Uri.parse("package:$packageName")
        val candidates = listOf(
            Intent(action, packageUri),
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, packageName),
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri),
        )
        for ((index, intent) in candidates.withIndex()) {
            try {
                startActivity(intent)
                if (index > 0) {
                    Toast.makeText(this, "未找到该权限页面，已打开其他应用设置", Toast.LENGTH_LONG).show()
                }
                return
            } catch (e: Exception) {
                Log.w("AttendanceGuard", "无法打开设置页：${intent.action}", e)
            }
        }
        Toast.makeText(
            this,
            "无法自动打开系统设置，请手动在应用通知权限中开启全屏提醒",
            Toast.LENGTH_LONG,
        ).show()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 100) refreshPermissions()
    }
}
