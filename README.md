<div align="center">

# ⏰ 打卡提醒

**为比亚迪考勤查询场景设计的 Android 提醒工具**

按设定时间只读检查考勤与签到记录；范围内没有记录时才响铃。<br>
支持工作日、法定节假日与调休补班，不错过每一个该打卡的工作日。

[![GitHub Release](https://img.shields.io/github/v/release/Artectek/attendance-reminder?display_name=tag&sort=semver&color=2563EB&label=Release)](https://github.com/Artectek/attendance-reminder/releases/latest)
[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)](https://github.com/Artectek/attendance-reminder/releases/latest)
[![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Min SDK](https://img.shields.io/badge/minSdk-26-64748B)](https://github.com/Artectek/attendance-reminder)

**[下载最新版](https://github.com/Artectek/attendance-reminder/releases/latest) · [使用说明](#快速开始) · [版本记录](https://github.com/Artectek/attendance-reminder/releases)**

</div>

> [!IMPORTANT]
> 本应用只进行**只读查询**：不自动登录、不提交打卡、不修改考勤数据。网络或查询异常时显示“状态未知”，不会直接按未打卡处理。

## 界面预览

<div align="center">
  <img src=".github/readme/home.png" alt="打卡提醒首页" width="320">
  &nbsp;&nbsp;&nbsp;
  <img src=".github/readme/workday.png" alt="设置工作日检查点" width="320">
  <br>
  <sub>检查点管理</sub>
  &nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;
  <sub>工作日与节假日设置</sub>
</div>

## 核心功能

| 功能 | 说明 |
| --- | --- |
| **每天／工作日提醒** | 每个检查点独立选择重复模式；工作日自动排除法定节假日。 |
| **调休补班识别** | 因调休需要上班的周六、周日仍会正常检查。 |
| **多个检查点** | 自定义名称、时间和向前检查范围，支持编辑、停用与删除。 |
| **考勤＋签到检查** | 自动匹配检查时间之前的记录，范围内匹配到任一记录即视为通过。 |
| **及时响铃** | 未检测到记录时发送高优先级通知并响铃，支持停止或 10 分钟后重查。 |
| **异常不误报** | 网络异常自动重试；查询失败或数据异常不会被判定为未打卡。 |
| **节假日自动更新** | 内置节假日数据，联网后定期更新当年及次年安排并重算闹钟。 |
| **权限与后台中心** | 集中检查通知、精确闹钟、电池策略和厂商后台运行设置。 |

## 快速开始

### 1. 下载安装

1. 打开 **[Releases](https://github.com/Artectek/attendance-reminder/releases/latest)**。
2. 下载最新版 APK，并在 Android 设备上安装。
3. 系统要求：**Android 8.0（API 26）或更高版本**。

当前附件为使用 Android Debug 证书签名的内部测试安装包，不是应用商店正式签名包。安装时可能需要允许浏览器或文件管理器“安装未知应用”。

### 2. 完成首次配置

1. 打开应用，输入员工号并保存。
2. 进入 **权限与后台设置**，按提示允许通知、精确闹钟和全屏提醒。
3. 点击 **添加检查点**，设置检查时间、重复方式和向前检查范围。
4. 保持检查点启用，并根据设备厂商要求允许自启动和后台运行。

例如：设置 **09:00 检查、向前 30 分钟**，应用会检查 **08:30–09:00** 内的考勤与签到记录。

### 3. 验证配置

使用检查点上的 **立即检查** 可手动触发一次只读查询；使用首页的 **响铃测试** 可检查提醒效果。建议在真机上验证后台状态下的实际到点响铃。

## 工作日判断规则

| 日期情况 | 是否检查 |
| --- | --- |
| 普通周一至周五 | ✅ 检查 |
| 普通周六、周日 | ⏭️ 跳过 |
| 法定节假日，即使落在工作日 | ⏭️ 跳过 |
| 调休补班的周六、周日 | ✅ 检查 |
| 节假日数据暂未覆盖的日期 | 按周一至周五规则判断 |

节假日数据来自 **[NateScarlet/holiday-cn](https://github.com/NateScarlet/holiday-cn)**：

- 内置 **2026、2027 年**中国大陆法定节假日及调休数据，离线也可判断。
- 应用每 **7 天**在联网时更新当年和次年数据。
- 更新成功后自动重算已启用的检查点；调休安排优先于普通星期规则。

## 检查逻辑

```text
到达检查点时间
      ↓
只读查询考勤与签到记录
      ├─ 范围内匹配到记录 → 检查通过
      ├─ 范围内没有记录   → 通知并响铃
      └─ 网络或数据异常   → 状态未知，不误报未打卡
```

开机、系统时间或时区变化后，应用会恢复已启用检查点的调度。员工号和检查点保存在应用私有存储中，系统备份已关闭。

## 权限与后台运行

| 设置 | 用途 |
| --- | --- |
| **通知权限** | 显示检查通过、未检测到记录和状态未知通知。 |
| **精确闹钟／闹钟和提醒** | 尽量在检查点指定的时间触发任务。 |
| **全屏通知、锁屏显示** | 在锁屏等场景下显示未打卡响铃页面。 |
| **自启动、后台弹出界面** | 适配部分厂商系统的后台限制。 |
| **省电策略设为无限制** | 降低系统延迟或停止后台任务的概率。 |
| **后台联网** | 确保应用在后台可以查询考勤记录。 |

> [!WARNING]
> 不同 Android 版本和厂商的设置入口可能不同。即使完成上述设置，系统后台策略仍可能影响触发时间。请勿在系统应用管理器中强制停止应用，也不要把本应用作为唯一的考勤依据。

## 构建项目

### 环境要求

- JDK 17
- Android SDK Platform 34
- Android Build Tools 35.0.0
- 支持 Android Gradle Plugin 8.13.2 的 Android Studio

### 获取源码

```bash
git clone https://github.com/Artectek/attendance-reminder.git
cd attendance-reminder
```

### 构建 Debug APK

Windows：

```bat
gradlew.bat assembleDebug
```

macOS／Linux：

```bash
chmod +x gradlew
./gradlew assembleDebug
```

构建产物位于：

```text
app/build/outputs/apk/debug/app-debug.apk
```

### 运行测试

Windows：

```bat
gradlew.bat testDebugUnitTest
```

macOS／Linux：

```bash
./gradlew testDebugUnitTest
```

测试报告位于 `app/build/reports/tests/testDebugUnitTest/index.html`。当前 **17 个单元测试**覆盖检查点时间计算、工作日及调休判断、考勤记录匹配和异常时间数据处理。

## 技术栈与结构

使用 **Kotlin、AndroidX、Material Components、AlarmManager、WorkManager 和 Gradle Wrapper**。

```text
app/src/main/java/com/adream/attendanceguard/
├── MainActivity.kt              # 员工号、检查点和首页交互
├── CheckPoint.kt               # 检查点模型与每天／工作日模式
├── AlarmScheduler.kt            # 闹钟、稍后重查和查询任务调度
├── ScheduleTime.kt              # 下次检查时间计算
├── ChineseWorkdayCalendar.kt    # 法定节假日与调休判断
├── HolidayCalendarStore.kt      # 节假日数据读取与更新
├── HolidaySyncWorker.kt         # 节假日定期同步
├── AttendanceApi.kt             # 考勤请求、AES 加解密与响应解析
├── CheckWorker.kt               # 后台查询及结果处理
├── RecordMatcher.kt             # 考勤记录时间匹配
├── CheckPointStore.kt           # 本地数据持久化
├── AlarmNotifier.kt             # 通知与响铃提醒
├── PermissionCenterActivity.kt  # 权限与后台设置入口
└── BootReceiver.kt              # 开机、时间和时区变化后的恢复
```

## 使用边界

- 本项目是面向特定考勤场景的**非官方工具**，提醒结果以实际考勤系统记录为准。
- 项目包含内部服务接口、固定认证值和 AES 参数，用于实现完整的只读查询链路。
- 请仅在获得授权的网络和账号范围内使用，不要用于未授权访问或提交、修改考勤数据。
- 查询依赖可用网络、接口服务和设备后台权限；任何提醒工具都无法替代人工确认。

## 最新版本

**[打卡提醒 v1.1.0](https://github.com/Artectek/attendance-reminder/releases/tag/v1.1.0)**：新增工作日重复模式、法定节假日与调休判断、节假日数据自动更新，同时保持旧版检查点数据兼容。

---

<div align="center">

如果它帮你少忘了一次打卡，欢迎 **Star ⭐**

[下载 APK](https://github.com/Artectek/attendance-reminder/releases/latest) · [反馈问题](https://github.com/Artectek/attendance-reminder/issues)

</div>
