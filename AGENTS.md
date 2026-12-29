# AGENTS.md — 时迹 TimeTrace 接手须知

> **唯一入口**：当前版本、命令、坑、待办、发布流程都只在这里维护。历史与"为什么"去 [HANDOFF.md](HANDOFF.md)（只追加、不重写旧节）；使用者视角看 [README.md](README.md)；原始需求快照在 [docs/时迹-开发文档.md](docs/时迹-开发文档.md)。
> 最后核对：2026-12-30（正式版 **v0.9.11** 已构建并合入 `main`）。

## 1. 项目一句话

「时迹 TimeTrace」：本地优先的个人效率 Android App（备忘录 + 待办 + 专注番茄钟 + 统计热力图 + 坚果云手动同步），Kotlin + Jetpack Compose，8 个 Gradle 模块，minSdk 26 / compileSdk & targetSdk 36。

## 2. 当前状态（核对 2026-12-30）

| 项 | 值 |
|---|---|
| 版本 | **v0.9.11**（versionCode 53），产物 `dist/TimeTrace-0.9.11-liquid-glass.apk`，**2,588,980 B（2.47 MiB）**，SHA-256 `03DFA7725B48689A92D71CD2D8B9E56B82AF0CEB93AED0B8AF08AEE97C8B8DEA` |
| 工具链 | Gradle 9.4.1 / AGP 9.2.1 / Kotlin 2.2.10 / KSP 2.2.10-2.0.2 / Compose BOM 2026.02.01 / JDK 25 |
| 代码规模 | 主源码 142 个 Kotlin 文件，JVM 测试 42 文件，设备端测试 10 文件，8 个模块 |
| 测试 | v0.9.11 构建验证通过全 8 模块 255 个 JVM 测试（app 22、core-data 88、core-ui 13、feature-note 85、feature-todo 10、feature-focus 7、feature-stats 6、feature-sync 24）、`:app:compileDebugAndroidTestKotlin`、`:app:lintVitalRelease`、`aapt2` 与 `apksigner` 核验；本轮未跑设备端仪器套件，真机已由用户验证 GlassLab 预览。见 HANDOFF §86–§87 |
| 签名 | `keystore/timetrace-release.jks`（**必须另行备份**；丢失后无法覆盖安装） |
| git | `C:\usedata\Git\cmd\git.exe`（不在 PATH）；每个功能一个提交，文档随代码同一提交 |

**优化试用包（`dev` 测试开发用）**　唯一优化测试版为 `:app:assembleGlassLab`（`com.timetrace.app.glasslab`，继承正式版 R8 与资源压缩，debug 签名）。与正式版包名不同，数据不互通。见 [试用说明](docs/普通备忘录试用包.md) 和 HANDOFF §80–§81。

> **0.9.0 的主题是隐私备忘录**（方案 A：字段级加密 + 口令派生密钥）：`notes.isPrivate`（库 v3）+ vault（口令/恢复码/指纹三层包裹）+ 隐私页与私密编辑器 + 备份 v2 的 `vault` 段。设计稿 `docs/时迹-隐私加密方案.md`（§6 三个决策已拍板、§8 是实现记录）。实现前必须先读它，别在 UI 层做加密。

**栏参数（0.8.7，两套，都没有遮罩）**：

- 遮罩浓度全部是 **0**：两条栏和 FAB 都只有模糊，没有任何颜色叠加；FAB 靠 1 dp 描边立住。
- **默认（实验模式关）**：顶栏 3 → 15 dp、渐变带 80%；底栏 10 → 45 dp、渐变带 70%。这是"宽渐变带"的样子。
- **实验模式（开）**：两条栏用同一组数 10 → 25 dp、渐变带 10%——整条栏一块均匀的霜，只有上/下沿一道窄过渡。开关在 调试选项 · 实验模式，持久化 key `experimental_glass`，默认关。
- 渐变带的含义：从内容进入的那条边算起，占栏高多少比例用来从薄模糊过渡到重端模糊；**这段里越靠近边，看见的就是越"原样"的实时像素**。所以无遮罩之后，渐变带越宽 = 栏看起来越透明（默认样式下 chip 行会露出较清楚的字，实验模式没有这个问题）。
- 两套数分别是 `BarTuning.DEFAULTS` / `BarTuning.EXPERIMENTAL`（core-data 唯一出处），`VisualTuningState.DEFAULTS` 只镜像默认那套。
- 只有 `bar_top_ramp`、`bar_bottom_ramp`、`bar_downsample_blur`、`experimental_glass` 四个 key 会持久化，其余半径/染色参数是内置数值。

**调试选项（0.8.4 起）**：

