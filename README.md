# 时迹 TimeTrace

> 记录每一刻，看见每一天。
> 本地优先的「备忘录 + 待办 + 专注 + 统计」Android 应用，Kotlin + Jetpack Compose。

本仓库是依据 `时迹-开发文档.md` 实现的可运行工程，覆盖文档中的 **v0.1（备忘录 + 待办）** 与 **v0.2（提醒 + 番茄钟 + 联动）**，
并额外提供了统计页的「今日概览 / 近 7 天 / 本周汇总」。

---

## 1. 当前进度

| 版本 | 目标 | 状态 |
|---|---|---|
| v0.1 | 备忘录 + 待办基础 | ✅ 已完成 |
| v0.2 | 提醒 + 番茄钟 + 联动 | ✅ 已完成 |
| v0.3 | 统计 + 热力图 | ✅ 已完成 |
| v0.4 | 坚果云手动同步 | ⬜ 未开始 |
| v0.5 | 桌面小组件 | ⬜ 未开始 |
| v0.6 | 多主题 + 动画 | 🟡 主题切换已做，液态玻璃待做 |
| v0.7 | 平板 / 折叠屏 | ⬜ 未开始 |
| v1.0 | 打磨 | ⬜ 未开始 |

### 已实现的细节

**备忘录**

- 新建 / 编辑 / 删除，编辑时 600ms 防抖自动保存（顶栏显示「保存中… / 已自动保存」）
- 置顶、颜色标记、标签（可增删）、归档
- 三种列表样式：双列瀑布流 / 列表 / 紧凑列表；三种排序：更新时间 / 创建时间 / 标题
- 搜索标题 + 正文，结果关键词高亮，支持「全部 / 备忘 / 待办」筛选与搜索历史
- 回收站：恢复、彻底删除、清空；支持「保留 N 天后自动清理」
- 长按卡片可置顶 / 归档 / **一键转为待办** / 移入回收站

**待办**

- 按天组织：前一天 / 后一天 / 今天 / 日历选日期，顶部显示「已完成 X / 共 Y」进度
- 新建 / 编辑 / 删除，勾选完成；未完成在上，已完成可折叠
- 手势：左滑删除、右滑完成
- 优先级：普通 / 重要 / 紧急（左侧色条）
- 提醒：设置日期与时间，到点发通知，通知内可直接**完成**或**稍后提醒（10 分钟）**
- 重复：每天 / 每周 / 每月，完成后自动生成下一条（有防重复保护）
- 过期自动顺延：顶栏一键把今天之前的未完成待办挪到今天
- 每条待办右侧「▶」可直接启动专注

**专注**

- 番茄钟：可选关联任务（或「自由专注」），时长 15 / 25 / 45 / 60 分钟可选（默认取设置值）
- 大圆环显示剩余时间，显示当前阶段（专注 / 短休息 / 长休息）
- 开始 / 暂停 / 继续 / 跳过 / 放弃；放弃的时长也会记入统计
- **前台服务**：锁屏、切后台继续计时；通知栏显示剩余时间并提供「暂停 / 继续」「放弃」
- 专注结束回写待办：完成一轮后可一键把关联待办标记为已完成
- 每次专注落一条记录，统计今日分钟数 / 轮数与每日目标进度

**统计**

- 今日概览：完成待办、专注分钟、专注轮数、连续打卡天数
- **热力图**：月视图（7 列 × 5~6 行，一屏放下）/ 年视图（每周一列，横向滚动）
- 指标切换：专注时长 / 完成事项 / 综合得分；5 级配色按当前范围的最大值动态分级
- 点击任意一格查看当天详情（完成待办 X/Y、专注时长、专注轮数、综合得分）
- 近 7 天专注时长柱状图
- 本周汇总：本周完成事项、本周专注总时长、日均专注

**设置**

- 主题：跟随系统 / 浅色 / 深色；Android 12+ 动态取色（Material You）
- 视觉风格：Material 3 / 毛玻璃（分级降级实现）
- 专注：专注时长、短休息、长休息、长休息间隔、每日目标、自动开始下一阶段
- 数据：回收站保留天数、上次同步时间

---

## 2. 工程结构

```text
TimeTrace/
├─ app              主壳、导航、Application、设置页、WorkManager 维护任务
├─ core-data        Room 数据库、实体、DAO、仓库、DataStore 设置、依赖容器
├─ core-ui          主题（Material 3 / 深浅色 / 动态取色）、通用组件
├─ feature-note     备忘录：列表 / 编辑器 / 回收站 / 搜索
├─ feature-todo     待办：日视图 / 编辑器 / 提醒调度与通知
├─ feature-focus    专注：计时状态机 / 前台服务 / 通知 / 界面
└─ feature-stats    统计：今日概览 / 近 7 天 / 本周汇总
```

