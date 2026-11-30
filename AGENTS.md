# AGENTS.md — 时迹 TimeTrace 接手须知

> **唯一入口**：当前版本、命令、坑、待办、发布流程都只在这里维护。历史与"为什么"去 [HANDOFF.md](HANDOFF.md)（只追加、不重写旧节）；使用者视角看 [README.md](README.md)；原始需求快照在 [docs/时迹-开发文档.md](docs/时迹-开发文档.md)。
> 最后核对：2026-11-30（v0.8.4）。

## 1. 项目一句话

「时迹 TimeTrace」：本地优先的个人效率 Android App（备忘录 + 待办 + 专注番茄钟 + 统计热力图 + 坚果云手动同步），Kotlin + Jetpack Compose，8 个 Gradle 模块，minSdk 26 / compileSdk & targetSdk 36。

## 2. 当前状态（核对 2026-11-30）

| 项 | 值 |
|---|---|
| 版本 | **v0.8.4**（versionCode 34），产物 `TimeTrace-0.8.4-debug-panel.apk`，**2,169,339 B（2.07 MiB）** |
| 工具链 | Gradle 9.4.1 / AGP 9.2.1 / Kotlin 2.2.10 / KSP 2.2.10-2.0.2 / Compose BOM 2026.02.01 / JDK 25 |
| 代码规模 | 主源码 89 个 `.kt` / 约 13,360 行；测试 19 文件 / 约 1,144 行；共 8 个模块 |
| 测试 | **75 个 JVM 单测 + 12 条设备端测试**（`app` / `core-data` / `core-ui` / `feature-sync`） |
| 签名 | `keystore/timetrace-release.jks`（**必须另行备份**；丢失后无法覆盖安装） |
| git | `C:\Example\Tools\Git\cmd\git.exe`（不在 PATH）；每个功能一个提交，文档随代码同一提交 |

**v0.8.4 的新行为**（用户可感知）：

- 原「开发者模式」更名 **调试选项**，默认关闭；升级时也会重置为关闭（DataStore key 从 `developer_mode` 换成 `debug_options_enabled`，旧 key 故意留成孤儿）。
- 关闭时页面内容仍然**可见**，但被蒙版覆盖且全部只读；打开需确认，确认/取消按钮**3 秒后才可点**。
- 只保留三项：**用降采样代替系统高斯**（**默认开**）、**渐变带宽度**（顶栏 / 底栏两条滑杆）、**恢复默认值**。
- 其余模糊半径 / 染色/ FAB 参数滑杆已撤掉；旧版本调过的数值仍会渲染，`恢复默认值` 可清回 25% / 40%。

## 3. 模块地图（8 个）

```
app            主壳、导航、Application、设置页、WorkManager 维护任务
core-data      Room 实体/DAO/仓库、DataStore 设置、AppContainer（手写 DI）、拼音表
core-ui        主题（简约/M3/毛玻璃/液态玻璃）、TopChrome、Backdrop、Motion、VisualTuning
feature-note   备忘录：列表（瀑布流/列表/紧凑）、编辑器（600ms 防抖自动保存）、回收站、搜索
feature-todo   待办：日视图、左右滑手势、优先级、提醒（AlarmManager + 通知动作）、重复规则
feature-focus  专注：FocusTimer（结束时间戳计时）+ FocusService 前台服务 + 通知渠道
feature-stats  统计：今日概览、热力图（月/年）、近 7 天、本周汇总、连续打卡
feature-sync   坚果云 WebDAV 手动同步（SyncRepository + WebDavClient）
```

数据流：`Compose UI → ViewModel → Repository → Room / DataStore / AlarmManager / WorkManager`，UI 只读 StateFlow。

## 4. 构建 / 测试 / 安装