- 原「开发者模式」更名 **调试选项**，默认关闭；升级时也会重置为关闭（DataStore key 从 `developer_mode` 换成 `debug_options_enabled`，旧 key 故意留成孤儿）。
- 关闭时页面内容仍然**可见**，但被蒙版覆盖且全部只读；打开需确认，确认/取消按钮**3 秒后才可点**。
- 现在有四项：**用降采样代替系统高斯**（**默认开**）、**实验模式 · 无渐变带的玻璃栏**（默认关）、**渐变带宽度**（顶栏 / 底栏两条滑杆，只在实际毛玻璃风格且实验模式关时显示）、**恢复默认值**。
- 其余模糊半径 / 染色 / FAB 参数滑杆已撤掉，`恢复默认值` 写回的就是上面那组数。

## 3. 模块地图（8 个）

```
app            主壳、导航、Application、设置页、WorkManager 维护任务、自动上锁
core-data      Room 实体/DAO/仓库、DataStore 设置、AppContainer（手写 DI）、拼音表、加密（security/VaultCrypto + VaultRepository）
core-ui        主题（简约/M3/毛玻璃/液态玻璃）、TopChrome、Backdrop、Motion、VisualTuning
feature-note   备忘录：列表（瀑布流/列表/紧凑）、编辑器（600ms 防抖自动保存）、回收站、归档、搜索、隐私备忘录（页面层）
feature-todo   待办：日视图、左右滑手势、优先级、提醒（AlarmManager + 通知动作）、重复规则、回收站
feature-focus  专注：FocusTimer（结束时间戳计时）+ FocusService 前台服务 + 通知渠道
feature-stats  统计：今日概览、热力图（月/年）、近 7 天、本周汇总、连续打卡
feature-sync   坚果云 WebDAV 手动同步（SyncRepository + WebDavClient），私密备忘不进同步
```

数据流：`Compose UI → ViewModel → Repository → Room / DataStore / AlarmManager / WorkManager`，UI 只读 StateFlow。

## 4. 构建 / 测试 / 安装

```powershell
# dev 编辑器单测与唯一优化试用包
.\tools\build.ps1 -Tasks ':feature-note:testDebugUnitTest',':core-data:testDebugUnitTest',':app:testDebugUnitTest',':app:assembleGlassLab'

# tools\build.ps1 已内置 JAVA_HOME / ANDROID_HOME，并会把 Gradle 退出码传出来
.\tools\build.ps1 -Tasks ':app:assembleDebug'
.\tools\build.ps1 -Tasks ':app:assembleRelease'
.\tools\build.ps1 -Tasks ':app:testDebugUnitTest',':core-data:testDebugUnitTest'
.\tools\build.ps1 -Tasks ':app:connectedDebugAndroidTest'   # 会卸载 app，跑完要重装 + 重灌种子

# 直接调 gradlew 时必须先设环境，否则会撞上系统 JVM 8
$env:JAVA_HOME    = 'C:\Users\Xietao\.jdks\openjdk-25'
$env:ANDROID_HOME = 'C:\Users\Xietao\Documents\AndroidSDK'
$adb   = 'C:\Users\Xietao\Documents\AndroidSDK\platform-tools\adb.exe'
$aapt2 = 'C:\Users\Xietao\Documents\AndroidSDK\build-tools\36.0.0\aapt2.exe'

& $adb install -r app\build\outputs\apk\debug\app-debug.apk
& $adb shell am start -n com.timetrace.app/.MainActivity
& $adb shell pm grant com.timetrace.app android.permission.POST_NOTIFICATIONS
& $adb shell appops set com.timetrace.app SCHEDULE_EXACT_ALARM allow

# 发版前核对产物版本
& $aapt2 dump badging .\dist\TimeTrace-0.9.8-polish.apk | Select-String 'versionName|versionCode'
```

模拟器（**必须 `-gpu host`**；`tools/boot-emulator.ps1` 已改成这个）：