数据流与文档一致：`Compose UI → ViewModel → Repository → Room / DataStore / AlarmManager / WorkManager`，
UI 只读 ViewModel 暴露的 StateFlow。

---

## 3. 构建与安装

前置条件：

- JDK 17 或更高（本机使用 `C:\Example\User\.jdks\openjdk-25`）
- Android SDK，需包含 `platforms;android-36`、`build-tools;36.0.0`、`platform-tools`
- `local.properties` 中的 `sdk.dir` 指向 SDK 根目录

```powershell
$env:JAVA_HOME = 'C:\Example\User\.jdks\openjdk-25'
.\gradlew.bat :app:assembleDebug
# 产物：app\build\outputs\apk\debug\app-debug.apk
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

运行单元测试：

```powershell
.\gradlew.bat :core-data:testDebugUnitTest
```

> 注意：AGP 9 的内置 Kotlin 默认禁止 KSP 通过 `kotlin.sourceSets` 注册生成目录，
> 因此 `gradle.properties` 中设置了 `android.disallowKotlinSourceSets=false`。这是 AGP 报错信息中给出的官方开关。

> 注意：`avdmanager` 自带的 JDK 版本检查会把 Java 25 误判为过低，需要
> `SKIP_JDK_VERSION_CHECK=1`（其报错信息中已给出该开关）。

---

## 4. 与开发文档的差异及原因

| # | 文档写法 | 实现方式 | 原因 |
|---|---|---|---|
| 1 | 搜索用 Room FTS 全文索引 | `LIKE '%q%'` + 结果高亮 | **中文场景下 FTS 不可用**：FTS4/FTS5 的默认分词器会把一整段中文当成一个 token，搜「购物」匹配不到「购物清单」；能做中文子串匹配的只有 FTS5 `trigram`，而 Room 不暴露 FTS5 自定义分词器。`LIKE` 在个人量级数据上足够快且中文正确。 |
| 2 | 表里同时有 `id` 和 `remoteId` | 只用 UUID `id` | 主键已是全局唯一，`remoteId` 冗余。 |
| 3 | 仅 notes 有 `deletedAt` | 各表统一 `isDeleted` / `deletedAt` | 同步墓碑与回收站清理需要统一的时间字段。 |
| 4 | 标签只挂在笔记上 | `tags` + `note_tags` / `todo_tags` 共用 | 待办也需要分组。 |
| 5 | 番茄钟未指定计时方式 | 前台服务 + **结束时间戳**计时 | 进程被回收、doze、GC 暂停都不会让计时漂移，回到前台按时钟重算即可。 |
| 6 | 未指定 DI | `AppContainer` + 构造函数注入 | 规模不大，引入 Hilt 的收益低于其构建复杂度。 |
| 7 | 毛玻璃 / 液态玻璃 | 半透明面板 + 分级降级 | Compose 的 `Modifier.blur` 只能模糊自身内容；真实背景模糊需要 `RenderEffect` / `SurfaceControl`，属于文档中 P3 液态玻璃的范畴，留在 v0.6。 |
| 8 | 未指定 minSdk | `minSdk = 26` | API 26 起可直接使用 `java.time`，无需 desugaring，且覆盖绝大多数在用设备。 |

同时，文档里被我建议并已采纳的调整：UUID 主键、统一软删除字段、笔记/待办共用标签、番茄钟时间戳计时。

---

## 5. 验证情况

**静态验证**

- `./gradlew :app:assembleDebug` 构建通过，产出可安装的 `app-debug.apk`
- 合并后的清单已核对：`POST_NOTIFICATIONS`、`SCHEDULE_EXACT_ALARM`、`RECEIVE_BOOT_COMPLETED`、`FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_SPECIAL_USE`，以及 `FocusService`（`foregroundServiceType="specialUse"`）与两个广播接收器
- 18 个单元测试全部通过，覆盖日期边界（跨月 / 跨年 / 月末加月 / 倒计时格式化）与领域模型（摘要、标题回退、综合得分）
- Android Lint 通过，仅剩 7 条无关警告（依赖有新版本 / targetSdk 提示）

**在 Android 16 模拟器（Pixel 6，AEHD 硬件加速）上的实机运行验证**

| 流程 | 结果 |
|---|---|
| 首次启动 / 通知权限申请 | ✅ 正确弹出并通过 |
| 备忘录：新建 → 自动保存 → 返回列表 | ✅ 顶栏显示「已自动保存」，卡片显示标题 / 摘要 / 「刚刚」 |
| 备忘录：打开已有笔记 | ✅ 内容正确回填 |
| 备忘录：长按菜单 | ✅ 置顶 / 归档 / 转为待办 / 移入回收站 |
| 搜索 | ✅ 类型筛选 + 结果命中 |
| 待办：新建（优先级 / 提醒）→ 保存 | ✅ 日视图显示「已完成 0 / 1」 |
| 待办：勾选完成 / 取消完成 | ✅ 自动归入「已完成」分组 |
| 待办：左滑删除 | ✅ 行被移除 |
| 待办 → 专注联动 | ✅ 待办被预选进专注页 |
| 专注：开始 / 暂停 / 继续 / 放弃 | ✅ 圆环倒计时；放弃后时长仍入账（统计显示 2 分钟） |
| 专注前台服务 | ✅ `isForeground=true types=0x40000000`（specialUse），通知带 2 个操作按钮 |
| 待办提醒通知 | ✅ 准点触发，通知含「完成 / 稍后提醒」 |
| 通知「完成」操作 | ✅ 待办被标记完成且通知消失 |
| 统计 | ✅ 今日概览 / 近 7 天 / 本周汇总 / 连续打卡均正确 |
| 热力图月视图 | ✅ 7 列 × 6 行；5 级配色按范围最大值动态分级（造了 1/2/3/5 条完成记录，4 个色阶均正确显示） |
| 热力图年视图 | ✅ 每周一列、横向滚动、月份标签 1~12 正确 |
| 热力图交互 | ✅ 指标切换 / 月年切换 / 前后翻页 / 点击某天看详情 |
| Release（R8 压缩）包 | ✅ 1.76 MB，装到模拟器跑通全部主要流程，logcat 无崩溃 |
| 设置 / 深色模式 | ✅ 全部设置项渲染正常，深色配色正确 |

### 实机测试暴露并修复的 3 个缺陷

这几个问题在编译、单元测试和 Lint 中都是绿色的，只有真正跑起来才会暴露：

1. **导航路由占位符写错导致闪退**
   `route = "${NOTE_EDITOR}?${ARG_NOTE_ID}=${ARG_NOTE_ID}"` 少了花括号，
   运行时成为字面量 `todo_editor?todoId=todoId&date=date`，于是任何「新建待办 / 打开已有待办」
   都会抛 `IllegalArgumentException: Navigation destination ... cannot be found` 并闪退。
   已改为 `?${ARG}={${ARG}}` 形式。
2. **新建提醒从不注册闹钟**（功能性缺陷，最隐蔽）
   只有开机广播和后台维护任务会调用 `ReminderScheduler`，编辑页保存待办时**从未注册闹钟**，
   提醒根本不会响。已改为由 `TodoRepository` 在所有写路径（新建 / 保存 / 完成 / 删除 / 恢复 / 改提醒）
   统一调用 `TodoReminderScheduler` 同步；接口定义在 core-data，平台实现留在 feature-todo。
3. **窗口内边距叠加**
   外层 Scaffold 与各页面自己的 TopAppBar 都会应用状态栏内边距，导致顶部多出一段空白。
   已让外层 Scaffold 只保留底部导航栏空间。

### 复现验证的方法

模拟器与交互驱动脚本都已留在仓库 `tools/` 目录，可重复执行：

```powershell
& tools\install-emulator.ps1   # 下载 emulator + Android 16 镜像（约 2GB）
& tools\create-avd.ps1         # 创建 Pixel 6 / API 36 的 AVD
& tools\boot-emulator.ps1      # 无窗口启动（作为后台任务运行）
& tools\verify-app.ps1         # 等开机 → 装包 → 启动 → 截图 → 抓 logcat
. tools\ui-drive.ps1           # 交互驱动：Tap-Text / Tap-TextExact / Type-Text / Shot / Show-Logcat
```

> 注意：`adb shell input text` 不支持非 ASCII 字符（Android 侧会抛 NPE），
> 所以自动化输入只能使用英文；中文渲染通过界面文案本身验证。

---

## 6. 后续可以继续做的事情

1. **v0.3 热力图**：月视图 7×5~6、年视图 53×7、5 级配色、指标切换（专注时长 / 完成事项 / 综合得分）、点击某天看详情。数据层已具备（`FocusSessionDao.observeDailyFocus`、`DailyStats.score`）。
2. **v0.4 坚果云同步**：`/时迹/manifest.json` + 每条一个 JSON；冲突副本命名、分页与限流策略按文档第 9 节实现。实体里已预留 `remoteEtag`、`lastSyncedAt`、`isDirty`。
3. **v0.5 桌面小组件**：Jetpack Glance，4×2 列表 + 勾选完成。
4. **发布版瘦身**：`material-icons-extended` 让 debug APK 约 20MB，发布版应开启 R8 或替换为精选矢量图标。
5. **待办增强**：子任务、清单分组、拖拽排序、自然语言快速添加、周 / 月视图。
6. **通知增强**：渠道细分、免打扰时段、通知分组。
7. **数据安全**：JSON / Markdown 导出导入、应用锁、单条加密、同步前快照。