```powershell
# tools\build.ps1 已内置 JAVA_HOME / ANDROID_HOME，并会把 Gradle 退出码传出来
.\tools\build.ps1 -Tasks ':app:assembleDebug'
.\tools\build.ps1 -Tasks ':app:assembleRelease'
.\tools\build.ps1 -Tasks ':app:testDebugUnitTest',':core-data:testDebugUnitTest'
.\tools\build.ps1 -Tasks ':app:connectedDebugAndroidTest'   # 会卸载 app，跑完要重装 + 重灌种子

# 直接调 gradlew 时必须先设环境，否则会撞上系统 JVM 8
$env:JAVA_HOME    = 'C:\Example\User\.jdks\openjdk-25'
$env:ANDROID_HOME = 'C:\Example\User\Documents\AndroidSDK'
$adb   = 'C:\Example\User\Documents\AndroidSDK\platform-tools\adb.exe'
$aapt2 = 'C:\Example\User\Documents\AndroidSDK\build-tools\36.0.0\aapt2.exe'

& $adb install -r app\build\outputs\apk\debug\app-debug.apk
& $adb shell am start -n com.timetrace.app/.MainActivity
& $adb shell pm grant com.timetrace.app android.permission.POST_NOTIFICATIONS
& $adb shell appops set com.timetrace.app SCHEDULE_EXACT_ALARM allow

# 发版前核对产物版本
& $aapt2 dump badging .\TimeTrace-0.8.4-debug-panel.apk | Select-String 'versionName|versionCode'
```

模拟器（**必须 `-gpu host`**；`tools/boot-emulator.ps1` 已改成这个）：

```powershell
& 'C:\Example\User\Documents\AndroidSDK\emulator\emulator.exe' -avd timetrace36 `
    -no-window -no-audio -no-boot-anim -no-snapshot -no-metrics -gpu host