```powershell
& 'C:\Users\Xietao\Documents\AndroidSDK\emulator\emulator.exe' -avd timetrace36 `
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
11. **栏参数有两份，改动要同步**：`BarTuning`（core-data，两套：`DEFAULTS` / `EXPERIMENTAL`）与 `VisualTuningState.DEFAULTS`（core-ui，镜像默认那套）。默认：顶栏 3/15/**0**/80%、底栏 10/45/**0**/70%；实验模式：顶 10/25/0/10%、底 10/25/0/10%；FAB 10/**0**（半径 dp / 重端 dp / 染色 α / 渐变带比例）。**只有 ramps、downsample 与实验开关会持久化**，半径与染色是内置数值。
12. **主题切换 = 擦掉旧界面快照**（`app/ThemePeel.kt`，`DstOut` + 径向渐变，圆心=被点 chip 中心）；系统切深色走同一条路。加 `values-night` 资源前先读 HANDOFF 39.5。
13. **动效只有一处出处**（`core-ui/theme/Motion.kt`）；「减少动效」与系统「移除动画」是**或**关系。
14. **热力图分级**：`level = ceil(value * 4 / maxValue)`，0 单独表示无数据。
15. **默认视觉风格 = 液态玻璃 + 薰衣草主题色**（`dynamicColor = false`、`brandPalette = "LAVENDER"`、`visualStyle = VisualStyle.LIQUID_GLASS`）；低于 API 33 的设备经 `VisualCapabilities` 自动降级，高开销档切换前仍弹耗电提示。
16. **隐私备忘录 = 字段级加密 + 口令派生密钥**（`docs/时迹-隐私加密方案.md` 是权威设计）：`notes.isPrivate = 1` 的行只存 AES-GCM 密文（AAD = 备忘 id），明文只出现在解锁后的内存里；KEK 由口令 PBKDF2（200k）派生，随机 vault key 用 KEK 包裹后存 DataStore `timetrace_vault`，恢复码与指纹各包一层。**所有公开查询必须带 `AND isPrivate = 0`**；私密行不进坚果云同步、不进统计，只走备份（备份 v2 带 `vault` 段，换机用同一口令解开）。不要在 UI 层加密，也不要让明文落盘。
17. **隐私区「一次访问一次解锁」**（0.9.1 起）：离开隐私页/私密编辑器（路由前缀不是 `privacy`/`private_editor`）立刻 `vault.lock()`；App 切后台也立刻上锁。私密编辑器算隐私区内，进出一条备忘不会重锁。上锁面板**指纹优先**（`biometricEnabled` 时自动唤起一次指纹，口令退到「或输入口令」）。入口是**备忘录列表顶部下拉**（0.9.4 起为**渐近式橡皮筋**：`visual = 240dp × raw/(raw + 170dp)`，raw 是手指累计行程，没有硬上限；松手进入的 armed 点在 **340dp 手指行程**，此时列表约移动 160dp；**0.9.7 起恢复两段式抽屉**：第一段（手指约 26dp）在顶栏里展开 32dp 的同步抽屉，第二段列表跟手，armed 时列表位移约 128dp；锁提示**只在 armed** 出现「松手进入隐私备忘录」并上方向下弹落，**松手才进入**；`PrivacyPull.kt`）。设置 · 数据与备份 → 隐私备忘录 是第二条路径。**空列表也能下拉**（空态是一个零滚动范围的 LazyColumn）。同步线（`SyncStatusRow`）在**顶栏里**（TopAppBar 与文件夹 chip 行之间），**平时折叠为 0 高**，到顶后继续下拉才展开、上滑先收起（0 条也显示「全部已同步」），**点击即手动同步**（同步中转圈、结果走 snackbar）；计公开的备忘/待办/文件夹/专注记录。开启动态取色时未同步数字改用**壁纸强调色**（`LocalDynamicAccent`，即使简约风格本身忽略动态色）。
18. **指纹与 Keystore 的两条铁律**（0.9.2 踩出来的，别改回去）：
    - `setUserAuthenticationRequired(true)` 的密钥，**AAD 必须在认证成功之后才 `updateAAD`**。认证前调用会被 Keystore 记成 `Key user not authenticated`，直到 `doFinal` 才以 `IllegalBlockSizeException` 抛出——症状是"指纹校验通过却提示开启失败"。AAD 现在写进 `storeBiometricWrapping()` 与 `unlockWithBiometric()`。
    - 指纹弹窗常常是独立窗口，会让 Activity `ON_STOP`；`VaultAutoLock` 因此只在 `!vault.isAuthPromptActive` 时上锁，所有 BiometricPrompt 调用点必须 `beginAuthPrompt()` / `endAuthPrompt()` 成对包起来（`PrivacyScreen` 里的 `authenticateWithBiometric` 用 `onFinished` 在成功/错误/取消/异常四条路径兜底）。
19. **同步线在 feature-note、同步实现在 app**：`feature-note` 不许依赖 `feature-sync`；`NoteListScreen` 只接一个 `onSyncNow: suspend () -> String`，由 `MainActivity` 传 `{ syncRepository.syncNow().describe() }`。同步状态放在 `NoteListViewModel` 的 `viewModelScope`，**不要**放屏幕的 `rememberCoroutineScope`——打开便签或切 Tab 会把它取消，一次网络同步就被砍在半路。
20. **液态玻璃 = `Kyant0/AndroidLiquidGlass` 的 `backdrop:1.0.6`，复用已有录制层**（2026-12-15）：视觉档「液态玻璃」和 FAB 样式「液态玻璃」都走 `core-ui/theme/KyantGlass.kt` 的 `drawBackdrop`，包括顶栏圆角玻璃片、底栏 64dp 悬浮胶囊、选中玻璃片和 FAB；模糊、边缘折射、高光、阴影全部交给库。毛玻璃仍走 `Backdrop.kt` 的渐变模糊，不受影响。**不要升 2.0.2**（要 compileSdk 37 + Kotlin 2.4）；**不要照库的 `layerBackdrop` 为每块玻璃再录一份全屏**——`RecordedBackdrop` 用玻璃节点与 `BackdropState` 的 `positionInRoot` 差值平移已有录制层，多个表面共用同一份取样。液态玻璃需要 API 33（`VisualCapabilities.liquidGlass`），低于门槛视觉档退回毛玻璃、FAB 退回原样式。简约 / Material 3 下强制选液态 FAB 时，`FrostedTopChrome(forceRecording = …)` 才额外录一份。效果顺序必须是 `vibrancy()` → `blur()` → `lens()`（反过来会夹边发暗）；旧 `LiquidGlassSpec` 的模糊/染色/高光/唇线参数已经归零，不能重新接回库表面。
21. **隐私“备忘 / 回收站”是互斥流**（v0.9.7）：`PrivacyViewModel` 只在外层筛选切换时用 `clearOnSubscription()` 立即清空旧结果，搜索和排序变化留在笔记分支内部，不能把上一帧回收站条目带进“备忘”。测试在 `PrivacyListSwitchTest`。不要把 `clearOnSubscription()` 加回每个查询分支，否则输入搜索时也会闪空态。普通编辑器、私密编辑器、隐私空间和备忘单选操作的三点按钮统一用锚定按钮的 `NoteOverflowMenu`；隐私弹窗使用安全窗口，锁定时移除菜单。回收站用直接线型图标按钮，不再用二级弹窗。应用图标统一 `Outlined` / `AutoMirrored.Outlined`，颜色只用 Material 动态角色或继承 `LocalContentColor`，不要写死色值。

22. **液态底栏按页收缩**（0.9.9.4）。`MainActivity` 管 64dp 完整态、52dp 紧凑态及 FAB，`TabChrome` 只从纵向正文的实际消费读取滚动量。智能收缩 64dp / 32dp，沉浸模式回顶展开；专注周期覆盖滚动态。手势期间冻结几何，消息在根壳的录制层外绘制，正文在动画结束后应用最终占位。

23. **液态玻璃主题优先使用独立悬浮控件**。单个操作用圆钮，相关操作可共用胶囊。控件之间直接露出原页面，空隙不铺底色、不拦触摸。小菜单靠近触发按钮，菜单内部保留可读底色。详见[液态玻璃主题的浮动控件](docs/液态玻璃-浮动控件.md)。

24. **液态玻璃胶囊材质、底栏/FAB 冻结红线与无底部面板规范（长期设计规范）**：
    - **底栏与 FAB 冻结红线**：`LiquidGlassBottomBar`、`FrostedFab` / `LiquidGlassFab` 以及 `KyantGlass.kt` 中底栏（`CHROME` / `SELECTED_TAB`）与 FAB（`FLOATING_BUTTON`）的材质、折射、投影和交互参数**未经用户明确许可禁止改动**；禁止启用 `Highlight` 整圈高光环或额外整圈描边。
    - 液态玻璃主题下，所有胶囊与圆钮形式的悬浮控件（顶栏导航/标题/操作胶囊、`FloatingBarGroup`、底栏、多选底部操作栏 `SelectionActionBar`、编辑器底部胶囊、键盘悬浮工具条、隐私分段选中片、FAB）必须统一通过 `KyantGlassSurface` 呈现与底栏 / FAB 一致的玻璃折射质感（`showFixedEdgeLight = true`，不叠加扁平实线边框），并共享根壳提供的 `LocalBottomGlassMaterial`（悬浮胶囊默认复用 `FLOATING_BUTTON` 的通透折射参数，底部停靠栏走 `CHROME`，分段选中片走 `SELECTED_TAB`）。
    - **全应用禁止使用底部拉起面板（`ModalBottomSheet`）与无模糊半透明弹窗**：`AppActionSheet` 已删除；设置页单选统一使用 `SettingsCard` 内的行内 Chip / 折叠展开，页面操作使用锚定菜单 `NoteOverflowMenu`，确认/日历/时间/选项弹窗统一通过 `AppDialogSurface` / `AppAlertDialog` 呈现（液态玻璃主题下使用跨窗口一次性快照的真实模糊折射玻璃 `vibrancy → blur(18dp) → lens(12dp, 24dp)` + 高可读柔霜底、无整圈高光环；非液态主题及 `secure = true` 隐私弹窗自动回退 100% 不透明苹果风容器 `dialogContainerColor()` + `dialogShape()`），严禁把带透明度的 `panelColor()` 用作弹窗底色，也不允许使用原生 `android.app.DatePickerDialog` / `TimePickerDialog`。
    - 设置页统一使用 `SettingsCard` + `SettingsCardDivider` + `SettingsChoiceHeader` + `SettingsRow`（含右侧可点提示与文字间距），开关/Chip/滑杆/按钮/输入框焦点色均通过 `AccentControls.kt` 跟随 `LocalThemeAccent`。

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
- **release 包灌库要 `chcon`**：`chown` + `restorecon` 不够，文件必须带到应用自己的 SELinux 类别（如 `u:object_r:app_data_file:s0:c3,c257,c512,c768`，从 `/data/data/<pkg>` 目录的标签抄），否则 SQLite 报 `SQLITE_CANTOPEN (code 14) Permission denied`、App 直接崩。debug 包有时碰巧同类别，所以这条以前没显形。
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
| `docs/AI-项目导航.md` | AI 任务路由、模块边界和必要规范；避免顺序阅读大体量历史 | 每次按任务快速定位；涉及安全时仍以专门方案文档为准 |
| `README.md` | 使用者视角：功能、安装、与需求文档的差异 | 第二次 |
| `docs/时迹-液态玻璃底栏与消息提示（0.9.9.4）.md` | 底栏收缩、滑选、FAB、消息布局与本版验收记录 | 修改液态底栏交互、FAB 或消息位置时 |
| `HANDOFF.md` | 历史 + 决策记录（只追加） | 不整篇读取；先看最新节标题，再用 `rg -n` 搜关键词并只打开命中节 |
| `docs/时迹-开发文档.md` | 2026-09 原始需求快照（含已暂缓项） | 只在追产品意图时 |
| `docs/时迹-隐私加密方案.md` | 隐私备忘录加密方案：**已实现**（0.9.0 / 0.9.1 的上锁语义）。威胁模型、三个决策、备份/导入模型、实现记录 | 碰 `isPrivate` / vault / 备份格式前必读；§6 是拍板结果，§8 是文件清单 |
| `docs/时迹-待开发清单（0.9.5）.md` | 0.9.5 / 0.9.6 历史；§6 的 0.9.7 抽屉与下拉已构建并随 v0.9.7 发布；§5.1 的旧 FAB 数值已被 v0.9.7 的库参数取代 | 查历史时读；当前行为看 HANDOFF §61–§62 |
| `docs/液态玻璃-改造手册.md` | **当前改造地图**：毛玻璃仍用旧渐变模糊引擎；液态玻璃的顶栏、胶囊底栏、选中片和 FAB 都从 `KyantGlass.kt` 接库 | 任何玻璃样式或排障需求先读它；改旧滑杆只影响毛玻璃 |
| `docs/液态玻璃-重构评估（Backdrop）.md` | 2026-12-03 的**历史评估**与工具链兼容性证据；2026-12-15 已按方案 A 的 `backdrop:1.0.6` 落地（见 HANDOFF §61） | 想升 2.0.2 时先读工具链结论（仍需 Kotlin 2.4 + compileSdk 37） |
| `docs/液态玻璃-升级方案（backdrop 2.0.2）.md` | 为用上 `backdrop 2.0.2`（完整效果）的**工具链升级清单与理由**：目标版本矩阵、为什么卡 Kotlin 2.4/compileSdk 37、分阶段步骤、风险与触发条件 | 只有真要升级工具链时读；结论是"AGP 9.5.3 仍捆 Kotlin 2.2.10，唯一通道是 9.6 alpha"，**纯视觉需求不需要升级** |
| `tools/` | 环境安装、构建、模拟器、UI 驱动、帧测量 | 要复现实机验证时 |

HANDOFF 关键节：§5 设计决定｜§6 坑｜§18 设备端测试｜§26/§29 模糊根因｜§31.3–31.4 栏参数读法｜§33.2 两个参数出处｜§39.4/39.10–39.15 闪烁五轮｜§41–42 结案｜§43 计划盘点｜§44 文件夹归属｜§45 拼音 + 调试选项前身｜§46 调试选项改造 + 文档整理｜§47 渐变带 80/70 + 底栏可见性 + 旧参数 key 作废｜§48 遮罩归零 + 无遮罩下的两栏参数取舍｜§49 实验模式（两种栏样式）+ FAB 去底色｜§50 待办回收站 / 归档页 / 删除撤销 / 准时提醒入口 / 密码自愈｜§51 隐私备忘录（0.9.0）｜§52 隐私区一次访问一次解锁（0.9.1）｜§53 发布包统一进 dist/｜§54 指纹 AAD 修复 + 隐私页对齐 + 设置·样式 + 下拉入口（0.9.2）｜§55 橡皮筋下拉 + 同步横幅 + 私密明文导出/导入（0.9.3，导出部分见 §56 撤回）｜§56 渐近式橡皮筋 + 撤回单独导出 + 文件夹徽标 + 动态色横幅（0.9.4）｜§57 下一版记录｜§58 同步线进顶栏 + 点击同步 + 下拉提示（0.9.5）｜§59 FAB 液态玻璃样式（0.9.6）｜§60 0.9.7 的同步抽屉与下拉｜§61 液态玻璃全面换成 AndroidLiquidGlass｜§62 v0.9.7：隐私界面、筛选竞态、线型图标与动态色。

## 8. 待办 / 暂缓（别当欠账去补）

- **v0.9.10 已于 2026-12-29 构建发布**：合并公私共享混合块编辑器（1 级勾选清单 / 无序 / 有序列表与分割线、水滴悬浮工具栏、编辑器底部简洁文件夹名与列表卡片清单符号预览）、列表多选批量移动与返回键退出多选、WebDAV `.zip` 整库备份/还原/清理建议/恢复前口令验通与自动留底快照、同步冲突对比手选、WebDAV 配置生物识别/锁屏认证、就地转私密（自动拉起指纹 + 可选清理云端公开副本）、全局液态玻璃 `FloatingTopBar`、设置「外观 / 备忘录」去重重构、移除「转为待办」与死字段 `dailyReviewReminder`，并修复进出便签转场闪屏。详见 [decisions-editor-audit.md](docs/decisions-editor-audit.md)、[decisions-privacy-backup-history.md](docs/decisions-privacy-backup-history.md)、[decisions-visual-settings-cleanup.md](docs/decisions-visual-settings-cleanup.md) 与 HANDOFF §81。
- **v0.9.9.4** 的 Debug、全模块 JVM、Release、lintVitalRelease 与 APK 签名校验通过。SHA-256 `F788CE3DF788BC25C44935D33F2B337D3226AFA4DF7D7B6BCA2B76036E0196EC`。实施与验证见 [本版方案](docs/时迹-液态玻璃底栏与消息提示（0.9.9.4）.md) 和 HANDOFF §69，小米 14 真机待验。
- **v0.9.9.3**：2026-12-21 Debug、全模块 JVM、Release 与 lintVitalRelease 通过。SHA-256 `B8A7C6DDBEA3075283098BE884DF3E39527C5A924330319181872EECE4FEF4A4`。实现与验收范围见 HANDOFF §68 和 `docs/时迹-视觉与交互更新计划（0.9.9.3）.md`。
- **下一版开发清单（0.9.5 起）**：见 `docs/时迹-待开发清单（0.9.5）.md`。**0.9.5 已完成**：同步线搬进顶栏（配置坚果云后常显、**可点击立即同步**）、下拉提示改为**到一半（170dp 行程）才出现并弹落**。**0.9.6 已完成**：设置 · 样式 → **悬浮按钮（FAB）液态玻璃样式**（`backdrop:1.0.6`，默认 / 液态玻璃，两个 FAB 都跟随）。**0.9.9 已完成**：文件夹管理页与置顶。
- **v0.9.8 已于 2026-12-15 构建**：修掉液态顶栏整圈边框与底栏长按矩形水波、底部橡皮筋回弹闪出同步抽屉；搜索历史改为持久化；备份导入完成后重注册待办提醒并把文件 I/O 移出主线程。产物 `dist/TimeTrace-0.9.8-polish.apk`；JVM 103 条与设备端 16 条均通过，最终 0.9.8 包的 `assembleRelease` / `lintVitalRelease` 通过。
- **v0.9.9 已于 2026-12-16 构建**：新增文件夹管理页（查看公开备忘数、置顶/取消置顶、重命名、删除、新建）；置顶顺序复用已同步的 `sortOrder`。备忘录页移除选中文件夹后方的重命名/删除操作行，搜索与设置之间增加文件夹入口。调试参数只在毛玻璃主题下显示。FAB 入场去除透明度整层淡入，保留缩放与位移以避免黑色矩形渲染遮罩。产物 `dist/TimeTrace-0.9.9-folder-manager.apk`，`assembleRelease` 与 `lintVitalRelease` 通过；JVM 套件第一次通过，后续单独重跑因 Windows 锁住 Gradle 中间 jar 未能完成。
- **v0.9.9.1 修复阶段**：统一普通/隐私备忘编辑器的底部文件夹选择与字数栏，统一普通编辑器的圆角操作面板；统一普通顶栏背景，文件夹管理列表改为间隔卡片。增加樱花粉、薰衣草、琥珀品牌色预设与可选樱花线稿；液态玻璃底栏/FAB 增加按压、长按和回弹拖动反馈。新增近期专注记录页；隐私口令 72 小时未验证时强制口令并暂时停用指纹。跨天待办总览保持不变。备忘提醒仍保留兼容字段，本版不开放未完整实现的提醒功能。视觉卡片规范与详细记录见 HANDOFF §66。
- **v0.9.9.1 已于 2026-12-16 构建**：`:app:assembleDebug`、`:app:testDebugUnitTest`、`:core-data:testDebugUnitTest`、`:app:assembleRelease` 和 `:app:lintVitalRelease` 通过。Release 产物 `dist/TimeTrace-0.9.9.1-fix.apk`，2,371,771 B，SHA-256 `9B8A79FAED78A22409B7E7AC1CA4D9EB74C93D529C553AE3BAA68426D70C9D8B`；`aapt2` 核对版本 `0.9.9.1` / `48`。本次未做设备端冒烟：当前 `adb devices` 无在线设备。
- **v0.9.9.2 修复阶段**：普通编辑器文件夹/字数栏固定在底部；液态底栏长按可拖动选中片，胶囊随拖动拉宽压低；“品牌色板”改称“主题色”，并允许每个主题预设单独选择强调色。文件夹/便签长按多选，底部置顶/删除/重命名；统一 FAB 和卡片强调色边界。新增 AI 阅读导航索引，历史 HANDOFF 不再要求整篇读取。跨天待办总览仍暂缓。
- **v0.9.9.2 已于 2026-12-16 构建**：Debug、`app` / `core-data` JVM 单测、Release 和 `lintVitalRelease` 通过。产物 `dist/TimeTrace-0.9.9.2-fix.apk`，2,388,155 B，SHA-256 `F530B84D888316DBC5E9DE728C3A940993A3AEE27FDBD8E45FF4BA05887C7170`；`aapt2` 核对 `versionName=0.9.9.2` / `versionCode=49`。未完成设备冒烟：Android Emulator 被 Windows 拒绝创建用户目录的 `.android/emu-last-feature-flags.protobuf.lock`（权限错误 5），已停止模拟器启动。
- **隐私备忘录**：**0.9.0 已实现，0.9.2 修好指纹并重做界面，0.9.4 调整下拉手感、撤回单独的明文导出**（见 §5 第 16–18 条与 `docs/时迹-隐私加密方案.md`）。导出**统一只有 设置 · 数据与备份 → 导出备份**：整库 JSON，私密备忘以密文 + `vault` 包裹参数写入，不提供单独的隐私明文导出。还没做的两件：①私密备忘进坚果云同步（要做需同步 `vault` 记录并处理两端口令冲突）；②真机复测指纹（模拟器上已用 `adb emu finger touch` 验证开启与解锁，但真机的 BiometricPrompt 窗口行为仍值得再看一次）。
- **日记**：与隐私一起讨论过，未定表结构（独立表 + 日历 vs 备忘扩展）。

### 8.1 功能评估候选（2026-12-01 盘点，按"够不够用"排序；第 1、6 条已修，其余未开工）

> 2026-12-03：第 1、6 条已修（归档页、待办回收站 + 删除撤销 + 待办回收站过期清理），另补了"准时提醒"授权入口与同步密码自愈——详见 HANDOFF §50。下面保留原文，方便对照当时的问题描述。

1. **归档没有入口（bug 级）**：~~编辑页/长按能归档，但全 App 没有地方列出归档的备忘，`NoteRepository.observeArchived()` 无人调用——归档等于人间蒸发。~~ **✅ 已修**：设置 · 数据与备份 →「查看归档」列出归档备忘，可点开或取消归档；搜索结果里的归档备忘带「已归档」chip。
2. **备忘提醒是死字段**：`Note.reminderAt` 有列、有 DAO、有备份字段，但没有设置入口也没有调度器（待办提醒是完整的）。要么补（复用 `TodoReminderScheduler` 的形状），要么删。
3. **标签只能搜不能筛**：列表页没有按标签过滤的入口；搜索页的标签 chip 是搜索专用。
4. **文件夹不能排序**：`sortOrder` 有列，`create()` 永远写 0；文件夹多了之后顺序只能在"创建序"里忍着。
5. **备份全靠手动**：没有"上次备份于 N 天前"的提示，也没有自动备份。`MaintenanceWorker` 里加一个每日检查即可，成本很低。
6. **回收站只有备忘**：~~待办软删除后既看不见也恢复不了（专注记录同理）。要么补，要么在 README 写明"待办删除即永久"。~~ **✅ 已修**：待办左滑删除后提示条带「撤销」，设置 · 数据与备份 →「待办回收站」可恢复/彻底删除/清空；`MaintenanceWorker` 现在用同一个保留天数清理 `todos` 表。
7. **专注没有历史明细**：结束的会话只能在统计里看聚合，没有"最近 20 条专注记录"列表页。
8. ~~**搜索历史不落地**：只在内存里，重启即空。~~ **✅ 已修**：v0.9.8 起使用 DataStore 持久化最近 10 条，自动去重，清空也会写回。
9. **跨天待办只能一天天翻**：只有日视图，没有"未来/全部未完成"总览。
10. **统计只有热力图**：没有账本式的"每个文件夹/标签多少条"这类轻量洞察（可选）。
- 待用户拍板：转场加模糊（HANDOFF 36.7）；专注完成 400ms 呼吸是否保留（37.6 第 2 条）。
- 待真机结论：不同 GPU 是否更适合平台高斯（调试选项的 A/B 就是给它留的）。
- **已暂缓（2026-11-27）**：桌面小组件、平板/折叠屏、P2 组（子任务、数据安全增强等）。
- 已知技术债：`AppSettings.dailyReviewReminder` 有字段/有 key、全项目没人读；`Styles.kt` 的 `GlassSpec` 是死数字兜底；`tuning-set.ps1` 按 8 条旧滑杆驱动，0.8.3 起已失效（仅历史参考）。

## 9. 发布流程

**Git 开发流程（用户确认）**：不在主分支直接开发新功能。测试开发统一在 `dev` 分支进行，小步提交，代码和相关验收记录同提交；先构建独立试用包并运行对应测试，交给用户验收。只有验收确认后才合并主分支，按版本记录变更、更新文档并酌情打标签。未验收不得合并或覆盖既有正式包、分支和数据。


1. 改 `app/build.gradle.kts` 的 `versionCode` / `versionName`（唯一出处）。
2. 更新本文件 §2；HANDOFF **追加**新一节（不重写旧节）。
3. `.\tools\build.ps1 -Tasks ':app:assembleRelease',':app:lintVitalRelease',':app:testDebugUnitTest'`。
4. `aapt2 dump badging` 核对版本；装到模拟器冒烟：启动 → 四个 Tab → 设置 → 调试选项 → 搜索。
5. 复制/改名到 `dist/`：`dist/TimeTrace-<版本>-<绰号>.apk`（`.gitignore` 已排除 `*.apk`，子目录同样不入库；命名与清理规则见 `dist/README.md`）。
6. 提交：`feat|fix|docs|revert(scope): 一句话`；APK 与 `keystore/` 永不入库；keystore 另行备份。
7. 需要时打 tag。

## 10. 不要做的事

- 不要把搜索换回 FTS；不要把毛玻璃改回"半透明面板"；不要给卡片加模糊。
- 不要恢复 8 条模糊半径/染色滑杆（只保留渐变带宽度）。
- 不要改 `focus_alert` 的渠道 id / 重要度。
- 不要用 `Get-Content`/`Set-Content` 改含中文的源码或文档。
- 不要把私密备忘的明文写进任何同步文件或备份（备份里只放密文 + `vault` 包裹参数）；也不要从公开查询里去掉 `AND isPrivate = 0`，那是唯一挡住"密文出现在列表/搜索/同步里"的东西。
- 不要把 Keystore 生物识别包裹当成解锁的唯一路径：它换机就失效，口令派生（+ 恢复码）才是主路径。
- 不要在指纹认证之前对 auth-required 的 Keystore cipher 调用 `updateAAD()` 或 `doFinal()`（见 §5 第 18 条：会以"校验通过但开启失败"的形式炸）。
- 不要把「列表样式 / 排序」加回备忘录主页顶栏：它们现在只在 设置 · 样式 一处。
- 不要在 HANDOFF 中间插新节、不要"顺手重写"旧节；勘误用 ⚠️ 行首标注。
- 不要把测试数/APK 体积同时写进 README 和 HANDOFF；数字只维护在本文件。

- 编辑器阶段 1 + 2（D3–D12）沿用透明顶栏、独立悬浮胶囊与 NoteOverflowMenu。EditorCore 共用正文录制层，液态玻璃底栏双胶囊叠加，水滴工具栏只保留三合一列表与分割线。连续正文、单级列表项和分割线按块编辑，全文仍保存 Markdown。私密编辑器禁止标签、转待办及明文阅读位置和只读偏好，离开前由仓库先加密再排队写入。
