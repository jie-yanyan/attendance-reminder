# 打卡提醒

打卡提醒（Attendance Reminder）是一款面向比亚迪考勤查询场景的 Android 应用。它会在每天指定的时间只读查询考勤与签到记录，并检查该时间之前的一段范围内是否存在记录；未发现记录时发送响铃提醒，查询异常时提示状态未知。

## 功能

- 保存员工号，用于考勤记录查询。
- 创建多个检查点，自定义名称、检查时间、每天／工作日重复模式和向前检查范围（1–720 分钟）。
- 工作日模式按中国大陆法定节假日安排跳过假日，并在调休补班的周末正常检查。
- 自动匹配考勤与签到记录，区分“检查通过”“未检测到打卡记录”和“状态未知”。
- 未打卡时发送高优先级通知和响铃，支持停止响铃或 10 分钟后重查。
- 网络异常时自动重试；查询或数据异常不会被直接判定为未打卡。
- 支持手动触发一次只读检查，以及编辑、停用或删除检查点。
- 开机、系统时间或时区变化后恢复已启用的检查点。
- 提供权限中心，集中检查通知、精确闹钟、电池策略和后台运行相关设置。

## 运行与构建要求

- Android 8.0（API 26）或更高版本。
- 支持 Android Gradle Plugin 8.13.2 的 Android Studio。
- JDK 17。
- Android SDK Platform 34、Android Build Tools 35.0.0。
- 设备需要能够访问考勤接口；查询功能依赖可用网络。

项目使用 Kotlin、AndroidX、Material Components、WorkManager 和 Gradle Wrapper。

## 获取代码

```bash
git clone https://github.com/Artectek/attendance-reminder.git
cd attendance-reminder
```

## 使用 Android Studio 构建

1. 在 Android Studio 中打开项目根目录。
2. 等待 Gradle 同步完成，并安装缺失的 Android SDK 组件。
3. 连接已开启 USB 调试的 Android 设备，或启动模拟器。
4. 选择 `app` 运行配置并点击 **Run**。

## 使用命令行构建

Windows：

```bat
gradlew.bat assembleDebug
```

macOS / Linux：

```bash
chmod +x gradlew
./gradlew assembleDebug
```

构建成功后，Debug APK 位于：

```text
app/build/outputs/apk/debug/app-debug.apk
```

已配置 ADB 时，可以安装到已连接的设备：

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## 使用方法

1. 打开应用，填写员工号并保存。
2. 进入权限中心，按设备系统提示完成必要设置。
3. 添加检查点，设置触发时间、每天／工作日重复模式和向前检查范围。
4. 工作日模式使用中国大陆法定节假日及调休安排；法定节假日跳过，调休补班的周末正常检查。
5. 保持检查点启用。到达设定时间后，应用会查询该时间点之前指定分钟数内的考勤与签到记录。
6. 可使用检查点上的测试功能立即触发一次只读检查，验证网络和权限配置。

员工号和检查点保存在应用私有的 SharedPreferences 中，应用已关闭系统备份。

## 节假日数据

- 内置 2026、2027 年中国大陆法定节假日及调休数据，离线也可判断。
- 应用每 7 天在联网时更新当年和次年数据；更新成功后自动重算已启用的检查点。
- 数据来自 [NateScarlet/holiday-cn](https://github.com/NateScarlet/holiday-cn)，该项目根据国务院公告自动整理。
- 暂未覆盖的日期按周一至周五为工作日、周六和周日为休息日处理；调休数据优先于星期规则。

## 权限与后台运行建议

不同 Android 版本和厂商的设置入口可能不同。为提高到点执行和提醒的可靠性，建议检查：

- **通知权限**：发送检查通过、未打卡和状态未知通知。
- **精确闹钟／闹钟和提醒**：尽量在检查点指定的时间触发任务。
- **全屏通知、锁屏显示**：允许未打卡提醒在锁屏等场景下显示响铃页面。
- **自启动、后台弹出界面**：部分厂商系统需要单独开启。
- **省电策略设为无限制**：减少系统对后台任务的限制。
- **后台联网**：允许后台数据，并在流量节省程序中放行应用。

请勿在系统应用管理器中强制停止应用。即使完成上述设置，厂商系统的后台策略仍可能影响任务触发时间。

## 运行测试

Windows：

```bat
gradlew.bat testDebugUnitTest
```

macOS / Linux：

```bash
./gradlew testDebugUnitTest
```

测试报告位于：

```text
app/build/reports/tests/testDebugUnitTest/index.html
```

当前单元测试覆盖检查点时间计算、工作日及调休判断、考勤记录匹配和异常时间数据处理。

## 主要代码结构

```text
app/src/main/java/com/adream/attendanceguard/
├── MainActivity.kt              # 员工号、检查点和首页交互
├── AttendanceApi.kt             # 考勤请求、AES 加解密与响应解析
├── AlarmScheduler.kt            # 每日闹钟、稍后重查和查询任务调度
├── CheckWorker.kt               # 后台查询及结果处理
├── RecordMatcher.kt             # 考勤记录时间匹配
├── CheckPointStore.kt           # 员工号与检查点本地存储
├── AlarmNotifier.kt             # 通知和响铃提醒
├── PermissionCenterActivity.kt  # 权限与后台设置入口
└── BootReceiver.kt              # 开机、时间和时区变化后的任务恢复
```

## 安全说明

当前版本的接口地址、固定认证值和 AES 参数位于客户端源码中。客户端硬编码无法可靠保护凭证，因此本仓库应保持私有，不应公开分发源码或构建包。长期使用时，建议改由受控服务端代理接口请求，并动态管理认证凭证。