```

种子数据（只对 **debug** 包有效；release 不可 `run-as`）：

1. `adb root` → 拉 `/data/data/com.timetrace.app/databases/timetrace.db` + `-wal` + `-shm`；
2. 用 Python `sqlite3` 执行 `tools/seed-topbar-try.sql`（30 备忘 / 4 文件夹）或 `tools/seed-pinyin-check.sql`；
3. 三个文件一起推回 → `adb shell am force-stop com.timetrace.app` → 重启 app。

## 5. 关键设计决定（不要轻易改）

1. **UUID 主键**：跨设备/同步身份稳定；同步文件名直接用 id。
2. **统一软删除**：所有表 `isDeleted`/`deletedAt`，服务同步墓碑与回收站。
3. **搜索 = `LIKE` + 拼音内存匹配，不是 FTS**：FTS 默认分词器把整段中文当一个 token；FTS5 trigram 要 SQLite ≥ 3.34，minSdk 26 达不到。含 ASCII 字母的查询进内存做「原文 OR 拼音」，纯中文仍走 SQL。拼音表由 `tools/gen-pinyin-table.py` 构建期生成，**不要换 FTS**。
4. **番茄钟 = 前台服务 + 结束时间戳**（`foregroundServiceType="specialUse"`），进程被杀/doze 不漂移。
5. **提醒由仓库统一调度**：`TodoReminderScheduler` 接口在 core-data、实现在 feature-todo；新建/保存/完成/删除/恢复/改时间六条写路径都不会漏闹钟。
6. **通知渠道**：常驻倒计时 `focus_timer`（LOW，静音）；结束提醒 `focus_alert`（HIGH + 铃声/振动 + `CATEGORY_ALARM`）。渠道建好不可改重要度，只能换 id。
7. **不用 Hilt**：`AppContainer` + 构造函数注入；广播/服务走 `AppGraph`。
8. **毛玻璃 = 真实背景模糊**：先把内容录进 `GraphicsLayer` 作为取样层，再模糊回画（`core-ui/theme/Backdrop.kt`）。0.8.1 起默认走**降采样金字塔 + 1px `BlurEffect` 强制光栅化**（`BarTuning.downsampleBlur = true`），因为平台大高斯在报告设备上会闪。
9. **图层引用必须是一棵树**：图层不能在录制自己的同时被取样；两层互绘会让 `RenderThread` 直接崩、Java 日志全空。乒乓方案要三层轮转。
10. **模糊只给栏与 FAB，绝不给卡片**（每帧每卡一次离屏+模糊，文档 10.3 要求控制实例数）。
11. **栏参数有两份，改动要同步**：`BarTuning`（core-data，持久化）与 `VisualTuningState.DEFAULTS`（core-ui，无 tuning 时兜底）。顶栏 3/15/30%/25%，底栏 10/80/85%/40%。
12. **主题切换 = 擦掉旧界面快照**（`app/ThemePeel.kt`，`DstOut` + 径向渐变，圆心=被点 chip 中心）；系统切深色走同一条路。加 `values-night` 资源前先读 HANDOFF 39.5。
13. **动效只有一处出处**（`core-ui/theme/Motion.kt`）；「减少动效」与系统「移除动画」是**或**关系。
14. **热力图分级**：`level = ceil(value * 4 / maxValue)`，0 单独表示无数据。
15. **默认视觉风格 = 简约**；高开销档选之前弹一次耗电提示，选过不再覆盖。

## 6. 常踩的坑（触发 → 症状 → 正确做法）

### 6.1 PowerShell（这台机器的 `pwsh` 实为 Windows PowerShell 5.1）

- `.ps1` 含中文且无 BOM → 按 ANSI 解码，可能解析失败/乱码。**脚本一律 ASCII**；必须中文就存 UTF-8 **带 BOM**。
- `$ErrorActionPreference='Stop'` + 原生命令往 stderr 写东西（ curl/sdkmanager/keytool）→ 被提升为终止错误。用 `'Continue'` + 自查 `$LASTEXITCODE`。
- **不要用 `Get-Content`/`Set-Content` 改含中文的源码或文档**：编码会被改写，整文件乱码。用编辑工具做定点替换。
- 字符串里的 Windows 路径注意 `\t`/`\b` 会被当转义；用单引号或 `\\`。HANDOFF 1459 行就是这么坏的。
- 不要用 `$pid`（只读自动变量）。
- 空管道（`| Select-Object` 前没有表达式）会直接 ParserError；先落变量。

### 6.2 ADB / UI 自动化

- `adb shell input text` **不支持非 ASCII**（设备端 NPE）；中文只能灌库。
- `input text` 里的**空格 = SPACE 键事件**，Compose 里 SPACE 会"点击"当前焦点元素 → 打字跳到搜索页/编辑页自己关。**先 `Tap-Text '标题'` 点中输入框**；不点输入框直接打字完全没反应。
- `input text` 里的 `; & | > <` 会被设备 shell 当分隔符 → 半句话进输入框，后半句报 `inaccessible or not found`。别带这些字符（`%s` 只解决空格）。
- `Tap-Text` 命中**文档顺序第一个**包含该串的节点（设置页副标题常含 chip 文字）；chip/按钮用 `Tap-TextExact`；图标按钮只能 `Tap-Text`（它比对 `content-desc`）。
- `uiautomator dump` **只 dump 当前窗口**；系统对话框 bounds 与真实像素偏 ~223px（应用内是准的）。权限弹窗优先 `pm grant` 规避；dump 前先删旧 XML，失败时不会把上一份当新数据。
- `adb install -r` 输出被管道过滤 → 以为装上了，其实对着旧包调半天。必须看到 `Success`，或先 `adb uninstall`（可能报 `DELETE_FAILED_INTERNAL_ERROR`，但包已删）。
- release 包 → debug 包会 `INSTALL_FAILED_UPDATE_INCOMPATIBLE`；`connectedDebugAndroidTest` 会卸载 app；release 包不能 `run-as`。
- `adb root` + `date -s` 造历史数据后要 `force-stop` 再启动，让"今天"重算。
- 从屏幕右边缘起手 `input swipe` 会触发系统返回手势；滑杆用 `input tap`。

### 6.3 模拟器 / 渲染

- **`-gpu swiftshader_indirect` 在毛玻璃生效瞬间整机崩**（`0xC0000005`，还会带走 AVD 数据）。任何模糊/动效验证都用 `-gpu host`。
- AVD 动画缩放默认可能是 0；量动画前先 `settings get global animator_duration_scale`，设 1。
- Compose 只把该值当 0/1，设 10 也不会慢放；要中间态用连拍 + `tools/peel-frames.py`，或临时改 `MotionDurations`。
- `dumpsys gfxinfo` 环形缓冲只留 ~120 帧，`reset` 必须在动作之前；`No process found` 通常是 app 被权限弹窗顶到后台。
- `screencap` PNG 约 1.4 fps，连拍用 raw（~5.2 fps）。
- 切 `debug.hwui.renderer` 后必须 `am force-stop`；用 `dumpsys gfxinfo <pkg> | findstr Pipeline` 确认。

### 6.4 构建 / 沙箱

- 直接 `gradlew` 会撞系统 JVM 8 → 设 `JAVA_HOME` 或走 `tools\build.ps1`。
- AGP 9 自带 Kotlin：**不要**再 apply `org.jetbrains.kotlin.android`；KSP 生成目录要 `android.disallowKotlinSourceSets=false`。
- `avdmanager` 把 Java 25 误判为过低 → `SKIP_JDK_VERSION_CHECK=1`（`create-avd.ps1` 已内置）。
- `BUILD FAILED in <1s` 且没有 `e:` → 守护进程抖动，**重跑一次再下结论**。
- JVM 字符串常量池 64 KiB 上限：拼音表必须切块（生成脚本已按 18 KB/块切 4 段）。
- workspace-write 沙箱若报 `SetNamedSecurityInfoW Win32 5`，用 `diagnose-windows-sandbox-acl` 技能修；被策略拒绝的操作不要换着法重试。

## 7. 文档地图与阅读顺序

| 文件 | 是什么 | 什么时候读 |
|---|---|---|
| `AGENTS.md` | 唯一入口（本文件） | 每次开工 |
| `README.md` | 使用者视角：功能、安装、与需求文档的差异 | 第二次 |
| `HANDOFF.md` | 历史 + 决策记录（只追加，2,700+ 行） | 按需：先读最新 §46，再 §45/§44，以及 §5/§6/§39–§45 |
| `docs/时迹-开发文档.md` | 2026-09 原始需求快照（含已暂缓项） | 只在追产品意图时 |
| `tools/` | 环境安装、构建、模拟器、UI 驱动、帧测量 | 要复现实机验证时 |

HANDOFF 关键节：§5 设计决定｜§6 坑｜§18 设备端测试｜§26/§29 模糊根因｜§31.3–31.4 栏参数读法｜§33.2 两个参数出处｜§39.4/39.10–39.15 闪烁五轮｜§41–42 结案｜§43 计划盘点｜§44 文件夹归属｜§45 拼音 + 调试选项前身｜§46 调试选项改造 + 文档整理。

## 8. 待办 / 暂缓（别当欠账去补）

- **讨论中**：隐私备忘录（L1 应用锁 / L2 真加密）与日记（独立表 + 日历 vs 备忘扩展），见 HANDOFF §45.5；隐私部分用户明确"先不动"。
- 待用户拍板：转场加模糊（HANDOFF 36.7）；专注完成 400ms 呼吸是否保留（37.6 第 2 条）。
- 待真机结论：不同 GPU 是否更适合平台高斯（调试选项的 A/B 就是给它留的）。
- **已暂缓（2026-11-27）**：桌面小组件、平板/折叠屏、P2 组（子任务、数据安全增强等）。
- 已知技术债：`AppSettings.dailyReviewReminder` 有字段/有 key、全项目没人读；`Styles.kt` 的 `GlassSpec` 是死数字兜底；`tuning-set.ps1` 按 8 条旧滑杆驱动，0.8.3 起已失效（仅历史参考）。

## 9. 发布流程

1. 改 `app/build.gradle.kts` 的 `versionCode` / `versionName`（唯一出处）。
2. 更新本文件 §2；HANDOFF **追加**新一节（不重写旧节）。
3. `.\tools\build.ps1 -Tasks ':app:assembleRelease',':app:lintVitalRelease',':app:testDebugUnitTest'`。
4. `aapt2 dump badging` 核对版本；装到模拟器冒烟：启动 → 四个 Tab → 设置 → 调试选项 → 搜索。
5. 复制/改名到仓库根：`TimeTrace-<版本>-<绰号>.apk`（`.gitignore` 已排除 `*.apk`）。
6. 提交：`feat|fix|docs|revert(scope): 一句话`；APK 与 `keystore/` 永不入库；keystore 另行备份。
7. 需要时打 tag。

## 10. 不要做的事

- 不要把搜索换回 FTS；不要把毛玻璃改回"半透明面板"；不要给卡片加模糊。
- 不要恢复 8 条模糊半径/染色滑杆（只保留渐变带宽度）。
- 不要改 `focus_alert` 的渠道 id / 重要度。
- 不要用 `Get-Content`/`Set-Content` 改含中文的源码或文档。
- 不要在 HANDOFF 中间插新节、不要"顺手重写"旧节；勘误用 ⚠️ 行首标注。
- 不要把测试数/APK 体积同时写进 README 和 HANDOFF；数字只维护在本文件。
