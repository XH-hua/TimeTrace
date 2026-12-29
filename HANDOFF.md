# 时迹 TimeTrace — 交接说明

> 给下一次接手（人或 AI）看的**历史与决策记录**，按版本追加、只补不重写。
>
> **开工先读根目录 [AGENTS.md](AGENTS.md)**（当前版本、命令、坑、待办只在那里维护）；需要追溯"为什么这么定"时再回这里。最新一节是 **§47（v0.8.5）**，§46（调试选项 / 文档整理）、§45（拼音 / 调试选项前身）与 §44（文件夹）是前几次的结论；§38/§40 只是历史索引。

---

## 1. 当前状态

| 版本 | 内容 | 状态 |
|---|---|---|
| v0.1 | 备忘录 + 待办基础 | ✅ 完成并实机验证 |
| v0.2 | 提醒 + 番茄钟 + 联动 | ✅ 完成并实机验证 |
| v0.3 | 统计 + 热力图 | ✅ 完成并实机验证 |
| v0.3.1 | 搜索 / 颜色标记 / 视觉风格修复 | ✅ 完成并实机验证（见第 11 节） |
| v0.3.1~v0.3.4 | 搜索 / 颜色标记 / 备份导入导出 / 视觉修复 | ✅ 完成并实机验证（11、13、14、15 节） |
| v0.4~v0.4.1 | 坚果云手动同步；设置分页、便签日期、排序面板 | ✅ 真账号实机验证（16、17 节） |
| v0.5.0 | 文件夹（单层 + 单一归属）+ Room 迁移 1→2 | ✅ 完成并实机验证（19 节） |
| v0.6.0 | 视觉风格分层：简约（默认）/ Material 3 / 毛玻璃 | ✅ 完成并实机验证（20 节） |
| v0.6.1 | 真·背景模糊 + 液态玻璃 + 高开销提示 | ✅ 完成并实机验证（22 节） |
| v0.6.2 | 模糊调优：渐变底栏、FAB 玻璃化、两档拉开 | ✅ 完成并实机验证（23 节） |
| v0.6.3 | 自动保存只在真改动时触发、列表时间开关、底栏渐变模糊、液态玻璃转 Beta | ✅ 完成并实机验证（24 节） |
| v0.6.4 | 底栏模糊参数调整（此版本仍未真正模糊，见 26 节） | ⚠️ 已被 0.6.5 取代 |
| v0.6.5 | 模糊真正作用到内容（效果移到被记录的 layer 上） | ✅ 完成并实机验证（26 节） |
| v0.6.6 | 录制层不透明化收尾；顶栏模糊回退待做 | ✅ 完成并实机验证（27 节） |
| v0.6.7 | 顶栏也糊了；「低内存」标签不再静默关掉模糊 | ✅ 完成并实机验证（28 节） |
| v0.6.8 | 背景模糊取样层的真正根因；两栏统一渐变模糊的起点 | ✅ 完成并实机验证（29 节） |
| v0.6.8+ | 两栏统一的两段式渐变模糊 + 开发者模式（持久化调参） | ✅ 已提交（`7e5a73e`，31 节） |
| v0.6.9 | 顶栏模糊推广到待办 / 专注 / 统计；共享 `TopChrome` 组件 | ✅ 完成并实机验证（32 节） |
| v0.6.9+ | 模糊收工：视觉风格遗留清账 + 帧时间测量工具（无观感改动） | ✅ 已记录（33 节） |
| v0.7.0 | 动效第一批：统一动效词汇表、减少动效开关、列表增删/进度条/空态动画 | ✅ 完成并实机验证（34 节） |
| v0.7.1 | 动效第二批：Tab 转场（带位移）、二级页转场、预测返回 | ✅ 完成并实机验证（35 节） |
| v0.7.2 | 动效第三批：专注完成脉冲、FAB 落位、深浅色渐变 | ✅ 完成并实机验证（36 节） |
| v0.7.3 | 修底栏压住提示条；主题切换改成"水滴扩散"；圆环匀速填充 | ✅ 完成并实机验证（37 节） |
| v0.7.4 | 主题切换改成"擦掉旧界面快照"（真界面被揭示）；圆心改为被点的 chip 中心；系统切主题也走水滴；修掉浅色下"白底白图标"的状态栏 | ✅ 完成并实机验证（39 节） |
| v0.7.5 | 模糊闪烁：新增开发者滑杆「取样平滑」（取样在时间上指数低通后再模糊），默认 0 | ⚠️ **已回退**（在他设备上闪退，见 39.11） |
| v0.7.6 | 撤掉「取样平滑」；顶栏默认值改为用户自己那组 3 / 15 / 30% / 25% | ✅ 完成并实机验证（39.11） |
| v0.7.7 | 采样收进"渐变带"，栏的其余部分是纯色（用户方案）；遮罩改名实为"栏底色有多实" | ⚠️ **已按用户要求回退**（0.7.9 撤销，见 39.15） |
| v0.7.8 | 开发者模式新增「冻结取样」开关（判据：闪来自重算还是来自合成） | ✅ 完成并本地验证（39.14） |
| v0.7.9 | **毛玻璃外观退回 0.7.5/0.7.6 那版**（整栏铺满模糊样本 + 渐变遮罩）；底栏默认回到 10/80 | ✅ 完成并本地验证（**39.15**）；保留「冻结取样」 |
| v0.8.0 | 计时结束提醒改用独立高重要度渠道（到点必响）；设置·专注新增通知一节；开发者页新增「用降采样代替系统高斯」A/B | ✅ 完成并模拟器验证（**41 节**） |
| v0.8.1 | **毛玻璃闪烁结案**（用户实测：换降采样即不闪）；删掉「冻结取样」；金字塔层深 4 → 6 | ✅ 用户真机确认不闪（**42 节**） |
| v0.8.2 | 新建备忘继承当前文件夹；修好「移动到文件夹」被下一次自动保存重置；列表长按也能移 | ✅ 完成并模拟器验证（**44 节**） |
| v0.8.3 | **拼音搜索**（首字母 + 全拼 + 多音字，无迁移）；开发者模式收掉 8 条模糊滑杆 | ✅ 完成并模拟器验证（**45 节**） |
| v0.8.4 | 开发者模式改为 **「调试选项」**（默认关、内容常显 + 蒙版、3 秒确认）；保留渐变带宽度；降采样默认开启；文档新增 `AGENTS.md` | ✅ 完成并模拟器验证（**46 节，最新**） |
| v0.7.5? | 转场加模糊（用户提议，方案与代价见 36.7） | ⬜ 待用户拍板 |
| v0.7.5? | 专注完成那 400ms 呼吸是否保留（37.6 第 2 条） | ⬜ 待用户拍板 |
| v0.6+ | 自定义主题色、按分级挑默认档 | ⬜ 待做（21 节有方案） |
| — | 桌面小组件 / 平板折叠屏 / P2 组（子任务、数据安全增强） | ⏸ 暂缓（2026-11-27 决定） |

- 代码规模：**以 [AGENTS.md](AGENTS.md) 的"当前状态"为准**（2026-11-30 核对：主源码 89 个 .kt / 约 1.34 万行；75 个 JVM 单测 + 12 条设备端）。旧版本节里的 86 文件/60 测试/2.04 MB 等数字是当时快照，不要当现状。
- Debug APK 20.8 MB，**Release APK 2.04 MB**（R8 + 资源压缩，已签名）
- **60 个 JVM 单元测试 + 10 条设备端测试全绿**；Android Lint 剩 9 条无关警告（依赖有新版本 / targetSdk / 过时的 mipmap 限定符）
- 2026-10-01 起纳入 git（20.6 节；`git` 装在 `C:\usedata\Git\cmd\git.exe`，不在 PATH 里）

---

## 2. 环境（换机器需要重建的东西）

| 项 | 值 |
|---|---|
| JDK | `C:\Users\Xietao\.jdks\openjdk-25`（AGP 9 要求 17+；用 25 时 Kotlin 会回退到 JVM_24 目标，无实际影响） |
| Android SDK | `C:\Users\Xietao\Documents\AndroidSDK` |
| SDK 组件 | `platforms;android-36`、`build-tools;36.0.0`、`platform-tools`、`emulator`、`system-images;android-36;google_apis;x86_64` |
| 工具链 | Gradle 9.4.1 / AGP 9.2.1 / Kotlin 2.2.10 / KSP `2.2.10-2.0.2` / Compose BOM 2026.02.01 |
| 模拟器 | AVD 名 `timetrace36`（Pixel 6 / API 36），AEHD 硬件加速 |
| 签名 | `keystore/timetrace-release.jks`（**必须备份**，见第 9 节） |

### 重建脚本（都在 `tools/` 下）

```powershell
& tools\setup-android-sdk.ps1       # 命令行工具 + platform-tools
& tools\install-sdk-packages.ps1    # platforms;android-36 + build-tools;36.0.0
& tools\install-emulator.ps1        # emulator + Android 16 系统镜像
& tools\create-avd.ps1              # 建 AVD（需 SKIP_JDK_VERSION_CHECK=1）
& tools\boot-emulator.ps1           # 无窗口启动模拟器（后台）
& tools\verify-app.ps1              # 等开机 → 装包 → 启动 → 截图 → 抓 logcat
```

---

## 3. 常用命令

```powershell
# 构建（封装了 JAVA_HOME / ANDROID_HOME）
& tools\build.ps1 -Tasks ':app:assembleDebug'
& tools\build.ps1 -Tasks ':app:assembleRelease'
& tools\build.ps1 -Tasks ':core-data:testDebugUnitTest',':app:lintDebug'

# 装到模拟器
& 'C:\Users\Xietao\Documents\AndroidSDK\platform-tools\adb.exe' install -r \
  'TimeTrace\app\build\outputs\apk\release\app-release.apk'

# 驱动 UI（dot-source 后使用）
. tools\ui-drive.ps1
Tap-Text '待办'          # 按无障碍树里的文字/描述点击
Tap-TextExact '放弃'     # 精确匹配（对话框按钮常用）
Type-Text 'hello'       # 只能输入 ASCII
Shot 'my-shot'          # 截图到 tools/captures/
Show-Logcat
```

---

## 4. 架构速览

```text
app              主壳 + 导航 + Application + 设置页 + WorkManager 维护任务
core-data        Room 实体/DAO/仓库、DataStore 设置、AppContainer（手写 DI）
core-ui          主题（Material 3 / 深浅色 / 动态取色）、通用组件
feature-note     备忘录：列表（瀑布流/列表/紧凑）、编辑器（防抖自动保存）、回收站、搜索
feature-todo     待办：日视图、左右滑手势、优先级、提醒（AlarmManager + 通知动作）、重复规则
feature-focus    专注：FocusTimer 状态机 + FocusService 前台服务 + 通知
feature-stats    统计：今日概览、热力图（月/年）、近 7 天、本周汇总、连续打卡
feature-sync     坚果云 WebDAV 手动同步（SyncRepository + WebDavClient）
```

数据流：Compose UI → ViewModel → Repository → Room / DataStore / AlarmManager / WorkManager。
UI 只读 ViewModel 暴露的 StateFlow。

关键类：
- `core-data/di/AppContainer.kt`：所有仓库的唯一构造点；`AppGraph` 是给广播接收器/服务用的进程内单例入口
- `feature-focus/FocusTimer.kt`：object 单例状态机，**用结束时间戳计时**，进程被杀也不会漂移
- `feature-stats/StatsViewModel.kt`：概览 + 热力图（月/年网格、指标、5 级配色）
- `core-data/repository/TodoRepository.kt`：所有写路径统一同步提醒闹钟

---

## 5. 关键设计决定（不要轻易改）

1. **UUID 主键**：跨设备/同步时身份稳定；同步文件名直接用 id。
2. **统一软删除**：所有表都有 `isDeleted` / `deletedAt`，为同步墓碑和回收站清理服务。
3. **搜索 = `LIKE` + 拼音内存匹配，不是 FTS**：FTS4/FTS5 默认分词器把整段中文当一个 token，搜「购物」匹配不到「购物清单」；能中文子串匹配的只有 FTS5 `trigram`，而 Room 不暴露，且 minSdk 26 的系统 SQLite 也到不了 3.34。中文场景下 FTS 是错的，别改回去。拼音走 `PinyinTable`（GB2312 6763 字，构建期生成）+ `PinyinIndex` 缓存：含 ASCII 字母的查询在内存里做「原文 OR 拼音」，纯中文仍走 SQL（v0.8.3，§45.2）。
4. **番茄钟用前台服务 + 结束时间戳**：`foregroundServiceType="specialUse"`，通知带暂停/放弃两个动作。
5. **提醒由仓库统一调度**：`TodoReminderScheduler` 接口定义在 core-data，Android 实现在 feature-todo，由 `AppContainer` 注入。这样「新建/保存/完成/删除/恢复/改时间」六条写路径都不会漏掉闹钟。
6. **不用 Hilt**：规模不大，`AppContainer` + 构造函数注入更简单。
7. **毛玻璃 = 真实背景模糊**（早期"渐变底 + 半透明面板"的实现已在 0.6.x 被推翻）：把内容先录进一个 `GraphicsLayer` 作为取样层，再用 `RenderEffect`（0.8.1 起默认改用降采样金字塔 + 1px `BlurEffect`）糊回来。实现见 `core-ui/theme/Backdrop.kt` / `Theme.kt`。⚠️ 旧版这里写"不是真实背景模糊、属 P3"是 0.6.0 之前的结论，已过时。
8. **热力图配色公式**：`level = ceil(value * 4 / maxValue)`，0 单独表示无数据，最大 4 级。
9. **默认视觉风格是简约**：不挑设备、不耗电、第一印象最稳。毛玻璃 / 液态玻璃由用户主动选，且选之前弹一次耗电提示；用户选过就不再覆盖。
10. **模糊只给栏与 FAB，绝不给卡片**：顶部栏、底部栏、FAB 都参与（0.6.9 起四个 Tab 的顶栏都糊）；卡片模糊等于每帧每张一次离屏+模糊，文档 10.3 明确要求控制实例数量，别顺手加。⚠️ 旧版这里写"真模糊只给底栏"，已过时。
11. **底栏染色必须够不透明**：底栏本身是半透明的，下面那层**实时内容**会透上来盖过模糊样本；只调模糊半径看不出任何效果（详见 22.2）。

---

## 6. 踩过的坑（重复踩会浪费时间）

### 6.1 这台机器的 `pwsh` 实际是 **Windows PowerShell 5.1**，不是 PowerShell 7

- **无 BOM 的 `.ps1` 会按 ANSI 读取** → 脚本里出现中文就会解析失败。**所有脚本只用 ASCII**。
- 原生命令（curl / sdkmanager / keytool）往 stderr 写东西时，在 `$ErrorActionPreference='Stop'` 下会被提升为**终止性错误**。要用 `'Continue'` + 自己检查 `$LASTEXITCODE`。
- PowerShell 字符串里的反引号-n 会被 JS 模板字符串截断（写工具脚本时注意），用 `[char]10` 代替。
- 别用 `String.raw` 写含 Kotlin `"${...}"` 的模板——`String.raw` 不阻止插值，会直接报 `ReferenceError`。改用单引号拼接、占位符替换，或直接避免 Kotlin 字符串插值（用 `"%d月".format(x)`）。

### 6.2 AGP 9 的内置 Kotlin

- **不要**再应用 `org.jetbrains.kotlin.android` 插件，AGP 9 自带 Kotlin 编译。
- KSP 通过 `kotlin.sourceSets` 注册生成目录会被 AGP 拒绝 → 必须设 `android.disallowKotlinSourceSets=false`（AGP 报错信息里给了这个开关）。
- `avdmanager` 的 JDK 检查会把 Java 25 误判为"低于 17" → 设 `SKIP_JDK_VERSION_CHECK=1`。

### 6.3 设备/模拟器

- `adb shell input text` **不支持非 ASCII**（Android 侧抛 NPE）→ 自动化输入只能用英文；中文渲染靠界面文案验证。
- **`input text` 里的空格 = SPACE 键事件，而 Compose 里 SPACE 会「点击」当前获得焦点的可点击元素。** 没先点中输入框就打字时，第一个空格会点到当时的焦点元素上（顶栏搜索图标 / 返回箭头），表现为「打字打到一半自己跳到搜索页」「编辑页自己关了」。**必须先 `Tap-Text '标题'` 点中输入框再 `Type-Text`**。
- 顺带：不点输入框直接 `input text` 是**完全没有反应**的（不是丢字，是没有焦点）。
- 编辑页用 `Key-Back` 退不出去（实测），要用 `Tap-Text '返回'` 点顶栏返回箭头；而 `Tap-TextExact` 只比对 `text` 属性、不比对 `content-desc`，图标按钮一律用 `Tap-Text`。
- 设备端测试前若装的是 release 包会 `INSTALL_FAILED_UPDATE_INCOMPATIBLE`，先 `adb uninstall com.timetrace.app`（它会报 `DELETE_FAILED_INTERNAL_ERROR`，**但那只是报错，包其实已经删掉了**，直接重跑即可）。

- **`;` 等 shell 元字符会被设备端吃掉**：`adb shell input text "Opened; not edited"` 只有前半句进输入框，后半句被设备 shell 当成命令执行并报 `inaccessible or not found`；`& | > <` 同理。`%s` 只解决空格，不解决这些。
- **`Tap-Text` 命中的是文档顺序里第一个包含该串的节点**，而设置页的副标题常常也包含 chip 的文字（副标题「卡片显示创建时间…」里就有「创建时间」）。点 chip / 按钮一律用 `Tap-TextExact`。
- **`adb install -r` 失败会被管道吞掉**：把安装输出管到 `Select-Object -Last 1` 这类过滤器里，很容易只看到「构建成功」就以为装上了，然后对着旧构建调好几轮（v0.6.2 白折腾过几十分钟）。装完务必确认看到 `Success`，或者先 `adb uninstall` 再装。
- `uiautomator dump` 对**系统对话框**（权限弹窗）返回的 bounds 与真实像素不一致（实测偏移约 223px）；**应用内元素是准的**。权限弹窗建议直接 `adb shell pm grant` 规避。
- 精确闹钟要 `adb shell appops set com.timetrace.app SCHEDULE_EXACT_ALARM allow`，否则走不精确闹钟。
- 模拟器可 `adb root`，配合 `date -s` 改日期来造历史数据（注意改完要 force-stop 重启应用，让"今天"重算）。

### 6.4 本机沙箱

- 工作区 `C:\Project\DSHarness-Works` 曾经缺 `WRITE_OWNER`，导致 workspace-write 沙箱完全无法初始化（`SetNamedSecurityInfoW Win32 5`）。已用内置权限诊断脚本修复；本会话随后切到完全权限。

---

## 7. 下一步：v0.4 坚果云同步（账号已验证）

### 账号状态
- 服务器 `https://dav.jianguoyun.com/dav/`，账号 `xietao898022@outlook.com`，凭据文件在桌面 `坚果云WebDav.txt`（**不要写进代码库**）
- **2026-10-01 已验证**：`PROPFIND /dav/` 返回 `207 Multi-Status`，Basic Auth 通过
- 仍需用户确认：目标目录名（默认 `/时迹/`）、同步范围、冲突策略

### 已就绪的东西
所有实体都有 `remoteEtag`、`lastSyncedAt`、`isDirty` 字段，DAO 也有 `dirtyNotes()` / `dirtyTodos()` / `dirtySessions()` / `markSynced()`。`SettingsRepository` 已有 `wifiOnlySync`、`lastSyncAt`。

### 建议实现方式
1. 新建 `feature-sync` 模块（文档里就是这么规划的），提供 `SyncRepository` + `WebDavClient`。
2. 云端结构：`/时迹/manifest.json`（只存 id/标题/更新时间/etag/是否删除）+ 每条一个 `notes/<uuid>.json`、`todos/<uuid>.json`、`focus/<uuid>.json`。
3. 冲突处理：本地改云端没改→上传；云端改本地没改→下载；两边都改→生成「标题 (冲突副本 yyyy-MM-dd HH:mm)」，**绝不覆盖**。
4. 限流红线：每 30 分钟 600 次请求、单次最多 750 文件 → 先拉 manifest、只传变更、首次同步分批、遇 429 只提示不自动重试。
5. 网络：可以直接用 `java.net.HttpURLConnection` + Basic Auth，避免引入 OkHttp 新依赖；若要加，建议 `com.squareup.okhttp3:okhttp`。
6. 凭据：别明文进 DataStore。至少在 `EncryptedSharedPreferences`（`androidx.security:security-crypto`）里存应用密码。
7. 同步前做本地快照（文档 8.8 要求），失败可回滚。

### 注意
- 手动同步，**不做后台自动同步**（文档明确要求）。
- 同步范围：备忘录、待办、专注记录。

---

## 8. 已知限制 / 可改进项

| 项 | 说明 |
|---|---|
| 毛玻璃 | 只是半透明面板 + 分级降级，无真实背景模糊 |
| 近 7 天柱状图 | 按周内最大值相对缩放；只有一天有数据时会占满高度（数值标签仍准确） |
| 热力图偏好 | 指标/范围/锚点不持久化，重进应用回到默认（月视图 + 专注时长） |
| 搜索 | 只支持整串 `LIKE`，未做多词 AND、拼音、日期/标签筛选（属 P2） |
| 测试 | 只有 18 个 JVM 单测（日期边界 + 领域模型）；**没有 instrumentation / Compose UI 测试** |
| 图标 | 依赖 `material-icons-extended`，debug 包因此到 20MB（release 已由 R8 压到 1.76MB） |
| 待办增强 | 子任务、清单分组、拖拽排序、自然语言添加、周/月视图 未做 |
| 通知增强 | 渠道细分、免打扰时段、通知分组 未做 |
| 数据安全 | JSON/Markdown 导出导入、应用锁、单条加密 未做 |

---

## 9. 签名密钥（重要）

- 位置：`keystore/timetrace-release.jks` + `keystore/keystore.properties`（**已加入 .gitignore，不会进版本库**）
- 别名 `timetrace`，RSA 2048，有效期 30 年
- **务必把整个 `keystore/` 目录备份到安全的地方**（密码只写在这个目录的 properties 文件里）。
  丢了的话：已安装的用户无法覆盖升级，只能卸载重装。
- 换机器构建 release 时，把 `keystore/` 一起拷过去即可。

---

## 10. 交付物

| 文件 | 说明 |
|---|---|
| `app/build/outputs/apk/debug/app-debug.apk` | 调试版，20.2 MB，便于抓日志 |
| `app/build/outputs/apk/release/app-release.apk` | **签名发布版，1.76 MB，建议装这个** |
| `README.md` | 功能清单、构建方式、与文档的差异及原因 |
| `HANDOFF.md` | 本文件 |
| `tools/` | 环境安装、构建、模拟器、UI 驱动、截图等脚本 |
| `tools/captures/` | 实机验证过程中的截图与 logcat |

---

## 11. v0.3.1 修复记录（2026-10-01）

用户在真机实测后反馈 4 个问题，全部定位到根因并在模拟器上复验通过。

### 11.1 搜索时先闪出全部内容（已修）

- **根因**：`SearchViewModel.results` 用 `_query.debounce(250)`，而命中的是**上一次**查询的结果；初始查询是空串，`NoteRepository.search("")` / `TodoRepository.search("")` 会走 `observeNotes(...)` / `observeRange(0, MAX)` 返回**全部**记录。于是输入第一个字符后，全库内容会停留约 250ms 才被真正的命中结果替换。
- **修法**（三处一起改）：
  1. `SearchResults` 增加 `query` 字段，记录这批结果属于哪次查询；
  2. 空查询在 ViewModel 层直接短路成空结果，**永不**把空串交给仓库；
  3. 去掉 debounce（本地库查询足够快），用 `flatMapLatest` 取消上一次查询。
- **UI 侧**：`SearchScreen` 只在 `results.query == query.trim()` 时渲染结果，否则留空。宁可空一帧，也不显示不属于当前关键词的内容。
- 已实测：搜 `z` → 显示「没有找到「z」」，不出现其他条目；搜 `Release` → 命中 1 备忘 + 1 待办。

### 11.2 搜索结果点不开（顺手发现并修）

- `SearchScreen` 声明了 `onOpenNote` 但**从未被调用**，列表项也没有 `clickable`，所以搜索结果实际上不可点击。
- 现已让备忘 / 待办结果都可点，并新增 `onOpenTodo` 回调（导航到 `todoEditor(id, today)`）。实测点搜索命中的备忘能进入编辑页。

### 11.3 搜索历史永远为空（顺手发现并修）

- `SearchViewModel.commitQuery()` 从未被调用 → 历史列表恒为空。
- 现已接到两处：输入法的「搜索」动作（`ImeAction.Search`）、点击任一搜索结果时。实测清空输入框后能看到「搜索历史 · Release」。

### 11.4 编辑页看不到便签颜色（已修）

- 之前只有点开调色板才看得到颜色，正文区没有任何颜色提示。
- 现在：正文顶部一条 4dp 通栏色带 + 顶栏调色板图标按当前颜色着色（无颜色时用默认前景色）。截图 `tools/captures/editor-colored.png`。
- **仍待办**：调色板色块没有无障碍标签（`contentDescription`），读屏用户分不出颜色，后续补。

### 11.5 视觉风格两个选项看不出区别（已修）

- **根因**：`panelColor()` 定义了但**零调用点**，切到毛玻璃实际上什么都没变。
- 现在 `VisualStyle.GLASS` 会：铺一层由 `primaryContainer` / `tertiaryContainer` 与背景混出的竖向渐变底，并把 `background` / `surface` / `surfaceVariant` 的 alpha 调低（0.30 / 0.55 / 0.50），于是 Scaffold、Surface、AppBar、卡片整体透出渐变；卡片再加 1dp 发丝描边（`panelBorderColor()`）。
- 这是文档里的**降级实现**（半透明纯色替代模糊），不是真实背景模糊——真实模糊仍属 P3。
- 对比截图：`tools/captures/v03-material3-notes.png` vs `tools/captures/glass-list-colored.png`。

### 11.6 数据库迁移风险（重要，尚未处理）

- `AppContainer` 用的是 `fallbackToDestructiveMigration(dropAllTables = true)`，`TimeTraceDatabase` 仍是 `version = 1`。
- **任何实体加字段（比如以后加贴纸列）都会在升级时清空用户全部数据。** 等同步上线后，本地清空还可能被当成删除一并同步到云端。
- 建议在做贴纸 / 同步之前先补上 `Migration(1, 2)`，并去掉 destructive fallback。

---

## 12. 贴纸功能：可行性设计（本轮不实现）

用户希望加「贴纸」，作用类似颜色标记 —— 用手账风格的贴纸代替/叠加颜色。**本轮只留设计，不写代码。**

### 12.1 定位与交互（建议 MVP）

- 和颜色标记同级：一条便签挂**一个**贴纸，显示在列表卡片角落 + 编辑页顶部。
- 选择器复用调色板的交互：一行横排贴纸 + 一个「无」取消项，点选即生效。
- 颜色和贴纸**可以共存**（颜色是底色语义，贴纸是装饰语义）。

### 12.2 数据模型

| 方案 | 结构 | 适用 |
|---|---|---|
| 简单（推荐） | `NoteEntity.sticker: String?`，存贴纸目录 id | 一条便签一个贴纸 |
| 可扩展 | 新表 `note_decorations(noteId, stickerId, x, y, scale, rotation, z)` | 多个贴纸、自由拖放缩放 |

两条路径不冲突：先用简单方案，将来要自由摆放时把 sticker 迁到 `note_decorations` 的第一条记录即可。

### 12.3 贴纸资源四种做法

| 做法 | 体积 | 优点 | 缺点 |
|---|---|---|---|
| **内置矢量**（推荐） | 每个几 KB | 统一手账风格、可跟随主题着色、任意分辨率、R8 能压缩 | 细腻度不如位图 |
| Emoji 文本 | 0 | 当天就能做完，大号 emoji + 旋转就有贴纸感 | 各厂商 ROM emoji 造型不同，风格不可控，无法统一设计 |
| 位图 WebP | 每个 20~80 KB | 手账质感最好 | 30 个就 +1~2 MB，release 包从 1.76 MB 涨到 3~4 MB，且不可着色 |
| 用户自定义图片 | 不可控 | 可玩性最高 | 要处理选图/裁剪/缩略图，**同步时要传二进制**（坚果云 750 文件/次 + 限流），复杂度陡增 |

**建议**：内置矢量，30~60 个，包体增加 < 300 KB。

### 12.4 与同步的关系

- 若贴纸只是 id 字符串，JSON 同步零成本，跟 `color` 字段一样处理。
- 用户自定义图片则要新建二进制上传/下载通道，不建议在 v0.4 之前引入。

### 12.5 前置条件与工作量

- **前置**：必须先补 Room 迁移（见 11.6）。加一列会让 destructive fallback 清空全部数据。
- 工作量估计：数据层 + 选择器 + 卡片/编辑页渲染 ≈ 1 天；若要自由摆放（拖动/缩放/旋转/多贴纸）≈ 再 3~4 天。
- 无障碍：每个贴纸需要 `contentDescription`（文案可参考色块的 `NoteColorLabels`）。

### 12.6 结论

功能可行、成本可控，**主要风险是数据库迁移而不是贴纸本身**。等迁移补齐（本轮已去掉 destructive fallback）后随时可以开工。

---

## 14. v0.3.3（2026-10-01）：专注修复 / 底栏 / 备份 / 搜索

### 14.1 番茄钟其实一直坏着（重要）

- **症状**：用户反馈「专注页只是单纯计时，没有提醒休息」。
- **根因**：`FocusTimer.advance()` 在专注结束后把阶段切成 `SHORT_BREAK`，但没启动它（`hasSession = false`）；而此时页面上唯一的按钮写死了 `FocusKind.FOCUS`，按下去开的是**专注**而不是休息。于是**休息阶段永远进不去** —— 除非把「自动开始下一阶段」打开。
- **修法**：
  1. 设置项 `autoStartNext: Boolean` 换成 `FocusFlow { AUTO_BREAK, MANUAL, AUTO_ALL }`（布尔表达不了「专注结束自动休息、但下一轮专注手动开始」这个中间态，而它恰恰是主流做法）。
  2. `advance()` 按 flow 决定是否自动启动：`AUTO_BREAK -> current.isFocusPhase`，即只在专注结束时自动进休息。
  3. 专注页新增休息面板：阶段停在休息时显示「开始休息」，调用新增的 `FocusViewModel.startPendingPhase()`（沿用计时器里存的 todo 关联，不依赖页面局部状态）；另有「跳过休息，直接开始专注」。
  4. 老键 `auto_start_next` 仍会读取：`true -> AUTO_ALL`、`false -> AUTO_BREAK`，升级不丢用户选择。
- **实测**：1 分钟专注 → 到点后自动进入 `短休息 05:00` 并在跑；跳过休息后回到「专注 01:00」等待手动开始。两个方向都对。

### 14.2 专注时长

- 专注页的时长选择器原来**写死 25**，设置里的「专注时长」在这页完全不生效。
- 现在从 `AppSettings.focusMinutes` 播种，并加了「自定义」输入框（1~180 分钟）；点「开始专注」时把实际使用的分钟数写回设置，两边保持一致。
- 实测：专注页选 1 分钟后，设置页显示「专注时长 1 分钟」。

### 14.3 底栏改为浮动渐变（内容从栏后滑过）

- 之前内容被 `padding(bottom = 底栏高度)` 顶在栏上方，永远滚不到栏下面，所以「便签多时体现底栏效果」根本不可能发生。
- 现在：
  - 外层 Scaffold 的内容只消费**顶部** inset，列表延伸到栏下；
  - 底栏 `containerColor = Color.Transparent` + `Brush.verticalGradient`（透明 → 0.22/0.80 → 0.55/1 → 1）做淡出遮罩；
  - 遮罩用的是 `scrimColor()`（**基础**配色）。玻璃那套 role 的 alpha 被调低过，拿它做遮罩根本遮不住内容。
  - 新增 `LocalBottomBarInset`（core-ui），4 个 Tab 页各自给滚动内容留出「底栏 80dp + 系统导航栏 inset」，并把 FAB 抬高。
- 实测：滚动时卡片在底栏后淡出，Tab 文字仍清晰；FAB 不再被栏遮住。截图 `v033-bottombar-mid.png`。

### 14.4 JSON 备份导出

- 入口：设置 → 数据 → 导出备份。用 SAF (`CreateDocument`) 选位置，**不需要存储权限**。
- `core-data/backup/BackupExporter.kt` 手写 JSON（不为一个固定结构引入 kotlinx.serialization），**包含回收站内容** —— 备份漏掉回收站就不叫备份。
- 文档头：`format: "timetrace-backup"`、`version: 1`、`appVersion`、`exportedAt`、`counts`。
- 转义有单测覆盖：引号、反斜杠、`\n`、`\t`、控制字符输出为 `\uXXXX`。
- 实测：导出到 Downloads，12 654 字节，`JSON.parse` 通过，counts 与实际长度一致（25 备忘 / 14 待办 / 2 专注 / 0 标签，含 1 条回收站）。
- **只做导出，没做导入**；`version` 字段就是给以后的导入器预留的。

### 14.5 搜索：多词 AND + 标签筛选

- `SearchTerms` 把查询按空白切成最多 4 个词，SQL 用 4 个可选 LIKE 子句 **AND** 连接。Room 不支持可变数量的 LIKE（除非 RawQuery），所以用固定槽位 + 空串占位。
- `notes.search` / `todos.search` 新增 `:tag` 参数，用 `EXISTS (... note_tags JOIN tags ...)` 过滤。
- 仓库层 `search(query, tag)` 对空查询直接返回空 —— 顺手把 11.1 那个「空串 = 全库」的坑从仓库层也堵上。
- 搜索页加了标签 chip 行（`全部标签` + 各标签），并把它纳入「结果是否属于当前条件」的判断（`results.tag == tagFilter`），否则切标签会重演 11.1 的错位。
- 实测：`work` 标签筛选 23 → 1；清标签回到 23；查询 `Seed 22`（多词 AND）→ 1。

### 14.6 顺手修的 / 版本

- 设置页「关于」的版本号原来硬编码 `0.2.0`，早已过期；改为读 `BuildConfig.VERSION_NAME`（app 模块开启 `buildConfig = true`）。
- 单测 18 → 24（新增 `BackupExporterTest` 3 条、`SearchTermsTest` 3 条），全绿。
- `versionCode 4 -> 5`，`versionName 0.3.2 -> 0.3.3`；Release APK 1.78 MB。

---

## 15. v0.3.4（2026-10-01）：三处反馈修复 + 备份导入

### 15.1 专注页「自定义」被挤成竖条

- **根因**：5 个 chip 塞在一个 `Row` 里，宽度不够时 `FilterChip` 的 label 会自己折行，于是「自定义」竖着排。
- **修法**：换成 `FlowRow`（`ExperimentalLayoutApi`）：宽屏一行放得下就一行，窄屏自动折到第二行，不会挤压任何一项。

### 15.2 切换视觉风格会跳回备忘录列表（重要）

- **现象**：用户报告「切换视觉风格后会自动跳转到主页」。**不是刻意设计，是 bug。**
- **根因**：`TimeTraceTheme` 里原来写的是
  ```kotlin
  if (visualStyle == GLASS) Box { MaterialTheme(...) { content() } }
  else MaterialTheme(...) { content() }
  ```
  两个分支里 `content` 在**组合树中的位置不同**。切换风格时 Compose 把它们当成不同的节点，于是 `content` 子树里所有 `remember` 全部被丢弃 —— 包括 `AppShell` 里的 `rememberNavController()`。导航控制器被重建，路由回到起始页（备忘录），返回栈也空了（所以再按返回会直接退出应用）。
- **修法**：让组合结构**不依赖**风格。永远 `Box { MaterialTheme(...) { content() } }`，只有 modifier 和 colorScheme 随风格变化：
  ```kotlin
  val glass = visualStyle == VisualStyle.GLASS
  val backdrop = if (glass) Modifier.background(glassBackdrop(scheme)) else Modifier
  Box(modifier = Modifier.fillMaxSize().then(backdrop)) {
      MaterialTheme(colorScheme = if (glass) glassSurfaces(scheme) else scheme, content = content)
  }
  ```
- **教训（值得记住）**：包装组件里任何 `if/else` 只要改变了 children 的**层级**，就会重置整棵子树的状态。要分支就分支 modifier 或参数，**不要分支结构**。
- 实测：Material 3 ↔ 毛玻璃来回切都停在设置页；再按返回回到备忘录列表，不再退出应用。

### 15.3 备份导入

- 入口：设置 → 数据 → 导入备份 → 警告确认 → SAF 选文件。
- `core-data/backup/Json.kt`：手写递归下降 JSON 解析器。**纯 Kotlin**，所以能用普通 JVM 单测覆盖；`org.json` 只在设备上存在，用了就没法测。
- `core-data/backup/BackupImporter.kt`：**整体替换**，不是合并。合并需要逐行冲突规则，而「静默保留本地旧行」的恢复比不恢复更糟。整个替换在**一个事务**里，文件损坏会在删除任何数据**之前**抛错。
- 恢复后的行标记 `isDirty = true`、`remoteEtag = null`：备份回来的内容属于本地状态，下次同步仍需上传。
- 选择器用 `*/*`：用户转存过的备份可能被 provider 报成 `application/octet-stream`，灰掉比让导入去校验更糟。
- 实测：导入 v0.3.3 导出的文件 → 提示「已恢复 25 条备忘、14 条待办、2 条专注记录、0 个标签」；本地原有的 `work` 标签被一并替换（证明确实是替换语义）。

### 15.4 测试与版本

- 单测 24 → 28：新增 `JsonReaderTest` 4 条（对象/数组/标量、转义与 `\uXXXX`、**导出→解析往返**、畸形输入拒绝）。
- `versionCode 5 -> 6`，`versionName 0.3.3 -> 0.3.4`。

---

## 16. v0.4 坚果云同步（进行中，2026-10-01）

### 16.1 已落地

| 部分 | 位置 | 状态 |
|---|---|---|
| WebDAV 客户端 | `feature-sync/WebDavClient.kt` | ✅ 真机连通性已验证（能连上、401 识别正确） |
| 云端文件格式 | `core-data/sync/CloudFiles.kt` | ✅ 编译通过 |
| 实体 JSON 编解码 | `core-data/backup/EntityJson.kt` | ✅ 4 条单测（含往返） |
| 三方合并引擎 | `feature-sync/SyncRepository.kt` | ✅ 决策逻辑 7 条单测 |
| 凭据存储 | `core-data/security/SecretStore.kt` | ✅ Keystore AES-GCM，不明文落盘 |
| 设置界面 | 设置 → 坚果云同步 | ✅ 实机截图 `v04-sync-settings.png` |

### 16.2 两个偏离原计划的决定（都有理由）

**1. 用 OkHttp，不用 HttpURLConnection。** WebDAV 依赖 PROPFIND 和 MKCOL，而 `HttpURLConnection` 只允许 `{GET, POST, HEAD, OPTIONS, PUT, DELETE, TRACE}`，其它方法直接抛 `ProtocolException`。代价：release 包 1.79 MB → 1.94 MB。

**2. 一个实体种类一个文件，不是一条记录一个文件。** 即 `notes.json` / `todos.json` / `focus.json` / `tags.json` + `manifest.json`。

理由：坚果云限制 **600 请求 / 30 分钟**。按「一条一文件」的设计，750 条备忘的首次同步至少要 750 次请求 —— **直接超限**。按种类聚合后，一次完整同步不到 10 次请求，和用户写了多少东西无关。设计文档里「单次最多 750 文件」那条，说的正是这个天花板。

### 16.3 合并规则（`decide()`，7 条单测）

| 本地 | 云端 | 动作 |
|---|---|---|
| 没动 | 没动 | 什么都不做 |
| 改了 | 没动 | 上传 |
| 没动 | 改了 | 下载 |
| 改了 | 改了 | **冲突副本**，绝不覆盖 |
| 新增 | 云端没有 | 上传 |
| 曾经同步过 | 云端没有 | 本地删除（说明在别处被彻底清掉了） |

「云端没有」必须区分两种含义：**删除是以墓碑（isDeleted）形式随文件走的**，所以云端文件里没有这条 = 从未上传过 → 上传；但**曾经同步过**却不见了 = 在别的设备上被清空了 → 本地也删。用 `lastSyncedAt` 区分，这是整个引擎里最容易写错的一处。

标签是例外：`tags` 表没有 `isDirty` / `lastSyncedAt` 列，所以用 updatedAt 的 last-write-wins。可接受 —— 标签就是名字 + 颜色，而且删掉的标签会以墓碑留在云端文件里，不会消失。

### 16.4 踩到的坑

**1. 忘了 INTERNET 权限（只有真机才发现）**
连接测试在模拟器上直接失败，logcat 是 `Permission denied (missing INTERNET permission?)`。这个应用此前从没有联网功能，manifest 里一个权限都没有。**纯编译和单测都发现不了这个，必须在设备上点一次。**

**2. `CloudFiles.decodeManifest` 第一版写了句死代码**
`root.arr("kinds")` 对 JSON 对象永远返回空列表，于是 `if (kinds.isNotEmpty()) throw` 永远不会触发。`kinds` 是对象，必须走 `fields` 映射读。

**3. `parseXxx` 不是 `xxxFromObj`**
`EntityJson.parseNote` 收的是 String，但云端文件解析出来已经是 `JsonValue.Obj`。`*FromObj` 变体就是给这条路径用的。

### 16.5 还没做 / 没验证

- **成功路径的往返仍未经实机验证**：需要真实账号 + 应用密码。目前只验证到「连得上服务器、401 能正确识别」。
- 冲突副本只有单测覆盖，没有真机演练过。
- `wifiOnlySync`（仅 Wi-Fi 同步）已接上检查，未实机验证。
- 云端只创建 `/时迹/` 一层；所有文件平铺在它下面。
- 回收站 30 天清理会硬删本地行，靠 `lastSyncedAt` 判断「云端是否有过」来防止复活，但没有跨设备的长期墓碑表。这是已知简化。

### 16.6 真机验证（2026-10-01，真实坚果云账号）

全部在模拟器上对着真实 `dav.jianguoyun.com` 跑通；测试数据已从云端清除，`/时迹/` 目录保留但为空。

| 场景 | 实测结果 |
|---|---|
| 连接测试 | ✅「连接成功」 |
| 首次同步 | ✅「上传 4」（2 备忘 + 1 待办 + 1 标签） |
| 无改动再同步 | ✅「已是最新，无需同步」（连跑两次） |
| 本地改 + 云端改 | ✅「冲突副本 1」，本地与云端两份都在，**没有任何覆盖** |
| 云端删掉一行 | ✅「删除 1」，本地同步删除 |
| 中文目录名 `/时迹/` | ✅ 路径正确编码，文件全部落在该目录 |
| 云端文件被清空 | ✅「上传 N · 删除 0」，本地**没有被误删** |
| 跳过下载的那一次同步 | ✅「已是最新」，本地数据完好 |

冲突验证细节：本地把标题改成 `同步测试 A-local2`，同时在云端把同一条改成 `REMOTE EDIT TWO` 并推高 updatedAt。同步后本地同时存在这两条（后者标题为 `REMOTE EDIT TWO (冲突副本 2026-10-01 02:58)`），云端 `notes.json` 恰好 3 行，冲突副本的标签关联也保留。

### 16.7 验证过程中抓到的 bug（都很值钱）

**1. WebDavClient 从来没带 Authorization 头（最严重）**
所有请求都是匿名发出去的，服务器一律回 401，而 401 被映射成「账号或应用密码不正确」—— **看上去完全像密码填错了**。我上一轮甚至据此写下「401 正确识别」的结论，其实那次验证什么都没证明。
修复：五个方法都走同一个 `execute()`，在那里统一加 `Authorization`。补了 `WebDavClientTest`（MockWebServer，7 条），其中 `sendsBasicAuthOnEveryRequest` 专门盯这个回归。
**教训：一个错误的错误提示比没有提示更危险，它会让你以为已经验证过了。**

**2. 冲突副本没有标记为已同步 → 下次同步自己和自己冲突**
冲突副本按设计是脏的（`isDirty = true, lastSyncedAt = null`），推上云端后却没标干净。于是下次同步看到「本地脏 + 云端也变了」又生成一层副本，标题叠成 `REMOTE EDIT A (冲突副本 …) (冲突副本 …)`。
修复：**文件写成功后，把该种类的所有行统一标记为已同步**（文件就是本地状态的镜像，写完就没有待办项）。实测冲突同步后紧跟一次同步返回「已是最新」，不再套娃。

**3. 跳过下载时把本地行当成「云端已删除」（潜伏的删库 bug）**
`needsDownload` 为 false 时不会去取该种类的文件，于是 `remoteById` 是空的，而每一条本地行的 `lastSyncedAt != null`，判定结果全是 `REMOTE_GONE` → **整个库被删光**。之前的测试里 manifest 的时间戳恰好总是「更新」，所以从没走到这条分支。
修复：跳过一次下载**不等于**一次删除。`download == false` 时只推送本地脏行，完全不参与合并判定。

**4. 云端文件全没了 → 本地也被清空**
删掉云端文件后同步，App 报告「删除 4」，把自己刚上传的数据删了。
修复：`manifest == null` 说明账号被重置或文件被移除，**不是**大规模删除。新增 `cloudAuthoritative` 参数：云端文件读不到时，缺行一律视为「本地新增」→ 上传，而不是删除。单测覆盖了这两种情况。

**5. `lastSyncedAt` 用墙钟时间 → 时间戳在未来的行永远重复下载**
行带有未来 `updatedAt`（导入的备份、或设备时钟快）时，`remote.updatedAt > lastSyncedAt` 永远成立。修复：`lastSyncedAt = max(now, 行自身 updatedAt)`。

**6. 标签上传计数漏算**
首次同步（云端无文件）时标签的上传数不计数，因为计数被 `if (remote != null)` 挡住了。

### 16.8 现在的状态

- 目标达成：手动同步可用、冲突绝不覆盖、限流安全（一次完整同步约 9~10 次请求，远低于 600/30 分钟）。
- 单测 46 → 48；`feature-sync` 自己有 14 条（7 条合并决策 + 7 条 WebDAV 客户端）。
- 已知简化：没有跨设备长期墓碑表；`wifiOnlySync` 未实机验证；真实账号的成功路径只在模拟器上验证过，用户自己的手机尚未跑过。

---

## 17. v0.4.1（2026-10-01）：设置分页、便签日期、排序面板、毛玻璃重叠修复

### 17.1 毛玻璃下待办图标重叠（用户报告）

**根因不是行背景，是滑动操作的背景一直画在行下面。**

`SwipeToDismissBox` 的 `backgroundContent` 用 `errorContainer`（浅粉）铺满，并在行尾放了一个 `Icons.Filled.Update`（时钟）图标。行不透明时它被完全遮住；毛玻璃模式下每行只铺了 alpha 0.30 的 `background`，于是粉色和时钟图标直接透上来，和行尾的播放图标叠在一起。这正好解释「其它视觉风格没问题」。

**修复**：让背景随拖动淡入。**不要用 `dismissState.progress`** —— 它表示「朝当前锚点前进的比例」，静止时是 `1f`，第一版这么写装上去毫无变化。改用 `dismissState.dismissDirection != Settled` + `animateFloatAsState`。

实测：待办行恢复正常；慢速拖动（1200 ms）仍能触发完成/删除。

### 17.2 设置改为多级

- `SettingsSection` 枚举 + 5 条路由：`settings` / `settings_appearance` / `settings_focus` / `settings_data` / `settings_sync`。
- `SettingsScreen(section, …)` 拆成 ROOT 索引 + 4 个叶子页，每个叶子页是一个 `ColumnScope` 扩展 composable，共用底部的对话框与 SAF launcher。
- 顶层一屏放下：外观 / 专注 / 数据与备份 / 坚果云同步 + 关于。
- 回收站从备忘录的溢出菜单搬进 **数据与备份 → 打开回收站**。
- 顺手修了一个自己造的坑：数据页原本既有 `SectionHeader("回收站")` 又有 `SettingsRow("回收站")`，自动化点击命中了不可点的标题。改成「打开回收站」。

### 17.3 备忘录排序面板 + 设置图标

- 溢出菜单整个删掉，顶栏变成：搜索 / 排序 / 设置（齿轮）。
- 排序图标点开一个小面板，同时管**列表样式**与**排序**，当前项打勾。
- 回收站和设置都搬走后溢出菜单正好空了，三件事一起做最省事。

### 17.4 便签内的日期

- 编辑页标题下方显示 `创建于 … · 修改于 …`。
- **设置 → 外观 → 编辑页显示日期**：创建+修改 / 仅创建 / 仅修改（按用户要求做成可选项，`NoteDateDisplay`）。
- `NoteEditorViewModel` 新增 `createdAt` / `updatedAt` 两个 StateFlow；自动保存后同步刷新。
- 踩到的坑：ViewModel 里原本有个 `private var createdAt`，新加的 `val createdAt` 与它冲突（Conflicting declarations）。私有字段改名 `initialCreatedAt`。

### 17.5 版本

- `versionCode 7 -> 8`，`versionName 0.4.0 -> 0.4.1`；单测 48 全绿；APK 1.94 -> 1.96 MB。
- 截图：`fix-glass-todo.png`、`v041-sort-panel.png`、`v041-settings-root.png`、`v041-settings-appearance.png`、`v041-note-dates.png`。

### 17.6 下一批：文件夹（已与用户确认模型）

用户已选定 **单层 + 单一归属**：一条便签属于一个文件夹，文件夹不能嵌套。

- 数据：新表 `folders(id, name, sortOrder, createdAt, updatedAt, isDeleted, deletedAt)` + `notes.folderId`。**需要 Room `Migration(1, 2)`** —— 这是第一次真正用上 11.6 搭的迁移框架。
- 同步：folders 成为第 5 个种类文件；`notes.json` 增加 `folderId` 字段（老文件缺这个字段 → null，向后兼容）。
- UI：备忘录列表顶部一排文件夹 chip；长按菜单加「移动到文件夹」；文件夹的增删改在设置或列表里。
- **风险**：迁移写错会丢数据。必须验证「带数据的 0.4.1 → 0.5.0」升级路径，不能只测全新安装。

---

## 18. 设备端测试（instrumentation / Compose UI）—— v0.4.1 起可用

### 18.1 之前为什么没有
项目一直只有 JVM 单测：`testInstrumentationRunner` 没配、没有 `androidTest` 源集、测试依赖一个都没声明。

### 18.2 现在装好了什么

`gradle/libs.versions.toml`：
- `androidx.test:runner:1.7.0`
- `androidx.compose.ui:ui-test-junit4`（版本来自 Compose BOM）
- `androidx.compose.ui:ui-test-manifest`（`debugImplementation`）
- `androidx.room:room-testing`（给迁移测试用，`MigrationTestHelper`）

`app/build.gradle.kts`：
- `testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"`
- `testOptions { animationsDisabled = true }` —— 动画会让 Compose 断言和时钟赛跑
- `androidTestImplementation` 一组 + `debugImplementation(ui-test-manifest)`

### 18.3 测试用的骨架：`TestGraph`
`app/src/androidTest/.../TestGraph.kt`：**内存 Room 数据库 + 真实仓库**，不是一堆 mock。

理由写进了注释：真正跑到用户面前的 bug（搜索闪全库、番茄钟休息不可达、滑动背景透色）**全都活在 ViewModel / 仓库 / SQL 的连接处**。mock 会顺着生产代码的假设走，然后报绿。

### 18.4 现有 3 条设备端测试（全部通过，6.4 秒）

| 测试 | 覆盖 | 耗时 |
|---|---|---|
| `narrowingSearchShowsOnlyMatchesAndNeverTheWholeLibrary` | 搜索只留命中、不闪全库；空结果文案 | 3.6s |
| `indexListsEverySectionAndReportsTheOneTapped` | 设置索引四项齐全 + 回调正确 | 1.1s |
| `theAppearancePageOffersTheDateChoice` | 外观页的三个日期选项 | 0.9s |

运行：`.\gradlew.bat :app:connectedDebugAndroidTest`

### 18.5 两个必须知道的坑

**1. 设备上装了 release 包时会 `INSTALL_FAILED_UPDATE_INCOMPATIBLE`**
设备端测试装的是 **debug** 包，和 release 的签名不一致。跑之前先 `adb uninstall com.timetrace.app`。
（本次实测：`adb uninstall` 报了 `DELETE_FAILED_INTERNAL_ERROR`，但随后测试仍然装上了并跑通 —— 说明包其实已经被移除，那条报错可以忽略。）

**2. 时间成本比 JVM 单测高一个数量级**
一次完整运行约 **3 分钟**（编译 + 安装 + 执行），测试本身只占 6 秒。JVM 单测是十几秒。
所以策略是：**逻辑放 JVM 单测，接线和迁移放设备端测试**，不要什么都往设备上搬。

### 18.6 下一步该补的设备端测试
1. **Room 迁移 1 → 2**（文件夹要用）——`MigrationTestHelper` + 已导出的 schema。这是最该有的一条：迁移写错会丢用户数据，而这是唯一能真正测到它的手段。
2. 番茄钟阶段流转（专注 → 自动休息 → 等待下一轮）。
3. 同步冲突副本（需要一个假的 WebDAV 服务器，稍麻烦，可以晚点做）。

---

## 19. v0.5.0（2026-10-01）：文件夹

用户选定的模型：**单层 + 单一归属**（一条便签属于一个文件夹，文件夹不嵌套）。标签继续负责横切，文件夹负责归属。

### 19.1 数据层

- 新表 `folders(id, name, sortOrder, createdAt, updatedAt, isDeleted, deletedAt, remoteEtag, lastSyncedAt, isDirty)` —— **从第一天就带全套同步簿记**（当年标签表没有，只好给它一个 LWW 特例）。
- `notes.folderId TEXT`（可空 = 未分类）+ 索引。
- `TimeTraceDatabase` version **1 → 2**；`MIGRATION_1_2` 是纯增补：`ALTER TABLE notes ADD COLUMN folderId` + 建 `folders` 表 + 三个索引。**没有重建表、没有删列**，旧数据原样保留，只是 folderId 为 NULL。
- 删除文件夹时把其中便签的 `folderId` 置空（`NoteDao.unfileFolder`），否则那些便签会指向一个已删除的文件夹，只能在「全部」里看到。

### 19.2 同步

- `folders` 成为**第 5 个种类文件**（`folders.json`），走和其他种类完全一样的三方合并，而不是标签那种 LWW。
- `notes.json` 增加 `folderId`；旧文件缺这个字段 → 解析为 null，向后兼容。
- 文件夹名冲突同样生成「名称 (冲突副本 时间)」。
- 云端删掉文件夹 → 本地同步删除时也把其中的便签解绑。

### 19.3 备份
备份文件增加 `folders` 数组与 `counts.folders`；旧备份缺少该数组时按空处理。

### 19.4 UI

- 备忘录列表顶部一排 chip：`全部 / 未分类 / 各文件夹 / ＋新建`。
- 选中某个文件夹时，下方多出一行 `文件夹「X」 重命名 删除`。只在选中时出现 —— 放在 chip 上靠长按会和 chip 自己的点击抢手势。
- 编辑页「更多」→ **移动到文件夹**（列出未分类 + 各文件夹，当前项打勾）。
- 卡片显示文件夹徽章，这样在「全部」里也能看出归属。（「紧凑列表」样式下不显示，那一行本来就窄。）

### 19.5 迁移测试 —— 第一次真正用上设备端测试

`app/src/androidTest/.../MigrationTest.kt`：建一个 v1 数据库、插一条便签和一条待办、跑 `MIGRATION_1_2` 并让 Room **校验 schema**，然后断言旧数据还在、`folderId` 是 NULL、`folders` 表存在且为空。

**这是唯一能发现迁移写错的测试** —— 全新安装根本不会执行迁移。

### 19.6 踩到的坑：`room-testing` 与 Compose BOM 的序列化版本冲突（两层）

`MigrationTestHelper` 一解析 schema 就抛 `AbstractMethodError: GeneratedSerializer.typeParametersSerializers()`。

1. `room-testing:2.8.5` 是按 `kotlinx-serialization 1.8.1` 编译的，而 **Compose BOM 把整张依赖图钉在 1.7.3**。
2. **只在 `androidTest` 配置里 force 没用** —— instrumentation 测试跑在**应用进程**里、共用同一个 classloader，debug 应用自身的 1.7.3 仍然会被加载。

修法：把 `force` 扩到 **debug 与 androidTest 两类配置**（release 不受影响）。

附带一个小坑：配置名是 `debugAndroidTestRuntimeClasspath`，不是 `androidTest*`；用 `startsWith("androidTest")` 匹配会**静默不生效**，白折腾一轮。

### 19.7 版本

- `versionCode 8 -> 9`，`versionName 0.4.1 -> 0.5.0`；APK 1.96 -> 1.98 MB。
- JVM 单测 48 全绿；**设备端测试 4 全绿**（3 条 UI + 1 条迁移）。
- 截图：`v050-folder-chips.png`、`v050-folder-badge.png`。

### 19.8 下一步（用户已定优先级）
1. **外观**：先做**简约风**（白底黑字、少装饰），之后再讨论**高斯模糊**或其它高级风格。
2. 平板 / 折叠屏适配：**暂缓**（用户明确先不做）。


---

## 13. v0.3.2 收尾（2026-10-01）

用户圈定的收尾范围：数据库迁移安全、色块无障碍标签、热力图偏好持久化，外加 11.4 提到的「颜色显示开关」。

### 13.1 数据库不再可能被静默清空（重要）

- `AppContainer` 去掉 `fallbackToDestructiveMigration(dropAllTables = true)`，改为 `addMigrations(*TimeTraceDatabase.MIGRATIONS)`。
- `MIGRATIONS` 目前是空数组；任何新 schema 变化都必须自己补 `Migration(x, y)`，漏了会**大声报错**，而不是默默清库。
- `TimeTraceDatabase` 开启 `exportSchema = true`，schema JSON 导出到 `core-data/schemas/com.timetrace.core.data.local.TimeTraceDatabase/1.json`，下次改表可以先 diff 它再写迁移。
- 配置在 `core-data/build.gradle.kts`：`ksp { arg("room.schemaLocation", "$projectDir/schemas") }`。
- **坑**：加这个 KSP 参数后第一次构建会报 `kotlinx.serialization... Expected start of the object '{', but had 'EOF'`（KSP 增量缓存脏了）。跑一次 `gradlew :core-data:clean` 再构建即可，**不用改代码**。

### 13.2 编辑页颜色显示开关

- 新增 `AppSettings.showNoteColorInEditor`（默认开），设置页位置：外观 → 编辑页显示颜色标记。
- 关闭后编辑页既不画色带，调色板图标也不再着色 —— 颜色只保留在列表卡片上。实测开关前后各截了一张图。

### 13.3 色块无障碍标签

- 调色板那 7 个圆点原来对读屏完全不可辨（没有文字也没有语义）。
- 现在每个圆点都有 `contentDescription`（无颜色 / 红色 / 橙色 / 黄色 / 绿色 / 蓝色 / 紫色）并标记 `selected`。实测 `uiautomator dump` 已能读到这些描述。

### 13.4 热力图偏好持久化

- `heatmapMetric` / `heatmapRange` 存进 DataStore（存**枚举名**，因为这两个枚举住在 feature-stats，core-data 不能反向依赖它）。
- `StatsViewModel` 在 `init` 里恢复；另有 `choiceMade` 标志，防止晚到的「恢复」把用户刚点的选择又盖回去。
- 实测：切到 年视图 + 完成事项 → `am force-stop` → 重开 → 仍是 年视图 + 完成事项。

### 13.5 版本与结果

- `versionCode 3 → 4`，`versionName 0.3.0 → 0.3.2`。
- Release APK 仍为 1.76 MB，18 个 JVM 单测全绿，模拟器实机复验通过，无崩溃。
- 本轮截图：`editor-colored.png`（色带开）、`editor-color-off.png`（开关关）、`heatmap-restored.png`（偏好恢复）。

---

## 20. v0.6.0（2026-10-01）：视觉风格分层 + 简约风 + 同步流量提示

> 本节是最新的一节（第 13 节排在上面是因为它当年是补写的）。

### 20.1 把「风格」从散落的分支改成一张表

原来只有 Material 3 / 毛玻璃两档，判定散在三处：`TimeTraceTheme` 里的 if/else、`panelColor()`、`MainActivity` 里那个**带 `else` 兜底**的 `when`。加第三档要么改每个屏幕，要么漏改之后**静默**变回 Material 3（不报错、只是设置看起来没生效）。

现在 `core-ui/theme/Styles.kt` 是一张表，一个 `VisualSpec` 描述一档：

| 字段 | 作用 |
|---|---|
| `light` / `dark` | 该档自己的完整配色（含 container 角色） |
| `honoursDynamicColor` | 是否接受壁纸取色（简约为 `false`） |
| `backdrop` | 铺在全局的底色（毛玻璃的渐变），null = 纯色 |
| `transform` | 在选定配色上做变换（毛玻璃降 alpha） |
| `panelFill(scheme, elevated)` | 卡片/面板填充色 |
| `panelBorderAlpha` | 发丝描边透明度，0 = 不画 |
| `cornerScale` | 卡片圆角倍率（配合新的 `panelShape()`） |
| `typography` | 字号，null = Material 3 默认 |

- 加一档 = 一个 `VisualSpec` + 两处枚举（core-data 存值 / core-ui 渲染）+ 设置页一个 chip。
- `MainActivity` 的 `when` **故意不写 else**：漏一档直接编译失败，不会静默降级。
- 组合结构照旧**不按风格分支**（0.3.2 的教训），只有 modifier / 配色 / 字号变。

### 20.2 简约风（"简约"）

- 白底黑字：亮色 `#FFFFFF` / `#111111`，暗色 `#0B0B0B` / `#EDEDED`；primary/secondary/tertiary 全部灰阶，连错误色也压成砖红。
- **明确拒绝动态取色**：设置页那一行开关在简约下**置灰**并说明原因。壁纸取色与「黑白」互斥，留一个按了没反应的开关比没有更糟。
- 卡片：`surfaceContainerLow` + 1dp 发丝（`onSurface` 14%）+ 圆角 16→12dp（`cornerScale = 0.75`），无阴影。
- 字号：只动三处 —— `titleLarge` 22→20sp 且 Medium、`headlineSmall` 22sp、`labelSmall` 字距 0.3。装饰只剩文字，标题得承担原来色块承担的层次。
- 实测：`v060-minimal-light-notes.png`、`v060-minimal-dark-notes.png`、`v060-style-picker-minimal.png`。

### 20.3 顺手修掉的：`surfaceContainer*` 一直是 Material 基线紫

`lightColorScheme()` / `darkColorScheme()` 只填了十来个角色，`surfaceContainer*` 那一族**没填**，于是回退到 **M3 基线配色**（`#F3EDF7` 一类偏紫的灰）。对话框、填充卡片、底部面板恰恰从这里取色 —— 品牌青的界面里一直混着紫灰。

现在 11 个角色（`surfaceContainerLowest/Low/…/Highest`、`surfaceBright/Dim`、`inverseSurface/OnSurface`、`outlineVariant`）都按品牌中性色补齐。对比 `v060-material3-branded-dialog.png`（青灰）与更早的截图。

**注意**：开着动态取色时看不到这个差异（壁纸配色覆盖整张表），只有关掉动态取色才走品牌配色。

### 20.4 同步：删掉形同虚设的「仅 Wi-Fi」，换成一行明确提示

- `wifiOnlySync` 存在 DataStore 里、`SyncRepository.onWifi()` 有闸门，**但设置页从来没暴露过它** —— 用户碰不到、却能让同步抛错的开关。
- 按用户决定（手动同步不需要 Wi-Fi 限制）：删掉 `AppSettings.wifiOnlySync` / `KEY_WIFI_ONLY` / `setWifiOnlySync` / `onWifi()`；`SyncRepository` 因此不再需要 `Context`，构造函数少一个参数（两处调用点同步改）。
- 设置 → 坚果云同步新增一行小字：「流量提示：同步会消耗网络流量，移动数据同样可以同步；首次同步或改动较多时流量更大，建议在 Wi-Fi 下进行。」

### 20.5 测试

- 设备端 4 → **7 条**：
  - `ThemeStyleTest.switchingTierKeepsStateRememberedInsideTheTheme` —— 把 0.3.2 那个「切风格跳回主页」的根因（组合树位置变化导致 `remember` 全丢）钉成回归测试；
  - `ThemeStyleTest.eachTierCarriesItsOwnDecorationRules` —— 毛玻璃必须降 surface alpha、简约必须有发丝且拒绝壁纸取色、圆角倍率必须不同、各档配色必须不同；
  - `SettingsScreenTest.theAppearancePageOffersEveryVisualTierAndPersistsTheChoice` —— 三档都能点，且真的写进 DataStore（枚举名才是重启后生效的东西），测试结束把偏好写回默认。
- JVM 48 条不变，全绿。

### 20.6 版本与 git

- `versionCode 9 → 10`，`versionName 0.5.0 → 0.6.0`。
- **工程进 git 了**：基线提交 `chore: baseline v0.5.0` 在改动之前。两处修正：
  - `.gitignore` 原来只有 `/build`，**只忽略根目录**，模块级的 243MB 构建产物会被一起提交 → 改成 `build/`，并补 `.kotlin/`；
  - 加 `.gitattributes`（`* text=auto eol=lf`，`*.bat` 保持 CRLF）并把仓库设成 `core.autocrlf=false`，避免行尾在检出时被改写。
- 截图：`v060-style-picker.png`、`v060-minimal-light-notes.png`、`v060-minimal-dark-notes.png`、`v060-glass-light-notes.png`、`v060-material3-notes.png`、`v060-material3-dialog.png`、`v060-material3-branded-dialog.png`。

---

## 21. 视觉风格后续方案（讨论稿，尚未开工）

### 21.1 真·背景模糊 —— 最值得先做的一件

现状：毛玻璃是「渐变底 + 半透明面板」，`Modifier.blur` 只能模糊**自身内容**，所以严格说现在没有任何模糊。

| 方案 | 做法 | 成本 | 风险 |
|---|---|---|---|
| **A. 自己录背景层**（推荐试点） | Compose 1.7+ 的 `rememberGraphicsLayer()`：背景内容 `drawWithContent { graphicsLayer.record { drawContent() }; drawLayer(graphicsLayer) }`，对 layer 施加 `BlurEffect(半径, TileMode.Clamp)`，面板画在它上面 | 中（100~150 行 + 坐标对齐） | 每帧重录整屏会掉帧，必须限制「只在可见时录、只录视口」 |
| B. 引入 `dev.chrisbanes.haze` | 一个 modifier 搞定 | 低 | 多一个第三方依赖（release 体积 +约 50KB），要跟版本 |
| C. 系统 `Window.setBackgroundBlurRadius` | Android 12+ 官方 API | 低 | **只能糊窗口背后**（壁纸/别的应用），糊不了应用自己的列表 → 不适用 |

建议：先按 A 做**单点试点**（底部导航栏背后），用 `adb shell dumpsys gfxinfo` 量一次帧率；如果不达标再考虑 B。文档 10.2 的「中端降低模糊半径、低端回退纯色」只有在这条路走通后才有意义。

### 21.2 液态玻璃（P3，最后做）

- 组成 = 真模糊 + 镜面高光边框 + 更大圆角/内阴影 + 弹性动画。
- 依赖 21.1。建议只在 **API 33+ 且非低端机**开放，其余自动回退到毛玻璃。
- 文档 10.3 要求「严格控制实例数量」：只给底栏 / 顶栏 / 卡片用，别整屏叠。

### 21.3 设备分级（文档 10.2）

- 现状：完全没有分级，毛玻璃在所有机器上长一个样。
- 建议：`ActivityManager.isLowRamDevice` + 总内存 + `Build.VERSION.SDK_INT` 打分得到 HIGH/MID/LOW：
  - **只在用户还没选过风格时**用它决定默认档；
  - 用户选过就**不覆盖**，只在「低端机选了液态玻璃」这类超档情况下提示会自动降级。
- 成本低（约 80 行 + 一条单测），但要和 21.1/21.2 一起才有意义。

### 21.4 自定义主题色（文档 10.1 的「后续」项）

- 与风格正交：只换 Material 3 / 毛玻璃两档的 primary/secondary/tertiary。
- 需要一个「种子色 → 完整 M3 色调板」的算法（`material-color-utilities` 的 HCT，或自己按 HSL 近似）。
- 与动态取色冲突：开动态取色时以壁纸为准，色板置灰（和现在简约风的处理一致）。
- 成本中等，建议排在模糊之后。

### 21.5 动画（v0.6 的另一半）

- 页面切换、列表增删、风格切换过渡。
- **注意**：风格切换动画不要再用「结构分支」，只动值不动树（`animateColorAsState` 之类），否则重演 0.3.2。

**建议顺序**：21.1 试点 → 21.3 分级 → 21.4 自定义主题色 → 21.2 液态玻璃 → 21.5 动画。

> 2026-10-01 更新：21.1 与 21.2 已经做完，见第 22 节。21.3 的「能力降级」部分也顺带做了（`VisualCapabilities`），剩下的只是「按分级挑默认档」。接下来优先级最高的是 **21.5 动画**与 **21.4 自定义主题色**。

---

## 22. v0.6.1（2026-10-01）：真·背景模糊 + 液态玻璃 + 高开销提示

### 22.1 现在的毛玻璃是真的在模糊

以前「毛玻璃」= 半透明纯色 + 渐变底，**没有任何模糊**（文档里也写明了那是降级实现）。现在底栏会真的把滑过它下面的内容糊掉。

实现（`core-ui/theme/Backdrop.kt`）：

| 部件 | 作用 |
|---|---|
| `rememberBackdropState()` | 持有记录内容的那张 `GraphicsLayer` |
| `Modifier.backdropSource(state)` | 把内容录进 layer，再照常画出来 |
| `FrostedBackdrop(...)` | 底栏里的兄弟节点（`matchParentSize`）：取样、对齐、模糊、染色 |
| `Modifier.glassLip(color)` | 顶边 1dp 高光边（玻璃的「唇」） |

### 22.2 踩到的两个坑（都不便宜）

**坑一：renderEffect 设在「被记录的那层」上不生效。**
第一版把 `BlurEffect` 设在 `state.layer.renderEffect` 上：内容确实画出来了，但一点模糊都没有（半径调到 60dp 也毫无变化）。改成把模糊放在**消费方自己的图层**上 —— 也就是让 `Modifier.blur` 作用在 `FrostedBackdrop` 这个节点上 —— 立刻生效。顺带验证过：同一个模拟器上 `Modifier.blur(24.dp)` 对整棵树是有效的，所以不是模拟器不支持 `RenderEffect`。

**坑二（真正的元凶）：模糊一直在工作，只是被「没被模糊的实时内容」盖住了。**
玻璃档的内容背景只有 **30% 不透明度**（`glassSurfaces` 把 background 的 alpha 降到 0.30），所以录下来的那张 layer 本身几乎是透明的。把它画回底栏时，**底栏后面那层实时内容以约 70% 透上来**，比模糊样本更「实」，看上去就是「完全没模糊」。

修法是让染色（`chromeTintAlpha`）承担不透明度：毛玻璃 0.88、液态玻璃 0.76。**只调模糊半径永远看不出区别** —— 这条写进代码注释了，免得下次再调半天。

### 22.3 液态玻璃（新档）

- 同一套品牌配色 + 动态取色，但：模糊半径 28dp（毛玻璃 16dp）、染色 0.76（毛玻璃 0.88，更透所以更「玻璃」）、圆角倍率 1.15、发丝 0.20、高光边 0.24。
- 面板底色比毛玻璃更透（0.40 / 0.28），因为模糊已经在承担质感。
- 只在 **API 33+ 且支持真模糊**时可选；否则 `effectiveFor()` 自动退化为毛玻璃，设置页会写明。

### 22.4 只模糊底栏，不模糊卡片（性能决定）

文档 10.3 要求「严格控制液态玻璃实例数量」。清单卡片如果每张都模糊，就是每帧每张一次离屏 + 一次模糊；底栏是唯一常驻在内容之上的东西，一次记录 + 一次模糊就够。卡片继续用半透明近似。

实测（模拟器 SwiftShader **软件渲染**，只看对比方向）：

| 档位 | 90th percentile | 99th percentile |
|---|---|---|
| 液态玻璃 | 48 ms | 61 ms |
| 简约 | 30 ms | 36 ms |

真机 GPU 上差距会小很多，但方向明确 —— 这也是下面那条提示存在的原因。

### 22.5 选高开销风格先问一句

- 点「毛玻璃」或「液态玻璃」会先弹确认框：说清**为什么要多耗电**（每帧一次离屏绘制 + 一次模糊）以及**本机实际会怎样**（`VisualCapabilities` 决定文案：支持 / 会退化为半透明 / 液态玻璃需要 Android 13、会退化为毛玻璃）。
- 「取消」保持原来的档位不变 —— 测试专门盯这一点，不然这个提示就是假的。
- 已经在用某档时不重复弹窗。

### 22.6 默认风格改为简约

- `AppSettings.visualStyle` 默认值改成 `MINIMAL`，`TimeTraceTheme` 的默认参数也一起改。
- 理由：不挑设备、不耗电、第一印象最稳；另外两档更「重」，由用户主动选更合适。
- **不会覆盖用户已经选过的档**：DataStore 里存了值就以值为准。

### 22.7 仓库整理

- `时迹-开发文档.md` 收进仓库 `docs/`（README 一直引用它，但文件原先只在桌面）。
- `tools/` 从工作区根目录移进仓库（脚本内的绝对路径同步更新）：一个项目一个仓库，脚本跟着代码走。
- `.gitignore` 排除 `tools/captures/` 与 `tools/logs/`（27MB / 290MB，且每次重跑都会变），脚本本身照常提交。

### 22.8 测试与版本

- 设备端 7 → **10 条**：新增「只有玻璃两档带模糊与高光边」「没有模糊能力的设备会掉档、液态玻璃退化为毛玻璃」「选重风格先弹窗、取消不生效」。
- `versionCode 10 → 11`，`versionName 0.6.0 → 0.6.1`。
- 截图：`v061-glass-frosted2.png`、`v061-liquid-frosted.png`（栏下文字明显柔化）、`v061-heavy-warning.png`（提示框）。

### 22.9 还没做的

- 顶栏、卡片、对话框仍然没有真模糊（顶栏底下本来就没有内容经过；对话框是独立窗口，做不了）。
- FAB 背后也没模糊 —— 一个圆形实例，成本很低，想要可以加。
- 动画（21.5）与自定义主题色（21.4）未动。
- 帧率数据来自软件渲染的模拟器，**真机上的实际开销还没量过**。

---

## 23. v0.6.2（2026-10-01）：模糊调优 —— 渐变底栏、FAB 玻璃化、两档拉开

用户看完 v0.6.1 的四条反馈，逐条处理。

### 23.1 关键修正：录制层必须是不透明的

v0.6.1 的做法是「模糊样本 + 一层较厚的纯色染色」，因为当时发现：如果染色太淡，**底栏下面那层没被模糊的实时像素会透上来压过模糊**。

这次要改成「和简约一样的渐变底」，渐变顶部是透明的 —— 那个老问题就会立刻回来。根因不在染色，而在**被录制的那张 layer 本身是半透明的**：玻璃档的内容背景只有 30% alpha，录下来的图自然也几乎是透明的。

修法：把风格底色（
`
Modifier.tierPaper()
`
）**画进被录制的那个节点**，录出来的图就是不透明的，模糊样本便能完整替代实时像素。染色从此只负责可读性，想多淡就多淡。

### 23.2 底栏：模糊更大 + 渐变遮罩

- 模糊半径：毛玻璃 16 → **26dp**，液态玻璃 28 → **44dp**（用户反馈「不明显」）。
- 遮罩从「整片不透明染色」改成**和简约同一形状的竖向渐变**：顶部全透明 → 35% 处 0.45α → 62% 起实心。上半段看得见模糊，标签那一行落在实心区，可读性不再靠牺牲模糊换来。

### 23.3 毛玻璃 vs 液态玻璃：哑光 vs 通透

用户说两档「看起来差别不大」。现在按两种玻璃来分：

| | 毛玻璃（哑光） | 液态玻璃（通透） |
|---|---|---|
| 模糊半径 | 26dp | 44dp |
| 遮罩实心端 | 0.92 | 0.62 |
| 高光边 | 无 | 0.30 白色渐变 |
| 面板底色 | 0.38 / 0.55 | 0.22 / 0.34 |
| 圆角倍率 | 1.0 | 1.3 |

### 23.4 FAB 也玻璃化

- 备忘录与待办页的 FAB 现在会模糊它下面滑过的内容。
- **必须独立录制**：外壳那份录制里包含 FAB 自己，而一张 layer 不能在录制过程中被采样（会递归）。所以列表内容自己录一份（
`
backdropSource
`
 + 
`
tierPaper
`
），FAB 采样它。
- **必须关掉阴影**：M3 的 FAB 阴影是一块模糊实心圆角矩形，容器一旦透明，它就穿过按钮显成一块灰斑（实测就是一块带锐边的灰色方块）。
- **必须加发丝描边**：没有阴影、又几乎没有染色对比时，玻璃按钮在浅色列表上基本看不见。
- 染色比底栏淡（0.55 / 0.42），按钮小，透一点更像玻璃。

### 23.5 这一轮踩的坑

**设备上装着 release 包时 
`
adb install -r
`
 会静默失败**，我因此对着旧构建调了好几轮模糊参数（见 6.3 的补充）。教训：安装输出别只取最后一行还带过滤器，一定要看到 
`
Success
`
。

### 23.6 状态

- 设备端测试 10 条仍全绿；
`
versionCode 11 → 12
`
，
`
versionName 0.6.1 → 0.6.2
`
。
- 截图：
`
v062-glass-stats.png
`
 / 
`
v062-liquid-stats.png
`
（同一位置的两档对比）、
`
v062-glass-fab.png
`
（玻璃 FAB）。
- 帧率仍未在真机上量过；模拟器是软件渲染，只能看方向。

---

## 24. v0.6.3（2026-10-01）：自动保存只在真改动时触发 + 列表时间开关 + 底栏渐变模糊

### 24.1 打开便签不再算一次修改（bug 修复）

**症状**：点进任何一条备忘再看一眼退出，它就被当成「刚改过」——
`
updatedAt
`
 被刷新，按更新时间排序时还会跳到最前面。

**根因**：自动保存监听的是 
`
combine(_title, _content, _color, _tags)
`
，而 
`
combine
`
 在**加载完成的那一刻**就会发一次（初值是空的，随后被数据库内容替换）。那一发经过 
`
debounce(600)
`
 和「非空」过滤后正好落进 
`
persist()
`
 —— 于是每次打开都会写一次库。

**修法**：加一个 
`
baseline
`
（加载完的内容快照），收集时只有 
`
draft != baseline
`
 才写；保存成功后再把 baseline 更新成刚写的这一份。新建便签的 baseline 是空快照，所以第一次输入照常落库。

实测（把模拟器时钟往前拨 10 分钟再验证）：一条 11 分钟前的备忘，点进去停留 3 秒再退出，仍然显示「11 分钟前」；真正改一次（置顶开关）后立刻变成「刚刚」。

### 24.2 列表显示时间开关

- 新设置 
`
AppSettings.noteListTime
`
（
`
UPDATED
`
 / 
`
CREATED
`
），位置：外观 → 便签 → **列表显示时间**。
- 卡片不再自己读 
`
note.updatedAt
`
，改由列表把选定的时间戳传进去（
`
NoteCard(time = …)
`
），瀑布流 / 列表 / 紧凑列表三种样式都跟着走。
- **只影响显示，不影响排序**：排序仍由「排序」面板决定（那里本来就能按创建时间排）。搜索页暂时还是显示修改时间。

### 24.3 液态玻璃标记为 Beta 并冻结

- 设置页 chip 显示「液态玻璃 · Beta」，说明写着「Beta 测试档，暂停继续开发」，耗电提示的标题也带（Beta）。
- 行为不变，只是明确状态：**这一档不再继续迭代**，等其它视觉工作定下来再回头看。

### 24.4 毛玻璃底栏：渐变模糊 + 去掉高光边 + 半径加大

- **渐变模糊**（从上到下越来越糊）：同一张录制图叠三层，半径分别是 1/3、2/3、1 倍，每层用一条竖向 alpha 掩码裁剪——三条掩码在任意高度都**加起来等于 1**，所以面板依旧是不透明的（这条很关键，见 23.1），而模糊度是连续变化的。代价是底栏区域多两次模糊，录制仍然只有一次。
- **去掉高光边**：毛玻璃的 
`
chromeHairlineAlpha
`
 设为 0，
`
glassLip()
`
 收到 null 时不画线。（液态玻璃保留自己的边，它是另一档。）
- **半径 26 → 34dp**（配合渐变，顶部约 11dp、底部 34dp）。

### 24.5 状态

- 设备端测试 10 条全绿（其中一条因为 chip 改叫「液态玻璃 · Beta」先红后修）；JVM 48 条全绿。
- 
`
versionCode 12 → 13
`
，
`
versionName 0.6.2 → 0.6.3
`
。
- 截图：
`
v063-glass-ramp.png

---

## 25. v0.6.4（2026-10-01）：底栏背景是真正的高斯模糊

用户要求「底栏背景的模糊为高斯模糊」。先说结论：**管线本来就是高斯模糊**——

`
Modifier.blur(dp)
`
 → Compose 的 
`
BlurEffect
`
 → 
`
android.graphics.RenderEffect.createBlurEffect
`
 → Skia 的 blur image filter（sigma ≈ 0.577 × radius + 0.5）。半径是 dp 转 px，34dp 在 2.6 倍屏上约 89px 的 sigma。

之前**看起来不像**高斯模糊，是两个参数造成的观感问题：

1. **渐变模糊的三层里，最上面那层只有 1/3 半径**（≈11dp）。底栏露在遮罩之外、最容易被看到的恰好是上缘那一带——那一带几乎是清楚的，于是整条栏读起来像「半透明白板」。
2. **染色 0.92** 把下面压得太实，模糊本身没有多少机会显示出来。

改动：

| 项 | 之前 | 现在 |
|---|---|---|
| 三层半径比例 | 0.34 / 0.67 / 1.0 | **0.55 / 0.78 / 1.0** |
| 染色实心端 | 0.92 | **0.78** |
| 遮罩实心起点 | 62% | **70%** |

也就是说：**整条底栏都是货真价实的高斯模糊**（最弱的一层也超过半半径），渐变只保留「越往下越深」的轻微差别；染色只负责让标签那行保持对比度。

截图：
`
v064-gaussian-bar.png

### 25.1 状态

- 设备端 10 条、JVM 48 条全绿；`versionCode 13 → 14`，`versionName 0.6.3 → 0.6.4`。
- 截图：`v064-gaussian-bar.png`（渐变模糊的底栏）。

---

## 26. v0.6.5（2026-10-01）：底栏的模糊**真的**作用到内容上了（一处早期误判的更正）

用户反馈「底栏背景的文字没有被模糊」。做了个判定性实验：把毛玻璃半径从 34dp 提到 **150dp**，栏下文字**依然清晰可读** —— 说明 render effect 根本没有作用到取样出来的那些像素上。也就是说，从 v0.6.1 起我们以为的「毛玻璃」，实际上一直只是**一层染色盖在清晰的取样图上**。

### 26.1 根因

`
Modifier.blur
`
 是给**当前节点的图层**加 render effect；而取样图的绘制走的是 
`
drawLayer(layer)
`
 —— 嵌套的 RenderNode 会被当作独立图层合成，父节点的 render effect 到不了那些像素。

**同时更正 22.2 的「坑一」**：当时我测出「把 BlurEffect 设在被记录的 layer 上不生效」，那个结论是错的。那时录制层还是**半透明**的（23.1 之前），栏下显示的是透过来的**实时内容**，所以我看到的「清晰」根本不是取样图。两个坑叠在一起，把真正的原因藏了一轮多。

### 26.2 修法

1. **效果设在被记录的那张 layer 上**（
`
BackdropState.setBlurRadius
`
）：layer 被合成时 HWUI 会施加它自己的 render effect，这是唯一绕不过去的位置。
2. **
`
backdropSource
`
 改成「只录制、直接画内容」**：原来是 
`
drawLayer(layer)
`
 把内容也经由这张 layer 画出来，一旦 layer 带上模糊，**整个界面**都有可能被模糊（模拟器上恰好没有，但不能指望每台设备都这样）。现在内容走 
`
drawContent()
`
，绘制次数不变，而模糊只可能影响消费方。

### 26.3 代价：渐变模糊没有了

一张 layer 只能带一个 render effect，所以「从上到下逐渐加深」在这次修复里被去掉了 —— 现在是**整条底栏统一的 34dp 高斯模糊**（34dp ≈ 89px 半径 ≈ 51px sigma）。

想要渐变也可以：**录制两张 layer**（一张轻、一张重），再用渐变交叉淡化。代价是一次多录一屏 + 多一次模糊，等你看完实际效果再决定要不要。

### 26.4 状态

- 设备端 10 条、JVM 48 条全绿；
`
versionCode 14 → 15
`
，
`
versionName 0.6.4 → 0.6.5
`
。
- 截图：
`
v065-layer-blur.png

---

## 27. v0.6.6（2026-10-01）：录制层不透明化的收尾 + 顶栏模糊的结论

### 27.1 又一处半透明录制（同一类问题的第二次）

26 节把模糊挪到被记录的 layer 上之后，底栏确实糊了。但复查时发现**录制层本身还不够不透明**：

`
tierPaper()
`
（把风格底色画进录制节点）当时写在 
`
backdropSource
`
 **之前**。Compose 的修饰符链里顺序决定内外：写在前面等于底色画在录制节点**外面**，
`
drawContent()
`
 录不到它，样本只有约一半不透明度——底下清晰的实时像素又透上来，把模糊冲淡。

改成 
`
backdropSource(...).then(Modifier.tierPaper())
`
 之后底色落在录制节点**内部**，样本变成完全不透明。三处都改了：外壳内容区、备忘录页（FAB）、待办页（FAB）。

### 27.2 顶栏模糊：做了一半，回退了

用户给了一张音乐播放器的截图，要的是**顶栏也把背后的内容模糊掉**。结论先说：

1. **效果本身是可行的**，但前提是内容必须**从顶栏下面穿过**——现在的布局每个页面都把内容顶栏下方留白，所以顶栏背后什么都没有，糊了也看不见。
2. 光把列表改成 edge-to-edge 还不够：**Material3 的 Scaffold 先画 topBar、后画 content**，所以列表会直接盖在顶栏上（实测：卡片文字压在标题和文件夹 chip 上面，
`
Modifier.zIndex
`
 也压不住，因为它用的是自定义 layout 显式摆放子项）。
3. 正确做法是**把顶栏移出 Scaffold、作为它的后一个兄弟节点**（放在内容 lambda 的 Box 里、列表之后），这样绘制顺序、取样范围、递归风险三个问题一起解决。

这一版**没有**带上顶栏改动：改动面涉及页面结构（文件夹 chip 要不要跟着进顶栏、空状态、三种列表样式的内容内边距），我改到一半发现结构容易改坏，于是回退到可用状态，留到下一轮专门做。

顺带记一个仍然成立的事实：顶栏可以安全地采样**外壳那份录制**（顶栏先画、内容后录，读到的是上一帧，对模糊来说无所谓），所以顶栏不需要再录一份。

### 27.3 状态

- 设备端 10 条、JVM 48 条全绿；
`
versionCode 15 → 16
`
，
`
versionName 0.6.5 → 0.6.6
`
。
- 截图：
`
v067-bottom-bar.png
`
（底栏下的文字被抹开）。
`
（栏下文字被抹开，其余界面完全清晰）。
`
（栏下文字两侧对称柔化，不是方向性拖影）。

---

## 28. v0.6.7（2026-10-01）：顶栏也糊了 + 「低内存」标签不再静默关掉模糊

用户要的是音乐播放器那种效果——**顶栏背后滚过的内容被实时糊掉**。27.2 里试过、回退了；这次做成了。两个坑各解决一件事：**绘制顺序**和**取样范围**。

### 28.1 顶栏：从 Scaffold 的槽里搬进内容区，作为列表的后一个兄弟

1. **内容必须从顶栏下面穿过**。列表不再被顶栏「顶下去」，而是铺满整屏，把顶栏高度作为滚动内容的 top padding——第一张卡片从顶栏下方开始，之后的卡片从顶栏**下面滑过去**。
2. **顶栏不能再放在 Scaffold 的 `topBar` 槽里**。Material3 的 Scaffold 先画 topBar、后画 content，放槽里等于永远被列表压在下面（27.2 实测：卡片文字盖住标题，`Modifier.zIndex` 也压不住）。
   现在顶栏是内容 Box 里的**后一个兄弟节点**（排在列表之后），绘制顺序自然正确。
3. **顶栏必须在录制节点之外**。列表那层 `backdropSource(screenBackdrop)` 是 gfx layer 录制，把顶栏也录进去就成了「自己取样自己」。放在兄弟位置天然避开。

于是**一份录制（列表 + 风格底色）同时喂给顶栏和 FAB**——之前那份录制只喂 FAB，等于白录。

遮罩是新的 `chromeTopScrim()`：底栏版的镜像（标题整行最实，最后三分之一渐隐），卡片滑出去时是**融进**去的，不是被切断。

**flat 档不跟着滚**：简约 / Material 3 的顶栏是不透明的，而文件夹 chip 行本身没有底色，卡片从下面滑过去会从 chip 缝里透出来。所以非模糊档改用 `Modifier.padding(top = chromeHeight)` 把滚动区整体下移——观感与改之前**完全一致**（默认档是简约，不能为了玻璃档牺牲它）。两种档共用同一棵树、只是修饰符不同，切换风格不会重建 remember（见 20.1 的教训）。

顶栏高度不是拍脑袋的常量：`onGloballyPositioned` 量出来后写进 state，再用作列表的 top padding。初值按「状态栏 + 64dp 标题栏 + 48dp chip 行」给，所以第一帧就不会跳；选中某个文件夹时 chip 行多一行「重命名 / 删除」，列表会跟着让位。

### 28.2 「低内存」标签不再静默关掉模糊（这是底栏看着不对的真原因）

复查底栏时找到的真问题在 `VisualCapabilities.detect`：

```kotlin
val blur = api >= Build.VERSION_CODES.S && manager?.isLowRamDevice != true
```

只要系统把机器标成低内存，**用户选了毛玻璃、点过耗电确认弹窗，最后拿到的是一个完全不模糊的半透明面板，界面上一个字都没解释**。而 `isLowRamDevice` 是厂商写在配置里的标签，不是实测：不少中端机出厂就是 true，手机自带的音乐播放器能糊封面，不代表它不能在栏上做一次模糊。

现在**能不能模糊只由系统版本决定**（API 31+ 有 `RenderEffect`），内存标签只**上报**：设置 · 视觉风格里会多一行「本机被系统标记为低内存设备，实时模糊可能掉帧」，耗电弹窗照旧先问一句。文档 10.2 的设备分级保留在「默认档」和提示里，不再越过用户的选择。

> 如果机器其实低于 Android 12，那问题不在这个标签：设置里那行会明说「本机系统低于 Android 12，没有实时模糊接口，会退化为半透明面板」。这一条是用来把「到底是哪种」一次问清楚的。

### 28.3 状态

- 设备端与 JVM 测试全绿，lint 无新增告警；`versionCode 16 → 17`，`versionName 0.6.6 → 0.6.7`。
- 截图：`frost-06-under-chrome.png`（卡片在顶栏下被抹开，栏外锐利）、`frost-09-minimal-scrolled.png`（简约档不跟着滚，无重影）。
- 只改了**备忘录**页。待办 / 专注 / 统计的顶栏还是一个不透明的 app bar，下一轮按同一套做法推广。

---

## 29. v0.6.8（2026-10-01）：背景模糊**从来没生效过**——找到并修好了真正的根因

### 29.1 结论先说

用户第三次说「底栏还是没糊」。这一轮做了判定性实验，答案是难看的：**从 v0.6.1 引入真·背景模糊起，取样层就一直是空的，一次都没糊过。** 之前所有看到的「毛玻璃」都只是**遮罩染色盖在实时清晰像素上**；截图里「栏下的字被抹开」是低对比造成的错觉，不是模糊。用户三次反馈都是对的，26 / 27 两轮的「已修复」结论作废（见 29.6）。

### 29.2 判定性实验（两步）

1. **layer 里有没有东西**：把 `backdropSource` 末尾的 `drawContent()` 删掉，只留 `translate(0f, 400f) { drawLayer(layer) }`。若 layer 有内容，整屏内容应下移 400px、顶部留白。
   **实测：画面纹丝不动、内容完整。** ⟹ 内容是 `record { }` 块里的 `drawContent()` 画到**屏幕**上的，layer 一个像素都没有。
2. **RenderEffect 本身行不行**：给顶栏的 Column 加 `Modifier.blur(20.dp)`，标题立刻糊成一团 ⟹ 设备和 Compose 都没问题，问题在取样管线。

### 29.3 根因

`layer.record { this@drawWithContent.drawContent() }` 里的 `drawContent()` 跟着 **`drawContext.canvas`** 走，而块执行时那个 canvas 仍指向**屏幕**。于是录制块等价于「把内容在屏幕上又画一遍」，layer 始终是空的。

### 29.4 修法（两处）

**一、录制时把 canvas 指到 layer 上。** `DrawContext.canvas` 是 `var`：

```kotlin
val context = drawContext
val screen = context.canvas
layer.record(...) {
    val layerCanvas = this.drawContext.canvas
    context.canvas = layerCanvas
    try { this@drawWithContent.drawContent() } finally { context.canvas = screen }
}
```

**二、模糊加在面板上（`Modifier.blur`），不再加在 layer 的 `renderEffect` 上。** 面板自己的 blur 作用于节点的全部输出；`drawLayer` 合成的是嵌套 RenderNode，layer 上的 renderEffect 到不了那些像素（本轮实测：layer 带 44dp 效果、面板依旧清晰）。

绑定一改，底栏 / FAB / 顶栏同时开始真的糊。

### 29.5 渐变模糊（用户这一轮要的东西）

取样用一层高度方向的 DstIn 渐变遮罩淡入，方向由「内容从哪条边钻进来」决定（顶栏是最下边、底栏是最上边）：

| 位置（从内容钻进来的那条边算起） | 遮罩 |
|---|---|
| 0% | 0（完全清晰，内容刚进栏） |
| 12% | 0.32 |
| 32% | 0.72 |
| **52%** | **0.92（用户要求：中间就看不清字）** |
| 78% | 0.99 |
| 100% | 1（远端一片色块） |

曲线是故意非线性的：线性的话中点是 50/50，而清晰的那一半仍然可读。面板本体加 `CompositingStrategy.Offscreen`，DstIn 才只作用于样本，不会在列表上打个洞。

半径：毛玻璃 44dp、液态玻璃 56dp（都比原来的 34dp 强），因为远端的糊度现在真的看得见了。

### 29.6 作废的结论

- **26 节**「效果设在被记录的 layer 上就修好了」→ 没修好。当时录制层还是半透明，那轮改动顺带让染色更实，看起来「糊了一点」。
- **27 节**「tierPaper 放进录制节点让模糊更实」→ 观察到的同样是染色变化。
- 21–25 节里所有「已经糊了」的截图证据，按 29.2 的实验都应重新理解为染色效果。
- **28.2 的低内存标签**仍然是对的（它确实会把模糊整个关掉），但它不是「底栏看着不对」的原因——真正的原因是这个。

### 29.7 状态

- 设备端与 JVM 测试全绿；`versionCode 17 → 18`，`versionName 0.6.7 → 0.6.8`。
- 截图：`final-01-top.png`（顶栏：中间已糊到读不出字，下缘仍清晰）、`final-02-bar.png`（底栏同款渐变）。
- 顶栏模糊仍然只做了**备忘录**页；待办 / 专注 / 统计下一轮推广。

---

## 30. 下次开工（v0.6.8 之后）

### 30.1 现在的状态

- `0.6.8`（versionCode 18），最后一个提交 `d365a3e`，工作区干净。
- JVM 48 条、设备端 10 条全绿；lint 9 条告警（与 0.6.7 相同，无新增）；release **1.99 MB**，产物在 `app/build/outputs/apk/release/app-release.apk`。
- 档位：简约（默认）/ Material 3 / 毛玻璃 / 液态玻璃（Beta，冻结）。**只有毛玻璃与液态玻璃会真的模糊**，目前有玻璃面的地方是：备忘录页顶栏、四个 tab 页的底栏、备忘录与待办的 FAB。
- 背景模糊**这一轮才第一次真正生效**（29 节）。换句话说，所有玻璃观感的调参在此之前都是对着「一层染色」调的。

### 30.2 下一步（建议顺序）

1. **顶栏模糊推广到待办 / 专注 / 统计。** 备忘录页就是模板：顶栏是内容 Box 里的**后一个兄弟节点**、滚动内容用 `contentPadding(top = chromeHeight)` 让位、面板用 `FrostedFill(ramp = chromeBlurRamp(ChromeEdge.BOTTOM))`。各页头部结构不同（待办是「日期选择 + 进度」两行），高度仍然是量出来再喂给列表，不要写死。
2. **重新校准玻璃观感。** 染色 0.78、半径、`chromeScrim` / `chromeTopScrim` 的停点，都是在假模糊的前提下定的。现在改一个数就能在模拟器上看到真实差别，值得从头看一遍（尤其：真模糊之后染色是不是可以更淡、更透）。
3. **动画**（21.5，v0.6 的另一半）：页面转场、列表增删、风格切换过渡。
4. 之后是 **自定义主题色**（21.4）、**按分级挑默认档**（21.3 剩下的一半）、**贴纸**（12 节设计稿）。
5. **真机性能始终没测过。** 模糊现在是真在跑：一次全屏录制 + 每个玻璃面一次模糊。模拟器（软件 GL 或宿主 GL）的帧时间没有参考价值，要测得上真机。

### 30.3 环境与流程备忘

- **构建**：`.	oolsuild.ps1 -Tasks ':app:assembleDebug'`。脚本自己设 `JAVA_HOME`；直接跑 `gradlew` 会撞上环境里的 JVM 8 而失败。
- **模拟器**：`.	oolsoot-emulator.ps1`（AVD `timetrace36`）。本轮它崩过一次、重启过几次；**现在这台是用 `-gpu host` 起的**，脚本里默认仍是 `swiftshader_indirect`。重启后 app 有时会丢，重装即可（数据也会一起丢）。
- **造测试数据**（比用 UI 一条条敲快得多）：`adb shell am force-stop com.timetrace.app` → `adb push seed.sql /data/local/tmp/` → `adb shell "cat /data/local/tmp/seed.sql | run-as com.timetrace.app sqlite3 databases/timetrace.db"` → 重新启动。表结构见 `notes`（title/content/createdAt/updatedAt/isPinned/isArchived/isDeleted/color/isDirty 都是 NOT NULL）。
- **驱动 UI 的坐标**（1080x2400）：设置齿轮 `(1007,213)` → 外观 `(86,369)` → 毛玻璃 chip `(587,1117)` → 确认「仍然使用」`(792,1540)`。
- **判断「到底糊没糊」不要靠眼睛看截图**（这一轮就是被这个骗了三回）：在 `backdropSource` 末尾临时删掉 `drawContent()`、只留 `translate(0f, 400f) { drawLayer(layer) }`——画面若纹丝不动，说明取样层是空的（29.2 的探针）。另一个快速判据：给任意可见元素加 `Modifier.blur(20.dp)`，能糊就说明设备侧没问题。

---

## 31. v0.6.8+（2026-10-08/09）：两栏统一的两段式渐变模糊 + 开发者模式（**未提交，工作区有改动**）

> 这一轮是**用户主导的观感试验**，从「顶栏换成 FAB 同款材质」开始，最后变成两栏同一套渐变模糊 + 一个持久化的调参入口。**代码尚未 git commit**，最后一个提交仍是 `d365a3e`，改动全在工作区。

### 31.1 结论先说

- **模糊管线不用怀疑**：29 节的修复是有效的。这一轮用 logcat 打点确认过 `FrostedFill` 在画、`drawRecorded` 拿到的取样层是满屏 `1080x2400`、`Modifier.blur` 在模拟器上真的生效。之前几轮反复「看起来没糊」的原因是**取样层里当时没有内容**（滚动位置在顶部，栏后面是空背景），不是管线坏了。
- **两栏现在都是「一段渐变 + 一段恒定」**的两遍模糊，参数由 `BarTuning` 决定，默认值即出厂观感。
- 新增 **设置 · 开发者模式**：开关（每次开启弹免责声明）+ 分组滑杆 + **持久化** + 恢复默认值。

### 31.2 新增的两段式渐变模糊（`Backdrop.kt`）

`FrostedFill` 多了一个 `heavyBlurRadius`，于是面板可以画**两遍**：

1. **轻的那遍**：`blurRadius`，铺满整个面板、不透明 —— 保证栏整体不透明，底下的实时像素永远没有投票权。
2. **重的那遍**：`heavyBlurRadius`，**自己的离屏层** + 自己的 `blur`，再用 `DstIn` 遮罩把 alpha 从内容钻进来的那条边（0）拉到 b 点（1），b 点之后恒为 1。

关键坑：**重的那遍必须单独离屏**，否则 `DstIn` 会连下面那层轻模糊一起清掉，渐变带会变成一条透明的洞。

`ChromeRamp` 增加了 `fromEdgeFraction`（渐变带占栏高的比例）：

- `>= 0.99` 走老的 `RAMP_CURVE`（逐停点不变，底栏原来那条渐变行为不变）；
- 否则把曲线压缩到 `[0, fraction]`，再补一个 `fraction → 1f` 的停点把它拉平。

`rampMask(lightestAt, fromEdgeFraction)` 负责镜像（`TOP` 用于底栏：内容从上沿进来；`BOTTOM` 用于顶栏）。

### 31.3 两栏的读法（**这是下次改参数前必须看懂的部分**）

设内容钻进来那条边为 a，渐变结束处为 b，栏的另一头为 c：

| 参数 | 管哪儿 | 单位 |
|---|---|---|
| `blur` | **a 点**（顶栏下沿 / 底栏上沿） | dp |
| `heavyBlur` | **b→c 段**，恒定 | dp |
| `tintAlpha` | 盖在模糊样本上的**染色浓度**（不是糊度） | alpha 0..1 |
| `rampFromEdge` | **a→b 占栏高的比例** | 0..1 |

一句话：**前两个是"糊多少"，第三个是"盖多实"，第四个是"糊得多快"**。`heavyBlur` 会被 `maxOf(heavy, base)` 夹住，防止两遍顺序反过来。

### 31.4 出厂默认值（改这里就等于改出厂观感）

在 `core-ui/.../theme/VisualTuning.kt` 的 `VisualTuningState.DEFAULTS`：

| | blur | heavyBlur | tintAlpha | rampFromEdge |
|---|---|---|---|---|
| 顶栏 | 10dp | 80dp | 0.85 | 0.10 |
| 底栏 | 10dp | 80dp | 0.85 | **0.40** |
| FAB | 10dp | — | 0.85 | — |

三者由 `VisualTuningState` 统一承载，**档位表（`Styles.kt`）不再自己写栏的数字**（`topBar*` / `bottomBar*` 字段仍在，作为没有 tuning 时的兜底）。`core-data` 里的 `BarTuning` 是它的持久化镜像（两侧各有一份默认值，改的时候要一起改）。

### 31.5 开发者模式（`SettingsScreen.kt` + DataStore）

- 入口：**设置 → 开发者模式**（在「关于」上一行）。
- 总开关默认关；**每次开启都弹免责声明**，点「我已了解，启用」才写入 `developer_mode = true`；关闭不需要确认。
- 未启用时只显示开关与一段说明，调节项不渲染。
- 分组：`开关` / `顶栏` / `底栏` / `悬浮按钮（FAB）` / `全部`。每条滑杆下面有一行说明它管哪一段（就是 31.3 那张表）。
- **持久化**：写 `SettingsRepository.setBarTuning()` → DataStore（`floatPreferencesKey`，逐个字段读、缺省回落默认）。实测：拖动 → 杀进程 → 重开，值仍在。
- **恢复默认值**：在「全部」组里，一键写回 `BarTuning.DEFAULTS`。
- **FAB 仍是只读**：展示「跟随顶栏 · 模糊 10 dp · 遮罩 85%」。FAB 的模糊走新函数 `fabBlurRadius()`、遮罩走 `fabTint()` 的 tuning 分支，值和顶栏一致但**没有独立滑杆**。

### 31.6 顺手合并的东西

- `chromeScrim()` / `chromeTopFill()` 合并成 **`chromeFill(lightestAt)`**：同一个渐变，顶栏从上沿实色往下淡、底栏从上沿淡往下实色，两条栏不再各写一套。`chromeBlurRamp()` 已删除（由 `topBarBlurRamp` / `bottomBarBlurRamp` 取代）。
- `Styles.kt` 不再描述两条栏的半径与染色（数字搬到 31.4 那张表），避免两处默认值打架。

### 31.7 验证与截图（都在 `tools/captures/`）

- `dev-03-enabled.png`：开发者模式页面（滑块 + 每条说明 + 开关）。
- `dev-05-list.png`：新默认值下两栏的实际观感。
- `try-*` / `tune-*` / `probe-*`：这一路的中间过程（含 FAB 同款、无遮罩、12/17/24/35dp 各档、以及 29.2 探针的复现）。
- 自动化脚本仍是 `tools/ui-drive.ps1`；这一轮另加了三个小工具（都是 ASCII，可直接用）：
  - `tools/seed-topbar-try.sql`：30 条备忘 + 4 个文件夹，专门用来把列表撑到能滚。
  - `tools/crop-zoom.py`：裁剪 + 放大截图（判断模糊是否真在起作用时很省事）。
  - `tools/shot-diff.py` / `tools/edge-energy.py`：按区域算像素差 / 边缘能量。
- APK：`C:\Project\DSHarness-Works\TimeTrace-0.6.8-dev-mode.apk`（release 签名，`versionCode 18` / `versionName 0.6.8` 未动）。

### 31.8 这一轮踩到的坑（值得单独记）

1. **不要用 PowerShell 的 `Get-Content` / `Set-Content` 切分带中文的 Kotlin 文件。** 这一轮这么做把 `SettingsScreen.kt` 的中文全写成了乱码（`.head`/`.tail` 拼接时编码被改写）。**已从 `TimeTrace-backup-20261008-2256` 恢复**并重做改动。改这类文件只用编辑工具做定点替换。
2. **release 包不能用 `run-as`**（`package not debuggable`），所以灌测试数据必须用 **debug** 包；验证观感时先用 debug 灌数据，最后再装 release 冒烟。
3. **模拟器 `-gpu host` 起的时候崩过一次**（access violation，没抓到原因），重启后数据还在。
4. **`uiautomator dump` 的坐标与 `input tap` 是一致的**（1080x2400，状态栏不额外偏移）。但**外观/开发者页面本身可滚动**，拖动滑杆时轻微纵向移动会让页面滚动，导致"滑到隔壁滑杆"；自动化里务必先 dump 出 `android.widget.SeekBar` 的 bounds 再按中心点操作。
5. **滑杆的 `Slider` 需要点/拖到它自己的轨道上**，点行标题不会跨到滑杆；开关是 `android.view.View` + `checkable=true`，要按 bounds 点。

### 31.9 备份与安全点

- 目录快照：`C:\Project\DSHarness-Works\TimeTrace-backup-20261008-2256`（源码 + keystore + tools，不含 `build/` `.gradle/`）。
- git 安全点：分支 `pre-topbar-frost` + 标签 `v0.6.8-pre-topbar-frost`，都指向 `d1f6acb`。
- **本轮改动未提交**；要回到干净状态：`git checkout pre-topbar-frost -- .`（或 `git stash`）。

### 31.10 还没做的（下次接着做）

1. **把改动提交**（或先 stash 掉再决定保留哪一部分）。目前 `HANDOFF.md`、`README.md` 之外的改动文件是：
   `core-ui` 的 `Backdrop.kt` / `Styles.kt` / `Theme.kt` / `VisualTuning.kt`（新）/ `components/FrostedFab.kt`、
   `core-data` 的 `settings/AppSettings.kt` / `settings/SettingsRepository.kt`、
   `feature-note` 的 `NoteListScreen.kt`、`app` 的 `MainActivity.kt` / `SettingsScreen.kt`。
2. **顶栏模糊推广到待办 / 专注 / 统计**（仍是 30.2 第 1 条，备忘录页就是模板）。
3. **真机性能**：现在两条栏各跑两遍模糊（顶栏 + 底栏共 4 遍），**必须上真机量帧时间**。开发者模式里的重端模糊默认 80dp 是很大的值，如果真机掉帧，先怀疑它。
4. **调参面板成熟后要么删掉、要么转正**：现在的定位是"试验开关"。如果这套参数定下来了，可以把 31.4 的表当成唯一出处、把开发者模式整段删掉（连同 `BarTuning` 与三处 DataStore 键）。
5. **液态玻璃档没有跟着这一轮走完**：它仍有自己的 35/35/30% 设定，观感与毛玻璃的差距需要重新确认。

---

## 32. v0.6.9（2026-10-09）：顶栏模糊推广到四个 Tab —— 一个共享的 `TopChrome`

> 30.2 第 1 条 / 31.10 第 2 条的落地。此前**只有备忘录页**的顶栏是玻璃，待办 / 专注 / 统计三页还是普通 `TopAppBar`：切 Tab 时玻璃顶栏突然消失，是当时最显眼的一处不一致。

### 32.1 开工第一件事：把上一轮提交掉

31 节那一轮（两段式渐变模糊 + 开发者模式，16 个文件 / +946 行）在工作区放了一整天，先**原样**提交成检查点 `7e5a73e`。代码一行没改，只是上保险；本节改动全部在它之后。

### 32.2 新组件：`core-ui/theme/TopChrome.kt`

四个页面的顶栏结构完全一样，而它恰好是这个项目里最容易写错的一段——四条规则各自都栽过一次：

| 规则 | 写错的后果 |
|---|---|
| 顶栏必须是内容的**后一个兄弟节点**，不能放 Scaffold 的 `topBar` 槽 | M3 先画 topBar 再画 content，列表会盖住顶栏（27.2 实测过） |
| 顶栏必须在**录制节点之外** | 自己取样自己：图层不能在录制过程中被采样 |
| 录制节点内部要画 `tierPaper()` | 样本半透明，实时像素盖过模糊，看起来就是「没糊」 |
| 只让**要模糊的档**从栏下穿过 | 简约 / Material 3 的顶栏不透明，卡片会从 chip 缝里透出来 |

所以这段逻辑收进一个组件，而不是在四个页面各抄一遍：

- `rememberTopChrome(seedHeight)` → 一个 `TopChrome`，持有**量出来的**高度（含状态栏）与 `frosted`。种子高度让第一帧就是对的。
- `BoxScope.FrostedTopChrome(state, backdrop, bar) { content }` → 先画内容（录制 + 纸），再把顶栏画上去。
- `chrome.containerTopPadding` / `chrome.contentTopPadding` → 一个给滚动容器、一个给滚动内容，**同一时刻只有一个非零**：玻璃档内容从栏下穿过，flat 档滚动区整体下移。
- `chrome.barContainerColor()` → 玻璃档透明，其余档不透明。

备忘录页也改成用它（原来是内联的那一份），四个页面从此只有一份实现。

### 32.3 各页的 chrome 边界（一处需要留意的观感决定）

| 页面 | 顶栏里放什么 | 理由 |
|---|---|---|
| 备忘录 | 标题栏 + 文件夹 chip 行 | 维持原样 |
| **待办** | 标题栏 + **日期选择行 + 进度行** | 日期和「已完成 X / Y」是页面级控件，不该跟着列表滚走；列表从它们下面滑过 |
| **专注** | 标题栏 | 头部只有一行 |
| **统计** | 标题栏 | 同上 |

高度全部**量出来**再喂给列表（30.2 的要求），没有一处写死：待办页 `total == 0` 时进度行不渲染，chrome 自然变矮。

专注 / 统计用的是 `verticalScroll` 的 Column，顶栏那点让位改由**内容里的第一个 Spacer** 承担（`chrome.contentTopPadding`）；flat 档才是容器 padding。两者视觉上都等于「内容从顶栏下面开始」，但只有前者能让内容滚到玻璃下面。

### 32.4 验证

- 构建：`:app:assembleDebug` / `:app:assembleRelease` 通过；`:app:lintDebug` **仍是 9 条**（依赖有新版本 / targetSdk / 过时 SDK 判断），无新增。
- 测试：JVM **48 条全绿**；设备端 **10 条全绿**（`connectedDebugAndroidTest` —— 这一轮之前最后一次运行还是 10-01，等于把欠的账补上了）。
- 模拟器实机（AVD `timetrace36`）：
  - 毛玻璃档：`v069-notes-top/scrolled`、`v069-todo-top/scrolled`、`v069-focus`、`v069-stats-scrolled`。统计页那张最能说明问题——日历网格的上一行在「统计」标题后面被**真的糊开**了。
  - 简约档（默认档不能退步）：`v069-minimal-notes-scrolled`、`v069-minimal-stats-scrolled`。内容在顶栏下沿**干净切断**，没有任何东西从栏后透出来，与改之前一致。
  - Release 冒烟：`v069-release-glass-stats-scrolled`（R8 压缩后玻璃顶栏照常工作）、`v069-release-settings`（版本号 0.6.9）。
- `tools/seed-topbar-try.sql` 补了 14 条今日待办，否则待办页是空的，没东西能滑到顶栏下面。取设备本地零点用 `strftime('%s','now','localtime','start of day','utc')`。

### 32.5 踩到的坑

1. **模拟器又崩了**：`swiftshader_indirect` 下跑了约 3 分钟，`emulator exited with -1073741819`（访问违例，与 31.8 第 3 条同款）。改用 `-gpu host` 重启后跑完剩下全部验证，**应用数据与偏好都还在**。四个页面各录一屏、顶栏底栏各两遍模糊，软件渲染下确实更吃力。
2. **`Key-Back` 会把应用退回桌面**：在 Tab 顶层连按两次返回 = 退出应用。我因此误判了一次「应用挂了」——回看 logcat 只有 `Transition type = CLOSE`，没有任何异常。**判断崩溃要看 `FATAL EXCEPTION`，不要看窗口消失。**
3. 用 `uiautomator` 驱动滑块/开关时页面容易跟着滚；这次没动调参面板，绕过了这个坑（31.8 第 4、5 条仍然成立）。

### 32.6 版本与产物

- `versionCode 18 → 19`，`versionName 0.6.8 → 0.6.9`（把 31 节那一轮一起收进这个版本号）。
- 产物：`app/build/outputs/apk/release/app-release.apk`，另复制一份到工作区根目录 `TimeTrace-0.6.9-topbar-all-tabs.apk`。

### 32.7 还没做的（更新自 31.10）

1. **真机性能**：现在四个页面各录一屏，顶栏两遍模糊 + 底栏两遍，**必须上真机量帧时间**；开发者模式里 `heavyBlur` 默认 80dp 是第一嫌疑。
2. **待办页的玻璃面积最大**：chrome 有标题 + 日期 + 进度三行，重端模糊覆盖的面积比备忘录页大。真机测完再决定要不要给它单独调参。
3. **开发者模式面板的去留**（31.10 第 4 条）。
4. **液态玻璃档没有跟着走完**（31.10 第 5 条）。
5. 动画（21.5）、自定义主题色（21.4）、按分级挑默认档（21.3 剩下一半）、贴纸（12 节设计稿）。

---

## 33. v0.6.9+（2026-10-09）：模糊收工 —— 遗留清账 + 帧时间测量工具

> 用户定调：**模糊观感先不动了**，转去做动画；视觉风格这一路没结清的事先记录在案，留到以后挑时间处理。这一节因此**没有改任何观感代码**，只做两件事：把欠账写清楚，把"真机性能"从一句 TODO 变成一个能跑的工具。**不含版本号提升**（没有功能变更）。

### 33.1 一句话现状

- 四个 Tab 的顶栏已经统一会糊（32 节），底栏、FAB 也在糊。观感进入**"待重新校准"**状态：现在生效的那些数（染色、半径、渐变停点）全是**假模糊时代**定的（29 节才发现真模糊从来没生效过）。改一个数就能在模拟器上看出真实差别，但这件事被主动推迟了。
- 动画是 v0.6 的另一半（21.5），**手写的部分基本等于零**：全项目只有两处（`RingProgress` 的进度、待办滑动删除的动作揭示），列表增删、空态出现、风格切换都是硬切。
  **但页面切换不是硬切** —— 这里原本写错了，34.5 第 1 条给了更正与实测：navigation-compose 默认的 ~700ms 淡入淡出一直在跑，只是这台模拟器把系统动画缩放设成了 0，才看起来像瞬切。
- 真机性能仍未测；这一轮把工具备好了（33.4）。

### 33.2 必须先记下的一处矛盾：出厂模糊参数有两个出处，其中一个已经作废

**结论：真正生效的是 `VisualTuningState.DEFAULTS`（`core-ui/theme/VisualTuning.kt`）与 `BarTuning.DEFAULTS`（`core-data/settings/AppSettings.kt`）——顶栏 10dp→80dp、底栏 10dp→80dp、遮罩 0.85、渐变带占 10% / 40%。`Styles.kt` 里 `GlassSpec` 写的 `topBarBlur = 35.dp`、`topBarHeavyBlur = 35.dp`、`bottomBarBlur = 35.dp`、`bottomBarHeavyBlur = 50.dp`、`topBarRampFromEdge = 0.5f`、`topTintAlpha = 0.30f` 在 App 里**永远不会被用到**。**

> ⚠️ **0.7.6 起顶栏的出厂值改了**：`3 / 15 / 0.30 / 0.25`（用户自己调出来的一组，理由与影响见 **39.11**）。底栏仍是 10 / 80 / 0.85 / 0.40。本节下面所有写死"10 / 80 / 0.85 / 0.10"的地方都是**当时的**记录。

证据链（三处，缺一不可）：

1. `MainActivity.kt:102` 永远传一个非 null 的 tuning：`rememberVisualTuningState(settings.barTuning.toThemeTuning())`。
2. `SettingsRepository.kt:71~76` 读 DataStore，缺省回落 `BarTuning.DEFAULTS`（`AppSettings.kt:67`：10 / 80）。
3. `Theme.kt` 里每个 `topBar*` / `bottomBar*` 都走 `tuned(configured, fallback)`，而 `tuned` 是"configured >= 0 就用 configured"。10、0.85 都 >= 0，所以 `Styles.kt` 那份**只剩"没有 tuning 时"的兜底作用**（预览 / 单测 / 没有 CompositionLocal 的场景）。

`Styles.kt:355~373` 的注释还在说"用户这一轮把两者模糊都定成 35、遮罩定为 30%"——那是 tuning 表出现**之前**的状态，**注释与出厂观感不符**。下一个看代码的人（很可能就是下次接手的自己）会照着 35 去推理，然后发现改了没用。

处理方式（动手时挑一个，不在本轮）：
- **A（倾向）**：把 `GlassSpec` / `LiquidGlassSpec` 的栏参数改成与出厂 tuning 相同的数（10 / 80 / 0.85 / 0.10 / 0.40），注释改写成"这里只是兜底，出厂值在 `VisualTuningState.DEFAULTS`"。至少让两处**数值**不再打架。
- **B**：把 `VisualSpec` 的 `topBar*` / `bottomBar*` 字段直接删掉，让"只有一处出厂值"成为类型上的事实（改动面更大，要一起看预览与单测）。
- 无论哪种，`chromeBlur = 44.dp` 也只在"没有 tuning"时服务 FAB。

### 33.3 遗留清单（视觉/性能这一路的欠账）

| # | 事项 | 现在什么样 | 下次怎么接 |
|---|---|---|---|
| L1 | **玻璃观感重新校准** | 染色 0.85、半径 10→80、渐变带 10%·40%，都是"假模糊"时代定的 | 真模糊已生效，改一个数立刻看得出差别。31.4 那张表就是题面；建议四个 Tab 一次性过一遍 |
| L2 | **出厂参数两处出处** | 档位表里的数是死数字，注释还与出厂观感不符（33.2） | 按 33.2 的 A / B 挑一个 |
| L3 | **开发者模式调参面板的去留** | 定位仍是"试验开关"：每次开启弹免责声明、分组滑杆、持久化、恢复默认（31.5） | 三选一：整段删掉（连同 `BarTuning` + 三处 DataStore 键）；或只保留"高开销风格提示"；或转正成正式入口 |
| L4 | **液态玻璃档没跟着走完** | 它仍有自己的一套数（`LiquidGlassSpec` 35/35/50、30% 遮罩），与毛玻璃的观感差距从未在同一条管线上重新确认 | 要么补齐到与毛玻璃同款，要么明确"它就该更透更亮"，并写下来 |
| L5 | **真机性能** | 工具已就绪（33.4），目前只有模拟器一条基线 | 重点是**玻璃档 vs 简约档的差值**，以及 `heavyBlur` 默认 80dp 是不是元凶 |
| L6 | **待办页玻璃面积最大** | chrome 三行（标题 + 日期 + 进度），重端模糊覆盖的面积比备忘录页大（32.3） | 若真机掉帧，先给它单独调参 |
| L7 | `tools/seed-topbar-try.sql` 名字已过时 | 现在同时灌备忘录和待办 | 改名或并进一个通用 seed |
| L8 | 调参面板的自动化没做 | 拖滑杆会让页面跟着滚，必须先 dump 出 `SeekBar` 的 bounds 再按中心点操作（31.8 第 4、5 条） | 只在要批量跑参数组合时才值得写 |

### 33.4 新工具：`tools/frame-stats.ps1`（"真机性能"从此有得测）

```powershell
# 量当前这一页（不动 Tab）
.\tools\frame-stats.ps1 -Label minimal-notes
# 先切到待办页再量；-Pairs 是来回滑几趟
.\tools\frame-stats.ps1 -Label glass-todo -Tab '待办' -Pairs 3
```

它**不往 app 里加任何代码**，读的是框架自己的逐帧数据（`dumpsys gfxinfo <pkg> framestats`），所以 debug 包、R8 过的 release 包、真机都能用同一句命令。一次运行的流程：拉起 app（顺手清掉权限弹窗）→ 可选切 Tab → `gfxinfo reset` → 自动来回滑 `-Pairs` 趟 → 抓 `framestats` → 打印分位数，并往 `tools/logs/frame-stats.csv` 追加一行（原始输出也留在 `tools/logs/`，两个目录都在 `.gitignore` 里）。

三个数都来自 `framestats` 的同一行：

| 数 | 区间 | 是什么 |
|---|---|---|
| `ui` | Vsync → SwapBuffers | app 自己把这一帧画出来花了多少 |
| `gpu` | SwapBuffers → FrameCompleted | 交出去之后 GPU 花了多少 |
| `total` | IntendedVsync → FrameCompleted | 这一帧最终落地有多晚（**被 vsync 量化**） |

**读数陷阱**：`total` 的中位数天然就接近一个刷新周期（下面这次 p50 ≈ 20ms），所以"超过 16.7ms 的比例"会显示 99%，**这个数没有意义**；有意义的是"超过 33.3ms"（= 丢了一帧）和框架自己给的 `Janky frames`。

**量动画之前先看系统的动画缩放**：这台 AVD 的三个缩放默认都是 0（`adb shell settings get global animator_duration_scale`），Compose 的动画会因此**全部塌成瞬切**，于是页面切换看起来像硬切 —— 33.1 那句话就是这么骗到我的，更正见 34.5 第 1 条。量之前先把它设成 1。

**第一次运行**（模拟器 `timetrace36`，host GL，简约档，备忘录页，120 帧）：

```
ui     p50= 5.92  p90= 9.81  p99=25.70
gpu    p50=12.58  p90=17.62  p99=27.97
total  p50=20.00  p90=25.71  p99=34.06
超过 33.3ms: 5.8%    framework: Total frames rendered 265 / Janky frames 10 (3.77%)
```

**这组数只能当"这台模拟器有多吃力"看**：**简约档**（完全不开模糊、不录制）在模拟器上 GPU 中位数就已经 12.6ms，离 16.7ms 的预算不远。两个用处：真机上跑同一句命令得到可比的数；以及**给动画定预算**——任何"两个页面同时存在"的转场在这台机器上都会立刻掉帧，"重叠时间要短"因此不是审美偏好，是量出来的约束（33.7 会用到）。

### 33.5 本轮踩的坑

1. **全新安装的通知权限弹窗会把 app 顶到后台，app 随后可能被杀掉。** 此时 `dumpsys gfxinfo <pkg> framestats` 直接回 `No process found for: com.timetrace.app`，表现是"滑动跑完了但没有数据"。脚本现在会先判断最上层是不是 `permissioncontroller`，按 **bounds 中心**点掉它，再重新拉起并用 `pidof` 校验。
2. **连"点掉弹窗"都不能靠记坐标**：我按 `y=1420` 点，正好落在 "Allow"(1242~1389) 与 "Don't allow"(1399~1546) 之间的缝里，白跑一轮。31.8 第 5 条是同一类坑，这次连对话框也中招了。
3. **`$PID` 是 PowerShell 的只读自动变量**，脚本里写 `$pid = ...` 会直接 `VariableNotWritable` 报错。改名 `$appProc`。
4. `dumpsys gfxinfo <pkg> reset` 必须在滑动**之前**调；framestats 的环形缓冲只保留最近约 120 帧。

### 33.6 环境现状（下次直接接着用）

- 模拟器 `timetrace36` 以 `-gpu host` 在后台跑（`-no-window`，无快照）。**装的是 debug 0.6.9**（`app/build/outputs/apk/debug/app-debug.apk`），不是 release —— 灌种子数据必须用 debug 包（31.8 第 2 条）。
- 数据：30 条备忘录 / 14 条今日待办 / 4 个文件夹（`tools/seed-topbar-try.sql`），通知权限已 grant（`pm grant com.timetrace.app android.permission.POST_NOTIFICATIONS`），风格为出厂默认的**简约**。
- 顺带发现：上一轮提交 `5d4089c` 时 **debug APK 没有重新打过**，磁盘上那份还是 0.6.8（release 才是 0.6.9）。装之前先 `assembleDebug`。

### 33.7 下一件要做的事：动画（方案见对话，未开工）

选型、时长、要动的位置都在讨论里定了之后才动手；已经量出来的约束（33.4）和结构上的两个坑（`NavHost` 是 app 级的、顶栏是"后一个兄弟节点"）必须先落到方案里。

---

## 34. v0.7.0（2026-10-09）：动效第一批 —— 一套动效词汇表、一个「减少动效」开关、三处局部动画

> 33.7 的落地，**分批做**。这一批只做页面内部的东西：列表增删移动、待办进度条、空态↔内容，加上"减少动效"这件基础设施。**不碰导航、不碰玻璃**，所以最坏情况只影响一屏。
>
> 用户对方案的裁决（决定了后面的批次）：**Tab 转场要带位移**（先看看效果，不合适再退回纯淡入）、**要一个"减少动效"开关**、专注完成脉冲要做、深浅色淡入要做、分批推进。

### 34.1 动效词汇表：`core-ui/theme/Motion.kt`（新）

一处定义，所有页面来取。参数散在十处，一两个版本就会走样，而走样正是"拼装感"的来源。

| | |
|---|---|
| `MotionDurations.FAST` = 120ms | 控件回应一次点击（chip、开关、滑出动作） |
| `MotionDurations.BASE` = 180ms | 局部内容出现/离开（卡片、空态、进度条） |
| `MotionDurations.SCREEN` = 240ms | 整屏进出（第二批用） |
| `MotionDurations.CELEBRATE` = 400ms | **全 app 唯一一处"庆祝"**，只给番茄钟一轮结束（第三批） |

`Motion` 类提供 `tween()` / `spring()` / `itemPlacement`，`reduced = true` 时**每一个都塌成 `snap()`**。这样"减少动效"是**一个决定**，而不是每个调用点各自记得判断一次——后面写的页面自动继承这个行为，这是唯一能长期成立的版本。

`LocalMotion`（`staticCompositionLocalOf`）由 app 壳提供一次，`core-ui` 与各 feature 模块都读它。

### 34.2 「减少动效」开关（设置 · 外观）

- `AppSettings.reduceMotion`（默认关）+ DataStore 键 `reduce_motion` + `setReduceMotion()`。
- 开关放在**外观**里，不在"视觉风格"下面：想要毛玻璃但不要页面转场是很合理的组合，动效不是档位。
- 与系统「移除动画」是**或**的关系，两个开关任意一个打开都生效。系统那半读的是 `Settings.Global.ANIMATOR_DURATION_SCALE`，并且**用 `ContentObserver` 盯着它**（在开发者选项里改完回到 app，不该还要重启才生效）。
- **为什么不用 `ValueAnimator.areAnimatorsEnabled()`**：它读的是框架推进程里的那份缓存值。实测把缩放从 0 改回 1，它要等进程重启才恢复，于是"关掉再打开系统动画"之后 app 仍然静止。直接从 provider 读没有这个问题（34.5 第 3 条）。

### 34.3 三处动画

| | 位置 | 做法 |
|---|---|---|
| **M3 列表增删移动** | 备忘录三种布局、待办（进行中 + 已完成两组）、回收站 | `Modifier.animateItem(fadeIn = BASE, placement = spring, fadeOut = FAST)`。列表项本来就有 `key = { it.id }`，所以是一行的事 |
| **M4 待办进度条** | 待办页 chrome 里的「已完成 X / Y」 | `animateFloatAsState(BASE)`。它是全 app 最常变化的一处状态，而且住在 chrome 里（高度不变，不会牵连录制层） |
| **M5 空态↔内容** | 备忘录页、回收站 | `Crossfade(BASE)` 包住原来那个 `if (notes.isEmpty())` |

**搜索页故意不做**：它已经用 `!hitsAreCurrent` 主动清屏来避免"显示上一条查询的结果"（`SearchScreen.kt:218` 那段注释），加淡入是跟它对着干。

### 34.4 验证

- 构建：`:app:assembleDebug` / `:app:assembleRelease` 通过；`:app:lintDebug` **仍是 9 条（0 错误）**，无新增；release **2.02 MB**。
- **JVM 测试 48 → 51 条**：新增 `core-ui` 的 `MotionTest`（3 条）。它断言 `reduced` 时 `tween` / `spring` / `itemPlacement` 各自都是 `SnapSpec`，以及四个时长就是设计定的数。**"开关真的管用"因此是机器可查的**，不必靠肉眼看截图——这也正是这一轮最需要的证据（见 34.5 第 4 条）。为了跑它给 `core-ui` 加了 `testImplementation(libs.junit)`。
- 设备端 10 条：**10/10 全绿**（`connectedDebugAndroidTest`，本批是在**系统动画缩放=1**、动画真的在跑的情况下跑的）。
- 截图：`anim-04-notes` / `anim-05-todo` / `anim-06-focus` / `anim-07-stats`（四个 Tab 均无回归；待办页进度条在 4/14 时正好是 28% 宽）。
- 新增的一次性工具 `tools/wrap-crossfade.py`：给一个 80 行的 `if/else` 套一层 `Crossfade` 需要整体缩进，手抄带中文的 Kotlin 就是 31.8 第 1 条那个坑的翻版。这个脚本按**内容锚点**找块、把嵌套假设全部 `assert` 出来、按原编码与行尾写回。它自己踩的坑：`if (empty) {` 那一行被多加了一次缩进（第一行先被显式缩进、又跟着整块 +4），事后用行号修回来 —— 脚本化缩进也要检查结果。

### 34.5 这一轮在模拟器上量到的四件事（都比代码重要）

1. **这台 AVD 的三个动画缩放全是 0**（`animator_duration_scale` / `transition_animation_scale` / `window_animation_scale`）。把 `animator_duration_scale` 设回 1 再量同一次 Tab 切换：**52 帧**（缩放为 0 时是 4~5 帧）。两个后果：
   - 第二批的活不是"从零加转场"，而是**把默认那条换掉**；
   - 玻璃档下**每次导航都在付双份录制 + 双份模糊**，缩短它就是收益。
   - ⚠️ **本条后半段在 35.4 被更正过**：那 52 帧不是"700ms 默认淡入在跑"，而是**底栏自己的 880ms 动画**（点同一个 Tab 也会画 880ms）。navigation-compose 的 700ms 默认淡入是库声明的默认值，我没有单独隔离量过。
2. **Compose 自己就遵守系统的「移除动画」**：缩放为 0 时，连 navigation-compose 的默认淡入都塌成瞬切（而这套 spec 跟 `Motion.kt` 无关）。所以 `rememberMotion` 读系统设置这一半**在效果上是冗余的**；真正新增的能力是 app 内开关。仍然保留它，理由只有一个：让 `Motion.reduced` 是诚实的，并且给以后可能出现的、不经过 Compose 的动画留一个统一入口。**这是实测结论，不是设计推断。**
3. 承第 2 条：**进程内那份缩放缓存不会自己恢复**。把缩放从 0 改回 1 后不重启进程，Compose 的动画仍然是瞬切；`ValueAnimator.areAnimatorsEnabled()` 同理。这也正是 34.2 里改为直接读 provider 的原因。
4. **帧数统计噪声很大，只能用来分辨"动/不动"**：同一个动作我量到过 3 / 5 / 6 / 11 / 13 / 31 / 39 / 44 帧。原因有三个：`dumpsys gfxinfo` 只统计"画了的帧"；测量窗口里混着点击水波纹与列表重排；以及我自己的自动化有一次把行点开成了编辑器 —— **一次导航 = 700ms 淡入 ≈ 42 帧**，正好把一次本该 5 帧的测量污染成 44 帧。要真正的性能数字，回到 33.4 的分位数，别用帧数。

### 34.6 踩到的坑

1. **`dumpsys gfxinfo <pkg>` 会回 `No process found for: ...`**，此时"测量跑完没有数据"不是工具坏了，是 app 进程没了（33.5 第 1 条的权限弹窗、或自动化把 app 退到后台）。先 `pidof` 再下结论。
2. **自动化的坐标必须每次重新确认**：这一轮我用固定坐标连点同一个复选框，列表一移动，第二次点击就落到了行体上、把待办编辑器打开了，于是后面所有测量都变成了"在一个文本编辑页上点空白"。**稳定的做法是先 dump、按 `content-desc`/`bounds` 现算坐标**，不要背坐标。
3. **PowerShell 里 `$r = SomeFunction` 会把函数写进输出流的字符串一起收进 `$r`**，于是 `$r -is [bool]` 永远是 false —— 判断成败要看内容，不要看类型。
4. 用 Python 打印中文到控制台会乱码（控制台是 GBK），**但文件本身是 UTF-8**，别被 stdout 骗了去"修"编码（31.8 第 1 条的反面）。

### 34.7 版本与产物

- `versionCode 19 → 20`，`versionName 0.6.9 → 0.7.0`。
- 产物：`app/build/outputs/apk/release/app-release.apk`（2.02 MB），另复制一份到工作区根目录 `TimeTrace-0.7.0-motion-1.apk`。
- **环境被改过**：测量过程中把这台 AVD 的三个动画缩放从 0 改成了 **1**，并且**没有改回去**（现在它更像一台普通手机）。想复现"什么都看不见动"的默认状态，`adb shell settings put global animator_duration_scale 0`（另有 `transition_animation_scale` / `window_animation_scale`）。
- 跑 `:app:connectedDebugAndroidTest` 会**卸载** app（这一轮 Reinstall 之后数据要重新灌：`tools/seed-topbar-try.sql`）。

### 34.8 下一批（用户已经点名要的）

**第二批（v0.7.1）—— 转场**。用户明确要求 **Tab 转场先带位移试一版**，不合适再退回纯淡入。做法：

1. 在 `MainActivity` 的 `NavHost` 上声明 `enterTransition` / `exitTransition` / `popEnterTransition` / `popExitTransition`，**顺便替换掉 navigation-compose 默认的 700ms 淡入**（34.5 第 1 条）。目标 150~200ms。
2. 位移要小：整屏滑动的距离按屏宽的一小部分取（约 1/6），别做 iOS 那种整屏推。理由写在方案里：玻璃面板在位移时每帧都要重新对齐取样，位移越大越贵。
3. 两种位移分开：**Tab 之间**是平级切换（方向跟 Tab 顺序），**二级页 push/pop** 是进出层次。都先按 `SCREEN = 240ms` 起步。
4. 预测返回（`M9`）跟着一起做：targetSdk 36 已经默认开启，声明了转场就是白送。
5. 做完**必须**用 `tools/frame-stats.ps1` **在系统动画缩放=1 的前提下**量一次前后对比，重点看玻璃档（双份录制 × 700ms → ×200ms 应该看得出来）。

**第三批（v0.7.2）**：专注一轮结束的 400ms 脉冲（`CELEBRATE`，全 app 唯一）、FAB 进场、深浅色切换 250ms 淡入（用户已确认要做，注意它会短暂地存在两份页面树）。

**没有做的（有意）**：搜索页不做淡入（34.3）；左右跟手滑切 Tab、卡片共享元素展开、无限循环动效、列表回弹、番茄钟数字滚动 —— 理由都在方案里，仍然成立。

---

## 35. v0.7.1（2026-10-09）：动效第二批 —— 页面转场

> 34.8 的第二批落地。用户点名 **Tab 转场要带位移**，幅度交给我定（取屏宽 1/6，见 35.1）。这一批同时**换掉了 navigation-compose 自带的默认转场**。

### 35.1 所有转场装进一个文件：`app/NavMotion.kt`（新）

两种移动，故意不一样 —— 平级和层级不该看起来一样：

| | 位移 | 曲线 | 时长 |
|---|---|---|---|
| **Tab ↔ Tab** | 进场从 `±1/6` 屏宽滑入，出场同向滑出同样距离（像一条带子整体平移） | 进 `Decelerate` / 出 `Accelerate` | `SCREEN` 240ms |
| **二级页 push / pop** | 进场从 `1/4` 屏宽滑入；被盖住的那页只让 `1/12` | 同上 | `SCREEN` 240ms |

- **为什么 1/6 而不是整屏**：位移是这里最贵的东西 —— 每一帧都在搬一整屏，而毛玻璃/液态玻璃档下每一屏都带着自己的全尺寸录制和模糊遍数。小位移同时也更像"同一个 app 的下一页"，整屏推入留给"打开了一个新东西"（二级页）。
- **出场淡出只有 120ms（`FAST`），进场淡入 240ms**：**慢放实测**（`animator_duration_scale=10` + 截图）两边同长时，两张页面的标题会在中段叠在一起（待办压在专注上）。让旧的先走，就是 Material fade-through 的做法，`anim-13` 是改正后的样子。
- **方向**由 `tabStep()` 按 Tab 顺序算 `+1/-1`。注意 **Tab 导航走的是 `popUpTo(notes)` + `restoreState`，所以"往回切"其实是一次 pop** —— 四个槽（enter / exit / popEnter / popExit）都跑**同一套**方向逻辑，只有"这两个是不是 Tab"才分岔。这与"enter 用一套、pop 用另一套"的直觉相反，写的时候栽过一次。
- 一切都经过 `Motion`，所以减少动效 = 瞬切（logcat 打点确认过：`from=notes to=todos step=1 reduced=true`，走的是 `snap()`）。

### 35.2 预测返回（白送的）

targetSdk 36 默认就是 `enableOnBackInvokedCallback=true`，声明了转场就自动生效；全项目 grep 过没有自定义 `BackHandler`，所以没有东西会跟它抢。

### 35.3 验证

- 单测：51 → **55**（新增 `app/NavMotionTest` 4 条：方向、非 Tab 一律为 0、参数化路由（`todo_editor?todoId={todoId}`）必须算作非 Tab、未知/空路由不崩）。给 app 模块加了 `testImplementation(libs.junit)`。
- lint 仍 **9 条 0 错误**；release **2.02 MB**；设备端 10/10。
- 慢放截图（这是拍转场的唯一办法，静态截图拍不到）：`anim-13-tab-fade2-notes-to-todo.png`、`anim-15-detail-push-mid.png`（编辑器从右侧推入、列表向左让位）、`anim-16-detail-pop-mid.png`。
- 新增工具 `tools/anim-window.ps1`：从 `framestats` 算"这次交互真正画了多少毫秒"，见 35.5。

### 35.4 本轮最重要的发现：底栏每次点击都在画 ~880ms

- **点同一个 Tab（`currentRoute == tab.route`，onClick 直接返回、压根没有导航）与真正切 Tab，绘制窗口都是 884ms**，逐帧 p50 17.2ms。也就是说这 884ms 与页面转场无关，是 **Material 自己的 `NavigationBarItem`**（水波纹 + 选中指示器）在每次点击后连续画约 880ms。
- 由此：**用帧数衡量"页面转场有多长"在这台机器上根本行不通** —— 底栏把信号整个盖住了。我为此白跑了三四轮（52 帧 / 900ms 怎么看都不像我写的 240ms）。要量自己的转场，必须挑一个**不经过底栏**的交互，也就是二级页的 push/pop。
- 这个 880ms 只跟**系统动画缩放**走（缩放 0 时消失），**不受本 app 的「减少动效」影响** —— 它不是用我们的 `Motion` 搭的。这就划清了「减少动效」的边界：**它管得住 app 自己写的动效（含导航转场），管不住 Material 组件内部的水波纹与指示器**；后者只有系统开关能关。要不要为此自己画一套底栏，是以后可以单独决定的事。
- **34.5 第 1 条作废**：那里的"52 帧 = 700ms 默认淡入在跑"是错的，那 52 帧就是这 880ms 的底栏动画（缩放=1 时）／4~5 帧（缩放=0 时）。navigation-compose 的 700ms 默认淡入是**库声明的默认参数**，我没有把它单独隔离量过；它现在已经被这一批替换掉了，所以也不需要再量。

### 35.5 量转场的正确姿势（写给下次，含工具的两个坑）

1. 先 `adb shell settings get global animator_duration_scale`；不是 1 就先设 1，否则什么都量不到。
2. 量自己的转场要选**二级页 push/pop**（底栏不参与）；Tab 切换的窗口里有 880ms 是底栏的。
3. 想看**形状**而不是数字：`animator_duration_scale` 设成 10（把 240ms 拉成 2.4s），然后 `adb shell "input tap X Y; sleep 1.0; screencap -p /sdcard/x.png"`。**用系统缩放当放大镜**，这是本轮唯一能拍到转场的办法。
4. `tools/anim-window.ps1` 的"绘制窗口"是**下界**：`FrameCompleted=0` 的未完成帧会被丢掉，app 卡顿时窗口会比实际短。**但它确实能证明时长归谁管**：把 `SCREEN` 临时改成 1200ms，Tab 的窗口从 884ms 变成 **1300.6ms**（可复现到 0.1ms），说明这条转场的时长确实由我们的 spec 决定。
5. `MainActivity` 的 `testOptions { animationsDisabled = true }` 会让 AGP 在设备测试期间把系统动画缩放改成 0 —— 所以设备测试不受转场影响，也解释了为什么测试期间「减少动效」的 ContentObserver 会收到通知。

### 35.6 版本与产物

- `versionCode 20 → 21`，`versionName 0.7.0 → 0.7.1`。
- 产物：`app/build/outputs/apk/release/app-release.apk`（2.02 MB），另复制一份到工作区根目录 `TimeTrace-0.7.1-nav-transitions.apk`。

### 35.7 第三批（还没做）

专注一轮结束的 400ms 脉冲（`CELEBRATE`，全 app 唯一一处庆祝）、FAB 进场、深浅色切换 250ms 淡入。用户三点都已确认要做。

---

## 36. v0.7.2（2026-10-09）：动效第三批 —— 专注完成脉冲、FAB 落位、深浅色渐变

> 35.7 的第三批。用户同时反馈「FAB 的切换感觉比较急，位移幅度可以大一点」，所以 36.2 按这个意见把 FAB 做成**更慢、走得更远**的一次落位。

### 36.1 专注一轮结束的 400ms 脉冲（`CELEBRATE` 唯一的去处）

- `FocusScreen`：`RingProgress` 外面套 `graphicsLayer { scaleX/scaleY = pulse.value }`，**连里面的倒计时一起缩放** —— 读起来是一口气，而不是一个形状在变形。
- 由 `timer.completedRounds` 增加触发。**必须是单独一个 `LaunchedEffect`**：旁边那条 snackbar 的 `showSnackbar` 会挂起到 snackbar 消失（`Long` = 10 秒），动画排在它后面等于十秒后才开始。
- 形状：`1.0 → 1.04`（`CELEBRATE/3`，Decelerate）`→ 1.0`（`CELEBRATE*2/3`，Standard）。两段都由 `motion.tween` 造，所以**减少动效时它自动塌成空操作**。
- 顺带把阶段标签（专注 / 短休息 / 长休息）改成 `Crossfade(BASE)`。**倒计时那个数字不做**：它每秒都在变，逐秒淡入就是闪烁。

### 36.2 FAB 落位：更慢、更远

用户的意见是"急、幅度大一点"，所以没有把 FAB 当"页面的一个零件"，而是让它**自己落位**：

- `FrostedFab` 内部一次性置 `arrived = true`，然后 `animateFloatAsState` 跑一条 `dampingRatio = NoBouncy, stiffness = StiffnessLow` 的**软弹簧** —— 比页面的 240ms 长得多。
- 位移：`translationX` 从 **56dp** 归零，同时缩放 `0.72 → 1`、透明度 `0 → 1`。**56dp 就是"走得更远"那部分**：它叠在页面自身的位移之上（Tab 位移是 1/6 屏宽 ≈ 68dp），合成后 FAB 的总行程明显大于页面。
- 选横向而不是纵向：往下 56dp 会压到底栏上（底栏浮在内容之上，而 FAB 画在它上面），横向没有这个冲突。
- **慢放实测**（`animator_duration_scale=10`；`anim-23-fab-strip.png` 是三帧拼图）：+1.0s 还看不见、+2.2s 明显偏右且偏小、+3.6s 基本落位 —— 位移与缩放都真的在跑。
- 玻璃档下不影响取样：`onGloballyPositioned` 报回的 `positionInRoot()` **含 graphicsLayer 的位移**，所以模糊面板仍然跟 FAB 对齐（缩放会让样本同步放大，这个级别的落位看不出来）。

### 36.3 深浅色渐变：动画颜色，不是动画两棵树

- **不能**用 `Crossfade` 包两套 `TimeTraceTheme`：那会同时组合两个 AppShell，第二个 shell 持有**一个新的 `NavHost`**，淡入结束时用户的返回栈（以及它下面所有 `remember`）全部丢失。这与 20.2 那次「不要按风格分支组合结构」是同一类错误，值得再记一次。
- 做法：`Theme.kt` 新增 `animatedColorScheme(target)`，把 **35 个 role** 逐个 `animateColorAsState`（`SCREEN` = 240ms）。这 35 个**正好是** `Material3Light` / `Material3Dark` 显式设定的那些；Material 余下的 `*Fixed` / `scrim` 在每个模式下都一样，没有可动的东西。
- 成本写在代码注释里：它坐在整棵树上面，240ms 意味着 ~14 帧全树重组。用户一次性动作可以接受；**也正因为如此，这个层级不允许出现更短命的颜色动画**。
- 因此 `LocalMotion` 被提到 `TimeTraceTheme` **外面**提供（主题自己要用它判断"能不能动"），`MainActivity` 里的 provider 嵌套顺序为此改过。
- **慢放实测**：`anim-22-theme-mid.png` 是浅→深的中段，正文已到中灰（像素采样 255 → 99），`anim-22-theme-after.png` 是终态（21）。颜色确实是插值过去的，不是硬切。
  - ⚠️ 同一张中段图里，**顶部状态栏那一条比正文慢**（正文 99，那一条 236）。240ms 的真实时长下看不出来，成因没有查清（很可能是窗口背景不属于 Compose 的动画方案）。记在这里备查，暂不作为待办。

### 36.4 验证

- 单测 **55 条全绿**；lint **0 错误 / 9 条警告**（无新增）；release **2.02 MB**；设备端 **10/10**。
- 慢放截图：`anim-20-fab-a1/a2/a3`（拼图 `anim-23-fab-strip.png`）、`anim-22-theme-mid/after`。
- **没拍到的一项**：专注那个 4% 脉冲。触发确认过（跳过后阶段确实从「专注」变成「短休息」），但 4% 的缩放在深色简约档下要靠像素量：环的轨道色（≈26）和背景（≈18）几乎贴在一起，测量脚本一直锁在中间的倒计时文字上。**结论：这个数只能靠眼睛验收** —— 幅度就写在 36.1，觉得不够就调它。
- 顺带记一条分叉：把 `AppSettings.focusMinutes` 的默认值临时改成 1 分钟**并不能**让专注页从 1 分钟开始（实测仍是 25:00），计时器的时长另有来源（`FocusViewModel` / `FocusTimer`）。这一批没动它，但值得留意。

### 36.5 版本与产物

- `versionCode 21 → 22`，`versionName 0.7.1 → 0.7.2`。
- 产物：`app/build/outputs/apk/release/app-release.apk`（2.02 MB），另复制到工作区根目录 `TimeTrace-0.7.2-motion-3.apk`。

### 36.6 三批做完之后，动效还剩什么

- 用户提过的**转场加模糊**：讨论与结论见 36.7，**尚未决定**。
- 有意不做的候选：左右跟手滑切 Tab、卡片共享元素展开、无限循环动效、列表回弹、番茄钟数字滚动。
- 「减少动效」的边界：管得住 app 自己写的（含导航转场、颜色渐变），**管不住 Material 组件内部的水波纹与指示器**（35.4）。

### 36.7 转场加模糊：可行性与代价（等用户拍板，未动手）

用户提出：二级页切换时给过渡加一层模糊。我的判断：

**能做，技术不新鲜。** `Modifier.blur` 我们已经在用（两条栏 + FAB），门槛是 API 31+ 的 `RenderEffect`，`Capabilities.realBlur` 已经是现成的降级开关。给退场页加 `Modifier.blur(radius)`、让 radius 随转场进度从 0 涨上去，就是"往后退"的景深感。

**但它是这个项目里最贵的一件事**，三个原因：

1. **整屏模糊 = 每帧一次全屏离屏渲染。** 栏的模糊只覆盖栏那么大，页面是一整屏。现在为了两条栏我们已经付"一次全屏录制 + 每栏两遍模糊"，转场期间还是**两份**（35 章）。再叠一层整屏模糊，等于在一个本来就在掉帧的时刻把开销翻倍。
2. **它跟玻璃档打架。** 玻璃档的页面里，顶栏本身就在对录制层做模糊；外面再套一层，就是"模糊的模糊"，顶栏会糊成一团，而且父级 `RenderEffect` 会不会影响子节点取样层的对齐，我没验证过（29 节那个坑就是这么来的）。
3. **可见窗口只有不到 120ms。** 转场 240ms，而退场页的透明度在 120ms 就归零了，模糊真正看得见的时间更短。为 120ms 付一整屏渲染，性价比很低。

**如果要做，我的建议**：

- **只模糊退场页**（进场页保持锐利，它才是焦点）；
- **只在前半段做**：120ms 内涨到目标值，之后反正已经透明，直接停掉 RenderEffect，省掉后半段；
- 半径小（8~12dp 量级）：这是景深，不是毛玻璃；
- **玻璃档下减半或直接关掉** —— 两层模糊叠加是这件事里最容易出丑的地方；
- 时长走 `Motion` 体系，一句 `motion.tween` 就跟着「减少动效」走。

**更便宜、观感接近的替代**：退场页做**缩小 + 压暗**（`scale → 0.96`、`alpha → 0.85`，也许一点点 `translationY`）。这是 Material shared-axis Z 的做法，只花 GPU 的变换、没有离屏渲染；"往后退"的感觉八成来自缩放与压暗，而不是那点模糊。

**怎么定**（两条路各一轮）：按"只模糊退场页 + 只在前半段 + 8dp"做一版，慢放截图给你看，不满意就回滚（改动是一处分支 + 一个常量）；或者直接上替代方案，成本低一个数量级。

---

## 37. v0.7.3（2026-10-09）：修掉底栏压住提示条 + 主题切换改成"水滴扩散" + 圆环匀速填充

> 用户报的一个 bug 加两处改进。**36.3 那套"35 个颜色角色渐变"被这一批换掉了** —— 不是它坏了，而是水滴（37.2）从原理上更好，见那里的对比。

### 37.1 bug：提示条（snackbar）被浮起的底栏压住并模糊

- **现象**：专注一轮结束后底部弹出的提示条出现在底栏**下面**，还被底栏的模糊糊掉了。
- **根因**：底栏属于 **app 壳**（`AppShell` 的 Scaffold），而页面的 snackbar 属于**页面自己的 Scaffold**。外层 Scaffold 先画内容再画 bottomBar，所以底栏永远画在 snackbar 之上；玻璃档下 snackbar 还在底栏录制层的**取样范围之内**，于是它同时被"盖住"和"糊掉"。Material 的 Scaffold 本来会把 snackbar 抬到自己的 bottomBar 之上，但这条底栏不在页面的 Scaffold 里 —— 跟列表要自己预留 `LocalBottomBarInset` 是同一个原因。
- **修法**：core-ui 新增 `AppSnackbarHost`，就是 `SnackbarHost` + `padding(bottom = LocalBottomBarInset + 8.dp)`，五个用到的页面（备忘录 / 回收站 / 待办 / 专注 / 设置）统一换成它。让 snackbar 落在底栏**上方**，既不重叠也不进取样区。
- 验证：`anim-30-snackbar-above-bar.png`（待办页「顺延过期待办」触发的提示条，完整地浮在底栏之上）。

### 37.2 主题切换：改成从手指位置扩散的水滴

- **用户观察**：「深色和浅色切换生硬，主界面先变、顶栏再变」。这与 36.3 里量到的那条"状态栏那一条比正文慢"是同一件事 —— 对 35 个角色逐个补间，**永远无法保证每一层的时刻一致**，因为它们是各自独立的动画。
- **用户方案**：点击处出现一个圆（切换成深色就是黑的），像水滴一样扩散。
- **实现**（`MainActivity`）：`shownDark` 是**真正被组合的主题**，它比"请求的主题"整整晚一次扩散：
  1. `LaunchedEffect(wantedDark)` 启动：`revealing = true`，`Animatable` 0 → 1（`MotionDurations.REVEAL` = 420ms）；
  2. 覆盖层是一个整屏 `Canvas`，圆心 = 手指落点，半径 = `hypot(到最远角的 dx, dy) × reveal.value`，画笔 = **目标主题的 paper**（`themePaperBrush(darkTheme=目标, …)`，core-ui 新导出）；
  3. 动画结束的**同一帧**里写两个 state：`shownDark = wantedDark` 与 `revealing = false` —— 调色板在盖住的时候换掉，盖子在同一帧揭开，**切换过程本身从未出现在屏幕上**。
- 几个必须写下来的细节：
  - **不能用 `Crossfade` 包两套主题树**：那会组合两个 AppShell，第二个持有第二个 `NavHost`，返回栈会被丢掉（36.3 已记过一次）。
  - `reveal.value` 在 `Canvas` 的 draw lambda 里读，所以扩散的每一帧**只失效绘制**，不触发重组（`themePaperBrush` 在 `if (revealing)` 里求值一次，是唯一的重组点）。
  - 手指落点用根 Box 上的 `pointerInput` 在 **Initial pass 观察且从不消费**，所以它不会吞掉它正在上报的那次点击。
  - `revealOrigin` 初始为 **null**：没人碰过屏幕时（例如冷启动时持久化的"深色"与系统亮色不一致）直接切换，不会假装有人在左上角滴了一滴墨水。
  - `减少动效` 下 `motion.tween` 返回 `snap()` → 扩散一帧完成，等于直接切换。
- **为什么它比"补间 35 个角色"好**：补间是"所有东西一起慢慢变成新样子"，覆盖是"新样子从你手指那里长出来"；后者对"每一层时刻不一致"这个病是**免疫**的，因为不一致的部分全被盖住了。
- 验证：`anim-31-inkdrop-1..4.png`（10 倍慢放）。第 2 帧能清楚看到黑色圆从「深色」chip 的位置扩散出来，圆外仍是浅色界面。

### 37.3 专注圆环改成匀速填充

- **用户观察**：希望圆环**速度恒定地填充**，而不是"脉冲"。
- **根因**：`RingProgress` 用的是 `animateFloatAsState` 的**默认 spring**。计时器一秒报一次进度，弹簧就"每次 tick 冲一下再停" —— 25 分钟的盘一格只有 0.24°（看不出来），但**一分钟的盘一格是 6°**，于是肉眼就是一下一下地跳。用户很可能是在试短时长时看到的（他刚被我们告知去看 400ms 的完成呼吸）。
- **修法**：`RingProgress` 增加 `animationSpec` 参数，默认 `tween(1000, LinearEasing)` —— 恰好是一个 tick 的间隔，于是填充连续且匀速。
- **有意不走 `Motion`**：`减少动效` 是去掉装饰的，而"读数平滑移动"比"一秒跳一格"更安静 —— 把这里也变成跳格，正好与"想要更少动效"的人想要的东西相反。这条推理写在 `RingProgress` 的注释里。
- **没有拍到的**：匀速这件事在静帧里看不出来（25 分钟的盘 3 秒才走 2px）。它属于"装上跑一轮就知道"的那类，没有在模拟器上做成像素验证。

### 37.4 验证

- 单测 **55 条全绿**（`MotionTest` 增加了 `REVEAL = 420` 的断言）；lint **0 错误 / 9 条警告**；release **2.02 MB**；设备端 10/10。
- 截图：`anim-30-snackbar-above-bar.png`、`anim-31-inkdrop-1..4.png`、`anim-33-theme-back-to-system.png`。

### 37.5 版本与产物

- `versionCode 22 → 23`，`versionName 0.7.2 → 0.7.3`。
- 产物：`app/build/outputs/apk/release/app-release.apk`（2.02 MB），另复制到工作区根目录 `TimeTrace-0.7.3-inkdrop.apk`。

### 37.6 仍然悬着的两件事

1. **转场加模糊**（36.7 的方案与代价）：仍未拍板。
2. **专注完成那 400ms 的呼吸**（36.1）：用户这次说的是"圆环要匀速填充，不要脉冲"，可能指填充、也可能指这个呼吸。填充已经改成匀速；呼吸**暂时保留**，如果指的是它，删掉或者减半都是一处改动。

---

## 38. 本次会话小结（2026-10-09，v0.6.9 → v0.7.3）

> 给下一次开工用的一页索引。细节都在 33~37 节，这里只回答三件事：**这一轮做了什么、留下了什么、下次从哪儿开始**。

### 38.1 五个提交，一条主线

| 提交 | 版本 | 内容 | 详节 |
|---|---|---|---|
| `39df557` | — | 视觉风格遗留清账 + `tools/frame-stats.ps1`（不动观感） | 33 |
| `9c0c558` | **0.7.0** | 统一动效词汇表 + 减少动效开关 + 列表增删/进度条/空态 | 34 |
| `80e932d` | **0.7.1** | 页面转场：Tab 带位移、二级页推入/返回、预测返回 | 35 |
| `82cee2b` | **0.7.2** | 专注完成呼吸、FAB 落位、深浅色渐变 | 36 |
| `98f97c3` | **0.7.3** | 提示条修复、主题水滴扩散、圆环匀速填充 | 37 |

（本会话前半段的 `7e5a73e` / `5d4089c` 是顶栏模糊推广，见 31/32 节。主线是：**先把模糊收工并记账，再用四批把"动效"从零补到有**。）

### 38.2 数字

| | 会话前 | 现在 |
|---|---|---|
| 版本 | 0.6.9（code 19） | **0.7.3（code 23）** |
| Kotlin | 约 10800 行 | 主源码 85 文件 / 约 13500 行；含测试约 1.46 万行 |
| JVM 单测 | 48 | **55** |
| 设备端测试 | 10（欠账） | **10**（复跑过多次，含动画真的在跑时） |
| Lint | 9 警告 / 0 错误 | **9 警告 / 0 错误**（全程无新增） |
| Release APK | 2.01 MB | **2.02 MB** |

会话合计：**32 个文件、+3398 / −658**。新增文件：

- `core-ui/theme/Motion.kt`、`MotionEasing`、`MotionDurations`（动效的唯一出处）
- `core-ui/theme/TopChrome.kt`（四个 Tab 共用的玻璃顶栏，32 节）
- `core-ui/theme/VisualTuning.kt`（开发者模式调参的承载，31 节）
- `core-ui/components/AppSnackbarHost.kt`（提示条抬到底栏之上，37.1）
- `app/NavMotion.kt` + 两个测试文件
- 工具：`tools/frame-stats.ps1`、`tools/anim-window.ps1`、`tools/wrap-crossfade.py`

### 38.3 留下的两件待办（**都要用户拍板**）

1. **转场加一层模糊**（用户提议）：方案、代价、更便宜的替代（缩小+压暗）都写在 **36.7**。我的意见是"能做但很贵，收益窗口不到 120ms"，建议先做替代方案。
2. **专注完成那 400ms 的呼吸**是否保留（**37.6 第 2 条**）：这一轮把"填充"改成了匀速，但用户原话里的"脉冲"也可能指这个呼吸。删掉/减半都是一处改动。

其余排队的仍是老三样（21 节）：自定义主题色、按设备分级挑默认档、贴纸（12 节设计稿）。

### 38.4 下次动手前值得先读的四条（都是这轮踩出来的）

1. **量动画之前先看系统动画缩放**：`adb shell settings get global animator_duration_scale`。这台 AVD 默认是 **0**，Compose 的动画会全部塌成瞬切 —— 我因此一度得出"页面切换是硬切"的错误结论（33.4 / 34.5 有更正）。设备测试期间 AGP 也会把它设成 0（`animationsDisabled = true`）。
2. **底栏每次点击自己就要画 ~880ms**（Material 的水波纹 + 指示器）。它会盖住任何"用帧数衡量页面转场"的尝试 —— 我为此白跑了三四轮。要量自己的转场，挑**不经过底栏**的交互（二级页 push/pop）。
3. **慢放是拍转场的唯一办法**：`settings put global animator_duration_scale 10`，然后 `input tap ...; sleep 1.0; screencap`。静帧永远拍不到中间态。
4. **「减少动效」的边界**：Compose 自己就遵守系统的「移除动画」；我们的开关管得住 app 自己写的（含导航转场、水滴），**管不住 Material 组件内部的水波纹与指示器**。

### 38.5 环境（本轮结束时的状态，可直接接着用）

- 模拟器 `timetrace36` 以 `-gpu host` 后台运行（无窗口）；装的是 **debug 0.7.3**，种子数据 **30 备忘录 / 14 待办 / 4 文件夹**，动画缩放 = **1**，通知权限已 grant，主题为「跟随系统」。
- **跑 `:app:connectedDebugAndroidTest` 会卸载 app**，之后要重装 debug 包并重灌 `tools/seed-topbar-try.sql`。
- 三个工具：`frame-stats.ps1`（滚动帧时间，真机性能用它）、`anim-window.ps1`（一次交互真正画了多少毫秒）、`wrap-crossfade.py`（把一段 if/else 包进 Crossfade 并整体缩进）。

---

## 39. v0.7.4（2026-10-10）：主题切换改成"擦掉旧界面" + 四条报障的排查

> 用户这一轮报了四件事，按他的要求**全部先谈方案再动手**：①备忘录页毛玻璃在有密集小字的背景上滚动会闪；②深浅切换要"背景以水滴的形式切换"，而不是"放一个纯色水滴、最后再把换好颜色的界面摆出来"；③水滴圆心改用按钮中心；④顶栏变色比主界面慢。拍板结果：①先用现成滑杆试参、②直接接进 app、③按 chip 中心（系统自动切换用屏幕中心）、④按"假水滴的副作用"处理。

### 39.1 结论一览

| 报障 | 结论 | 落到哪 |
|---|---|---|
| ① 模糊滚动闪烁 | **没有改默认值**：给出试参手册 + 推荐值，等用户在自己设备上拍板 | 39.4 |
| ② 水滴是假的 | 改成"旧界面的快照被圆擦掉，露出真正的新界面" | 39.2 |
| ③ 圆心 | 被点中的那个主题 chip 的中心；没人碰屏幕时退回屏幕中心 | 39.2 |
| ④ 顶栏滞后 | 是 ② 的副作用（纯色圆把栏的"样子"也盖住了，真栏最后才出现），②做完即消失 | 39.3 |
| （顺带）⑤ 浅色下状态栏图标是白的 | 量出来是**从 0.6.9 就有的老问题**，这次一并修掉 | 39.6 |

用户拍板的另外两件：**①先试参再定**（他会在自己手机上拖滑杆回报）、**⑤顺带做了**（见 39.6）；以及他同意给 Activity 加 `android:configChanges="uiMode"`，让系统切主题也走水滴（见 39.5 第 2 条）。

### 39.2 主题切换：从"假水滴"改成"擦掉旧界面"

**为什么原来那个是假的。** 0.7.3 的覆盖层画的是 `themePaperBrush(目标主题)` —— **一块纯色/渐变的纸**。于是圆里是"深色纸"，不是"深色界面"：顶栏的着色、发丝线、模糊在圆里根本不存在，等圆铺满、`shownDark` 翻过来的那一帧，真正的界面才第一次出现。用户的原话（"放一个水滴的动画，然后把换好颜色的界面再摆出来"）说的就是这个。§37.2 当初的取舍是"用覆盖换取免疫于分层不同步"，代价变成了"切换过程本身不可见"。

**新做法：拿旧界面的快照当盖子，从圆心往外擦。** 盖子下面是**已经翻好的、活的、可交互的真界面**，所以是界面本身被揭示出来，而不是一块颜色被揭开。

- `core-ui/theme/Backdrop.kt` 新增 `SnapshotState` / `rememberSnapshotState()` / `Modifier.snapshotSource(state)` / `suspend SnapshotState.capture(maxFrames = 4)`：**按需录制**（平时每帧只多读一个布尔量），复用 `backdropSource` 那套 canvas 重绑技巧。整屏离屏录制不能常驻，否则每个页面每帧都要付一次。
- `app/ThemePeel.kt`（新）：`LocalThemePeelAnchor`（控件上报圆心）+ `ThemePeelOverlay`（快照画在最上层，用 `DstOut` + 径向渐变在圆心挖洞；渐变 94% 处才开始透明，圆的边缘因此是软的但不像模糊）+ `peelReach(size, origin)`。
- `MainActivity`：`shownDark` 仍然是"真正被组合的主题"，但**翻转与"盖子上去"是同一次状态写入、同一帧**；`capture()` 在翻转之前完成，那几帧屏幕上什么都没变，所以抓图的代价看不出来。
- 圆心：`SettingsScreen` 的主题 chip 用 `onGloballyPositioned { it.boundsInRoot().center }` 上报**被点中的那个 chip** 的中心；根 Box 上那个"观察手指落点"的 `pointerInput` **删掉了**（系统自动切换时用"上次碰屏幕的位置"比屏幕中心更莫名）。
- `themePaperBrush` 从 `Theme.kt` 删除 —— 它只是为假水滴加的公开 API。
- `peelReach` 抽成了纯函数并加了 5 条单测（`ThemePeelTest`），不变式是"进度到 1 时圆必须覆盖**每一个角**"：差一点点就会永久留一条旧主题的楔形，因为盖子在动画结束的同一帧就被撤掉。

**修掉的一个真 bug：水滴有时根本不跑。** `capture()` 最初是"置位 → 等两帧 → 问录到了吗"，这是一个竞态：协程恢复与同一帧的绘制谁先谁后不可知，`recorded` 可能还没置位就被读走。实测症状很典型 —— 简约档跑了、紧接着毛玻璃档没跑（表现为"直接切换"）。改成**轮询到 `recorded`（最多 4 帧）**后失败模式有界，而且仍然是"没图就直接切"这个诚实答案。

**验证（都是实机抓帧）。**
- `tools/captures/anim-40-peel-mid-minimal.png`：简约档中段帧。圆心精确落在「深色」chip 上，圆内是真实深色界面（顶部状态栏那一条、标题栏自己的深色表面都在），圆外是冻结的浅色界面 —— 这就是 ②③ 的验收证据。
- `tools/captures/anim-41-peel-mid-glass.png`：毛玻璃档中段帧（用新写的 `tools/peel-frames.py` 按直方图从 3 次连拍里自动挑出来的：亮 26.6% / 暗 55.3%）。
- 毛玻璃档的"纸"是 `glassBackdrop`（每个色标都不透明，见 `Styles.kt` 的注释），所以快照是不透明的，圆外不会漏出新主题的颜色 —— 这一点是**读代码确认**的，不是猜的。

**快照保真度：验过了，是逐像素的。** `GraphicsLayer.toImageBitmap()` 是软件回放，我原本担心它会丢掉 `RenderEffect`（也就是快照里顶/底栏的模糊）。做 `configChanges`（39.5 第 2 条）之后这条必须验，于是把它验了：毛玻璃档、列表停在底部、系统切深色，取速度约 0.5 的中间态帧，拿"圆外那一块"和改动前同一位置的**实拍**帧比 —— `shot-diff.py` 报 **mean abs diff 0.000 / max 0**（顶栏区 0.003 / max 22），`edge-energy.py` 三条带子的小数点后两位完全一致（1.61/2.61、2.13/3.30、1.47/1.76）。**结论：软件回放原样保留了模糊，而且整个快照就是上一帧的位拷贝。**
- 证据：`tools/captures/anim-44-peel-mid-system.png`（系统切深色、进度约 0.5 的中间态）。

### 39.3 顶栏"滞后变色" = 39.2 的副作用

用户说"顶栏总是会在主界面变完后再变成指定主题颜色"。根因就是假水滴：圆内是一块纯色纸，栏的**表面**（着色 + 发丝线 + 模糊）在圆里不存在，所以栏看起来一直没变，直到盖子揭开、真树回来才第一次以新色出现。

改成擦快照之后，应用自己画的**每一层**（顶栏、底栏、纸、卡片、甚至状态栏那一条）都在**同一帧**翻转，被圆扫过的顺序就是用户看到的顺序，不再有任何一层比别的层慢。§33.4 / §36.3 那条"状态栏那一条比正文慢"的旧账也从机制上不存在了。

### 39.4 模糊闪烁：机制假设 + 试参手册（**要用户拍板**）

**先把光路摊开**（用默认值就能算出哪条带子最可疑）：顶栏是「浅模糊 10dp 铺满 + 重模糊 80dp（`y∈[0,0.90H]` 满强度，最后 10% 渐隐）」，而遮罩在 `y∈[0,0.30H]` 是 0.85、从 `0.58H` 起只剩 **0.38** 直到下边界。所以**下边界往上约 42%（≈47dp）那条横带显示的是"62% 的 80dp 模糊内容"**，那正是密集小字最可见的地方；底栏同理（上边界往上 30~40%，薄遮罩 + 重模糊正在爬升）。

**三个假设：**

1. **大半径模糊的降采样网格抖动**：80dp ≈ 220px sigma，Skia 会先降采样再卷积，降采样网格与内容像素不对齐时每帧取到的格子不同 → 那条带子的平均亮度逐帧跳。与"只有小字明显、大标题不明显"（高频输入）吻合，是最像的一条。
2. **入口边缘采样缺料**：采样节点就是面板本身，模糊核在入口边界外没有内容可采 → 边界上一条半透明衰减带。它更像静态瑕疵，不完全解释"闪"。
3. **模拟器 GPU/驱动**：真机不闪的话就不值得动结构。

**三者共同的第一解是同一组参数**（降重模糊半径 + 加宽渐变带 + 加厚入口遮罩），所以先试参是有效路径。开发者模式里现成四个滑杆，拖动即时生效、**不用重装**：

| 目的 | 顶栏「重端模糊」 | 顶栏「渐变带宽度」 | 顶栏「遮罩透明度」 |
|---|---|---|---|
| 复现（出厂默认） | 80 dp | 10% | 85% |
| T1 分辨假设 1 | **10 dp** | 10% | 85% |
| T3 把重模糊藏到实遮罩下 | 80 dp | **90%** | 85% |
| T4 只加浓遮罩（对照） | 80 dp | 10% | **95%** |
| **推荐（方案 A）** | **36 dp** | **30%** | **90%** |

底栏是同样四个滑杆（底栏默认「渐变带宽度」是 40%）。判读：**T1 明显减轻 → 假设 1**；T1 仍闪 → 假设 2/3（那要动结构）；T4 只是变淡 → 幅度问题。

**如果试参不够，第二梯队（按代价排序）：** A′「入口出血」（采样节点在入口侧外扩 ~16dp、父容器 `clipToBounds()`，让模糊核在边界外有真内容，治假设 2）；B「时间平滑」（两份采样层乒乓累加，新 50% + 旧 50%，每帧多一个面板大小的离屏 pass，快速滑动时玻璃"跟得慢半拍"）；C「降级」（入口那条带不取样，只用浅模糊 + 更厚遮罩，渐变从"化开成模糊"变成"化开成颜色"）。

**为什么这一轮没直接改默认值。** 一是用户选了"先用滑杆试参"；二是我在模拟器上**量不到**这个现象 —— `screencap` 只有 5.2fps（PNG 1.4fps），分辨不了 60Hz 抖动，mp4 又没有解码器，`dumpsys gfxinfo` 也分不出来（一次 chip 点击自己就要画 884ms，见 39.5 第 3 条的反面）。所以这一条必须由**看得见它的人**拍板。说一句"照方案 A 改"我就落进 `VisualTuningState.DEFAULTS` **加上** `Theme.kt` 里那个入口淡遮罩比例（`0.45f` → `0.62f`，这一行不是滑杆能调的）。

### 39.5 三条会改变下次判断的事实

1. **Compose 动画不吃 `animator_duration_scale` 的倍率。** 实测把 scale 设成 10，420ms 的水滴在 1 秒内就结束了；设成 0 时动画确实瞬切。合起来的解释是 Compose 把这个系统值当**0/1** 读，而不是当倍率。**§38.4 第 3 条（"慢放是拍转场的唯一办法"）因此作废**：拍中间态只能"连拍 + 重试"，用新写的 `tools/peel-frames.py` 从一堆帧里把它挑出来。37.2 里"10 倍慢放拍了水滴 4 帧"那句多半也是连拍恰好抓到的。
2. **「跟随系统」+ 系统自己切深色：已经改成走水滴了**（用户拍板）。`AndroidManifest.xml` 给 Activity 加了 `android:configChanges="uiMode"`，理由写在 manifest 的注释里（重建会让 `shownDark` 直接以新值初始化，等于没有可揭示的东西；而且系统自己那套窗口交叉淡入会**重影**，见 `tools/captures/anim-42-system-theme-crossfade.png`：旧浅色界面与新深色界面叠在一起、还错开约 20px）。
   - 验证：`logcat` 里只有 `ActivityTaskManager: Config changes=200`（0x200 = `CONFIG_UI_MODE`）、**没有 Relaunch**；更硬的判据是功能性的 —— 连拍 4 次切换抓到了中段帧（`v1_4` / `v2_4`），而"Activity 被重建"与"有水滴"是互斥的。
   - 副作用：水滴里"没人碰屏幕 ⇒ 从屏幕中心长出来"这条兜底路径**现在可达了**（以前是死代码）。
   - 前提：本工程没有 `values-night` 资源，窗口背景又完全由主题自己的纸画满，所以 uiMode 变化不需要重新解析任何资源。**以后要是加了 `-night` 限定资源，记得这行意味着得自己处理它。**
3. **从屏幕右边缘起手的 `input swipe` 会触发系统返回手势。** 我用它拖滑杆时把整个设置页退掉、还顺手把 app 退到桌面，导致两轮抓帧全是启动器截图。滑杆一律用 `input tap`：Compose 的 Slider 支持点哪跳哪（实测目标 36dp、点下去落在 37dp，闭环修正一次即可）。

### 39.6 顺手修掉：浅色下状态栏图标是白的（从 0.6.9 就有的老问题）

- **怎么发现的**：验 39.5 第 2 条时顺手量了状态栏那一条，`0,0,1080,140` 区域里**最暗像素是 255** —— 白图标画在白底上。回头量历代抓帧（`v069-minimal-notes.png`、`anim-01-notes.png`、`anim-04-notes.png`、`perf-00-minimal-notes.png`）**全都是 255**，所以至少从 0.6.9 起就是这样；一直没人报，因为深色下图标是白的、正好对。
- **根因**：窗口主题是固定的 `Theme.Material.Light`（`windowLightStatusBar` 为 false ⇒ 亮色图标），而 targetSdk 35+ 在 Android 15 上**强制边到边**：状态栏底色变成透明、图标明暗**归 app 自己管**。没人管，浅色模式下就是白底白图标。
- **修法**（`MainActivity`）：`SideEffect` 里按**当前正在组合的** `shownDark` 设 `isAppearanceLightStatusBars` / `isAppearanceLightNavigationBars`。用 `shownDark` 而不是"请求的主题"，是为了让图标与水滴在**同一帧**翻，而不是各按各的节奏到。
- **验证**：浅色档 `0,0,1080,140` 最暗像素 **255 → 102**（深色图标可见），深色档仍是 min 11 / max 255（白图标不变）。对比图 `tools/captures/anim-45-statusbar-icons.png`。
- 新工具 `region-stats.py` 就是为这件事写的：`edge-energy.py` 回答的是"这条带子多锐利"，而"一个字形能不能看清"得看亮度分布。

### 39.7 这一轮新增的工具（都在 `tools/`）

| 工具 | 干什么 |
|---|---|
| `raw2png.py` | raw `screencap` 转 PNG，可裁剪/整数放大（raw 每帧 10.37MB = `w*h*4 + 16` 字节头） |
| `frame-montage.py` | 多帧拼成一张对比图，一行看完一个序列 |
| `row-diff.py` | 两张图**逐行**差异 + 最差行，用来定位"改这个参数到底动了哪条带子" |
| `peel-frames.py` | 按直方图（同时有大片亮区和大片暗区）自动挑出中段帧 |
| `region-stats.py` | 一个矩形里的亮度分布（p2/p98/min/max），回答"这个字形能不能看清" |
| `band-jitter.py` | 慢速拖动时，逐对比"栏内取样带的变化"与"锐利内容的变化"——判断模糊是不是比内容抖得多 |
| `tuning-set.ps1` | 按页面顺序设 8 个模糊滑杆，带读回校验与一次闭环修正 |

**抓帧速率实测**：1080x2400 下 PNG **1.4 fps**、raw **5.2 fps**。要连拍就用 raw，且记得 `tools/frames/` 已加进 `.gitignore`（一次 6 秒连拍就是 300MB）。

**想拿到完整的慢放序列，别折腾抓帧，直接改代码**：把 `MotionDurations.REVEAL` 临时改成 `4000` 再装一次，一次连拍就能拿到 12 个漂亮的中段帧（`s9`~`s17`，进度单调递增）；量完改回 `420`。比任何踩点、补帧、连拍重试都可靠 —— 这次的保真度测量就是这么做的。

### 39.8 数字与产物

- 版本 `0.7.3 → 0.7.4`（versionCode `23 → 24`）。
- JVM 单测 **55 → 60**（新增 `ThemePeelTest` 5 条；app 9 / core-data 32 / core-ui 3 / feature-sync 16）。
- 设备端 **10/10 全过**（`connectedDebugAndroidTest`，跑完缩放回到 1）。
- Lint **0 错误 / 9 警告**（不变，全程没新增）。
- Release APK **2.02 MB**（2 120 187 B），已冒烟：全新安装 → 启动 → 设置 · 外观 → 切深色 → 截图 `tools/captures/release-0.7.4-dark.png`，`logcat` 无 `FATAL EXCEPTION`。**注意**：这次冒烟是在 `configChanges` 与状态栏图标这两处改动**之前**的那一版上做的；改完又构建过一次（成功），但没有再装 release 跑 —— 两处改动都不经过 R8 的反射/序列化路径，debug 包上则都实机验过。真要严谨，下次装 release 时顺手复看一次。
- 代码规模（这次是数出来的）：主源码 **86 文件 / 12 531 行**，测试 16 文件 / 971 行，合计 102 文件 / 13 502 行。**上一版 §1 把"含测试"的数字当成主源码写了**，这里更正。
- 产物：`app/build/outputs/apk/release/app-release.apk`，另复制到工作区根目录 `TimeTrace-0.7.4-peel.apk`。

### 39.9 环境（本轮结束时的状态，可直接接着用）

- 模拟器 `timetrace36` 以 `-gpu host` 后台运行（无窗口）；装的是 **debug 0.7.4**，种子数据 **30 备忘录 / 14 待办 / 4 文件夹**（重灌过，因为 release 冒烟必须先卸载），通知权限已 grant。
- 刻意留下的状态：**视觉风格 = 毛玻璃**、主题 = 跟随系统、**开发者模式 = 已启用**、顶栏滑杆 = **新的出厂默认 3 / 15 / 30% / 25%**（0.7.6 起，用户的数）、底栏 = 10 / 80 / 85% / 40%、动画缩放 = 1、系统深色 = 关。也就是说：**打开就能直接看新默认值的观感，也随时可以继续试 39.4 那套参数**。
- 抓帧速查：`adb shell 'for i in $(seq 1 20); do screencap /data/local/tmp/f$i.raw; done'` → `adb pull` → `python tools/raw2png.py` / `frame-montage.py` / `peel-frames.py`。设备内定时（`date +%s%3N`）比主机端 sleep 准得多。
- 仍然排队的两件（用户拍板）：**转场加模糊**（36.7）与**专注完成那 400ms 呼吸**（37.6 第 2 条）。本轮没碰。

### 39.10 v0.7.5：模糊闪烁（续）——时间平滑，和一个渲染图成环的坑

> 39.4 是"先试参"。用户试完回报：**T1（重端模糊 80 → 10）闪烁仍在**，只是块变小了——"大模糊是一大块一起闪，小模糊是很多小块各闪"；范围几乎是整条顶栏（底栏同样）；**慢速拖动明显，快速滚动几乎看不见**；块是**方块状**。这一节是后续。

**这三条观察把参数路线判死了，并把机制指了出来。**

- 块的大小随 sigma 变 → 块来自模糊内部的 **2D 降采样 / tile 网格**；半径只改块的尺寸，不改"块会跳"。
- **"越快越不明显"排除了时间域混叠**（那应该越快越明显）。它指向**空间离散化**：慢速时眼睛跟得住内容，看见一块一块在跳格子；快速时整条带子都在动，被运动掩掉。
- **方块状**（不是横/竖长条）→ 二维网格，而不是可分离模糊的某一趟。

**我在模拟器上没能复现，所以判据只能在用户设备上。** 按"慢速"这条线索写了 `tools/band-jitter.py`：极慢拖动（10px/s，两帧之间内容约走 2px），逐对比"栏内取样带的逐像素变化"与"下方锐利内容的逐像素变化"。结果：11 对样本里 **bar/ref 中位数 0.12**（0.09–0.14），即模糊稳定地把 2px 位移衰减到约 1/8，**没有额外抖动**。含义很实在：改完必须由他来看，不能靠我这边"看起来对了"。

**做法：时间平滑（新增开发者滑杆「取样平滑」，0–90%，默认 0）。** 模糊是线性的，`模糊(a·上帧 + b·本帧) = a·模糊(上帧) + b·模糊(本帧)`，所以在**取样之后、模糊之前**把前几帧指数式混进来，就能按比例削弱**任何一种**逐帧抖动，不必先确定精确机制。**模糊后的东西从不参与混合**，因此不会出现重影/拖影，只会让雾跟着内容慢半拍。

**两个硬坑，都值得记下来：**

1. **两个图层互相绘制 = 渲染图成环 = 爆栈崩溃。** 第一版是两层乒乓（A 画 B，下一帧 B 画 A）。`drawLayer` 写在 `record` 里会让被画的图层成为录制节点的**子节点**，于是 A 的显示列表引用 B、B 又引用 A，合成器 `RenderNode::prepareTreeImpl` ↔ `prepareListAndChildren` 无限递归：
   ```
   Cause: stack pointer is not in a rw map; likely due to stack overflow.
   512 total frames
   ```
   症状是 `SIGSEGV in RenderThread`，进程在几秒内消失，**Java 层没有任何异常**（所以 logcat 里 grep `FATAL EXCEPTION` 是空的，必须看 `SIGSEGV`/`DEBUG` 段）。**修法：三层轮转，并每帧把最老那层录成空**，于是链条是路径（target → source → stale）而不是环。最老那层两帧前录过、当时引用的正是这一帧要写的目标，所以不清就一定闭环。
   —— 这条与 33/26 节那条"**图层不能在录制自己的同时被取样**"是同一类约束的两种表现：**图层的引用关系必须是一棵树**。
2. **这个 Compose 版本里 `drawLayer` 没有带 alpha 的重载**（`javap` 确认只有 `drawLayer(DrawScope, GraphicsLayer)`）。权重的做法是**在图层内部用 `DstIn` 把权重烘进 alpha**，与 ramp 用的是同一个手法。我先写过 `saveLayer` + 复用 `Paint` 的版本（也崩，但崩的原因是上面那个环，不是 Paint），改成 DstIn 后与文件里既有做法一致。
3. **收敛尾巴要按系数算**：`ceil(ln 0.02 / ln 平滑)`，夹在 4–48 帧。固定 6 帧在 90% 下只走到 53%，会留下永久残留（快甩之后尤其明显）。
4. **Gradle 会"静默失败"**：`BUILD FAILED in 577ms` 而没有任何 `e:` 诊断，重跑 2 秒就成功——那是守护进程抖动，不是编译错误。我因此装到了旧 APK、又看了一次同样的崩溃，一度以为修法无效。**看到 <1 秒的失败先重跑一次再下结论。**

**验证：**

- **默认 0% 与改动前逐像素一致**：`shot-diff` 整帧（除状态栏）**max diff 0**，两条栏的带子也是 0。这是这次重构最重要的保证——关掉就是原来的行为。
- **90% 下不再崩溃**：滚完 12 次 fling 后进程健在；静止后连续 6 秒**逐像素 0 差异**（累加器收敛、不漂移）。
- 0% 与 90% 在"同一个"列表停位的差异（整帧 mean 1.3、栏带 mean 5.2）是两次 fling **停位差了几像素**——`tools/frames/smooth-compare.png` 里能直接看到内容整体错开；不是故障。
- **release 冒烟：平滑 60% + 滚动 + 两次主题水滴 → 无 `SIGSEGV`、无 `FATAL EXCEPTION`。**

**没做 / 没验的：** FAB 的玻璃没走平滑（它自己一片取样层、内容基本静止，用户也没报它闪）；平滑只低通"取样图像"，所以**只对滚动这类连续运动有效**，切换文件夹/筛选这种瞬时内容变化仍是一次到位（本来也不闪）。

**数字（0.7.5）**：JVM 单测 **60 全绿**；lint **0 错误 / 9 警告**；release **2.04 MB**；`versionCode 24 → 25`。产物 `TimeTrace-0.7.5-smoothing.apk`。

**留给用户的动作**：装 0.7.5，在备忘录页**慢速拖动**，一边拖「取样平滑」，找到"不闪但雾不发黏"的系数回报。预期闪烁幅度大致随系数下降；系数很大时雾会明显黏手（这就是它的代价）。如果平滑压不住，下一级才是**自研模糊**（两三级降采样做箱式预平均 + 小 sigma，绕开 Skia 大 sigma 的分块路径）——那个动静大得多。

### 39.11 v0.7.6：撤掉「取样平滑」，并落用户自己的默认值

**用户回报的三件事，决定了这一轮：**

1. **他实际在用的参数和出厂默认差一个数量级**：顶栏 **8 / 15 / 30% / 20%**（0.7.6 起他要求默认成 **3 / 15 / 30% / 25%**），而出厂是 10 / 80 / 85% / 10%。他的是"**轻模糊 + 薄遮罩**"（70% 的模糊样本直接可见），出厂是"重模糊 + 厚遮罩"（只有 15% 可见）。同一份抖动在他的配置下被放大约 2.3 倍。**我整轮的测量与复现都建立在出厂值上，也就是建立在一个他根本不在用的配置上**——这是本轮最该记下来的教训。用他的值重量了一遍（`band-jitter` 中位数 0.15），本地仍然量不到。
2. **「取样平滑」在他设备上闪退**：把滑杆拖到非 0，**返回备忘录界面就崩**。
3. **他拿不到 trace**（没有 adb），并要求"按最安全的方案改"。

**为什么是撤掉，而不是再改一版。** 我在本地用四种方式都没能复现崩溃：默认值、他的值、像手指那样**拖动**滑杆、90% 平滑下滚满 12 次 fling（debug 与 release 都试）。在**既看不到现象、也看不到崩溃**的前提下再盲改一版，等于把风险转嫁给他。所以整段回退：`git checkout 4ea5359 -- <9 个文件>`，只保留工具与文档。（0.7.5 的实现留在 `f48689b` 里，将来要捡回来可以 `git show`。）

**回退同时落了新的顶栏默认值** `3 / 15 / 0.30 / 0.25`。两张默认值表必须一起改：`BarTuning`（core-data，持久化那份、也是**恢复默认值**写回的那份）与 `VisualTuningState.DEFAULTS`（core-ui，主题回落的那份）。注释里写明了**底栏仍是旧的一组**：底栏几何不同（内容从下沿爬入、渐变带本身就是入口区），它的数不能照抄顶栏。

**四条教训（写给下一次）：**

1. **先在用户实际使用的滑杆值下复现，再动手改代码。** 出厂默认与他在用的值相差一个数量级（遮罩 85% vs 30%），我整轮的测量都建立在一个他不用的配置上。
2. **拿不到 trace 的崩溃，不要盲改第二版。** 图形栈尤其如此：这类崩溃只在特定 GPU/驱动上出现，本地"我这边好着呢"完全不构成证据。宁可回退并把现象记清楚。
3. **还有一个没试过的复现思路**：换模拟器的 GPU 后端（`-gpu angle_indirect` / `swiftshader_indirect` / `guest`）。如果现象来自驱动路径，换一条软件渲染路径有可能把它逼出来。注意 `-gpu swiftshader_indirect` 在 0.6.x 时把模拟器本身弄崩过（见 27 节附近），要留神。
4. **一个没被排除的、更根本的解释**：他的配置是"薄遮罩 + 轻模糊"，也就是**70% 的实时模糊样本直接可见**。在这种透明度下，**汉字被部分溶解后随滚动产生的相位变化**本身就可能被看成"方块闪烁"——方块正是汉字字形，这也解释了他说的"方块状"。若真如此，这就不完全是"模糊实现有 bug"，而是"把实时模糊露出这么多"的固有代价；对应的解是**参数与设计取舍**（更重的模糊或更厚的遮罩），而不是继续在实现里找 bug。**下次要不要往这个方向想，取决于他愿不愿意接受"轻模糊 + 薄遮罩 + 一点固有噪动"这个组合。**

**下一步（等用户决定）**：A 收下现状（闪烁在他的配置下是已知瑕疵）；B 我做自研模糊（绕开 Skia 大 sigma 路径，顺带更省电，但同样无法在我这边验证，需要他再试一次）；C 我再花一轮尝试**本地复现**（换 GPU 后端 + 用他的值做更细的测量），有了复现再动手。

**数字（0.7.6）**：JVM 单测 60 全绿；lint 0 错误 / 9 警告；`versionCode 25 → 26`；release **2.02 MB**（回到 0.7.4 的体积）。**回退后的验据**：与回退前的抓帧**逐像素一致**（整帧除状态栏 max diff **0**，两条栏的带子也是 0），与 0.7.4 的观感完全等同。release 重新构建过，但**没有再装 release 冒烟** —— 这一版是把 0.7.5 的代码整体回退到已经冒烟过的 0.7.4，只多了默认值，风险为零。

**加一条重要的观察（用他最终那组值抓的静帧）**：`tools/frames/newdefaults-zoom.png`（顶栏 y300–620）里，栏后的卡片正文**几乎还是清楚的**——3dp 的浅模糊本来就只糊掉一点点，遮罩又只有 30%。**这削弱了我原来的"大 sigma 降采样"假设**：3dp ≈ 8px sigma，根本走不到 Skia 那条大 sigma 路径，所以他在浅模糊端看到的"方块"不太可能来自模糊内部的分块。更可能的解释回到 39.11 第 4 条：**他用的是"几乎不模糊的实时副本 + 薄遮罩"，也就是把一份随内容走动的近清晰副本直接摊在 70% 的可见度上** —— 那种配置下的任何逐帧不稳都会被放大到肉眼可见，而它是否算"瑕疵"是**观感取舍**问题。

### 39.12 复现尝试（方案 C）：两个假设被实验否掉，剩下一个可判别的空间实验

> 用户选了 C：先想办法在本地复现，再动手。这一节是三次实验的结果，**都是负结果**——但每次否掉一个假设，而且留下了一个**他 10 秒就能做、且能把问题一分为二**的判别实验。

**实验 1：是不是"依赖滚动历史"（脏块 / 缓存 / 陈旧 tile）？** 这正是"慢速可见、快速不可见"和"方块"最像的一类机制。做法不需要在运动中采样：**同一个确定性停位（列表底部被 clamp），用两种完全不同的历史到达，然后比较两张静止帧**——如果渲染是"位置的纯函数"，两张必须逐像素相同；如果状态会残留，就会不同。
- A 历史：12 次 100ms 快甩到底。B 历史：12 次快甩到顶，再 10 次 **2 秒**的缓慢上拖到底。
- 结果：**逐像素相同**（中段锐利区、顶栏带、底栏带，max diff 全 0；文件大小只差状态栏时钟的几十字节）。A 历史跑两遍也是 0。
- **结论：渲染是位置的纯函数，没有历史残留。** 顺带说明：这个"同停位不同历史"的对照是个**便宜的静止帧判据**，以后怀疑任何"状态残留/脏块"类伪影都可以先跑它。
- ⚠️ 过程中踩了两个坑，都是老坑：慢拖**方向反了**（手指向下 = 往回滚）、以及**起点落在顶栏 chip 行里**（手势被 chip 行拿走）。更普遍的一条：**先验停位一致再比内容**——我第一版没验，比较出来 30% 的差异全是"两个位置"造成的假象。

**实验 2：是不是模拟器的渲染后端不对？** 量到模拟器上 app 是 `Pipeline=Skia (OpenGL)`（`debug.hwui.renderer=skiagl`），而真机大概率是 **Vulkan**。于是 `adb shell setprop debug.hwui.renderer skiavk` + 重启 app，确认 `Pipeline=Skia (Vulkan)` 成立后重测慢速拖动：
- Vulkan：bar/ref 中位数 **0.16**；GL：**0.15**。**没有区别**，两边都稳定。
- 事后把 prop 复位成 `skiagl`（保持与本文件其它记录一致）。**注意**：`debug.hwui.renderer` 是进程启动时读的，改完必须 `am force-stop` 再启动才生效；`dumpsys gfxinfo <pkg> | findstr Pipeline` 是确认它生效的唯一办法。

**实验 3（顺带重测）：用他那组值在两种后端下都量不到额外抖动**（见上）。加上 39.4/39.11 的两次测量，一共四种配置、两种渲染后端、两种采样判据（同停位不同历史 / 慢速滚动比值），**模拟器一律稳定**。

**所以 C 的结论是**：本地复现不了。剩下的解释空间只剩两块——(a) **他那台设备的 GPU/驱动**（我这边无论 GL 还是 Vulkan 都走桌面 GPU 的翻译层，不是 Adreno/Mali 的驱动）；(b) **设计本身的空间属性**，而不是逐帧不稳。

**(b) 是可以在他设备上 10 秒判别的，也是我建议他做的实验**：栏内那个"从清晰化开到模糊"的**渐变带**在几何上是一条高度 = 渐变带宽度 × 栏高 的带子，而且**在带内面板是半透明的**（`drawRamped` 用 `DstIn` 把遮罩做进了 alpha，所以带内是"模糊样本 + 底下实时清晰内容"的混合）。判别方法：

1. 把**渐变带宽度**从 25% 改成 **5%**、再改成 **90%**，看**闪烁那条带子的高度是不是跟着变**（5% 时应该缩成一条很窄的边，90% 时应该几乎覆盖整栏）。
2. 同时把**遮罩透明度**从 30% 拉到 90%，看闪烁是不是只是变淡（幅度问题）还是分布/形状也变了。

- 若**高度跟着渐变带变** → 问题在渐变带那条半透明区（**这是设计属性，不是逐帧不稳**），我可以在本地用**静止帧 + 遮罩几何**验证着改（把带内做成不透明、或改渐变形状），**不需要他的设备**。
- 若**高度不跟着变、整栏均匀闪** → 才回到模糊/取样那条路，那就只剩"盲做自研模糊"（方案 D）或接受现状（方案 A）。

**这一步很关键**：它把"我永远看不见"的问题，换成"他看一眼就能告诉我带子多高"，从而把我能验证的工作和他能看见的现象对上。

### 39.13 v0.7.7：把采样收进"渐变带"，栏的其余部分是纯色（**用户出的方案**）

**用户的提议（原话大意）**：把重端模糊那一块区域弄成纯色，这样"渐变带"就是整个**备忘录列表能在顶栏背景露出的高度**；并且可以设置渐变带**起始**的模糊值，中间按它渐变。

**实现（`FrostedFill` 重写）**：

- **采样只活在一条带子里**：带高 = 渐变带宽度 × 栏高，贴着内容进入的那条边（顶栏是下沿、底栏是上沿）。
- **带内**：浅模糊（"模糊半径"= 起始值）铺满整条带，重端模糊按 `RAMP_CURVE` 渐入，然后**整条带**用新的 `DISSOLVE_CURVE`（0.22→0.78、0.5→0.42、0.78→0.13、1→0）淡出到 0。
- **带外：完全不取样**，只有那层纯色 + 高光 + 发丝线。`chromeFill` 从**渐变**改成**单色**（`surface` @ 遮罩透明度）——原来的渐变是为了让"样本铺满整栏"看着像化开，现在这件事由带子自己做、而且做得对（淡出的是样本本身）。
- 于是**「遮罩透明度」的含义变成"栏底色有多实"**：100% = 完全实心的栏；30%（他现在的值）= 透过它看见实时、**清晰**的列表。这两个极端正是他想在之间挑的样子，一个滑杆就够。
- 顺带省一次绘制：重模糊的 pass 现在只有带子那么高，不再是一个满栏 pass。

**一个我自己踩的坑（值得单独记下来）**：`Modifier.fillMaxHeight(fraction)` 是相对**传入约束**解析的，不是相对父容器。栏处在满屏父容器里，于是"25%"变成了**整屏的 25%（600px）**，把栏本身也撑成 600px，**底栏被顶到屏幕中间**。修法：`Column(Modifier.matchParentSize())` + `weight(fraction)` —— 权重相对**父容器**解析，而 `matchParentSize` 不会反过来影响父容器的尺寸。这是抓帧时"底栏出现在屏幕中部"暴露的；如果只量参数不看版式就会漏掉。

**验证（全部是本地静帧，这正是这个提议的最大好处）**：

| 验的是什么 | 结果 |
|---|---|
| 版式恢复 | `uiautomator` 读到 待办/专注/统计 在 y 2251–2297（屏幕底部）✔ |
| 带子真的控制取样范围 | 同一批行（490–530）在渐变带 **5%**（带外）与 **90%**（带内深处）下，边缘能量 **0.82 → 0.51**（带内被糊掉）；视觉对比 `tools/frames/ramp-cmp.png`：5% 只有最下沿一条在化开、其余是清晰的实时内容，90% 模糊铺上一大片 ✔ |
| 平板区确实没有模糊 | y 260–390 的边缘能量 **4.26 / 5.06**，而下方锐利列表是 8.01 / 8.63——约一半，正好是"透过 30% 底色看清晰内容"（着色压低对比度）✔ |

**这套改法对闪烁的意义**：模糊**只存在于带内**，而带内它本来就处于淡出过程中；平板区**一点模糊都没有**，那里**在物理上不可能闪**。就算他那台设备上模糊仍然不稳，也只可能出现在一条淡出的窄带里、且幅度被遮罩压低。

**数字**：JVM 单测 **60 全绿**；lint **0 错误 / 9 警告**；`versionCode 26 → 27`；release **2.02 MB**。产物 `TimeTrace-0.7.7-band.apk`。

**留给用户的动作**：装 0.7.7 → 备忘录页**慢速拖动** → 调 **渐变带宽度**（5% → 100%）与 **遮罩透明度**（30% → 100%）。两个极端分别是"透明栏 + 一条化开的边"和"实心栏 + 一条化开的边"；顺便看闪烁是不是只剩那条带里、且淡到能接受了。

### 39.14 v0.7.8：「冻结取样」开关 —— 在写自研模糊之前先把问题问清

**为什么先做这个**：写一套自研模糊的代码难度只是中等（约 150–250 行，用普通绘制做降采样金字塔 + 若干次双线性偏移绘制，完全绕开 `RenderEffect` 图像滤镜；而且天然无环，比 39.10 那两次踩坑安全得多）。**难的是我验证不了它有没有用**：模拟器复现不出闪烁（39.12 两个假设都被否掉），所以我会交出一个"更干净、更便宜、但可能照样闪"的版本。而这个 10 行的开关能先把"值不值得写"问清楚。

**做了什么**：

- 开发者模式 →「模糊取样」→「**冻结取样**」：打开后 `backdropSource` 不再重录（**首帧仍录一次**，否则是空层 = 一整条纯色的栏，看着像坏了）。
- 打开时**渐变带同时变成完全不透明**（跳过淡出遮罩）。否则带内是"冻结样本 + 底层实时内容"的混合（那正是渐变带的设计），根本看不出名堂；不透明之后带内就是**一张静止图**，"里面还在动"只可能是合成层干的。
- 这是**诊断，不是外观**：打开后带里的内容是**过期的**（会看到旧样本与实时内容的重影），这是预期的。

**判据怎么读**（三处一起看，慢速拖动）：

| 看哪儿 | 那是什么 | 读数含义 |
|---|---|---|
| 栏上部**平板区** | **实时**列表透过底色，**没有模糊** | 这里也闪 → 跟模糊无关（这是对照组，0.7.7 的附带好处） |
| **渐变带** | **冻结**的模糊样本，一张静止图 | 这里还闪 → 不是"每帧重算样本"，是更底层的合成 |
| 关掉开关再比 | 实时样本 | 闪烁的"性格"有没有变化 |

- 带内静止却仍闪 → **自研模糊（同样要经过合成）多半救不了** → 省下这一轮，改选"接受"或别的手段。
- 带内不闪、只有实时那部分闪 → 问题在"重算"，**自研模糊有戏**。
- 带内闪、实时那部分不闪 → 强烈指向模糊/取样本身。

**本地验证（全部静帧）**：

- 冻结开、**同停位**对比开/关：**列表与平板区逐像素相同（0.000）**，**只有渐变带不同** → 冻结只作用于样本区 ✔。
- 冻结开、滚动两下：**渐变带 1.34 平均差 / 1.17% 像素（一张静止图 ✔）**，而平板区 19.6、栏外列表 17.4 照旧在动 ✔。
- 视觉（`tools/frames/freeze-ab.png`）：冻结时带里出现**旧样本与实时内容的重影**，一眼能看出样本确实冻住了。

**过程中两个坑**：

1. `BarTuning.toThemeTuning()` 是**逐字段映射**，我漏了 `freezeSample` → 开关在 UI 上显示 `true`，渲染侧**永远收到 `false`**，看起来就是"冻结不生效"。**UI 读一个源、渲染读另一个源**这类漏洞很隐蔽，凡是加字段都要回头看这张映射表。
2. **两次量错区域**：一次点完开关直接 swipe，其实还停在设置页（量的是设置页在滚动）；一次把渐变带的下边界当成栏下沿——**顶栏实际到 y≈480 就结束了**，我量的 420–559 有一半是栏外的实时列表。教训：**先确认页面，再确认几何，最后才信数字。**

**数字**：`versionCode 27 → 28`，release 2.02 MB。产物 `TimeTrace-0.7.8-freeze.apk`。

### 39.15 v0.7.9：毛玻璃外观退回 0.7.5/0.7.6 那版（**用户要求**）

**用户原话**：把模糊效果还原到 0.75 版本。

**怎么理解的**：0.7.5 与 0.7.6 的**外观完全一样**（0.7.6 只是撤掉了 0.7.5 那个会在他设备上崩的「取样平滑」，并改了顶栏默认值），所以"还原到 0.7.5 的模糊效果"= **撤销 0.7.7 的渐变带改版**，把"整栏铺满模糊样本 + 渐变遮罩"那套拿回来。**那个会崩的滑块没有恢复**（它本来也没改变外观）。

**做法**：`git checkout 3ff98d5 -- ` 直接取回那 5 个文件（`Backdrop.kt` / `Theme.kt` / `VisualTuning.kt` / `AppSettings.kt` / `SettingsScreen.kt`），也就是**逐字节恢复**当时那份渲染代码与滑杆文案，然后把 0.7.8 那点**附加**的东西重新贴回去：

- `BarTuning.freezeSample` / `VisualTuningState.freezeSample` /「模糊取样」开关（这三处被 checkout 一起抹掉了，必须重贴）；
- `backdropSource(frozen)` 与 `FrostedFill(frozen)`：在旧结构里"冻结"的语义变成**去掉遮罩**——旧版的浅模糊 pass 也被 ramp 遮罩着（所以入口那条是半透明、能看到实时内容），`frozen` 时直接不遮 → **整条栏变成一张静止图**，比 0.7.7/0.7.8 那版判据还干净。
- **底栏默认值跟着回到 10 / 80 / 85% / 40%**：0.7.7 把它们改成 3/15 是**因为渐变带太矮放不下 80dp 模糊**，那个理由随改版一起消失了，所以默认值也一起回去（否则底栏会莫名其妙和 0.7.6 不一样）。
- 顶栏默认仍是用户自己那组 **3 / 15 / 30% / 25%**（他在 0.7.5 时用的就是这个量级）。

**本地验证（静帧）**：装上 0.7.9、打开「冻结取样」、滚动两下：

| 区域 | 0.7.7（渐变带版） | 0.7.9（本版） |
|---|---|---|
| 栏上部 100–340 | **19.6**（实时内容透过底色 → 在动） | **0.000 逐像素相同**（整栏都是样本 ✔） |
| 栏下部 360–478 | 1.34 | 1.46（静止 ✔） |
| 栏外列表 500–700 | 17.4（在动 ✔） | 17.5（在动 ✔） |

**上栏区从"在动"变成"一动不动"，就是"整条栏又铺满模糊样本"的证据** ✔（顺带说明冻结开关在新结构下覆盖整条栏，判据更强了）。视觉上（`tools/frames/rv-cmp.png`）：栏是一整块均匀毛玻璃，栏下内容清晰且在滚 ✔ —— 与 0.7.6 一致。

**保留「冻结取样」的理由**：它是诊断、默认关闭、只在打开时生效；而且它是回答"自研模糊值不值得写"的唯一手段（39.14）。若用户想要一次**纯净**的退回，把「模糊取样」那一节与 `freezeSample` 三个字段删掉即可。

**数字**：`versionCode 28 → 29`。产物 `TimeTrace-0.7.9-v075blur.apk`。

---

## 40. 本次会话小结（2026-10-10，v0.7.3 → v0.7.9）

> 一页索引，细节在 39 节。只回答三件事：**这一轮做了什么、值钱的经验是什么、下次从哪儿开始**。

### 40.1 九个提交，两条主线

| 提交 | 版本 | 内容 | 详节 |
|---|---|---|---|
| `c2a22ef` | — | 上一轮的一页索引与数字（不动代码） | 38 |
| `9bfae6e` | **0.7.4** | 主题切换改成"擦掉旧界面快照"（真界面被揭示）；圆心 = 被点的 chip 中心 | 39.2 |
| `4ea5359` | 0.7.4+ | 系统切主题也走同一条路 + 修好浅色下"白底白图标"的状态栏 | 39.6 |
| `f48689b` | 0.7.5 | 「取样平滑」滑杆：取样先做时间指数低通再模糊 | ⚠️ 39.10 **已回退**（他设备上闪退） |
| `3ff98d5` | **0.7.6** | 撤掉滑杆；顶栏默认值 = 用户自己那组 **3 / 15 / 30% / 25%** | 39.11 |
| `231aa47` | — | 记下两个被实验否掉的复现假设（不动代码） | 39.12 |
| `49fc093` | 0.7.7 | 采样收进"渐变带"、栏的其余部分是纯色（**用户出的方案**） | ⚠️ 39.13 **已按要求回退** |
| `894f6ba` | 0.7.8 | 开发者页新增「冻结取样」开关（诊断：闪来自重算还是来自合成） | 39.14 |
| `cb2e67c` | **0.7.9** | **毛玻璃外观退回 0.7.5/0.7.6 那版**（整栏铺满样本 + 渐变遮罩） | 39.15（**最新**） |

- **主线一：把"主题切换"做成真的**（0.7.4）。之前是"放一个纯色水滴、最后再把换好颜色的界面摆出来"——现在改成**擦掉旧界面的快照**，露出底下已经换好色的真界面；圆心是被点的那个 chip（系统自动切换用屏幕中心）；系统切主题也走这条路。**这条线结了。**
- **主线二：毛玻璃闪烁**（0.7.5 → 0.7.9）。**没结案**：先是时间平滑（崩了，撤）、再是渐变带（用户提出、又要求退回）、再是冻结取样（判据）。**现在的外观 = 0.7.5/0.7.6 那版**，闪烁本身仍悬在"等用户给判据结论"上。

### 40.2 数字

| | 会话前 | 现在 |
|---|---|---|
| 版本 | 0.7.3（code 23） | **0.7.9（code 29）** |
| Kotlin 主源码 | 85 文件 / 约 1.35 万行 | **86 文件 / 13 807 行**（含空行；1 节的 12 741 是更早的口径，只是数法不同） |
| JVM 单测 | 55 | **60**（新增 `ThemePeelTest` 5 条） |
| 设备端测试 | 10 | **10**（未新增，仍是欠账） |
| Lint | 9 警告 / 0 错误 | **9 警告 / 0 错误**（全程无新增） |
| Release APK | 2.02 MB | **2.04 MB**（2 136 571 B） |

### 40.3 这一轮真正值钱的五条（写给下次，别再踩）

1. **渲染图层不能给自己取样；两个图层互相绘制 = 成环** → RenderThread `SIGSEGV (SEGV_ACCERR)`，栈指针不在 rw map 里，Java 日志**一片空白**（只能 grep `SIGSEGV`，`prepareTreeImpl ↔ prepareListAndChildren` 刷满 512 帧）。0.7.5 就死在这里，**功能整块撤掉**。另外 `GraphicsLayer` 只有 `drawLayer(DrawScope, GraphicsLayer)`，**没有带 alpha 的重载** —— 要在层里做权重，只能用 `DstIn` 烘进去。
2. **主题擦除（`ThemePeel.kt`）的做法**：一个覆盖层用 `DstOut` + 径向渐变（自己一层 Offscreen），`peelReach(size, origin)` 算半径；快照靠 `SnapshotState` / `capture(maxFrames=4)`（轮询 `recorded`）。**不要**为了动画去藏一棵树、摆另一棵。
3. **`Modifier.fillMaxHeight(fraction)` 是按"进来的约束"算的**，在全屏父节点里就变成屏高 —— 0.7.7 因此把**底栏顶到了屏幕中间**。要按父节点算，用 `Column(Modifier.matchParentSize()) { Modifier.weight(fraction) }`（`matchParentSize` 不反过来影响父节点尺寸，`weight` 才按父节点算）。
4. **`BarTuning.toThemeTuning()` 是逐字段映射**：漏一个字段 = "UI 上显示 `true`、渲染侧永远收到 `false`"，看起来就像"开关不生效"。`freezeSample` 就这么栽的。**加字段必回头看一眼这张表。**
5. **先确认页面，再确认几何，最后才信数字。** 这一轮两次量错区域：一次点完开关直接 swipe（其实还停在设置页），一次把顶栏下沿当成 y559（**顶栏实际到 y≈480 就结束**，我量的一半是栏外实时列表）。

### 40.4 毛玻璃闪烁：证据状态与判据

- **已经否掉的**：① 参数（滑杆试遍）；② 时间历史（同位置、不同滚动历史的静帧**逐像素相同**，max diff 0）；③ GL 与 Vulkan（`debug.hwui.renderer` 切过，`Pipeline` 不变，bar/ref 0.16 vs 0.15）；④ 模拟器复现（`band-jitter` 中位数 0.12～0.15，稳定）。
- **还摆在桌上的**：**他设备的 GPU/驱动 或 合成路径**。观察到的形态：方块、**随 sigma 缩放**、只有慢速滚动才见。
- 因此**基于 `RenderEffect` 的"重写"没有意义**（换汤不换药）。真要写，就写**纯绘制的手工模糊**（降采样金字塔 + 小 sigma，不碰 `RenderEffect`，天然无环，约 150～250 行）。
- **判据（唯一的实验）**：开发者页打开「**冻结取样**」→ 慢速滑。
  - **还闪** ⇒ 问题在重算/取样一侧 ⇒ 值得写手工模糊；
  - **不闪、只有实时内容在动** ⇒ 问题在合成一侧 ⇒ **别写**。
  - 我的估计：值得写的概率 **40～60%**。

### 40.5 下次从哪儿开始（按优先级）

1. **等「冻结取样」的诊断结论**（40.4 / 39.14）—— 它决定"自研模糊"要不要开工，是现在唯一有价值的下一步。
2. **问用户 0.7.9 要不要"纯净退回"**：这次是逐字节取回 0.7.6 的文件、再把 0.7.8 的附加件贴回去，所以「模糊取样」那一节和 `freezeSample` 三个字段**还在**（默认关闭，纯诊断）。要纯退就删这三处 + 那一节。
3. 两个悬着的老拍板项：**转场加模糊**（方案与代价见 **36.7**）、**专注完成那 400 ms 的呼吸**是否保留（**37.6 第 2 条**）。
4. 排队的：自定义主题色、按设备分级挑默认档（21 节）、贴纸（12 节设计稿）、桌面小组件。

### 40.6 环境（会话结束时已核实，可直接接着用）

- 模拟器 `emulator-5554` / AVD `timetrace36` 正在运行（headless `-gpu host`，1080×2400 / 420dpi / API 36），**前台是 `com.timetrace.app/MainActivity`**。
- 装的 debug 包 = **0.7.9（code 29）**；种子数据 **30 备忘录 / 14 待办 / 4 文件夹**；通知权限已 grant。
- 设置现状：开发者模式**开**、毛玻璃 + 跟随系统、顶栏 **3 / 15 / 30% / 25%**、底栏 **10 / 80 / 85% / 40%**、**「冻结取样」关**；`animator_duration_scale = 1`、`night mode = no`、`debug.hwui.renderer = skiagl`（试过 Vulkan 后已复位）。
- **跑 `:app:connectedDebugAndroidTest` 会卸载 app** → 之后要重装 debug 包并重灌 `tools/seed-topbar-try.sql`。
- **产物（工作区根目录，2026-10-10 清理后只剩两个）**：`TimeTrace-0.7.6-stable.apk`（外观基准）与 **`TimeTrace-0.7.9-v075blur.apk`（当前版本）**。其余历史 APK（0.6.8 ~ 0.7.5、0.7.7、0.7.8）在清理中删掉了 —— 各节里"产物 `TimeTrace-0.7.x-*.apk`"是**当时的记录**，文件已不在，需要时用对应提交重建即可（`git checkout <sha>` + `gradlew :app:assembleRelease`）。
- 同一次清理还删掉了 8 个模块的 `build/` 与仓库 `.gradle/`（共 314 MB，纯生成物）；**`tools/captures/`（90 MB 截图）与 `tools/logs/`（294 MB 一次性日志）保留**，文档里引用的静帧还在。
- **0.7.7 / 0.7.8 的实现仍在历史里**（`49fc093` / `894f6ba`），要走回渐变带那条路随时可取。

---

## 41. v0.8.0（2026-11-27）：计时结束不响的根因 + 一条不经过大高斯的模糊路径

> 用户两条反馈：①「Kotlin 不是有原生高斯模糊吗，换成它」；②「小米上开计时，到点没有任何通知」。第二条是真 bug，第一条的答案是"现在用的就是它"。

### 41.1 计时结束不通知：不是小米的锅，是渠道重要度

**根因（与机型无关）**：结束提醒和常驻倒计时**共用** `focus_timer` 渠道。那个渠道必须是 `IMPORTANCE_LOW`（每秒刷新文案，响了就是节拍器），于是「到点了」这条通知**继承了它的静音**。全 app 也没有一行声音或振动代码（`FocusScreen` 那点 `CELEBRATE` 只是界面脉冲）。MIUI 再加一层：低重要度会被折进「不重要通知」分组。

**用户的实测把范围锁死了**：1 分钟一轮、放后台、常驻通知时间正常走 → **前台服务没被小米杀** → 剩下的就只有渠道。这条判据很值钱，省掉了一整轮"去查省电策略"的瞎猜。

**修法**：
- 新渠道 `focus_alert`，创建时就是 `IMPORTANCE_HIGH`，显式给默认铃声 + `enableVibration(true)`；
- 结束通知改用该渠道，加 `CATEGORY_ALARM`（OEM 按它排序/去折叠）、`VISIBILITY_PUBLIC`（锁屏可见），点开回 app；
- **必须换渠道 id，不能改老的**：渠道重要度建好之后系统不允许改，改常量等于这台已装机器永远拿到 LOW。
- 常驻通知保持 `focus_timer` + `setSilent(true)`，两件事彻底分开。

**验证（模拟器，1 分钟真实倒计时）**：`dumpsys notification --noredact` 里

```
id=4202 channel=focus_alert  importance=4 category=alarm vis=PUBLIC
id=4201 channel=focus_timer  importance=2 … flags=…|SILENT
```

### 41.2 设置 · 专注：新增「通知」一节

- 读三个状态并在 `ON_RESUME` 刷新（用户可能刚从系统设置回来）：运行时权限（13+）、每应用总开关、`focus_alert` 被调静音。文案分别是「系统通知是关着的 —— 计时结束时不会响…」/「被调成了静音」/「正常」。
- 点整行跳到系统通知设置（实测落到 `com.android.settings/.Settings$AppNotificationSettingsActivity`）。
- 小米 / Redmi / POCO 额外显示一段：省电策略改「无限制」+ 允许「自启动」。**模拟器不是小米，那段不显示**，不是漏了。

### 41.3 「换成原生高斯」= 原地踏步

`Backdrop.kt` 里真正的高斯只有两行 `.blur(...)`，而 `Modifier.blur` 的实现就是 `RenderEffect.createBlurEffect`（API 31+）。**所以"切换成原生高斯"没有可切换的东西，它已经是原生高斯了。**

复杂的不是模糊，是**取样**：Compose 没有 backdrop blur，`Modifier.blur` 只能糊自己节点里的内容。要「糊背后的列表」必须把内容录进 `GraphicsLayer` 再回画——那 400 行全是这件事。

真正不同、值得一试的路只有三条：手写降采样（本轮做了）/ `RuntimeShader` AGSL（33+，不推荐先做）/ Haze 一类库（内部还是同一个 RenderEffect）。做成开发者开关：**设置 · 开发者模式 · 模糊实现 · 用降采样代替系统高斯**。

### 41.4 降采样踩的两个坑（都不便宜）

1. **两个层来回 ping-pong = RenderNode 成环**。`p1←sample`、`p2←p1`、再 `p1←p2` 时，p2 的 display list 里还引用着 p1，于是 `prepareTreeImpl ↔ prepareListAndChildren` 递归 512 帧，RenderThread `SIGSEGV (SEGV_ACCERR)`，Java 日志一片空白。**这是 40.3 第 1 条的第二次复发**，连撞两次（第一次还让我误以为是模拟器）。修法：**每趟一个自己的层，目标严格递增**，就不会成环。
2. **纯绘制降采样在 display list 上根本不会糊**。RenderNode 存的是 display list：把它按 2× 矩阵画出来，HWUI 会**用新矩阵重新回放**它（文字、矢量在新尺寸下重新光栅化），结果是**清晰**而不是放大后的糊。实测截图（`tools/captures/crop-v080-06`）：纯降采样版栏后文字几乎全清晰，而同半径的系统高斯版是一片糊。**所以"不碰 RenderEffect 也能糊"这个设想在 Android 上是错的。**
3. 结论：每层必须真的光栅化到自己那个尺寸，平台给的唯一把手就是 RenderEffect。最终实现 = 逐级 halving + 每层 1px 的 `BlurEffect` 强制光栅化（`Backdrop.kt` 的 `forceRaster()`）；模糊主要来自降采样与放大，那 1px 只是"逼它落成位图"。观感与系统那版接近：底栏区域 mean 228.3 vs 228.6、spread 178 vs 177。

### 41.5 环境：`boot-emulator.ps1` 的 swiftshader 会在模糊路径上整机崩

- 两次 `-1073741819`(0xC0000005)，都发生在**毛玻璃渲染生效的瞬间**，而当时 `downsampleBlur` 还是默认关（走的就是 0.7.9 原来的系统高斯）→ 与本次改动无关。
- 换 `-gpu host` 后稳定复现全部验证。`tools/boot-emulator.ps1` 里写死的是 `-gpu swiftshader_indirect`，与 40.6 记录的 `-gpu host` 不一致。**做模糊/暖通的验证请用 host。**
- 另外：模拟器硬崩会带走 AVD 的用户数据，app 需要重装、种子数据要重灌。

### 41.6 版本与产物

- `versionCode 29 → 30`，`versionName 0.7.9 → 0.8.0`。
- 产物：`TimeTrace-0.8.0-notify-blurab.apk`（release，已签名）。
- 回归：`:core-data:testDebugUnitTest` 绿；lint 未跑（本轮只动了一个渠道、一节设置、一个开发者开关，无 manifest 改动）。

### 41.7 下次（等用户真机结论）

1. 装 0.8.0 到小米：先确认**到点会响、会弹横幅**；再进开发者页把「用降采样代替系统高斯」来回切，慢速滑，看哪条闪。
2. **若降采样那条也闪** → 合成层的嫌疑坐实，别再往"模糊实现"里找（这与 40.4 的判据是同一个结论）。
3. 「冻结取样」那条判据仍然有效，两条一起用：冻结 → 只剩合成；切降采样 → 换掉高斯。
4. 若降采样那条观感可接受且不闪，再讨论要不要把它从"实验"升成默认（那要接参数映射、把 1px 常量化、并重做 39.4 的试参手册）。

---

## 42. v0.8.1（2026-11-27）：闪烁结案，删掉「冻结取样」

> 用户一条回报把 §41 那个悬了五轮的案子结了：**打开「用降采样代替系统高斯」后，闪没了。**

### 42.1 结案：闪在平台高斯，不在合成

五轮下来被逐个排除的是参数、时间历史、GL/Vulkan、模拟器复现（39.4/39.12）；40.4 把剩下的写成"他设备的 GPU/驱动 或 合成路径"，并据此设计了一个判据（冻结取样）。**用户用另一条更强的路直接给了答案**：换成不经大高斯的实现就不闪了 —— 那就不是合成层的事，是平台那条模糊本身。判据实验也就不用做了。

### 42.2 「冻结取样」删除（用户要求，且确实已无问题可问）

它问的是"闪来自每帧重算样本，还是来自更底层的合成"。既然答案已经由"换掉模糊实现"给出，这个开关只剩一个可能：读到过期结论。一并清掉 13 处触点：

- `BarTuning.freezeSample` / `VisualTuningState.freezeSample` / `KEY_FREEZE_SAMPLE`；
- `backdropSource(state, frozen)` 的 frozen 参数与 `BackdropState.recorded`；
- `FrostedFill(..., frozen)` 及其两处 `takeIf { !frozen }`（冻结时去掉遮罩的分支）；
- `freezeFrostSample()`；
- 开发者页那一节「模糊取样」。

**注意**：删字段会让老机器上 `bar_freeze_sample` 这个 key 变成孤儿 —— 无害（没人读它），且和 41 节的「渠道 id 不能复用」不是一类问题。

### 42.3 顺手补的一件事：层深从 4 提到 6

4 层时降采样的实际 sigma ≈ 16px，而默认参数要的是顶栏重端 15dp≈39px、底栏重端 80dp≈210px。也就是说用户那句"不闪"里**混着一个混淆**：可能只是糊得少。所以把 `MAX_PYRAMID_PASSES` 提到 6，`pyramidPasses()` 仍按 log2(radius) 取，让重端更接近标称值（顶栏重端 16→32px）。

**但有个几何上的硬上限**：金字塔能到的模糊量受**面板自身尺寸**限制（`room = log2(min(w,h)/4)`），底栏只有 ~210px 高，最多 5 层 ≈ 32px，永远到不了 210px。这不是 bug：210px 的 sigma 作用在 210px 高的栏上本来就是"整条栏糊成一片色块"，32px 已经能到那个观感。不过**要把这条写清楚**，免得下次又来对参数。

**所以 0.8.1 要请用户再看一眼**：①还闪不闪（若在 6 层时又闪，说明闪的强度跟模糊量相关，那是另一条结论）；②观感还是不是他要的那个。

### 42.4 版本与产物

- `versionCode 30 → 31`，`versionName 0.8.0 → 0.8.1`。
- 产物 `TimeTrace-0.8.1-frost-nofreeze.apk`。
- 删除后编译、安装、启动、截图均正常；开发者页从「模糊实现」直接到「顶栏」。

---

## 43. 计划盘点与暂缓决定（2026-11-27）

拿 `docs/时迹-开发文档.md` 的**优先级总表**当尺子逐条核对代码（不是看自述）：

| 优先级 | 结论 |
|---|---|
| P0（5 项） | **全清**：备忘录 CRUD+瀑布流、待办 CRUD+按天、自动保存、回收站、基础搜索 |
| P1（8 项） | **7/8**：缺**桌面小组件**（`feature-widget` 模块都不存在） |
| P2 | 标签·颜色·归档·重复待办·搜索筛选·毛玻璃 有；**子任务 / 拼音 / 数据安全增强** 没有；平板折叠屏是用户 19.8 明确暂缓 |
| P3 | 液态玻璃（Beta）有；模板 / 每日回顾 / 专注模式 / 导出图片 / 多语言 / 无障碍 没有 |

**用户决定（本轮）**：**P1 桌面小组件先不做**；**P2 那一组暂缓，以后再做**。两者都从"欠账"转为"暂缓"，别再当缺口去补。

### 43.1 P2 的评估结论（下次直接接手，不必重推）

- **子任务，两条路差一个量级**：
  - **A（推荐）复用 `todos` + `parentId` 自引用**：同步（`todos.json`）、JSON 备份、回收站、软删除全部继承。**但必须同时立五条规则**，否则语义会脏：子项不进日视图独立列表、不排提醒、统计"完成 X/Y"只算父项、父项删除软级联（完成不级联）、重复实例生成时子项完成状态重置。
  - **B 独立 `subtasks` 表**：更像纯清单，要新表 + DAO + 仓库 + `subtasks.json` + 备份字段，约 A 的 2~3 倍，用户看不出差别。
- **拼音搜索**：**不能换 FTS**（§5 的结论仍然有效：默认分词器把中文整段当一个 token）。只能在 LIKE 旁边加列（保存时生成首字母/全拼），或查询时在内存里转换。建议**只做首字母** + 自带窄表（几十 KB）；引 TinyPinyin 一类库约 +200~400 KB，APK 从 2.04 MB 到 ~2.4 MB。顺带补 §8.7 的**日期范围筛选**（类型筛选已由"笔记/待办分两段"隐式满足）。
- **数据安全其实是五件事**，价值差得很远：
  1. **自动本地备份保留 7 份 —— 半天，性价比最高**：`MaintenanceWorker` 已经每 12 小时跑（现在只做回收站清理 + 提醒重建 + 顺延），把导出 JSON 写进私有目录并轮转即可，不动 schema、不动同步。
  2. 同步前快照 + 同步日志 —— 半天，快照可复用上面那份。
  3. 应用锁（`androidx.biometric`，~100 KB）—— ~1 天。坑：**别每次 `onResume` 都弹**，只冷启动或超时后要求，否则和主题擦除、返回栈打架。
  4. 数据迁移助手 —— 小。
  5. **单条笔记加密 —— 建议不做**：它同时破坏这个 App 的三个卖点（同步到坚果云是密文、导出 JSON 是密文、搜不到）。真要做只能上 SQLCipher 全库，是另一个量级。
- 若子任务与拼音列同批做，**合并成一次迁移 2→3**，迁移只付一次（`MigrationTest` 已有 1→2 的模板，照抄即可）。

### 43.2 顺手记一笔技术债

`AppSettings.dailyReviewReminder`：**字段和 DataStore key 都在，全项目没有任何地方读它** —— 没 UI、没调度。这是和刚删掉的 `freezeSample` 同一类死状态。要么实现「每日回顾提醒」（通知体系 §8.5 里本来就有），要么删字段。**现在这个状态最差：看着像有，实际没有。**

### 43.3 环境：本轮结束已全部关闭

- 模拟器（`adb emu kill`）、adb server、Gradle daemon、Kotlin 编译 daemon 均已停，共释放约 5.8 GB 内存。
- **AVD 数据保留**：装着 0.8.1（code 31）+ 30 条种子备忘。下次 `tools\boot-emulator.ps1` 即可接着用。
- ⚠️ 但那个脚本写的是 `-gpu swiftshader_indirect`，**它在模糊渲染生效时会整机崩**（§41.5，两次 `-1073741819`）。**做模糊相关验证请手动用 `-gpu host`。**
- 工作区干净，HEAD = `23e435b`；产物 `TimeTrace-0.8.1-frost-nofreeze.apk` 在仓库根目录（已加进 `.gitignore`，不会再被 `git add -A` 扫进去）。

---

## 44. v0.8.2（2026-11-30）：文件夹归属修复 + 拼音搜索方案结论

> 用户报障两件：①在某个文件夹里点「+」新建备忘，新备忘不归属该文件夹；②整个备忘录系统好像没有切换所属文件夹的方法。两件其实是同一条写入链上的两个缺口，不是 UI 没做。

### 44.1 根因

编辑页本来就有「更多 → 移动到文件夹」，`NoteDao.setFolder` 也在，坏在 `NoteEditorViewModel`：

1. `Draft` 只装 `title/content/color/tags`，`persist()` 用这些字段重建**整行** `Note`（Room `@Insert(REPLACE)`），**没带 `folderId`**。于是移动到文件夹后，任何一次自动保存都会把 `folderId` 写回 `NULL` —— 表现为「移动了，过一会儿自己回去了」。
2. 新建备忘的 folder 根本没有来源：`NoteListScreen.onCreateNote: () -> Unit` 丢掉了当前筛选，路由也只有 `noteId` 一个参数。
3. 对**尚未落库**的新备忘，`setFolder` 是一条 `UPDATE ... WHERE id = ?`，命中 0 行；第一次自动保存插入时又不带 `folderId`。两条路都丢。
4. 「移动到文件夹」只藏在编辑页「更多」里 —— 路径深 + 会静默回退，看起来就像系统没有这个能力。

### 44.2 修法

- **路由**：`Routes.noteEditor(noteId, folderId)` 新增可选 `folderId`，只在**新建**时携带（已有备忘的归属从数据库读，避免路由与行数据打架）。新增 `RoutesTest` 钉住四种 URL 形状。
- **列表**：`onCreateNote` 改成 `(folderId: String?) -> Unit`，FAB 传当前选中的 chip（`全部/未分类` → null）。
- **编辑页**：新增 `initialFolderId`，新备忘的 `_folderId` 从这里起手；`Draft` 增加 `folderId`，自动保存与文件夹移动走同一条持久化路径，`persist()` 显式写回 `folderId`。`setFolder` 仍立即写库（选完立刻返回也不丢）；未落库的新备忘则由第一次非空自动保存连同正文一起写入。
- **可发现性**：编辑页日期下面常驻一行「文件夹：X / 未分类 · 点击选择文件夹」，点击即开选择器；列表长按菜单新增「移动到文件夹」。两个入口共用新的 `FolderPickerDialog`（列表 + 编辑页），文件夹多时对话框内部可滚动 —— 以前编辑页那个是裸 `Column`，文件夹一多会顶出屏幕。
- **反馈**：列表内移动成功弹「已移动到「X」」/「已移到未分类」。

### 44.3 验证

- `:app:testDebugUnitTest` 绿（含新增 `RoutesTest` 4 条）。
- 模拟器（debug，`adb root` 拉 `timetrace.db` + WAL，用 Python `sqlite3` 直接查 `notes.folderId`）：
  - 建文件夹 `Work` → 选中 → 点「+」→ 输入标题 → 返回：`notes.folderId` = Work 的 id ✔
  - 打开已有备忘 → 点文件夹行 → 选「未分类」→ 再选回 `Work` → 编辑正文触发自动保存：`folderId` 仍是 Work（旧版会在这一步被写成 NULL）✔
  - 列表长按 →「移动到文件夹」→「未分类」：`folderId` 立即变 NULL，Work 筛选下列表变空 ✔
  - 切到「全部」→ 长按 → 移回 Work：`folderId` 立即变回 Work，卡片显示 `Work` 徽章，弹「已移动到「Work」」✔
- 截图：`tools/captures/folder-01-fresh.png` … `folder-12-moved-back-to-work.png`。
- 无崩溃；logcat 只有系统/GMS 的噪声。

### 44.4 拼音搜索：方案结论（**本轮只讨论，未实现**）

约束（都是仓库里已成立的事实）：

1. 搜索是 4 个 AND 槽的 `LIKE '%词%'`（`SearchTerms.MAX_TERMS = 4`）。**FTS 解决不了拼音** —— 无论 FTS4 还是 FTS5 trigram，索引的都是汉字原文，`hyjl` 不是「会议记录」的子串。换 FTS 只能改善中文子串检索。
2. `minSdk 26`：系统 SQLite 约 3.18；FTS5 trigram 要 3.34（Android 12+ 才普遍满足）。自带 SQLite 每条 ABI 多 1~2 MB。**不值得。**
3. Release APK 现在 2.04 MB，用户在意体积；Room 2.8.5、`notes.json` 同步、JSON 备份都跟实体字段绑定。

| 方案 | 做法 | 代价 | 适合 |
|---|---|---|---|
| **A. 运行期转换 + 内存匹配（推荐）** | 内置汉字→首字母/全拼窄表；查询串是纯字母时，把候选备忘的标题/正文转成 `hyjl` / `huiyijilu` 后 `contains`；按 `(id, updatedAt)` 缓存转换结果 | 表约 7~20 KB；无迁移、无同步/备份改动、无 DB 膨胀；每次查询全表扫描（缓存后只做字符串匹配）。约 **0.5~1 天** | 本 App 规模（几十~几千条） |
| B. 落库拼音索引列 | 增 `titlePinyin/contentPinyin`（或首字母列），保存时生成，查询并进 LIKE；需要 **迁移 2→3** + 回填 + 同步/备份字段（可由原文重算，别同步） | DB +30%（首字母）~2~3 倍（全拼）；所有写路径都要维护；约 **2~3 天** | 万条以上、或搜索必须 SQL 化 |
| C. 引 TinyPinyin 一类库 | 直接用库做转换 | APK +200~400 KB；**仍然要 A 或 B 才能查**，库只是转换器 | 多音字/生僻字准确度要求高时 |

**建议**：先做 A，第一版只承诺「标题 + 正文前 400 字」的**首字母 + 全拼**匹配，纯 ASCII 查询才触发；命中不参与高亮（没有正文字符可高亮），列表仍按现有排序。表用 GB2312 6763 个常用字自建（不引第三方库），生僻字查不到就跳过，不猜。若以后数据涨到万条量级、或首次转换成为可感延迟，再升级到 B（那时正好可以跟子任务合并成一次迁移 2→3，见 §43.1）。

**明确不做**：FTS5 trigram（对拼音无效 + minSdk 不允许）；全库 SQLCipher（见 §43.1 第 5 条）。

### 44.5 版本与产物

- `versionCode 31 → 32`，`versionName 0.8.1 → 0.8.2`。
- 产物 `TimeTrace-0.8.2-folder-fix.apk`（release，已签名，装到模拟器上启动正常）。
- ⚠️ 本轮为装 debug 包验证，先 `adb uninstall` 了 0.8.1 release，AVD 里原来的 30 条种子备忘已被清掉；验证后又卸载 debug 装了 release 0.8.2，并在 release 上复跑了「建文件夹 → 新建 → 归属」的冒烟。所以 AVD 现在是 **0.8.2 + 一条验证数据（文件夹 Work / 备忘 ReleaseFolderCheck）**，没有种子数据。下次要种子数据得重灌 `tools/seed-topbar-try.sql`。

---

## 45. v0.8.3（2026-11-30）：拼音搜索 + 开发者模式清账（附隐私 / 日记讨论稿）

### 45.1 动手前的搜索是什么样

- 4 个 AND 槽的 `LIKE '%词%'`（`SearchTerms.MAX_TERMS = 4`），标题 + 正文，`LIMIT 200`。
- 备忘 / 待办各一条 SQL；支持标签筛选、「全部 / 备忘 / 待办」类型筛选、结果高亮。
- 搜索历史只存在 `SearchViewModel` 的内存里，进程一死就没了（从 v0.3.1 起就是这样，没落库）。
- 没有日期范围、没有模糊匹配；FTS 仍然不能用（§5 的结论没变，而且 FTS 对拼音本来就无解）。

### 45.2 拼音搜索：方案 A 落地（无迁移、无同步改动）

**为什么不是 FTS**：FTS 索引的是汉字原文，`hyjl` 不是「会议记录」的子串；FTS5 trigram 还要 SQLite ≥ 3.34，而 `minSdk 26` 的系统 SQLite 约 3.18。所以拼音只能在 `LIKE` 之外做转换。

- **表**：`core-data/.../util/PinyinTable.kt`，GB2312 6763 个汉字、每个字 1~4 个去声调读音，共 57.6 KB 源码，切成 4 个 Kotlin 字符串常量（避开 JVM 64 KiB 常量池上限）。由 `tools/gen-pinyin-table.py` 生成，`pypinyin` 只是**构建期**工具，不随 APK 发布。生僻字（GB2312 之外）没有表项 → 没有拼音匹配，但原文匹配照常。
- **匹配**：`util/Pinyin.kt` 把一段文本转成两种串：首字母（`hyjl`）和全拼（`huiyijilu`）。多音字展开所有读音（`重庆` → `cq` / `chongqing` / `zhongqing`），但组合数封顶 8 种，超了就退回主读音；标点和空格不参与，所以「会议，记录」也匹配 `hyjl`；ASCII 字母原样保留，英文查询走同一条路。
- **缓存**：`PinyinIndex` 按 `(id, updatedAt)` 缓存，最多 2048 条，正文只取前 400 字且**惰性**转换（标题命中就不转正文）。
- **仓库**：`SearchTerms.hasLetters()` 判断查询里有没有 ASCII 字母；有 → 走 `observeSearchable()`（`SELECT * ... WHERE isDeleted = 0`）在内存里按「原文 OR 拼音」做 AND，再按标签过滤、取前 200；没有 → 仍然走原来的 SQL，行为与速度不变。
- **UI**：搜索框提示改为「搜索备忘和待办，可输拼音」，空态副标题给出 `hyjl` 例子。拼音命中没有可高亮的原文字符，所以只有原文命中才高亮。

### 45.3 验证

- `:core-data:testDebugUnitTest` 绿：新增 `PinyinTest` 8 条（首字母 / 全拼 / 多音字 / `lv` 与 `lu` / 标点 / 英文 / 无拼音文本 / GB2312 外汉字），`SearchTermsTest` 加 1 条。
- `:app:connectedDebugAndroidTest` 绿：**12 条设备测试**全过，其中 `SearchScreenTest` 新增「`hyjl` 找会议记录」「`hy 预算` 做 AND」两条。
- 模拟器实测（debug，中文标题用 `tools/seed-pinyin-check.sql` 直接灌库，因为 `adb shell input text` 不能输中文）：
  - 搜 `hyjl` → 只出现「会议记录」，「购物清单」不出现 ✔
  - 搜 `cq` 和 `chongqing` → 都出现「重庆旅行」✔
  - 搜 `会议`（纯中文）仍走 SQL，正常 ✔
- ⚠️ 已知取舍：含字母的查询会先把所有备忘读进内存再过滤，万条以上会变慢（缓存只省转换，不省读取）；搜索历史仍未持久化；拼音命中不参与高亮。

### 45.4 开发者模式：收掉模糊参数

判断：**没有必要再留**。那 8 条滑杆是 39.4 为抓毛玻璃闪烁而加的试验台，42 节结案后参数已经定稿（顶栏还是用户自己在真机上挑的那组），继续暴露只会让人把已经调好的观感调坏。

- 删掉「顶栏 / 底栏 / 悬浮按钮」三组共 8 条滑杆、FAB 只读行、`TuningSlider` 和 `Slider` import。
- 保留：**启用开发者模式**（含免责声明）、**模糊实现 / 用降采样代替系统高斯**（唯一仍未结题的 A/B）、**恢复默认值**（给旧版本调过参数的机器清回出厂值）。
- `BarTuning` 类型和 DataStore key 一个没删：老用户存过的数值继续参与渲染，只是没有 UI 能再改它。
- 相关文案同步改成「开关」而不是「参数 / 调节项」。

### 45.5 隐私备忘录 / 日记：讨论稿（**未实现，等拍板**）

**现状**：没有任何应用锁、隐私空间或加密。`SecretStore` 只用来加密坚果云的应用密码；备忘录 / 待办 / 设置都是明文 Room；**JSON 备份、坚果云同步都会把全部内容带走**；搜索、回收站、转待办也都能看到全部。所以「隐私备忘录」目前是从零开始。

两个层级，代价差一个数量级：

- **L1 应用锁 + 隐私标记（建议先做）**：给 notes 加 `isPrivate`（迁移 2→3），普通列表 / 搜索 / 统计 / 回收站里隐藏，首页或设置里给一个「隐私空间」入口，用 `BiometricPrompt`（指纹/面容，系统没有就退回自建 PIN）。数据仍在同一个库里 —— 防的是「别人拿你手机随手翻」，**不是**取证级隐私。
  - 必须同时决定：隐私备忘是否进备份？是否进坚果云同步？我的建议是第一版**本地-only**（备份/同步都排除，明确告知「卸载或清数据会丢」），否则一个明文 JSON 就把锁绕过了。
- **L2 真加密**：正文用 Keystore 里的密钥做 AES-GCM，密钥由 PIN 派生 / 要求生物识别解锁；密文才允许同步和备份，搜索不再索引它们（或只在解锁后的隐私空间里搜）。代价：加密格式、密钥丢失即数据丢失、同步/备份/导入导出都要改，至少一到两周。

**密码找回：不建议做安全问题。** 它等于在密码旁边挂一把更弱的锁：答案通常可猜、可被熟人知道、可被社工，而且一旦用它包裹同一个密钥，整体强度就掉到「答案」这一级。更稳的做法是：

1. PIN + 生物识别，连续错多次锁定；
2. 设置时生成一串**恢复码**（128 bit，只显示一次），让用户离线保存，忘记 PIN 时用它重置；
3. 什么凭证都没有 → 只允许**销毁式重置**（清空隐私空间，普通数据不动），并明确写「无法找回」。
4. 另外记得把隐私内容从 Android 系统自动备份里排除，否则 Keystore/数据库被云备份带走，锁等于没有。

**日记**：想法本身很合理，但要先定几个产品问题：一天一篇还是可以多篇？要不要情绪 / 天气 / 照片？要不要日历和连续记录？默认私密还是可选？要不要「每日提醒写日记」（`dailyReviewReminder` 目前是死字段，正好可以接这里）？

三种实现：

| 方案 | 做法 | 代价 | 适合 |
|---|---|---|---|
| A. 日记 = 特殊备忘 | notes 加 `kind` / `diaryDate`，复用编辑器、搜索、备份、同步 | 最省，但「一天一篇」、情绪字段会污染备忘语义 | 只想快速有个地方写 |
| **B. 独立日记表 + 日历（推荐）** | `diary_entries(id, date, mood, content, ...)`，日历 / 时间线 UI，独立 `diary.json` 同步与备份 | 迁移 + DAO/仓库 + 备份 + 同步，约一周 | 想把它做成正式功能 |
| C. 用文件夹硬凑 | 「日记」文件夹 + 日期写在标题里 | 零 schema，但没有日历、一天能写多篇、和普通备忘混在一起 | 不推荐 |

我倾向 **B**，第一版只做「一天一篇 + 正文 + 情绪 + 日历入口」，默认进隐私空间，照片/天气/连续记录留到后面；同步与备份从第一天就按隐私数据设计（加密或本地-only），别等做完再补。

### 45.6 版本与产物

- `versionCode 32 → 33`，`versionName 0.8.2 → 0.8.3`。
- `:app:assembleRelease` + `lintVitalRelease` 通过；`:core-data:testDebugUnitTest`、`:app:connectedDebugAndroidTest`（12 条）全绿。
- 产物 `TimeTrace-0.8.3-pinyin.apk`（release，已签名）。模拟器上装的也是这个版本。
- 截图：`tools/captures/pinyin-02-search-hyjl.png`、`pinyin-03-search-cq.png`、`pinyin-04-search-chongqing.png`、`devmode-02-enabled.png`。

---

## 46. v0.8.4（2026-11-30）：调试选项改造 + 文档整理

### 46.1 用户要求

1. 原「开发者模式」更名 **调试选项**。
2. 默认关闭；**没开启也能看到里面内容**，加蒙版提示；只有开启后才能改选项。
3. 开启时弹提示，**3 秒后才可关闭**。
4. 保留「渐变带宽度」；模糊实现（降采样代替高斯）**默认开启**。
5. 隐私 / 日记只记录，后续再谈。
6. 整理开发文档，更简洁、便于 AI 阅读（含 PowerShell 常见问题）。

### 46.2 实现

- **更名**：`SettingsSection.DEVELOPER` → `DEBUG`，标题/索引行/免责声明全部改为「调试选项」；路由字符串 `settings_developer` 保持不变（没有外部深链，少一次无谓迁移）。
- **默认关闭且升级也关**：DataStore key 从 `developer_mode` 换成 `debug_options_enabled`，旧 key 故意留成孤儿。这样即使旧版把开发者模式留在开启状态，升级后也是关闭的；之后再开则正常持久化。
- **常显 + 蒙版**：页面不再 `if (!developerMode) return`。内容一直渲染，外包一层 `Box`：关闭时盖一层 78% background 的 scrim，中间一个 `surfaceVariant` 圆角提示条「调试选项未开启 / 打开上面的开关后才能修改」。
- **不能穿透**：蒙版额外加了 `pointerInput { detectTapGestures { } }` 消费点击；同时每个 Switch / Slider / TextButton 都带 `enabled = editable`。以后往这页加控件别忘了 `enabled`（注释里写了这条约定）。
- **3 秒倒计时**：`DebugDisclaimer` 里 `secondsLeft` 从 3 开始，`LaunchedEffect` 每秒减一；`ready` 之前确认与取消都 `enabled = false`，`onDismissRequest` 也忽略，倒计时文本实时显示「请阅读（2s）」。
- **保留与新增**：只保留三项 —— `用降采样代替系统高斯`、`渐变带宽度`（顶栏/底栏两条滑杆，5%..100%，默认 25% / 40%）、`恢复默认值`。其余 8 条滑杆继续不展示。
- **默认开启降采样**：`BarTuning.downsampleBlur` 与 `VisualTuningState.DEFAULTS.downsampleBlur` 同时改成 `true`（两处默认值必须同步，这是 33.2 那个老坑的新实例）。
- **测试**：新增 `BarTuningTest` 2 条（降采样默认开、两条渐变带默认值）。
- **工具**：`tools/build.ps1` 现在把 Gradle 退出码 `exit` 出去（以前只打印 `GRADLE_EXIT=` 却以 0 退出）；`tools/boot-emulator.ps1` 的 `-gpu swiftshader_indirect` 改成 `-gpu host`（前者在毛玻璃生效时会整机崩）。

### 46.3 文档整理

- **新增根目录 `AGENTS.md`**：唯一入口，集中「当前版本/状态、8 模块地图、构建/测试/安装命令、15 条关键设计、PowerShell/ADB/模拟器/构建/沙箱的坑、文档地图、待办、发布流程」。原则是**数字只维护在这一处**，README 与 HANDOFF 不再各写一套。
- **README**：改为使用者视角；版本表补 0.8.4、把「待做/暂缓/讨论中」分开；补 `feature-sync` 模块；重写调试选项段；测试数与 APK 体积指向 AGENTS.md；搜索历史注明"仅本次运行"。
- **HANDOFF**：顶部导读改为「先读 AGENTS.md，最新 §46」；版本表补 0.8.4 并删掉两条已结案的待办；§5 的**两条过时结论**（"毛玻璃不是真实模糊"、"真模糊只给底栏"）加 ⚠️ 更正；模块数/测试数不再当现状。
- **docs/时迹-开发文档.md**：只在文首加状态注记（历史需求快照，已完成/已暂缓以 AGENTS.md 为准），正文不动——它是物证，不是现状。
- **教训**：旧结论留在原节会被后来者当权威读；正确做法是"只追加 + 行首 ⚠️ 勘误"，而不是把历史重写一遍。

### 46.4 验证

- debug 与 release 各走一遍：默认关闭 → 内容可见但蒙版只读 → 降采样 Switch 显示为开但禁用 → 打开开关弹提示 → 3 秒内点确认无效（对话框不关）→ 3 秒后确认 → 两个 Switch 均可操作、降采样为开 → 拖动顶栏渐变带 25% → 50% 生效 → 恢复默认值回到 25% / 40%。
- release 全新安装（卸载 debug 后装）确认：`debug_options_enabled` 缺省为关，蒙版存在；开启后降采样为开。
- 截图：`tools/captures/debug-01-off-masked.png`（旧版蒙版位置）、`debug-07-masked-final.png`、`debug-08-masked-top.png`（提示条移到顶部）、`debug-09-release-off.png`、`debug-10-release-on.png`。
- `:core-data:testDebugUnitTest` / `:core-ui:testDebugUnitTest` 绿（含 `BarTuningTest` 2 条）；`:app:testDebugUnitTest` 绿；`:app:connectedDebugAndroidTest` **12 条设备端测试全过**（0.8.4 没有新增设备测试，跑的是同一套回归）。

### 46.5 版本与产物

- `versionCode 33 → 34`，`versionName 0.8.3 → 0.8.4`。
- 产物 `TimeTrace-0.8.4-debug-panel.apk`（release，已签名，**2,169,339 B / 2.07 MiB**），模拟器上已装该版本。
- AVD 当前数据：release 0.8.4 + 空数据（为验证默认关闭先卸载过；设备端测试后重装 release，调试选项回到默认关闭）。

---

## 47. v0.8.5 — 渐变带 80/70、底栏"看得见模糊"、旧参数 key 作废

### 47.1 用户的两句话

- 「顶栏和底栏渐变带默认值改成 80% 和 70%」——直接改两条默认值（`BarTuning` 与 `VisualTuningState.DEFAULTS` 两处同步，即 33.2 那个老坑）。
- 「现在 tab 栏的模糊没有」——不是没糊，是**看不出来**；查到两个独立原因，都修了。

### 47.2 诊断：模糊一直在，只是被两层东西盖住

同一张截图，栏外与栏内都是卡片区，量边缘能量（`tools/edge-energy.py`，数值越大越"清晰"）：

- y 2050–2110（栏外）：gx=5.55 / gy=5.64
- y 2130–2190（栏内顶部）：gx=0.62 / gy=0.92

取样确实被糊了（差一个数量级），问题是**看得见的那部分太小**：

1. **渐变带只占 40%**：底栏约 273 px 高，渐变只在前 109 px，其余 164 px 是恒定 80 dp 模糊 + 0.85 染色。80 dp 高斯基本已是纯色场，再被 0.85 染色盖掉 85%，整条栏读起来就是一块实心板。
2. **旧滑杆写下的数值还在生效**：`SettingsRepository` 逐 key 读 `bar_bottom_blur` / `bar_bottom_tint_alpha` …，而这些 key 是 0.8.3 撤滑杆之前写的。用户当年调过的值（哪怕是一个很小的半径）会永久覆盖内置默认值，而 UI 上已经没有任何控件能改回来。半径接近 0 时金字塔 pass=0，画出来的**就是原图**——那就是字面意义的"没有模糊"。

### 47.3 改了什么

- 渐变带默认：顶栏 25% → **80%**，底栏 40% → **70%**。
- 底栏不再像实心板：重端 80 → **45 dp**，染色 0.85 → **0.55**（顶栏不变：3/15/30%/80%）。
- **只认三个 key**：`bar_top_ramp`、`bar_bottom_ramp`、`bar_downsample_blur`；其余 8 个半径/染色 key 成孤儿（不删数据、不再读、不再写），理由写在 `SettingsRepository` 的注释里。这条比数值本身重要：它把"撤掉滑杆、却没撤掉它的存储"这个半吊子状态收干净了。
- `BarTuningTest` 断言改成 0.80 / 0.70。

### 47.4 验证

- 模拟器（1080×2400 / 420 dpi，`-gpu host`）毛玻璃下：顶栏、底栏都能看到内容在栏下软掉，底栏渐变带明显变宽。
- 调试选项页显示 **80% / 70%**，关闭时仍是蒙版只读。
- 打开调试选项 → 顶栏拖到 60% → `am force-stop` → 重启仍是 60%（写路径只剩三个 key，读回一致）→ `恢复默认值` → 回到 80% / 70%。
- `:core-data` / `:core-ui` / `:app` 单测全绿（75 条）；`:app:assembleRelease` + `:app:lintVitalRelease` 通过。
- 截图：`tools/captures/v085-04-bottom-zoom.png`（底栏内容糊掉）、`v085-05-debug.png`（80/70 只读）、`v085-08-after-restart.png`（60% 持久化）；对照图 `blur-12-bottom-zoom.png`（改前 0.85 染色）与 `blur-13-bottom-zoom.png`（改后）。
- 新坑（已进 AGENTS §6.2）：release 包灌种子库要 `chcon` 到应用自己的 SELinux 类别（`u:object_r:app_data_file:s0:c3,…`），只 `chown` + `restorecon` 不够——重装后应用拿到的是新类别，旧标签会让 SQLite 报 `SQLITE_CANTOPEN / Permission denied`。

### 47.5 版本与产物

- `versionCode 34 → 35`，`versionName 0.8.4 → 0.8.5`。
- 产物 `TimeTrace-0.8.5-tab-frost.apk`（release，已签名，**2,169,339 B / 2.07 MiB**）。
- AVD 当前数据：release 0.8.5 + 30 条种子备忘 + 毛玻璃（手工把顶栏渐变带改成 60% 验证持久化后已恢复 80 / 70）。

### 47.6 顺手记录（没做）

- 隐私备忘录加密方案单独成文：`docs/时迹-隐私加密方案.md`——推荐字段级加密 + 口令派生密钥；备份默认密文、明文导出要口令；三个待拍板的问题在 §6。**没动代码**：`notes` 表结构与备份格式要等拍板。
- 功能盘点（归档无入口、备忘提醒死字段、标签不能筛、文件夹不能排序、备份无提醒、待办无回收站……）记在 AGENTS.md §8.1，按"够不够用"排序，未开工。
- 这一轮没有用子智能体：改动集中在一处，又要连着量截图，交给子体反而多一次交接成本。

---

## 48. v0.8.6 — 遮罩归零：两栏只剩模糊

### 48.1 用户要求

- 「把上下栏的遮罩透明度调整为完全透明」。
- 「目前模糊半径和重端模糊的值是多少」——回答在 §48.2，代码里的唯一出处仍是 `BarTuning`。
- 「tab 栏的模糊，你可以看着来」——所以底栏的两条 ramp/半径是本轮按观感定的。

### 48.2 改了什么（数字就是现在代码里的数字）

| | 模糊半径 | 重端 | 遮罩 α | 渐变带 |
|---|---|---|---|---|
| 顶栏 | 3 dp（未动） | 15 dp（未动） | 0.30 → **0** | 80%（未动，用户 0.8.5 指定） |
| 底栏 | 10 dp（未动） | 45 → **25 dp** | 0.55 → **0** | 70% → **10%** |
| FAB | 10 dp | — | 0.85（未动，没有底色按钮会消失） | — |

`BarTuning`（core-data）与 `VisualTuningState.DEFAULTS`（core-ui）两处同步改；`BarTuningTest` 加了一条"两侧都没有遮罩"的断言。

### 48.3 为什么底栏是 10% / 25 dp

遮罩归零之后，"渐变带"终于以它本来的样子出现：**它把取样按 alpha 渐隐，边缘 alpha=0 等于露出原样实时像素**。所以：

- 70% 的带 = 栏的上面 2/3 从"半透"走到"全透"，卡片文字在栏里是清楚的（`v086-02-bottom-zoom.png`），标签压在上面很脏。
- 10% 的带 = 整条栏是一块均匀的霜，只在上沿留一道约 10 dp 的过渡（`v086-05`、`v086-08-bottom-zoom.png`）。标签行落在恒定重端里，读数不受影响。
- 重端 45 → 25：无遮罩时 45 dp 已经是一团白雾，和实心板没区别；25 dp 还能看出下面有东西在动。

顶栏没有跟着收，因为 80% 是用户 0.8.5 明确给的数字，而"顶栏 chip 行会露出较清楚的字"是它必然的代价（`v086-08-top-zoom.png`）。要收干净有三条路，等用户挑：① 顶栏也收到 10–15%；② 给 `rampMask` 加一个"最低浓度"下限（结构改动，两栏都变成"薄糊→厚糊"）；③ chip 行底下补一块不透明底。

### 48.4 验证

- `:core-data:testDebugUnitTest` 75 条绿（新增 `bothBarsHaveNoScrim`）；`:app:assembleRelease` + `:app:lintVitalRelease` 通过。
- release 全新安装 + 灌种子 + 切毛玻璃：调试选项显示 **顶栏 80% / 底栏 10%**，两栏在滚动时都是"只有模糊、没有染色"。
- 截图：`tools/captures/v086-08-release-glass.png`（整屏，45 dp）、`v086-08-top-zoom.png`（顶栏 chip 行的已知代价）、`v086-09-heavy25.png` + `v086-09-bottom-zoom.png`（最终 25 dp）、`v086-02-bottom-zoom.png`（70% 带的对照）。

### 48.5 版本与产物

- `versionCode 35 → 36`，`versionName 0.8.5 → 0.8.6`。
- 产物 `TimeTrace-0.8.6-glass-clear.apk`（release，已签名，**2,169,335 B / 2.07 MiB**）。
- AVD 当前数据：release 0.8.6 + 30 条种子备忘 + 毛玻璃。

### 48.6 顺带

- 工作区里出现了两份新的玻璃文档（`docs/液态玻璃-改造手册.md`、`docs/液态玻璃-重构评估（Backdrop）.md`），本轮一并提交，并把手册里"底栏重端 45 dp"那一行更正为 25 dp。
- 模拟器上出现了另一个实验 App「Backdrop Catalog」，说明同一个 AVD 还有人在用；最后一次截图把时迹重新拉到前台之后才取。

---

## 49. v0.8.7 — 实验模式：两种栏样式，FAB 不再有底色

### 49.1 用户澄清了两件事

- 上一轮「遮罩完全透明」其实指的是**右下角「+」新建按钮**的样式，不是栏；栏的**渐变带要回来**。
- 现在的样子（窄渐变带、整条栏一块均匀的霜）不要丢，做成**实验模式**开关；开启时顶栏也跟着变成底栏那种样式。

### 49.2 改了什么

- **两套栏参数**（`BarTuning`，core-data 唯一出处）：
  - `DEFAULTS`（默认）：顶 3 → 15 dp、渐变带 80%；底 10 → 45 dp、渐变带 70%。遮罩仍是 0。
  - `EXPERIMENTAL`（实验模式）：两条栏同一组数，10 → 25 dp、渐变带 10%。
  - FAB 两侧都是 `fabTintAlpha = 0`：按钮只剩模糊 + 1 dp 描边。
- **开关**：`AppSettings.experimentalGlass` + DataStore key `experimental_glass`（默认关），`SettingsRepository.setExperimentalGlass()`。`MainActivity` 按它选记录，`VisualTuningState` 收到的就是选中的那套。
- **放置**：调试选项页新增「实验模式 · 无渐变带的玻璃栏」一节。开启后两条渐变带滑杆变只读并给出提示——它们改的是默认那套，关掉实验模式才生效。
- 版本 `0.8.7` / `versionCode 37`；`BarTuningTest` 现在 4 条（默认值、两套都无遮罩、实验模式那组）。

### 49.3 验证

- `:app` / `:core-data` / `:core-ui` / `:feature-sync` 单测 **77 条全绿**；`assembleRelease` + `lintVitalRelease` 通过。
- 模拟器 release 0.8.7 覆盖安装（数据保留）：
  - 默认（开关关）：底栏是 70% 宽的渐变带，内容从栏上沿"半清楚"渐变到糊（`v087-01-default.png` + `-bottom.png`）；顶栏 80% 仍然会让 chip 行露出较清楚的字（`-top.png`）。
  - 开关开：两栏同一套窄带，栏内一块均匀的霜，顶栏 chip 行干净（`v087-03-experimental.png` + `-top.png`）。
  - FAB：`v087-01-default-fab.png`——只剩模糊、1 dp 描边和「+」。
  - 开关重启后保持（`v087-04-persisted.png`）。
- 调试选项页截图 `v087-02-debug-page.png`。

### 49.4 产物

- `versionCode 36 → 37`，`versionName 0.8.6 → 0.8.7`，产物 `TimeTrace-0.8.7-experimental-glass.apk`（release，已签名，**2,169,339 B / 2.07 MiB**）。
- AVD 当前数据：release 0.8.7 + 30 条种子备忘 + 毛玻璃 + **实验模式开着**（截图后没关）。

### 49.5 按用户要求没做的事

- 没有按 `docs/液态玻璃-改造手册.md` 或 `docs/液态玻璃-重构评估（Backdrop）.md` 改任何代码——那两份是后续的事，本轮只更正了手册里已过时的一行数值。

## 50. 未发版修复 —— 三处"能进不能出" + 精确闹钟入口 + 密码自愈（2026-12-03）

### 50.1 范围：只修"已经做完的功能里的洞"，不开新功能

用户这一轮的原话是「先修你说的遗留的问题（也就是除了没有做的、在计划中的），把已经做完的、你说的有问题的给修了」。所以：

- **动**：AGENTS §8.1 里第 1 条（归档没有入口）、第 6 条（回收站只有备忘），以及我自己核对出来、原清单里没有的三件事——精确闹钟授权入口、同步密码解密失败后的状态自愈、几处死代码与文档账。
- **不动**：§8.1 第 2/3/4/5/7/8/9/10 条全部原样（备忘提醒死字段、标签筛选、文件夹排序、备份提醒、专注历史、搜索历史、待办总览、统计洞察）；隐私三问、日记、转场模糊、真机性能也都还没碰。

### 50.2 待办回收站 + 删除撤销

- **问题**：左滑删除走 `moveToTrash`（软删除），`TodoRepository.observeTrash/restore/deleteForever/emptyTrash` 与 `TodoDao` 的对应查询早就写好了，**全项目没有一个 UI 调用**；提示条只有「已删除待办」，没有撤销。用户视角＝误滑一下，这条待办永久消失（搜索也过滤 `isDeleted = 0`）。
- **新增** `feature-todo/.../TodoTrashScreen.kt` + `TodoTrashViewModel.kt`，形状与 `NoteTrashScreen` 对齐：顶栏「待办回收站」、恢复 / 彻底删除 / 清空回收站（都带确认）、空态「回收站是空的」、`Crossfade` + `animateItem`。
- **撤销**：`TodoDayViewModel` 里消息从 `String?` 升级成 `TodoMessage(text, canUndo)`；`delete()` 记下 `lastDeletedId` 并发可撤销消息，新增 `undoDelete()`。`TodoDayScreen` 用 `showSnackbar(actionLabel = "撤销")`，`SnackbarResult.ActionPerformed` 时调 `undoDelete()`。
- **清理**：`TodoDao.purgeTrashBefore(cutoff)` + `TodoRepository.purgeExpiredTrash(retentionDays)`（非正数＝永不清理），`MaintenanceWorker` 每 12 小时调用一次，和备忘回收站共用同一个保留天数——之前 `todos` 表的回收站**从来没有被清理过**。
- **入口**：设置 · 数据与备份 → 待办回收站。

### 50.3 归档页

- **问题**：编辑器与长按菜单都能归档，`NoteRepository.observeArchived()` 却无人调用，归档后没有任何地方能再列出它。
- **新增** `feature-note/.../ArchiveScreen.kt` + `ArchiveViewModel.kt`：列出归档备忘（`observeArchived()`，点行打开，行尾「取消归档」），空态「没有归档的备忘」。入口：设置 · 数据与备份 → 归档 → 查看归档。
- ⚠️ **顺手更正 AGENTS §8.1 第 1 条的措辞**：归档备忘并不是完全人间蒸发——`NoteDao.search` / `observeSearchable` 只过滤 `isDeleted`，所以搜索一直能搜到它，只是结果里没有标记。现在搜索结果行带上「已归档」chip，和列表页的「看不到」对上了。

### 50.4 精确闹钟：Android 12+ 上提醒一直"大概那个时间"

- **症状**（原清单里没有，是我这轮核对出来的）：`ReminderScheduler` 在 `canScheduleExactAlarms()` 为 false 时**静默降级**成 `setAndAllowWhileIdle`。targetSdk 36 下 `SCHEDULE_EXACT_ALARM` 默认不授予，而全项目没有任何申请入口（只有通知权限在 `MainActivity` 申请过）——新装用户的提醒可能晚几分钟到几十分钟，界面上没有任何解释。
- **修法**：设置 · 专注 → 通知 → 待办提醒 →「准时提醒」。状态读 `AlarmManager.canScheduleExactAlarms()`，随 `ON_RESUME` 重读（和已有的「计时结束的提醒」同一套观察器）；点按发 `Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM`（带 `package:` URI），系统没有这个页面时回落到应用详情页。
- **模拟器实测**：全新安装时该行显示「系统没允许『闹钟和提醒』—— 提醒可能晚几分钟到几十分钟。点这里去允许。」，点按确实打开了系统「Alarms & reminders」页。

### 50.5 同步密码解密失败后的状态自愈

- **症状**：`android:allowBackup="true"` 且没有任何备份规则。Auto Backup 会把 DataStore（含 `sync_password_encrypted` 密文）恢复到新机，**但 Keystore 密钥不跟着走**。`syncPassword()` 解密失败只返回 null，而 `syncPasswordSet` 仍是 true → 设置页一直显示「已设置，点按可修改」，每次同步都 401，用户看不出该重填密码。
- **修法**：`syncPassword()` 解密失败时删掉密文、把 `syncPasswordSet` 置为 false（`SecretStore` 的注释本来就承诺"忘记密码再问一次"）；`MaintenanceWorker` 每 12 小时也读一次，即使从不打开坚果云同步也会自愈。
- **没有**改成 `allowBackup=false`，也没有把 DataStore 排除出备份：设置本身值得随数据一起恢复，密码解不开就该回到「未设置」让用户重填，而不是把整份设置丢掉。

### 50.6 杂项

- 删掉 `TodoDao.observeRecent(limit)`（全项目零调用者）。
- **没有删** `FocusRepository.observeByDate()`：它的实现是"带上待办标题的专注记录"，正好是 §8.1 第 7 条「专注历史」要用的形状，留着比删了再写划算；仍在 §8.1 里挂着。
- `README.md`：把「75 个 JVM 单元测试」（实际是 77）改成不带数字的写法（AGENTS §10 要求数字只维护在一处），并把 lint 状态从"自 0.8.3 未复核"更新为已复核、0 error。
- 试过把 `res/mipmap-anydpi-v26` 并进 `res/mipmap-anydpi` 消掉 `ObsoleteSdkInt` 提示：AAPT2 直接报 `resource mipmap/ic_launcher not found`，已回滚。那条 hint 留着，不影响构建。

### 50.7 验证

- `:app:assembleDebug` + `app`/`core-data`/`core-ui`/`feature-sync` 的 `testDebugUnitTest` 全绿（数量见 AGENTS §2）。
- `:app:lintDebug`：**0 error / 9 warning / 1 hint**，与改动前同一组（`NewerVersionAvailable`×5、`GradleDependency`×2、`OldTargetApi`、`AutoboxingStateCreation`，hint 是 `ObsoleteSdkInt`）。中途新写的两条 `Uri.parse("package:…")` 触发 `UseKtx`，已改成 `String.toUri()`。
- 模拟器（debug 包，Pixel 6 / Android 16）逐条走过：
  - 待办：新建 → 左滑删除 → 提示条「已删除待办 / 撤销」→ 点撤销，行回到当天列表并提示「已恢复」。
  - 设置 · 数据与备份 → 待办回收站：看到被删那条（「删除于 …」），点恢复 → 空态「回收站是空的」，回待办页确认回来了。
  - 设置 · 数据与备份：三行都在（备忘回收站 / 待办回收站 / 自动清理）+ 新的「归档」一节。
  - 备忘：新建 → 编辑器菜单归档 → 列表不再显示 →「查看归档」里能看到 →「取消归档」后空态并提示「已取消归档」，回列表确认回来了。
  - 搜索：归档期间搜 `archive`，结果行带「已归档」chip。
  - 设置 · 专注 → 通知：新增的「待办提醒 · 准时提醒」行按上面 50.4 的描述工作。
- ⚠️ 切完系统「Alarms & reminders」开关后，模拟器的 `system_server` 卡死（`dumpsys window` 报 `Can't find service: window`，`uiautomator dump` 报 `null root node`）。应用自身没有崩溃记录；重启模拟器后一切正常。下次在真机上验证这一项时留意它是不是模拟器的问题。
- ⚠️ 模拟器现在是 **debug** 包：release→debug 覆盖安装会失败，所以先卸载了 release 0.8.7，随之丢了上一轮留下的 30 条种子备忘与毛玻璃/实验模式设置。要做视觉验证需要重新灌种子（见 AGENTS §4）。

### 50.8 产物 / 版本

- **没有**提升 `versionCode` / `versionName`：这一轮不出包，根目录的 `TimeTrace-0.8.7-experimental-glass.apk` 仍然是已发布的那份二进制；工作区里的这些修复还没进任何 APK。要不要发 0.9.0 由用户决定。
- 改动按 `fix(todo)` / `fix(note)` / `fix(settings)` 三个提交入库（`docs(glass)` 单独一个提交收上一轮的评估稿）；仓库没有配 remote，所以没有任何推送。

## 51. v0.9.0 — 隐私备忘录（方案 A：字段级加密 + 口令派生密钥）

### 51.1 用户拍板了什么

- **方案 A**（字段级加密 + 口令派生密钥），不是 SQLCipher 整库加密、也不是单文件 vault。
- **忘记口令 → 一次性恢复码**（32 字符、8 组、只显示一次；不做密保问题）。
- **导出默认密文**；导入回到私密便签。用户问"整库替换的话，是不是要用导出那台设备的口令解锁"——**是**，这就是方案 A 的跨设备故事：备份里带的是「用口令包裹过的 vault key」，不是明文 key，所以换机/重装后用同一个口令（或恢复码）就能解开。
- **0.9 私密备忘不参与坚果云同步**（同步文件保持明文 JSON，私密行两个方向都被过滤）。
- **生物识别 0.9 就做**（指纹/面容只解 Keystore 里的一层包裹，不改主口令）。

导入模型最终选了「**备份带包裹参数、导入原样接管**」：密文不重算、导入前不要求本机已有口令；代价是导入后本机旧口令作废（`vault` 记录被文件里的替换）。另一条路（导入时用源口令解密、再用本机口令重加密）更"本地优先"，但导入时必须先在本机设好口令、且明文会在导入过程中短暂驻留内存，所以没选。

### 51.2 数据层

- `notes.isPrivate`（0/1）+ **MIGRATION_2_3**（库 v2→v3，纯加列、默认 0），设备端迁移测试新增一条：v2 库里的旧备忘升上来之后仍是 `isPrivate = 0`。
- `NoteDao`：**所有公开查询**加 `AND isPrivate = 0`（三种排序、归档、回收站、回收站计数、SQL 搜索、拼音内存索引、`dirtyNotes`）；新增 `observePrivate` / `observePrivateTrash` / `observePrivateCount` / `setPrivate` / `emptyPrivateTrash`。`emptyTrash` 也收窄成只清公开回收站。
- 新增 `PrivateNoteRepository`：唯一读写私密行的入口，读时解密、写时加密（AAD = 备忘 id，密文不能换行/重放），另有 `makePrivate` / `makePublic` 负责单条备忘在两边迁移。
- `SyncRepository`：上传与下载两个方向都过滤 `isPrivate` 行——私密备忘不上云，云端就算有也不会被拉下来变成"密文备忘"。

### 51.3 Vault（`core-data/security/`）

- `VaultCrypto`：PBKDF2-HMAC-SHA256（200k 次）派生 KEK；AES-256-GCM，输出 `v1:` + Base64(iv|ct)，`open` 任何失败都返回 null（不抛）；恢复码生成/归一化；20 条纯 JVM 测试。
- `VaultRepository`：DataStore 文件 `timetrace_vault`（与设置分开，Auto Backup 单独恢复也不会碰 Keystore）；三份包裹——口令（KEK）、恢复码（独立 salt）、指纹（AndroidKeyStore 里 `setUserAuthenticationRequired(true)` 的密钥）。`state: StateFlow<VaultState>`（NotConfigured / Locked / Unlocked）、`sessionKey` 只在解锁时非空、`lock()` 即 wipe、`autoLockIfIdle()` 默认 5 分钟。
- `exportMeta()` / `adoptFromBackup()` 给备份用：前者只吐包裹参数；后者整体替换并把状态置 Locked，同时清掉旧的本机指纹包裹。
- Base64 用 `java.util.Base64` 而不是 `android.util.Base64`——后者在 JVM 单测里是未 mock 的桩。

### 51.4 备份格式 v2

- `version: 2`，notes 每行多一个 `isPrivate`，顶层多一个可选 `vault` 段（kdf/iterations/salt + 口令包裹 + 恢复码包裹）。
- 私密备忘在文件里是密文；**实测**导出文件搜不到任何明文标题/正文。
- `BackupImporter` 先做整库替换的数据库事务，**成功之后**才 `adoptFromBackup()`——导入失败不能让 vault 和行对不上。
- 导入确认对话框补了一段：私密内容会被文件里的替换，导入后要用导出那台的口令（或恢复码）。
- 导入完成的提示会写"其中私密 N 条"。

### 51.5 页面

- 新增 `PrivacyScreen`（三态：设置口令+恢复码弹窗 / 上锁面板+口令·恢复码·指纹 / 已解锁列表+私密搜索+私密回收站+上锁）与 `PrivateEditorScreen`（标题+正文、600ms 防抖保存、删除、取消私密）。两页都 `FLAG_SECURE`，用**引用计数**而不是逐屏 add/clear——NavHost 转场期间上一屏还在组合里，朴素写法会把编辑器刚加的 flag 清掉。
- 入口：备忘录顶栏锁图标、设置 · 数据与备份 → 隐私备忘录、列表长按 → 设为私密。
- `VaultAutoLock`（app 模块）：`ON_STOP` 记时间、`ON_START` 检查是否超窗；冷启动本来就从 Locked 开始。
- 生物识别用系统框架 `android.hardware.biometrics.BiometricPrompt`（API 28+，低于 28 不显示入口），没有引 `androidx.biometric`——那个要 `FragmentActivity`，而主界面是 `ComponentActivity`。

### 51.6 验证

- **98 个 JVM 单测全绿**（新增 VaultCryptoTest 20 条 + EntityJson 的 `isPrivate` 往返 1 条）。
- **15 条设备端测试全绿**（新增 2→3 迁移、私密隔离 2 条：公开列表/搜索/回收站/`dirtyNotes` 都看不见私密行，公开回收站计数为 0）。
- `:app:lintDebug` **0 error**，警告集合与 0.8.7 时相同（NewerVersionAvailable×5、GradleDependency×2、OldTargetApi、AutoboxingStateCreation；hint 是 ObsoleteSdkInt），没有新增。
- 模拟器（debug 包）走完了整条链路：
  建 vault（口令 `test12345`）→ 恢复码弹窗 → 新建私密备忘 → **数据库里是 `v1:` 开头的密文**（`run-as ... sqlite3` 查过）→ 公开列表/搜索都找不到它 → 长按普通备忘「设为私密」后它从列表消失、行变成密文 → 上锁后页面只剩解锁面板 → 错口令提示「口令不对」→ 对口令解锁 → 导出备份（文件里有 `vault` 段与 `isPrivate: true`，没有明文）→ 导入同一文件（提示"其中私密 2 条"）→ vault 变成 Locked → 用同一口令解锁，两条私密备忘原样回来 → 用恢复码重设成新口令并拿到新恢复码 → 用新口令解锁成功。
- ⚠️ **实测抓到一个必崩的 bug**：`USE_BIOMETRIC` 权限没在清单里时，`BiometricManager.canAuthenticate()` 直接抛 `SecurityException`，隐私页一打开就崩（logcat 有完整栈）。已补权限（`USE_BIOMETRIC` + API 28 用的 `USE_FINGERPRINT`），并给能力检测加了 `runCatching`——探测能力这种事永远不该让页面挂掉。
- Release 0.9.0 冒烟：安装、启动、隐私页渲染正常；**隐私页与私密编辑器下 `screencap` 全黑**（FLAG_SECURE 生效），返回普通页面后截图恢复正常。
- 没验证：指纹在真机上的实际弹窗（模拟器没有已录入指纹，两条指纹分支只做了编译与 `canAuthenticate` 校验）；"后台超过 5 分钟自动上锁"没有真的等 5 分钟；导入后旧口令失效的负向用例没跑（只验证了新口令正确时能开）。

### 51.7 产物 / 版本

- `versionCode 37 → 38`，`versionName 0.8.7 → 0.9.0`，产物 `TimeTrace-0.9.0-privacy.apk`（release，已签名，**2,251,319 B / 2.15 MiB**；比 0.8.7 大 ~82 KB，基本是 vault/隐私页与那几个图标）。
- AVD 现在装的是 **release 0.9.0**；数据在跑 `connectedDebugAndroidTest` 时被清空，之后手动建了一个测试 vault（口令 `rel12345678`，恢复码 `KRXQ-M2RN-6483-AW3X-PH2Y-GFCK-TY9N-HZ2D`）与一条私密备忘 `release-secret`。release 包不能 `run-as`，要查库得装 debug。

### 51.8 这轮没做的

见 AGENTS §8：「导出明文副本」、私密备忘进云同步（要同步 `vault` 记录 + 两端口令冲突规则）、指纹真机验证。日记仍未开工。

## 52. v0.9.1 — 隐私区改成「一次访问一次解锁」

### 52.1 用户的要求

> "只要离开隐私便签那个界面，下次进入就需要重新验证（以用户的指纹验证为主）；如果在隐私界面切换后台，那么再切换回来也需要再验证。"

0.9.0 的实现是"解锁之后一直开着，后台超过 5 分钟才锁"——正是这段窗口不符合要求：用户从隐私页退出去看别的、或者切到别的 App 再回来，vault 还开着。

### 52.2 改了三处

1. **离开隐私区就锁**（`app/.../MainActivity.kt` 的 `AppShell`）：观察 `currentBackStackEntryAsState()` 的路由，路由前缀既不是 `privacy` 也不是 `private_editor` 时 `vault.lock()`。用路由前缀而不是单个页面，是因为**私密编辑器属于隐私区内**：从列表进一条备忘再退回来不应该重新验证，而退回备忘录列表、或点底栏切到别的 Tab 就应该锁。
2. **切后台立刻锁**（`app/.../VaultAutoLock.kt`）：`ON_STOP` 从"记时间"改成直接 `lock()`；`ON_START` 仍保留 `autoLockIfIdle()` 作为兜底（进程被冻结、没有配对 ON_STOP 的情况）。
3. **上锁面板指纹优先**（`feature-note/.../PrivacyScreen.kt` 的 `LockedPanel`）：开启过指纹时，进页面 `LaunchedEffect` 自动唤起一次 `BiometricPrompt`；面板顺序改成「用指纹解锁」（主按钮）→「或输入口令」→ 口令输入 + 解锁 → 用恢复码解锁。没开指纹的设备/用户看不到指纹按钮，行为与之前一样。

### 52.3 验证（模拟器，debug 0.9.1）

- 建 vault → 解锁 → 返回备忘录列表 → 再进隐私页：**已上锁**（新副标题「验证后才能查看私密备忘」）。
- 解锁 → 按 Home 切后台 → 从最近任务回来：**已上锁**。
- 解锁 → 进私密编辑器写一条 → 返回列表：**仍是解锁态**（没有误重锁）。
- Release 0.9.1 同样走了一遍"建 vault → 返回 → 再进 = 已上锁"。
- 指纹自动唤起**没有在设备上验证**：模拟器没有已录入指纹，`biometricEnabled` 只能靠真实指纹开启（开启流程本身也要求一次指纹授权）。这条要真机确认。

### 52.4 产物

- `versionCode 38 → 39`，`versionName 0.9.0 → 0.9.1`，产物 `TimeTrace-0.9.1-quick-lock.apk`（release，已签名，2,251,319 B——与 0.9.0 字节数相同，是 R8 输出恰好落在同一大小，不是漏打）。
- 98 个 JVM 单测 + lint（0 error、警告集合不变）照旧全绿；设备端 15 条没有重跑（这轮只动了屏幕生命周期与 UI 顺序，没碰数据层）。
- AVD：release 0.9.1，数据在换包时清空，之后建了测试 vault（口令 `rel12345678`，恢复码 `9VTM-FB5J-YSDK-AK2M-LPEN-EUMS-SCXM-6CZ3`）。

## 53. 发布包统一进 `dist/`（2026-12-03）

仓库根目录原来平铺着 9 个 APK（0.8.1 → 0.9.1），和源码/文档混在一起，越往后越难扫。这一轮只搬家，不动任何代码：

- 9 个 APK 全部移到 `dist/`，**文件名一个字没改**（`TimeTrace-<版本>-<绰号>.apk`）。
- 新增 `dist/README.md` 写清规则：只放已发布 release 包、debug 包留在 `app/build/outputs/apk/`、旧包可删（每个包对应一个提交，能重建；哈希不会一致因为有签名时间戳）、版本号与体积仍只在 AGENTS §2 维护。
- `.gitignore` 的 `*.apk` 本来就匹配所有子目录，所以 APK 依旧不入库，进 git 的只有那份说明。
- AGENTS 同步：§2 的产物路径、§4 的 `aapt2 dump badging` 示例（顺手从 0.8.7 换成 0.9.1）、§9 第 5 步的目的地。
- **没有删任何旧包**：要清理直接删 `dist/` 里的旧文件即可，重新构建旧版本用对应提交。

## 54. v0.9.2 — 指纹修复 + 隐私页对齐 + 设置·样式 + 下拉入口

### 54.1 用户报的六件事

1. 开启指纹：系统弹出校验、校验通过，却提示「开启失败」。
2. 隐私页顶栏还有一把锁图标，他以为那还是"进入隐私"的入口。
3. 隐私页和普通便签列表割裂；搜索框丑。
4. 私密编辑器"好丑"，希望和普通编辑页一样（没有分类——后确认为保留文件夹）。
5. 设置里新开「样式」，把外观里的便签显示与主页的列表样式/排序收进去，主页那个入口去掉。
6. 隐私入口改成从备忘录页**下拉一定距离**进入。

### 54.2 指纹 bug：根因不是锁，是 AAD 的时机

- 现象（真机）：`Key user not authenticated`。
- 排查：临时在 `VaultRepository` 打日志后拿到完整栈——
  `IllegalBlockSizeException` ← `KeyStoreException: Key user not authenticated` ←
  `operation.rs:831 KeystoreOperation::updateAad` ← `biometricEnrollmentCipher()`。
- 根因：`biometricEnrollmentCipher()` 在**认证之前**调用了 `cipher.updateAAD(...)`。对
  `setUserAuthenticationRequired(true)` 的 Keystore 密钥，AAD 也算一次数据操作——它一调用就
  开始 Keystore operation 并向系统索要认证令牌，此刻还没有令牌，Keystore 记下这个失败，
  等到 `doFinal` 才以 `IllegalBlockSizeException` 抛出。所以**指纹校验其实成功了**，失败在包装那一步。
- 修法：AAD 挪到认证之后——`storeBiometricWrapping()`（开启）与 `unlockWithBiometric()`（解锁）
  里各加一次；两个 cipher 工厂（`biometricEnrollmentCipher` / `biometricCipher`）不再加 AAD。
- 同时保留另一处修复：0.9.1 的"切后台即上锁"会在指纹弹窗期间清掉 sessionKey（弹窗常常是独立
  窗口，Activity 真的会 ON_STOP），所以加了 `beginAuthPrompt()` / `endAuthPrompt()` 计数守卫，
  `VaultAutoLock` 在守卫激活时不上锁。这条不是本次根因，但不修的话在别的机型上会以同样症状复现。
- 实测（模拟器录入指纹后）：开启指纹 → 菜单变成「关闭指纹解锁」；立即上锁 → 上锁面板**自动弹出
  指纹** → 按一次指纹 → 回到已解锁列表。

### 54.3 隐私页

- 顶栏：删掉锁图标；上锁移到 ⋯ 菜单「立即上锁」（后面仍是开启/关闭指纹）。
- 列表：直接复用 `NoteCard` / `NoteCompactRow`，跟随 设置 · 样式 的**布局 / 排序 / 时间显示**，
  卡片带文件夹名，搜索命中时高亮；瀑布流/列表/紧凑三种布局的间距照抄普通列表。
- 搜索框：圆角填充（24dp）+ 前置搜索图标 + 有字时清除按钮。
- 卡片没有 ⋯ 按钮，所以"移入回收站"改成**长按卡片**确认（语义与原菜单一致）。
- 回收站视图仍是紧凑行（恢复 / 彻底删除）；`FLAG_SECURE` 与指纹优先面板不动。

### 54.4 私密编辑器

- 外观与 `NoteEditorScreen` 同一套：颜色标记条（受"编辑页显示颜色标记"控制）、日期行（受
  "编辑页显示日期"控制）、标题/正文（同字号、无 label）、底部分类行 + `FolderPickerDialog`。
- 顶栏：返回、保存状态、置顶、颜色、⋯（移动到文件夹 / 归档或取消归档 / 移入回收站 / 取消私密）。
- **没有**标签、**没有**转为待办：标签名和待办标题在库里是明文，等于把"这条私密备忘和什么有关"
  写在明面上。**保留文件夹**——取消私密后能回到原文件夹；隐私页新建的默认未分类。
- 600ms 防抖保存正文，置顶/颜色/归档/文件夹改动立即落盘（`persistAll()` 统一快照写入，
  防止防抖保存覆盖即时改动）；上锁横幅 + 只读 + `FLAG_SECURE` 保留。

### 54.5 设置 · 样式 与下拉入口

- 新增 `SettingsSection.STYLE`（设置 · 样式）：列表样式、排序、便签显示（颜色/日期/列表时间）。
  「外观」只剩主题、动态取色、视觉风格、减少动效。
- 主页顶栏的「排序与列表样式」下拉被删除——它和"样式"页是同一件事，两处入口只会打架。
- 隐私入口：备忘录列表在顶部**下拉约 128dp** 触发（`NestedScrollConnection` 取列表消费不掉的
  剩余量，加触觉反馈与随距离渐显的提示气泡），然后进入隐私页并自动弹指纹。
  设置 · 数据与备份 → 隐私备忘录 作为第二条路径保留。
- ⚠️ 已知限制：**空列表没有可滚动内容，下拉手势不会触发**（overscroll 不存在）；此时走设置入口。

### 54.6 验证

- 98 个 JVM 单测全绿；`:app:lintDebug` 0 error，警告仍是既有的那几条（ArrowBack /
  FingerprintManager / LocalClipboardManager 弃用）。
- 设备（模拟器，已录入指纹）：开启指纹成功 → 上锁 → 指纹自动弹窗 → 解锁成功；下拉进入隐私页；
  样式切「紧凑列表」后隐私列表跟着变；私密编辑器结构与普通编辑器一致（标题/日期/正文/未分类行/
  置顶/颜色/更多），菜单里没有标签与转为待办；设置 · 样式 与 外观 拆分正确。
- 未验证：真机上 BiometricPrompt 是否同样独立窗口（守卫与 AAD 修复都与窗口行为无关，但值得复测）；
  空列表下拉手势（见 54.5）。

### 54.7 产物

- `versionCode 39 → 40`，`versionName 0.9.1 → 0.9.2`，产物 `dist/TimeTrace-0.9.2-privacy-ui.apk`。

## 55. v0.9.3 — 橡皮筋下拉 + 同步横幅 + 私密明文导出/导入

### 55.1 用户要的四件事

1. 下拉进隐私页改成 MIUI 那种**两端橡皮筋**：滚到最顶或最底还能继续拉，像拉伸。
2. 下拉一小段后出现「x 项未同步」红字（截图里的 `42 items haven't been synced`）。用户补充：横幅是**折叠的**，默认隐藏；在顶部继续下拉展开，往上滑自动折叠。
3. 隐私备忘的**明文导出**；导出前要验证口令、指纹或恢复码。
4. 导入端：如果本机还没设置隐私口令，先拦下导入、引导去设置，再重新导入。

### 55.2 手势：PrivacyPull

- `feature-note/PrivacyPull.kt` 一个 `NestedScrollConnection` 驱动两段：
  - `shelfOffset` 0 → 40dp：同步横幅从顶边展开，并推动第一张卡片；
  - `stretchOffset` 0 → 120dp：整张列表上下平移，露出锁 + 提示。
- **松手进入**：`stretchOffset` 到 96dp（120 的 80%）才算 armed，`onPostFling` 里触发；中途回拉会先把 stretch/shelf 吃掉再让列表滚动。
- 回弹：`onPostFling` 里用 `Motion.spring`；`onPreFling` 吞掉速度，避免列表和回弹抢手势。减少动效时 spring 变 snap。
- 阻力系数 `1 - 0.55 * |offset| / max`，边缘 1:1、越拉越重；跨过 armed 阈值时一次 `LongPress` 触觉。
- **底部**：短列表（`atTop` 同时为真）不做负向拉伸——否则唯一的卡片会被拖进顶栏；长列表在底边才弹。
- **裁剪**（踩出来的）：简约风的 chip 行没有底板，负向平移会把卡片顶进 chips 里。现在 `FrostedTopChrome` 内容外多了一层 `padding(top = chrome.containerTopPadding) + clipToBounds`，位移发生在这层里面；平铺模式不再给三个列表加 `scrollModifier`，避免双份 inset。
- **空列表**：空态改成只有一个 item 的 `LazyColumn`（零滚动范围）。0.9.2 的「空列表下拉不触发」限制因此消失。

### 55.3 同步横幅

- `core-data/sync/SyncStatusRepository`：四个 DAO 的 `observeDirtyCount()`（notes 带 `isPrivate = 0`），`configured = syncAccount 非空 && syncPasswordSet`。合并后 `distinctUntilChanged`。
- 只在**已配置坚果云**时出现；`N 项未同步` 用 `error` 红，0 时 `全部已同步` 用 `primary`，右侧云图标。
- 展开后保持（`settle` 的目标是 40dp）；上滑先折叠横幅，再轮到列表滚动。
- 计数不含标签：tags 表没有 `isDirty` 列（LWW 合并），没有可报的待办状态。
- ⚠️ 用户说过横幅细节还想再谈（展开/折叠的动画、红字样式、是否常驻）。当前是第一版：下拉展开、保持、上滑折叠。

### 55.4 明文导出

> ⚠️ 0.9.4 已撤回本节与 55.5 的单独导出/导入（见 §56.3）；保留原文仅作 0.9.3 历史。

- `core-data/backup/PrivatePlainBackup.kt`：`timetrace-private-plain` v1。只含**在用的**私密备忘（`isDeleted = 0`），明文 title/content + createdAt/updatedAt/置顶/归档/color/folderId/folderName；**没有** vault 段、标签、回收站、口令材料。
- 入口：隐私页 ⋯ →「导出明文副本」。验证三条路：
  - 口令：`vault.unlock`（重新解同一把 vault key，不改任何东西）；
  - 指纹：`biometricCipher()` → `BiometricPrompt` → `unlockWithBiometric`；
  - 恢复码：`unlockWithRecoveryCode`（**不是** `resetWithRecoveryCode`，不会重置口令）。
- **0 字节文件那个坑**：SAF 选择器是另一个 App，会把 Activity 停掉；0.9.1 的「停就上锁」立刻清掉 session key。原实现是选完文件再读私密备忘，回来时已是 Locked，`buildPlainExport` 返回 null，SAF 先建的空文件留成 0 B。修法：**验证通过后先在内存里生成 JSON**，再打开选择器；写入不再依赖 vault。用户取消选择器时清掉内存里的明文。
- 文件名 `timetrace-private-<LocalDate>.json`。

### 55.5 明文导入

> ⚠️ 0.9.4 已撤回（见 §56.3）。

- `BackupImporter` 先看 `format`：整库备份走原来的 replace-everything；`timetrace-private-plain` 走新分支，**按 id 合并**（upsert），不删任何东西。
- 每条用**本机** vault key 重新加密（AAD = id）后写 `isPrivate = 1`、`isDirty = 1`；如果同 id 是公开备忘，换成新 id，避免把公开行悄悄变成私密行。
- 文件夹：先按 `folderId` 匹配现有文件夹，再按 `folderName`，都没有就未分类；不会自动新建文件夹。
- vault `NotConfigured` → `PrivatePlainVaultMissingException`，UI 弹「先设置隐私口令」，文件一行都还没写；用户去隐私页创建后再选一次文件。
- vault `Locked` → 设置页**内嵌解锁弹窗**。不能让用户「去隐私备忘录解锁再回来」：离开 `settings` 路由就立刻重锁（0.9.1 规则），永远回不到已解锁状态。解锁成功后用内存里保存的文件文本重试导入。
- 导入完仍按原规则上锁；已导入的私密备忘 `updatedAt` 保留文件里的值（所以列表显示的是导出时的时间）。

### 55.6 验证

- 104 个 JVM 单测全绿（新增 `PrivatePlainBackupTest` 6 条：字段往返、转义、空文件、格式拒绝、颜色越界、无文件夹）。
- 模拟器（timetrace36，`-gpu host`）：
  - 空列表下拉 → 隐私页（旧限制消失）；
  - 顶部按住下拉 → 横幅「1 项未同步」→ 继续下拉 →「松开进入隐私备忘录」→ 松手进隐私页；
  - 长列表滚到底、按住上拉 → 整张列表上移、顶部被裁剪、底部露白；松手回弹；
  - 明文导出：保存出的文件 460 B，内容 `SecretHello`，无 vault 段；
  - `pm clear` 后导入同一文件 → 拦下「先设置隐私口令」；建好 vault 再导入 → 内嵌解锁 → 私密列表出现 `SecretHello`（时间戳仍是文件里的 8 分钟前）。
- 未验证：真机 SAF / 文件管理器差异；**指纹导出路径**（模拟器没录指纹）；**恢复码导出路径**（只走代码审阅，未在设备上点过）。

### 55.7 产物

- `versionCode 40 → 41`，`versionName 0.9.2 → 0.9.3`，产物 `dist/TimeTrace-0.9.3-elastic-pull.apk`。

## 56. v0.9.4 — 渐近式橡皮筋 + 撤回单独导出 + 文件夹徽标 + 动态色横幅

### 56.1 用户反馈（看过 0.9.3 实物之后）

1. 进隐私的行程偏短；希望列表一直能拉、越拉越沉，而不是到某个距离就拉不动（手指走一段，列表实际位移比手指短）。
2. 隐私页不要单独导出；导出只保留 设置 · 数据与备份 的备份。
3. 文件夹徽标：只在「全部 / 未分类」显示；进具体文件夹后，该文件夹的便签不显示文件夹标签；编辑页仍显示。
4. 同步横幅暂时保持现有样式；开启动态取色时，「N 项未同步」用动态色。

### 56.2 渐近式橡皮筋

- 旧实现是**增量阻尼 + 硬上限 120dp**：到顶就停，armed 约 130dp 手指行程——用户说的"拉不动"就是这个上限。
- 新实现只累计手指行程 `rawPull`，可见位移由一条渐近函数导出：
  `visual = 240dp × raw / (raw + 170dp)`。
  没有硬上限：raw 越大，每多 1dp 手指带来的位移越小，但永远不是 0。
- armed 点改成**手指行程 340dp**（此时 visual 约 160dp），比旧版长 2.6 倍左右；横幅仍是 visual 的前 40dp，raw≈34dp 就展开到位。
- 日志实测（420dpi，慢速 swipe）：`raw 1448 → visual 481.6`、`raw 1569 → visual 490.9` —— 超过旧上限之后仍在增长，只是增量变小。
- 松手回弹：在 `onPostFling` 里对 **raw** 做 spring，视觉沿同一条曲线收回；banner 的保持/上滑折叠逻辑不变。
- 底部用同一公式的负向；短列表（`atTop` 同时为真）仍不做负向拉伸，避免唯一卡片被拖进顶栏。
- ⚠️ 裁剪仍用 0.9.3 的外层 `Box(padding(top=inset).clipToBounds())` + 内层 `Crossfade(graphicsLayer{translationY})`。试过把 padding/clip/graphicsLayer 合成 Crossfade 的单条 modifier，位移完全失效（截图三帧一模一样），已回退——不要为了缩进去改这个结构。

### 56.3 撤回「单独导出私密便签」

- 删除：隐私页 ⋯ 的「导出明文副本」、导出验证对话框、`PrivatePlainBackup`（格式 + 测试）、`BackupImporter` 的 private-plain 分支与两个异常、设置页的「先设置隐私口令 / 内嵌解锁」拦截、`feature-note` 为 SAF 加的 `activity-compose` 依赖。
- 现在唯一的导出：**设置 · 数据与备份 → 导出备份**（整库 JSON；私密备忘仍是密文 + `vault` 包裹参数）。隐私页没有导出入口。
- 0.9.3 的「SAF 把 App 切后台 → 自动上锁 → 0 字节文件」坑随代码一起消失。
- ⚠️ 0.9.3 生成过的 `timetrace-private-*.json` 在 0.9.4 不再可导入；这是有意的（格式随功能撤回，未发布给真实用户）。

### 56.4 文件夹徽标

- `NoteListScreen`：`showFolderBadge = filter is All || Unfiled`；两个 `NoteCard` 调用点在具体文件夹下传 `folderName = null`。
- `NoteCompactRow` 新增 `folderName`，紧凑列表也在应显示时给一个小号文件夹名。
- 编辑页不动：仍显示所属文件夹（用户明确要求）。
- 模拟器验证：Work 文件夹内卡片无 Work 徽标；切「全部」后出现「Work」chip。

### 56.5 动态色横幅

- `core-ui/theme/Theme.kt` 新增 `LocalDynamicAccent`：`dynamicColor` 开启且 Android 12+ 时提供壁纸的 `primary`，**即使当前视觉风格是简约**（简约的 `honoursDynamicColor = false`，平时会整体忽略动态色）。
- `SyncShelfBanner`：未同步且 accent 非空 → 用 accent；否则用 error 红；0 条仍用 primary。
- 未在真机验证取色观感（模拟器默认简约、没有动态壁纸）；代码路径只有这一处分支。

### 56.6 验证

- 98 个 JVM 单测全绿（删除了 6 条明文副本测试）。
- 模拟器：慢速 swipe 的 raw/visual 日志；松手进入隐私页；空列表下拉；Work/全部 两种筛选的徽标截图；新建文件夹 → 新建便签 → 切筛选。
- 产物：`versionCode 41 → 42`，`versionName 0.9.3 → 0.9.4`，产物 `dist/TimeTrace-0.9.4-pull-feel.apk`。

## 57. 下一版待开发记录（0.9.5 起，**未实现**）

> 2026-12-12 记录，基线 v0.9.4（commit `1a88a1f`）。完整需求、现状、约束与验收见
> `docs/时迹-待开发清单（0.9.5）.md`；本节只留索引，细节以那份文件为准。

### 57.1 用户新提的四项

1. **下拉进隐私的提示**：改成“下拉接近一半时才出现”，提示文字要像**从上面往下跳出来**（位移动画，不只是淡入）。
2. **「xx 项未同步」上移**：放到**文件夹 chip 行上面**（顶栏里），做成全局一条，不在每个分类下重复。
3. **同步横幅点击同步**：当前 **没有接**——`SyncShelfBanner` 没有 `clickable`，用户点了没反应；要接 `SyncRepository.syncNow()`，带同步中/结果提示。
4. **文件夹置顶**：仅作记录，近期不实现。

### 57.2 名字对齐（用户要求）

- “tab 栏” = **底部导航栏**：`MainActivity` 的 `Scaffold(bottomBar)`，Material3 `NavigationBar` + 四个 `NavigationBarItem`。
- “添加便签那个按钮” = **FAB（悬浮操作按钮）**，`core-ui/components/FrostedFab.kt`，在 `NoteListScreen` 的 `floatingActionButton` 槽；**不是 tab 栏的一部分**。
- 顶栏 = `FrostedTopChrome`；文件夹一行 = `FolderChipRow`；同步横幅 = `SyncShelfBanner`。

### 57.3 底部导航栏样式（设置 · 样式）

> ⚠️ 2026-12-12 用户更正：这里说的“tab 栏”其实是指**右下角 FAB**（新建便签那个按钮），不是底部导航栏。要加的是**FAB 样式**（默认 / 液态玻璃），底栏不动。库的评估结论不变；尚未实现。见 §58.6。

- 计划新增“底部导航栏样式”：**默认（当前）/ 液态玻璃**（`Kyant0/AndroidLiquidGlass`）。
- 库的关键事实（详见 `docs/液态玻璃-重构评估（Backdrop）.md`）：不是 App 而是 `io.github.kyant0:backdrop`；**不提供现成底栏组件**，demo 的 `LiquidBottomTabs` 要自己抄；`2.0.2` 需要 compileSdk 37 + Kotlin 2.4，当前 AGP 9.5.3 / Kotlin 2.2.10 **走不通**，`1.0.6` 已实测可编译；`RenderEffect` 31+、`lens`/高光 33+；没有本项目的渐变带和降采样。
- 建议先做 `1.0.6` 的 A/B 原型或“融合”，默认分支不动；**FAB 是否也跟着切换待拍板**。

### 57.4 建议接手顺序

1. 同步横幅上移 + 点击同步（同一块 UI，先定位置再接 `syncNow`）。
2. 下拉提示时机 + 从上方跳出的动画。
3. 底部导航栏样式原型（先 1.0.6，不动默认）。
4. 文件夹置顶（最后；先定 `sortOrder` 还是新列）。

## 58. v0.9.5 — 顶栏同步线（可点击）+ 下拉提示到一半才弹落

> 2026-12-12。用户指定先做 57 里的第 1、2 项（同步线上移 + 点击同步；下拉提示时机 + 下落动画）；
> 同时更正“tab 栏样式”指的是 **FAB**，不是底部导航栏（只记录，本轮没做）。

### 58.1 同步线从“下拉展开的 shelf”变成顶栏的一条

- 删掉 `PrivacyPull` 的整段 shelf 机制：`SyncShelfHeight`、`shelfMaxPx`、`shelfOffset`、`shelfFraction`、`rawForShelfFull()`；`settle()` 只剩“回弹到 0”或“armed 触发”两种结局。
- 顶栏 `FrostedTopChrome(bar = …)` 的顺序变成 **TopAppBar → SyncStatusRow → FolderChipRow**；`SyncShelfBanner` 改名 `SyncStatusRow`，搬进新文件 `feature-note/SyncStatusRow.kt`。
- 只在**已配置坚果云**时出现；配置后**常显**（0 条时显示「全部已同步」）。两个理由：0 条时隐藏会让列表跟着计数上下跳 32dp；既然要“全局一条”，它就不该是个按条件出现/消失的横幅。
- 列表的内边距不再加 `shelfHeight`：`chrome.contentTopPadding` 因为顶栏被测量而自动包含这一行（种子高度从 112dp 改成 112dp + 32dp）。毛玻璃档仍是“内容从栏下滑过”，平铺档仍是“内容从栏下开始”，两种都不需要额外调整。
- 下拉手势因此**没有两段式**了：第一像素起就整张列表跟手下移（`stretchOffset = visualOffset`），armed 仍是 340dp 手指行程、松手才进入隐私页。

### 58.2 点击同步

- `NoteListScreen` 新增 `onSyncNow: suspend () -> String`；`MainActivity` 传 `{ syncRepository.syncNow().describe() }`。模块约束没破：`feature-note` 仍不依赖 `feature-sync`。
- 同步状态放在 `NoteListViewModel`（`syncing: StateFlow<Boolean>` + `syncNow(sync)`，跑在 `viewModelScope`）：放屏幕的协程会在打开便签/切 Tab 时被取消，把一次网络同步砍在半路；结果走已有的 `_messages` → snackbar。
- `SyncStatusRow`：`clickable(enabled = !syncing, onClickLabel = "立即同步")`；右侧写「立即同步」+ CloudUpload/CloudDone（这是为了修“没人知道它能点”）；同步中整行禁用、文字「正在同步…」、右侧换成 16dp 转圈。
- 验收：假账号点击 → 转圈约 1 秒 → snackbar「创建目录失败：401 Unauthorized（账号或应用密码不正确）」，计数仍 3；连点只跑一次；未配置账号时整行不存在。

### 58.3 下拉提示：到一半才出现，从上方弹落

- 新增 `PrivacyPullHintFrom = 0.5f`（走到 armed 的一半才出现）、`PrivacyPullHintFade = 0.12f`（随后 12% 里淡入）、`PrivacyPullHintDrop = 28.dp`。
- “一半”的巧合：`softness = 170dp = arm/2`，所以 raw 走到一半时列表位移恰好也是 `PrivacyPullMax/2`（120dp）——按手指还是按位移理解都是“一半”。
- `PrivacyPullHint` 在 `progress <= 0` 时**直接返回**（离开组合），再次进入时是全新组合：从上方 28dp 处开始、用 `dampingRatio = 0.42 / StiffnessMediumLow` 的弹簧落回（会稍微过冲）。减少动效时从 0 开始、动画为 snap。文案到 armed 才翻成「松开进入隐私备忘录」。
- 静态截图看不到“落”的过程，用 raw 连拍（5.2fps）抓到一帧：提示的暗色像素块在第 1 帧比最终位置高 60px，第 2 帧已到位——位移真实存在。

### 58.4 验证

- 98 个 JVM 单测全绿（本轮没有新增测试；`feature-note` 仍没有 test 源集）；`:app:lintVitalRelease` 通过。
- 模拟器（timetrace36，420dpi，`-gpu host`）：
  - 阈值左右各一张：raw 420px 空白（无提示）、raw 480px 提示淡入、raw 650px 完整提示、raw 1000px 文案翻成「松开…」；松手进入隐私页（首次显示“创建隐私空间”，截图被 FLAG_SECURE 挡成全黑）。
  - 点击同步：截到「正在同步…」+ 转圈；失败 snackbar 内容如上。
  - 把 `notes.isDirty` 清零后重启：顶栏显示「全部已同步」（黑色 primary；未同步时是动态取色的蓝）。
- Release 冒烟：安装 0.9.5、四 Tab、设置页显示「版本 0.9.5」；通知权限用 `pm grant` 规避系统弹窗坐标偏移。
- 截图：`tools/captures/v095-07-list-with-sync-row.png`（同步线位置）、`v095-08-syncing.png`（同步中）、`v095-13-sync-t27.png`（失败 snackbar）、`v095-21-pull-650.png` / `v095-22-pull-1000.png`（提示两态）、`tools/captures/burst/f1.png` 与 `f3.png`（下落两帧）。

### 58.5 产物

- `versionCode 42 → 43`，`versionName 0.9.4 → 0.9.5`，产物 `dist/TimeTrace-0.9.5-sync-line.apk`（2,267,703 B，与 0.9.4 同尺寸但 SHA-256 不同）。

### 58.6 没做的

- **FAB 样式**（默认 / 液态玻璃）：用户更正后的需求，见 §57.3 的 ⚠️；仍未实现。
- **文件夹置顶**：未实现。
- 同步线是否该在 0 条时也常显，目前的选择是“是”；如果用户觉得啰嗦，只需把 `if (syncStatus.configured)` 改成 `configured && unsynced > 0`，代价是列表会随计数跳 32dp。

## 59. v0.9.6 — 悬浮按钮（FAB）的液态玻璃样式

> 2026-12-12。用户做完 0.9.5 后追加：“对于 fab 更改也做一下吧”。这里说的 FAB 是右下角新建按钮，**不是底部导航栏**（见 §57.3 的 ⚠️ / §58.6）。

### 59.1 结果

- 设置 · 样式新增「悬浮按钮」分节：**默认** / **液态玻璃 · Beta**；持久化 `fab_style`（`FabStyle.DEFAULT` / `LIQUID_GLASS`），默认 `DEFAULT`，升级不改变现状。
- 备忘录页与待办页的 FAB 都跟随；`MainActivity` 通过 `LocalLiquidGlassFab` 把设置提供下去，`FrostedFab` 在两条渲染路径间切换。
- 默认路径**完全没动**：`FrostedFill` + 1 dp 描边 + 落位动画；简约 / Material 3 下仍是平铺按钮。
- 液态玻璃路径用 `Kyant0/AndroidLiquidGlass`（`io.github.kyant0:backdrop:1.0.6`）：`drawBackdrop` + `vibrancy()` + `blur(6dp)` + `lens(10dp, 18dp, chromaticAberration)` + `Highlight.Default`（SDF 高光环），形状沿用 `FloatingActionButtonDefaults.shape`。

### 59.2 为什么是 1.0.6，以及只依赖不抄源码

- `2.0.2` 需要 `compileSdk 37` + Kotlin 2.4，当前 AGP 9.2.1 / Kotlin 2.2.10 进不来；`1.0.6` 是普通 Android AAR，`minCompileSdk 36`，本轮重新实测可编译（见 `docs/液态玻璃-重构评估（Backdrop）.md` §4/§8）。
- 只用了库的公开 API，没有抄 demo 的 `LiquidButton`/`InteractiveHighlight`（后者依赖 2.x 的 shader API）。因此没有 `@OptIn(ExperimentalTime)`、没有 AGSL 自写文件；R8 也只需保住直接引用到的类。
- 新依赖的传递依赖只有 `io.github.kyant0:shapes:1.2.0`；release APK 从 2,267,703 B 涨到 2,284,375 B（+16.7 KB）。

### 59.3 复用已有的录制层（关键实现）

- 库原本要求用 `Modifier.layerBackdrop` 自己录一份全屏层；照做会让同一屏每帧多一次全屏离屏绘制。
- 这里写了一个 `RecordedBackdrop : Backdrop`：`drawBackdrop` 会把按钮自己的 `LayoutCoordinates` 传进来，用 `button.positionInRoot() - state.originInRoot` 把 `BackdropState` 已经录好的层平移到按钮下面再 `drawLayer`。所以取样对齐和现有 `FrostedFill` 是同一套坐标，不新增全屏层。
- `backdrop` 的 `isCoordinatesDependent = true`，让库每次绘制都把坐标传进来。

### 59.4 所有视觉档都能用：`FrostedTopChrome(forceRecording)`

- 一开始只在 毛玻璃 / 液态玻璃 档生效（只有这两档会录屏给顶栏取样）；简约（默认档）下选了也没反应，这会被当成 bug。
- 现在 `FrostedTopChrome` 多一个 `forceRecording: Boolean`：当 FAB 选了液态玻璃且系统支持时，即使当前档位本身不需要取样，也照样 `backdropSource` 录一份。代价是这一档多一次全屏离屏绘制，**只在显式选择时发生**；不选则完全回到原成本。
- `NoteListScreen` / `TodoDayScreen` 各自读 `LocalLiquidGlassFab` + `LocalVisualCapabilities`，把同一个布尔传给 `FrostedTopChrome` 和 `FrostedFab`。

### 59.5 降级与取舍

- 系统门槛：`VisualCapabilities.liquidGlass`（RenderEffect 且 API 33+）。低于门槛时 `FrostedFab` 自动走默认路径，设置页显示「液态玻璃需要 Android 13 及以上；当前系统版本下按钮保持默认样式。」
- 形状没有改成 demo 的胶囊：换形状会同时改布局、insets 与 FAB 的落位动画，不在“加一个样式开关”的范围里。
- **Material 容器必须让开**：`FrostedFab` 原来只在 `frosted`（档位有模糊半径）时把 `FloatingActionButton` 的容器设成透明。简约档 `fabBlurRadius()` 为 null，于是 Material 的白色 container + elevation 直接盖在玻璃表面上——第一版在简约档看起来是一块实心白按钮，就是这个原因。现在用 `selfDrawn = liquid || frosted` 判断容器透明与 elevation 0。
- 库的 `Shadow` 会被我们自己给表面加的形状裁剪吃掉，因此 `shadow = null`。但**发丝线要保留**（1 dp `panelBorderColor()`，和默认 FAB 同一条）：`Highlight.Default` 是白色高光环，在空白白页上它和 0.26 的 `surface` 都看不见，第一版因此只剩一个悬空的「+」；有了发丝线，按钮在纯白背景上也有边界。表面额外套一层 `graphicsLayer { clip = true; shape }`，因为库的效果链会填满整个矩形层，不裁会露出方角模糊。
- 效果顺序必须是 `vibrancy()` → `blur()` → `lens()`：`blur` 只有在 `renderEffect != null` 时才为边缘留 padding（库的 `Blur.kt`）；反过来会得到发暗的夹边。

### 59.6 验证

- 98 个 JVM 单测全绿；`:app:lintVitalRelease` 通过。
- 模拟器（Android 16 / API 36，420dpi）：
  - 默认样式与 0.9.5 截图一致；
  - 液态玻璃 + 简约：卡片文字从 FAB 下面透出且被模糊；重启后保持；
  - 液态玻璃 + 毛玻璃：生效；待办页 FAB 同样跟随；
  - 切回默认立即恢复（截图对比边框/模糊差异）；
  - 点击 FAB 进入新建页；设置页说明只在 API < 33 出现。
- Release（R8 + 资源压缩）安装后开启液态玻璃：正常渲染、可点击、进程存活，无崩溃。
- 截图：`tools/captures/v096-01-default-fab.png`（默认）、`v096-09-liquid-fab.png` + `v096-10-fab-zoom.png`（毛玻璃档）、`v096-21-minimal-scrolled.png`（简约档 + 文字从玻璃下透出）、`v096-24-liquid-persisted.png`（重启保持）、`v096-40-minimal-liquid-fixed.png`（修好透明容器后的简约档）、`v096-43-release-hairline.png`（最终 release：空白页上也有发丝线）。`v096-31-release-liquid-fab.png` 是修容器前的旧图，只用来对照“为什么会只剩一个加号”。

### 59.7 产物

- `versionCode 43 → 44`，`versionName 0.9.5 → 0.9.6`，产物 `dist/TimeTrace-0.9.6-liquid-fab.apk`（2,284,375 B）。

### 59.8 没做的

- **文件夹置顶**：仍未实现（见 §57.4 / 待开发清单第 4 项）。
- 液态玻璃 FAB 的真机观感与耗电未测（模拟器不能代表真实 GPU）；R8 只验证了能画能点，没有做长时间滚动压测。

## 60. v0.9.7（工作区实现，未构建）：同步抽屉 + 隐私提示只留 armed

> 2026-12-12。用户看过 0.9.6 后先要求“只记录”，随后改为 **“这一截可以现在直接做，但是做完不用构建新包，等下次构建一起”**。
> **代码已改、`:app:compileDebugKotlin` 通过；没有构建 APK、没有上机，版本号仍是 0.9.6 / 44。**

### 60.1 “xx 项未同步”回到抽屉

- 用户要求：**滑到最顶部后继续下拉才出现，向上滑动就收起，像抽屉一样**。
- 实现：
  - `PrivacyPull` 恢复 shelf：`shelfMaxPx = SyncStatusRowHeight`（32dp）、`shelfOffset = min(visual, shelf)`、`stretchOffset = visual - shelf`；`rawForShelfFull()` 回来；`settle()` 在抽屉过半时停到开满，否则折回 0，armed 仍触发隐私页。
  - `NoteListScreen` 的抽屉是 `TopAppBar` 与 `FolderChipRow` 之间的 `Box(height = shelfHeight, clipToBounds)`，行只在 `shelfHeight > 0` 时组合，并用 `requiredHeight(32dp)` 保持真实高度、由父 Box 裁剪——展开时文字从顶部被拉出来，而不是被压扁。
  - 位置仍在 chip 行上方，所以展开时 **chip 行和列表 inset 一起下移**。列表的 padding 由测得的 `chrome.height` 提供，因此“抽屉高度 + 列表位移 = visual”，不会双倍。
  - 首帧 seed 回到 112dp；没有坚果云时 `enabled=false`，抽屉高度 0，直接进入隐私下拉。
  - 上滑：`onPreScroll` 先消耗 raw 关抽屉，再滚列表。
- 按默认值定下的交互（用户没逐条拍板，选的是旧版行为）：
  1. 抽屉展开时列表不动，开满后列表才位移；
  2. 0 条也展开（显示「全部已同步」）；
  3. 展开后停住，只有上滑或下一次下拉才改变；
  4. **340dp 含抽屉段**（armed 点不变，列表位移约 128dp，比 0.9.5 的 160dp 略短）；
  5. 点击同步、转圈、snackbar 全部保留。

### 60.2 隐私提示只保留「松手进入隐私备忘录」

- `PrivacyPullHint` 只剩 `stretchPx` 参数，文案固定「松手进入隐私备忘录」；调用点改成 `if (pull.armed)`。
- 删除 `PrivacyPullHintFrom` / `PrivacyPullHintFade` / `hintProgress` / `armProgress` 与“继续下拉”文案：armed 之前完全没有提示。
- 28dp 弹落 + 0.42 阻尼弹簧保留；armed 出现、拉回 armed 以下离开组合（再拉会重新弹）。
- 按默认值定：在 armed 那一刻出现（不提前到 90%）；出现后仍居中在缝隙里跟随列表下移。

### 60.3 液态玻璃 FAB 的可调参数（回答用户的问题）

- 当前**没有任何一个参数暴露到设置里**；设置只有 `FabStyle.DEFAULT` / `LIQUID_GLASS`。所有数值写死在 `core-ui/components/LiquidGlassFab.kt` 与 `FrostedFab.kt`。
- 完整清单（含当前值与调大调小的效果）记在 `docs/时迹-待开发清单（0.9.5）.md` §5.1，核心是：
  - 折射：`refractionHeight = 10dp`、`refractionAmount = 18dp`、`chromaticAberration = true`、`depthEffect = false`；
  - 模糊：`blur(6dp)`（必须排在 `vibrancy()` 之后，否则夹边发暗）；
  - 高光：`Highlight.Default`（白 50%、宽 0.5dp、模糊 0.25dp、45°、falloff 1）；
  - 表面：`surface` alpha 0.26；发丝线 1dp `panelBorderColor()`（简约 0.14 / 毛玻璃 0.12 / 液态玻璃 0.24）；
  - 阴影关闭；形状沿用 `FloatingActionButtonDefaults.shape`；尺寸 56dp；API 33+ 门槛。
- 如果以后要开放 2–3 个：建议折射强度、表面浓度、高光强度；模糊半径与折射高度更像“调试选项”，不适合放进样式页。

### 60.4 状态与下一步

- **没有构建**：版本号未动（仍是 0.9.6 / 44），`dist/TimeTrace-0.9.6-liquid-fab.apk` 仍是当前产物。
- 下次构建时先验证：
  - 抽屉高度 → 顶栏测量 → 列表 padding 的联动是否有一帧滞后/跳变；
  - `requiredHeight` + 父 Box 裁剪的揭示效果是否真的像抽屉；
  - 抽屉半开时行的可点区域是否会溢出到 chips；
  - armed 提示在 340dp 处是否会被顶栏/抽屉挡住；
  - 含抽屉段的整体行程手感。
- 这些通过后再决定是否升 0.9.7 / 出包；之后只剩文件夹置顶。

## 61. 液态玻璃整体切换到 Kyant0/AndroidLiquidGlass（2026-12-15，未发版）

用户给出 `https://github.com/Kyant0/AndroidLiquidGlass`，要求把软件内原版液态玻璃样式全部换成这个仓库的样式，并允许同步修改文档。工作区已有 Git，因此本轮不重新初始化；在 `codex/replace-liquid-glass` 分支实施，仓库本地身份改为 `Xietao <xietao898022@outlook.com>`。版本号未动，仍是 0.9.6 / 44。

### 61.1 范围和实现

- 继续使用已经在项目里的 `io.github.kyant0:backdrop:1.0.6`。2.0.2 仍要求 compileSdk 37 + Kotlin 2.4，本轮没有为了视觉替换升级整套工具链；1.0.6 已包含本次需要的 `drawBackdrop`、`vibrancy`、`blur`、`lens`、SDF 高光和阴影。
- 新增 `core-ui/theme/KyantGlass.kt` 作为唯一材质出口：`KyantGlassSurface` 按 `CHROME / SELECTED_TAB / FLOATING_BUTTON` 配置效果，顺序固定为 `vibrancy → blur → lens`。原 `LiquidGlassFab.kt` 里的 `RecordedBackdrop` 移到此处并继续复用 `BackdropState`，所以顶栏、底栏、选中片和 FAB 共用一份录制，不会为每块玻璃再录整屏。
- 顶栏：`FrostedTopChrome` 在 `VisualStyle.LIQUID_GLASS` 分支不再调用 `FrostedFill`，改画库的 `drawBackdrop` 玻璃片；下角 28dp，内容高度仍由原有测量决定。
- 底栏：新增 `LiquidGlassBottomBar.kt`。液态档下是 64dp 高的悬浮胶囊，左右 16dp、底部 8dp；选中片也是库玻璃面，位置随 Tab 动画移动并遵守“减少动效”。`MainActivity` 的 `bottomBarInset` 同步改为 `72dp + 系统导航 inset`，否则最后一行会被胶囊挡住。
- FAB：主视觉档选“液态玻璃”时自动使用库表面；其他档仍可由设置里的 FAB 专用开关强制启用。液态 FAB 使用 `blur(2dp)` + `lens(12dp, 24dp)` + 表面 alpha 0.28，库自带的 SDF 高光/阴影取代了旧 1dp 描边；因此 §60.3 的 6dp / 10dp / 18dp / 0.26 / 发丝线 / 关闭阴影清单已成为历史。
- `LiquidGlassSpec` 不再保存一套会被误用的旧玻璃数字：保留 `chromeBlur != null` 仅作“这一档需要录屏”的门控，染色、旧高光、唇线和 FAB 底色归零。真实材质参数都在 `KyantGlass.kt`，旧的渐变带/半径滑杆只作用于毛玻璃。
- 设置文案移除“Beta”；视觉档和 FAB 都写清使用 AndroidLiquidGlass。API 33 以下仍自动退化到毛玻璃/原 FAB。

### 61.2 验证

- `:core-ui:compileDebugKotlin`、`:app:compileDebugKotlin`、`:app:assembleDebug` 通过。
- JVM 测试（`:app` / `:core-data` / `:core-ui` / `:feature-sync` 的 `testDebugUnitTest`）通过。
- `:app:assembleDebugAndroidTest` 与 `:app:lintDebug` 通过；15 条设备测试在 `timetrace36`（Android 16 / API 36）全部通过。
- 模拟器切到液态档后实际走过备忘录、待办、专注、统计、设置和新建笔记页：顶栏玻璃片、悬浮胶囊、选中片与 FAB 都出现，点击 Tab/新建按钮正常，日志没有崩溃。截图：`tools/captures/liquid-new-home.png`、`liquid-new-todos.png`、`liquid-new-focus.png`、`liquid-new-stats.png`。

### 61.3 限制

- 没有提版本、打 tag、构建新 Release APK；`dist/TimeTrace-0.9.6-liquid-fab.apk` 不含本轮和 §60 的工作区改动。
- 没有做真机 GPU、连续滚动帧时间或耗电测量。库仍使用平台模糊/折射，因此先前“会闪设备”的风险需要真机再确认。
- 底栏选中片按点击切换并平滑滑动，没有移植仓库 demo 的横向拖拽切 Tab；保留了本项目原来的点击导航和语义角色。

## 62. v0.9.7 — 隐私界面刷新、筛选竞态修复、线型图标与正式产物（2026-12-15）

用户要求继续优化“有些丑”的隐私界面，重点处理三点按钮弹出的界面；同时修复“在隐私回收站里快速切回备忘时短暂显示已删除条目”，并希望全应用图标改成更简约的线型、跟随动态取色。本轮把 §60（同步抽屉、隐私下拉 armed 提示）、§61（AndroidLiquidGlass 视觉档）和这些新改动一起发布为 v0.9.7。

### 62.1 隐私列表闪回：根因与修复

- **根因**：`PrivacyViewModel.notes` 原来把筛选、查询、解锁状态和排序放进同一个 `combine → flatMapLatest`。从 `TRASH` 切到 `NOTES` 时新 Room 流还没产生第一帧，`StateFlow` 仍保存上一次回收站结果，于是已删除的私密备忘短暂画进“备忘”页。切换越快，越容易看见这一帧。
- **修复**：把筛选/解锁提到外层 `flatMapLatest`；只有从“回收站”切到“备忘”时，新分支先 `clearOnSubscription()` 发一个空列表，再订阅 Room。搜索词和排序的变化留在 `NOTES` 分支内部，不会每打一个字就闪空态。
- **回归测试**：`feature-note/src/test/.../PrivacyListSwitchTest.kt` 用两个 `StateFlow` 复现 recycle-bin → notes 的 handoff，断言新查询返回前可见列表一定为空、返回后才显示新条目。

### 62.2 隐私页面相

- 新增 `core-ui/components/AppActionSheet.kt`：统一的 `ModalBottomSheet` 操作面板，每项有 Outlined 图标、标题、说明和破坏性操作的 error 容器配色。颜色全部来自 `MaterialTheme.colorScheme`，动态取色会覆盖面板、图标底和选中态。
- 隐私页顶部和私密编辑器原来的 `DropdownMenu` 三点菜单都改成这个底部面板；锁定、指纹、文件夹、归档、回收站、取消私密不再挤在小弹窗里。
- 隐私页“备忘 / 回收站”从两个 FilterChip 改成一体化分段切换，使用 `secondaryContainer / onSecondaryContainer`；搜索框改成圆角 `surfaceContainerLow`。
- 回收站条目改成独立圆角卡片，右侧直接放“恢复”和“彻底删除”两个线型按钮，取消二级三点菜单；删除按钮用 `errorContainer / onErrorContainer`。
- 创建/解锁页用 76dp primary-container 圆形图标底，FAB 改为带文字的 `ExtendedFloatingActionButton`，并显式补“新建私密备忘”语义描述。

### 62.3 线型图标与动态色

- app、note、todo、focus、stats 所有实际图标调用从 `Icons.Filled` 切到 `Icons.Outlined`；返回箭头用 `Icons.AutoMirrored.Outlined`。主 Tab 在 Material 3 底栏与 AndroidLiquidGlass 胶囊底栏也统一用 Outlined。
- `rg -g '*.kt' 'Icons\.Filled|automirrored\.filled'` 已无结果。图标不再写死黑白颜色：Material 组件继承 `LocalContentColor`，自定义玻璃底栏、隐私分段、操作面板分别读取 primary / secondaryContainer / surface 等当前动态方案。

### 62.4 验证与产物

- JVM 单测与设备端测试全部通过（新增 `feature-note` 的筛选竞态回归也通过）。
- `:app:lintDebug`、`:app:lintVitalRelease`、Debug 与 Release 构建均通过。
- 模拟器 API 36 实测：创建隐私空间、创建私密备忘、编辑器三点面板、移到回收站、回收站直接恢复/删除按钮、顶部三点面板、回收站 ↔ 备忘快速切换均正常；快速切回时不再显示已删除条目。FLAG_SECURE 使截图保持全黑，这轮用 UI 树文本/语义和 logcat 核验。
- Release 安装后启动、四个 Tab、设置页均通过；设置显示“版本 0.9.7”，logcat 无 `FATAL EXCEPTION`。
- `versionCode 44 → 45`，`versionName 0.9.6 → 0.9.7`，产物 `dist/TimeTrace-0.9.7-privacy-refresh.apk`，SHA-256 `2DF98435AB319E606FCAE19A7757A75BD39D855657CC7C9B380D2BD04413F5AF`。
- 当前分支 `codex/replace-liquid-glass`；APK 与 `keystore/` 仍不入库。

## 63. v1.0.0 — 正式版前的视觉与数据可靠性收尾（2026-12-15）

用户反馈液态玻璃有三处直接观感问题：底栏 Tab 长按会出现矩形方框，顶栏像有一圈边框而只希望保留下边线，列表在最底部继续上拉回弹时顶部「N 项未同步」会闪出一下；同时要求做一次 1.0 前检索。本轮保留现有信息架构，修掉这些可见问题和两条数据可靠性缺口，再发布 1.0.0。

### 63.1 液态玻璃与回弹

- **底栏长按方框**：`LiquidGlassBottomBar` 的 `selectable` 仍使用 Material 默认 indication，水波是一个不受胶囊形状裁剪的矩形。现在每个 Tab 仍各自持有 `MutableInteractionSource` 与完整点击/无障碍语义，但 `indication = null`；选中态由已经存在的滑动玻璃片表达。
- **顶栏整圈边框**：库的 `drawBackdrop` 默认叠加 `Highlight.Default` 与 `Shadow.Default`，它们在形状全部边界绘制。新增 `KyantGlassRole.TOP_CHROME`：只对顶栏把高光与阴影关掉，底栏仍保留默认材质；顶栏在 `onDrawFront` 里用 `drawPath` 只画底部两个 28dp 圆角和它们之间的 1dp 下边线，颜色取当前主题的 `outline`，所以动态取色和深浅色都生效。
- **底部回弹闪同步抽屉**：`PrivacyPull.settle()` 原先统一用 `dampingRatio = 0.72`，负的下拉量弹回 0 时越过零点成为正数，`shelfOffset` 因而短暂大于 0。现在回弹改为临界阻尼 `1f`，并加 `clampSettleValue` 作为最后一道同侧钳制；`PrivacyPullTest` 直接断言负向弹簧的过冲值不能进入正区。

### 63.2 数据可靠性

- **搜索历史持久化**：`SettingsRepository` 新增 `search_history_v1` DataStore 值和流；查询词逐条用 URL-safe Base64 编码，避免空格、换行或分隔符污染格式。最近 10 条、去重、重复项移到最前，`clearSearchHistory()` 真正写回；搜索页继续沿用原 UI。`SearchHistoryTest` 覆盖 Unicode/分隔符往返、去重上限和损坏项容错。
- **导入后提醒不一致**：备份替换的是 Room 待办表，但 `AlarmManager` 的 PendingIntent 独立存在；旧提醒会留在系统里，新导入的提醒则要等维护任务才注册。`BackupImporter` 现在接收 core-data 原有的 `TodoReminderScheduler` 接口，数据库事务成功后撤销导入前所有待提醒 ID，再注册备份中的待办；事务失败时不碰现存闹钟。`BackupReminderRestoreTest` 在真实 Room 内存库上验证 old → new 的完整替换。
- **备份文件 I/O**：设置页导出/导入的 ContentResolver 读写和整份 JSON 解析移到 `Dispatchers.IO`，大备份不再占用主线程。
- 设置「关于」移除已经完成的“动画”待办，避免 1.0 页内仍把已实现功能写成后续计划。

### 63.3 验证与产物

- JVM 单测 **103 条**全过（`:app` / `:core-data` / `:core-ui` / `:feature-note` / `:feature-sync`）；设备端 **16 条**在 `timetrace36`（Android 16 / API 36）全过。
- `:app:assembleDebug`、`:app:assembleRelease`、`:app:lintVitalRelease` 均通过。
- 模拟器 Debug 实测液态玻璃深浅色：顶栏只有圆角下缘的细线，没有顶部/两侧整圈边框；按住底栏 Tab 期间截图与静止画面字节数一致，没有矩形水波纹。截图：`tools/captures/v100-glass-home.png`、`v100-glass-home-dark.png`、`v100-bottom-held.png`。
- Release 安装后依次进入备忘录、待办、专注、统计、设置；设置显示“版本 1.0.0”，logcat 无 `FATAL EXCEPTION`。
- `versionCode 45 → 46`，`versionName 0.9.7 → 1.0.0`，产物 `dist/TimeTrace-1.0.0-release.apk`，**2,371,767 B**，SHA-256 `267D84EF677593E395425968FDEE22454C1F66D6E5AB9260B6E79D291F2D0166`。
- 1.0 之后仍建议按优先级补：自动本地滚动备份（含最近一份恢复入口）、文件夹置顶/排序、专注历史明细、跨天待办总览；这些都不需要继续阻塞当前 1.0 正式版。

## 64. v1.0.0 编号撤回，继续以 v0.9.8 构建（2026-12-15）

⚠️ §63 的版本号、产物名、体积与 SHA-256 记录作废；这一节只纠正版本线，§63 里的代码修复与数据可靠性结论继续有效。

- 用户决定当前仍可能有 bug 要迭代，不把这一轮直接标成 1.0。`versionName` 从刚构建的 `1.0.0` 改为 `0.9.8`，`versionCode` 保留 46，确保可以覆盖安装 0.9.7；功能代码不再改动。
- 删除 `dist/TimeTrace-1.0.0-release.apk`，重新构建签名 Release，产物改为 `dist/TimeTrace-0.9.8-polish.apk`。
- `aapt2 dump badging` 核对：`versionCode=46`、`versionName=0.9.8`；`assembleRelease` 与 `lintVitalRelease` 通过。
- 最终产物 **2,371,767 B**，SHA-256 `FFA7084802D6E78AB90A9E5B6646CF0CBEE7651D5E267132CF04FE283460B82F`。
- 功能验证沿用 §63：JVM 103 条、设备端 16 条全过；这一轮只改版本名并重新打包，没有重跑设备套件。

## 65. v0.9.9：文件夹管理与首版收尾建议（2026-12-16）

本轮按用户反馈完成文件夹入口/管理、主题调试项可见性与 FAB 到场遮罩修正，并整理 1.0 正式版的剩余候选。当前版本线继续保持 0.x，留出真实设备体验与功能收尾空间。

### 65.1 文件夹管理

- 备忘录顶栏在搜索与设置之间增加文件夹图标，进入标题为「文件夹」的独立管理页。列表显示文件夹名、公开且未归档备忘数；置顶标识位于数量左侧，动态取色开启时跟随壁纸 primary，否则继承当前主题 primary。
- 行内菜单支持置顶/取消置顶、重命名和删除；页面 FAB 新建文件夹。列表筛选 chips 仍留在备忘录页，但选中文件夹后不再显示重复名称、重命名、删除操作行。
- 置顶状态复用 `folders.sortOrder`：负数代表置顶并排在普通文件夹前，取消置顶写回 0。同步与备份原本就包含 `sortOrder`，因此没有数据库迁移或新字段。计数遵循隐私隔离，仅统计未删除、未归档、非私密备忘。

### 65.2 主题与 FAB

- 调试选项中玻璃栏的降采样、实验模式和渐变带参数仅在「毛玻璃」视觉风格下显示。简约、Material 3、液态玻璃均不读取这组旧毛玻璃渲染参数，页面给出原因提示。
- `FrostedFab` 到场动画不再对整个背景采样面做 alpha 淡入。部分 GPU 会把离屏矩形目标的透明区域合成为黑色方形；现在表面始终完整绘制，仅保留缩放和水平位移。
- Material 3 样式使用品牌色板，与简约样式的黑白纸面本来就不同。关闭动态取色时仍按应用内置的 Material 3 品牌色显示；动态取色只在 Android 12+ 且开关开启时把系统壁纸生成的 Material You 色板替换为基础色板来源。Material 3 是一套设计系统，包含颜色角色、排版、形状、组件行为与层级，不只是「动态颜色主题」。

### 65.3 1.0 正式版候选与验证

- 当前仍建议将 1.0 前的重点放在可靠性与常用闭环：真机验证指纹解锁、稳定的自动本地备份/恢复入口、跨天/未来待办总览、专注会话明细，以及备忘提醒字段是否实现或删除。桌面小组件、平板适配、日记属于可选拓展，不宜阻塞首个正式版。
- `:app:assembleRelease` 和其 Release lint 检查通过；`aapt2 dump badging` 核对 `versionCode=47`、`versionName=0.9.9`。JVM 套件的首次执行通过；后续重跑被 Windows 对 Debug 中间 `classes.jar` 的文件锁阻断。没有设备端回归测试，因此 FAB 的最终视觉效果仍需在目标 GPU/模拟器上确认。
- 产物 `dist/TimeTrace-0.9.9-folder-manager.apk`，2,371,767 B，SHA-256 `C9894F0A6C7297722F44CD72917A93D5659B50C09C1AD76C53F9FF668E529725`。

## 66. v0.9.9.1：视觉统一、专注记录与隐私口令期限（2026-12-16）

用户要求继续以 0.9.9 为主版本线迭代，并明确标识修复阶段；因此本轮版本为 v0.9.9.1 / versionCode 48。跨天待办总览暂缓。指纹当前无问题，仍保留原有指纹路径，但 72 小时口令期限到期后必须先用口令重新验证。

### 66.1 视觉语言和编辑体验

- `appTopBarColors()` 是普通页面统一顶栏颜色的出口，使用当前主题 `background` 角色；备忘录/隐私列表页仍可保留其毛玻璃或液态玻璃 chrome。普通备忘和私密备忘编辑器共享 `NoteEditorFooter` 与颜色标记行：文件夹选择位于底部，右侧实时显示标题与正文合计的有效字数，计数只包含 Unicode 字母和数字，不计空白、标点与符号。
- 文件夹管理每行采用 `surfaceContainerLow` 圆角卡片，置顶标识位于数字左侧；卡片之间留出纵向间隔。普通编辑器的三点菜单也改用 `AppActionSheet`，避免出现直角下拉层。
- **后续卡片/菜单设计标准**：独立列表项使用主题 surface 容器色，圆角建议 16–20dp；行高至少 60dp；相邻卡片垂直留白 8–12dp；内容左右内边距约 16dp。操作菜单沿用 `AppActionSheet` 的圆角底部面板和圆角操作项，使用主题语义色（含 error 角色），不另造黑色/白色固定背景，不使用直角矩形菜单。需要分组时用留白和分隔线，而不是给每层都加粗描边。
- 品牌色预设为青绿、樱花粉、薰衣草和琥珀；动态取色打开时仍由壁纸色板优先，关闭后应用所选品牌预设。樱花线稿背景是单独的可选项，线条使用当前 primary 角色的低透明度，不挡交互与正文。
- 液态玻璃底栏按下时轻微缩放，长按触发触觉反馈；FAB 长按后可看到有限范围的拖动形变，松手回弹，按钮实际点击位置不移动。原有 Fab 进场动画不再整层 alpha 淡入，以避开部分 GPU 的黑矩形采样区域。

### 66.2 专注记录、备份与口令验证

- 专注页新增历史入口，列表展示最近 100 条专注记录（不含休息段）：关联待办标题或“自由专注”、开始时间、实际分钟数，以及完成/提前结束状态。该页只读，不新增删除或编辑语义。
- 备份导入继续是全量替换。备份若带有 vault 元数据，目标设备采用备份的加密 vault 与口令；本机之前未配置口令时也不会明文落盘或重新加密现有隐私条目。由于导入属于 vault 替换，导入后首次进入必须使用备份对应的口令；生物识别需重新登记。
- DataStore 保存最近一次**成功的口令解锁**时间。连续 72 小时未用口令解锁后，隐私区锁屏页要求口令并停用指纹；成功输入口令后重新计时。首次从带 vault 的备份导入时也要求口令，以免继承错误设备上的生物识别授权。恢复码仍用于恢复口令的专用流程，不替代正常口令验证。
- `reminderAt` 作为旧数据/备份兼容字段保留，但本版不把它展示成可设置的提醒；完整功能还需要提醒时间选择、到期通知/撤销与备份恢复调度闭环，避免仅有字段却没有可靠行为。

### 66.3 验证和发布状态

- `:app:assembleDebug`、`:app:testDebugUnitTest`、`:core-data:testDebugUnitTest`、`:app:assembleRelease`、`:app:lintVitalRelease` 均通过。当前没有在线 ADB 设备，故设备端 UI、液态长按手感、指纹 72 小时期限实测待补。
- `aapt2 dump badging` 核对 `versionCode=48`、`versionName=0.9.9.1`。产物 `dist/TimeTrace-0.9.9.1-fix.apk`，2,371,771 B，SHA-256 `9B8A79FAED78A22409B7E7AC1CA4D9EB74C93D529C553AE3BAA68426D70C9D8B`。仍在 0.9.9 修复版本线，不标记为 1.0.0。

## 67. v0.9.9.2：多选操作、强调色与液态底栏拖拽（2026-12-16）

用户确认目前仍属于 bug 修复和体验优化阶段，只有用户明确说“发版 1.0.0”才进入正式版。本轮版本延续到 v0.9.9.2 / versionCode 49。

### 67.1 编辑器与主题

- 普通编辑器原先把滚动内容、文件夹选择和字数都放在同一个 `verticalScroll` 列中，短便签时 footer 会出现在页面中部。现在只让正文区域滚动，`NoteEditorFooter` 固定在可用视口底部，键盘弹起时跟随 IME 上移；隐私编辑器沿用此前正确的固定底部行为。
- 设置中的“品牌色板”更名为“主题色”。主题预设分别记录自己的强调色选择；强调色用于 Material 主色按钮/选中态、便签卡片边框与文件夹卡片边框。动态取色仍负责壁纸表面与容器，用户选的强调色独立生效。
- 文件夹和便签卡片提升到 `surfaceContainerHigh`，并用强调色低透明描边和选中底色增加与页面背景的对比。

### 67.2 多选与全局控件

- 文件夹管理页和备忘录列表的卡片/行长按进入多选，首个长按对象默认选中；后续轻触切换选中。底部操作栏顺序为置顶、删除、重命名；重命名只在单选时启用。选中期间隐藏主 Tab 导航，退出选择后恢复。
- 删除确认分别说明当前选择中的便签数和文件夹数。文件夹删除仍保留原语义：删除文件夹、其中的便签回到未分类，不删除便签内容；确认文案显示该影响。
- Liquid Glass Tab 胶囊长按后，选中玻璃片跟随手指落点，横向变宽、纵向压低；松手后切到落点 Tab 并回弹到常规尺寸。通过 haptic 给出长按反馈。
- 文件夹管理和隐私备忘新建按钮改用 `FrostedFab`，形状、尺寸、入场与位置同备忘录/待办 FAB。

### 67.3 AI 文档阅读路径

- 新增 `docs/AI-项目导航.md`：按主题、备忘、隐私、同步、专注等任务列出入口文件、模块边界和关键不变量，避免为了找一处实现顺序读取长历史。
- HANDOFF 仍保持只追加；AI 先看最新节标题，再用 `rg -n` 找相关决策，只打开关联节。根 `AGENTS.md` 的文档地图同步采用此读法。
- 卡片设计规范继续为 16–20dp 圆角、8–12dp 间距、约 16dp 内边距，并要求卡片/页面具备可辨识的亮度层差，必要时使用低透明强调色描边。

### 67.4 验证与产物

- `:app:assembleDebug`、`:app:testDebugUnitTest`、`:core-data:testDebugUnitTest` 通过。
- 设备端冒烟未完成：启动 `timetrace36` 时模拟器被 Windows 拒绝创建 `%USERPROFILE%\\.android\\emu-last-feature-flags.protobuf.lock`（权限错误 5）；启动已停止，没有改写 AVD 目录权限或尝试绕过。
- `:app:assembleRelease` 与 `:app:lintVitalRelease` 通过。`aapt2` 核对 `versionCode=49`、`versionName=0.9.9.2`。产物 `dist/TimeTrace-0.9.9.2-fix.apk`，2,388,155 B，SHA-256 `F530B84D888316DBC5E9DE728C3A940993A3AEE27FDBD8E45FF4BA05887C7170`。设备冒烟仍因 emulator 锁文件权限错误 5 未执行；版本线继续保持 0.9.9.x，不升为 1.0.0。

## 68. v0.9.9.3 视觉和交互（2026-12-21）

- 液态底栏使用稳定交互源，固定标签和命中区域。居中扩展玻璃实际尺寸以维持共享取样坐标。按下外层 103% × 108%、内层 116% × 112%，长按拖动分别为 104% × 106%、122% × 104%，额外宽度上限 24/32dp。展开 100ms，释放弹簧阻尼比 0.72、刚度 420。减少动效时不扩张。FAB 未改。
- 旧版默认强调色解析正常，但 Material 关态边框和未选项偏灰。AccentControls 统一开关和筛选；壁纸模式单独存 theme_accent_WALLPAPER。雾青、绯樱、香槟金沿用旧键，保留薰衣草。按实际风格和能力显示设置。樱花改在 tierPaper 背景上绘制，设置 Scaffold 透明，浅色 18%、深色 22%。
- 两个编辑器的正文单独避让 IME，共用信息栏按 isImeVisible 隐藏。保存和隐私逻辑不变。
- Release 经 aapt2、apksigner 和 GPU host API 36 覆盖安装验证。四个 Tab、设置、调试入口、搜索、按下、拖动、取消、松手、减少动效、四套深浅色、简约、壁纸、手动强调色往返、樱花开关、普通编辑器键盘开合已冒烟。未跑仪器套件，未覆盖真机、横屏窄屏、旧系统、系统移除动画、毛玻璃实验开关、非空列表、私密编辑、长文输入和保存回归。


## 69. v0.9.9.4 液态底栏、FAB 与消息（2026-12-21）

- `MainActivity` 按 Tab 保留收缩状态。纵向滚动只读实际消费值，智能收缩 64dp / 32dp，沉浸模式回顶展开。再次点当前 Tab 回顶。专注页从计时状态提取布尔值，暂停和休息阶段保持紧凑。
- `LiquidGlassBottomBar` 统一触摸落点，触发前可连续滑选，越界松手和系统取消放弃提交。长按原项不改形态或回顶，辅助点击沿用 Tab 语义。底栏、FAB 和提示随同一份实时几何定位，正文只在动画落定时更新底部留白。
- `KyantGlass` 用共享取样层和 1.0.6 的透镜、色散与高光。动态局部弧光由按压强度控制。独立液态 FAB 沿用页面录制层。顶栏和毛玻璃样式参数沿用旧值。
- `AppSnackbarHost` 区分胶囊普通消息、带撤销操作的圆角横幅及显式错误横幅。主 Tab 的消息移到根壳录制层外。待办顺延截图中，消息与底栏上沿间距从约 189dp 降至约 10dp。
- Debug、全模块 JVM、Release、`lintVitalRelease` 与 API 36 设备端套件通过。API 36 Pixel 6 AVD（`-gpu host`）使用薰衣草深色和合成数据。验证记录与实验边界见 [v0.9.9.4 实施方案](docs/时迹-液态玻璃底栏与消息提示（0.9.9.4）.md)。小米 14 真机待验。


## 70. 普通备忘录优化试用包

`codex/note-editor` 上的 `7124fc6` 增加 `:app:assembleEditorPreview`。产物 `app/build/outputs/apk/editorPreview/app-editorPreview.apk` 使用调试签名，应用名「时迹·试用」，应用 ID `com.timetrace.app.editorpreview`，版本 `0.9.9.4-editor-preview-optimized`（51）。继承 GlassLab 的 R8 和资源压缩，实验默认掩码为 3。正式版号、正式 APK、底栏手势和画质保持原样。

在同一台 GPU host、60 Hz 的 API 36 Pixel 6 模拟器只读实例临时用户上，已验证覆盖安装旧 `.editorpreview` 并保留外观设置。薰衣草深色、液态玻璃、系统动画 1×，空备忘和待办；每个版本重启，按备忘录 → 待办 → 专注 → 统计 → 备忘录点按，预热后测三轮，每次前重置 `gfxinfo`。合并 `framestats` 的 `Flags=0` 帧，以 `FrameCompleted - IntendedVsync` 统计 P95。

旧 Debug 为 150.6 ms，超过 100 ms 的帧为 19/178；原 GlassLab 为 41.8 ms、0/260；固定柔光 GlassLab 为 33.9 ms、0/260；优化试用包默认掩码为 38.2 ms、0/261，掩码 0 为 39.9 ms、0/261。主要差异指向 Debug 与优化构建，未隔离 R8 单因素。小米 14、120 Hz 和长列表尚未验证。复测方法见 [普通备忘录试用包](docs/普通备忘录试用包.md)。


## 71. 编辑器胶囊与三点悬浮菜单

普通与私密编辑器共用透明工具栏和胶囊材质。返回独立成圆，右侧操作与三点合在一枚胶囊，底部文件夹按钮沿用同款。普通编辑器在栏位可见时裁切正文绘制，保留滚动视口尺寸、回顶及阅读锚点。私密编辑器的胶囊只取样主题底色，私密页面继续持有 FLAG_SECURE。

普通编辑器、私密编辑器、隐私空间和备忘单选的三点入口改用按钮下缘的圆角小菜单。保留操作及原有确认，危险操作隔开；多选仅显示现有批量操作。私密弹窗使用安全窗口策略，锁定时移除。设置等非三点面板沿用原实现。

验证范围为 `:feature-note:testDebugUnitTest` 和 `:app:assembleEditorPreview`，以及 APK 包身份与调试证书核对。模拟器和真机界面留给用户验收。


## 72. 试用包输入中打开三点菜单

普通和私密编辑器在键盘可见时打开三点菜单，为本次弹窗启用 `FLAG_ALT_FOCUSABLE_IM`。菜单仍接收返回键并拦截外点，不主动清除编辑器焦点或改变选区。窗口标志只在打开时确定，原有主动收键盘后返回阅读的逻辑保持。无键盘及其他三点入口沿用原来的 PopupProperties，私密菜单在两种路径均使用安全窗口。菜单以不透明的主题表面色呈现，并收轻阴影，编辑器顶栏和底栏背景仍透明。

验证范围为 `:feature-note:testDebugUnitTest`、`:app:assembleEditorPreview` 和 APK 身份及签名核对。键盘保持、菜单返回和外点关闭的 API 36 界面行为待设备复测。

## 73. 编辑器透明栏和悬浮菜单设备复测（2026-12-28）

在 API 36 模拟器（`-gpu host`）的临时用户下，用合成中文备忘和测试隐私空间验证 §71–72。薰衣草深浅色下，正文背景延伸到两栏，长文收放工具栏时正文与按钮不重叠。四处三点入口均在按钮下方显示操作。单选时可用便签菜单，选中多条后只显示批量操作。普通编辑器的删除操作仍需确认。

修复前，输入时点三点会收起键盘，浅色菜单会透出正文。修复后，普通编辑器用返回键或点外部关闭菜单均可继续输入，两次输入的字符紧邻，撤销正常。私密编辑器输入时菜单和主窗口均有 `SECURE` 标记，关闭菜单后键盘仍在。隐私空间的立即上锁可用。13 条 feature-note JVM 用例通过。小米 14 真机和中文输入法组合输入未复测。

最终试用代码为 `cadce08`，可覆盖安装同签名的「时迹·试用」。本地留档 `app/build/outputs/apk/editor-preview/TimeTrace-0.9.9.4-editor-capsules.apk`，SHA-256 为 `6619C6E4DEDFE291311D39D4FDF865BE698AA4F67F5D1555A1022DCFDDD15BF7`。

## 2026-12-28 · 普通编辑器第七轮：键盘工具栏与纯文本列表

- 独立 `codex/note-editor` 工作树接续已有三份未完成代码：键盘工具栏、锚定上方弹菜单、纯文本列表。原液态玻璃工作区与 main/正式版均未更改。
- 普通可编辑正文有焦点且 IME 可见时显示小圆钮；选择正文自动展开，手动收起时移动选区不重复弹开。六位固定宽度，按选区切换中间两位，右侧⋮始终保留。Aa/高亮/加粗/删除线明示禁用，不插入任何格式符号。
- 勾选清单、无序/有序列表支持当前段或选中多行；同类型重复选择取消，可换类型，回车续行/空项退出。相邻有序项维护序号。当前清单项可通过⋮切换，日期及时间可插入。正文操作复用现有历史、保存、选区，组合输入进行中不执行工具操作；普通段落不被自动改写。
- 保留键盘避让：工具栏预留可见高度，保存消息位于工具栏上方，弹菜单朝上并复用保键盘配置。未扩展私密编辑器、数据库、同步或转待办。
- 验证：离线 `:feature-note:testDebugUnitTest :app:assembleEditorPreview`，新增列表、选区、组合输入、撤销/重做单测。当前未跑设备端验证；直接点清单方框未实现，使用菜单切换以免干扰原生点击/拖选/长按；Q10 4dp 段距原限制仍保留。待用户用试用包验收键盘、菜单、选区和光标表现，不构建正式版，不发布，不动 dist。

## 2026-12-28 · 第七轮补记：直接短按清单方框

- 仅在普通备忘正文已进入编辑、已聚焦且 IME 可见时，观察短按实际方框字形。以 TextLayoutResult 的字符边界命中，不把整行或相邻文本变成点击区；不消费指针事件，保留 BasicTextField 正常点击、长按、选字和滚动。拖动、长按、多指、滚动、组合输入、选区或内容变化均不触发。
- 方框切换复用原纯文本标记、独立撤销、自动保存机制，并保留原生点击后的光标位置。不主动滚动。⋮ 中的切换当前项仍可使用，阅读态/只读/私密编辑器不新增手势。
- 离线 :feature-note:testDebugUnitTest 与 :app:assembleEditorPreview 通过，新增6项命中边界、短按阈值、原文、组合输入、撤销/重做及菜单回归单测。未操作设备；真实触摸坐标、中文输入法、选择手柄及滚动待真机验证。没有修改顶栏、容器、间距、玻璃样式、正式版或主线。

## 2026-12-28 · 普通编辑器独立悬浮顶部试用

- 用户批准后从 8ba6a88 新建独立工作树与 codex/editor-floating-top 功能分支。主线、既有 editor 分支、正式产物、隐私和数据层均不修改；试用验收前不合并。Git 后续开发流程记录于 AGENTS §9。
- 删除普通编辑器满宽 TopAppBar 及顶端正文裁切，初始仍留 64dp 操作空间，滚动时正文穿过独立悬浮按钮下方。返回、更多独立成圆，阅读（置顶/调色）和编辑（撤销/重做/完成）各自保留右侧操作胶囊；长文另有可见回到开头按钮。空隙无点击层，状态提示和标题沿用现有入口、无额外重复；顶部保留系统栏避让，底部与键盘避让路径不改。
- 普通液态玻璃控件从单份正文/纸面录制层采样，悬浮控件在录制层外作为兄弟布局；私密编辑器及其他现有胶囊调用继续只采样主题底色。其他主题保留原胶囊样式。
- 离线 :feature-note:testDebugUnitTest :app:testDebugUnitTest :core-data:testDebugUnitTest :app:assembleEditorPreview 通过（27 + 15 + 79 = 121 项 JVM 测试，0 失败、0 错误、0 跳过，1m35s）。新增普通编辑器真实入口 Compose 测试阅读控件间距、更多/只读/置顶/返回，:app:compileDebugAndroidTestKotlin 通过；按约定不安装设备，不运行设备端测试。实际玻璃效果、输入法和选区、滚动命中、中低端渲染性能仍待用户真机验收。
- 试用 APK TimeTrace-0.9.9.4-editor-floating-top-preview.apk，2,473,740 B，SHA-256 9FF375552021752596BEA1317F50D7D22323ACF000B0370272EB763E047418EC；包 com.timetrace.app.editorpreview / 51 / 0.9.9.4-editor-preview-optimized，APK v2 调试签名及 16 KiB zipalign 通过，签名与既有试用一致。不构建正式 Release，不合并主线，不安装，不改 dist。


## 74. 普通编辑器键盘工具悬浮

普通备忘正文的键盘圆钮和展开胶囊使用顶部悬浮控件已有的全视口内容取样层。工具栏作为录制层的兄弟绘制，沿用键盘避让、局部固定柔光与菜单不透明表面。普通风格、私密编辑器和现有顶部控件布局保持原有实现。列表回车先检查长度和换行位置，再原位比较前后文本，普通输入不为识别回车复制正文。连续编号顺延仍由原有规则处理。中间两枚图标切换仅对新图标做 120ms 淡入，减少动效时直接切换。

验证范围为 `:feature-note:testDebugUnitTest`、`:app:assembleEditorPreview` 及试用包身份与签名校验，设备观感待验收。


## 75. 键盘工具弹窗宽度

API 36 复测发现列表菜单铺满屏宽。键盘工具的上浮菜单按内容测宽，目标为 128–280dp，窄窗口可进一步缩小，左右至少预留 8dp。文字可换行，菜单高度受按钮上方空间限制并保留滚动。普通三点菜单沿用原实现。运行备忘 JVM 测试和优化试用构建，设备视觉留待独立验收。


## 76. 普通编辑器短文键盘避让

正文进入编辑焦点时，最小可点区域按键盘和工具栏避让后的视口减去标题、日期等在正文之前的实际高度计算。短文不再强制占用 320dp 的编辑高度，正文可按真实内容延伸，滚动、光标、打字机及阅读锚点仍沿用原实现。验证范围为备忘 JVM 测试和优化试用构建。API 36 大字号及标准字号下的设备复测待验收。


## 77. 短文输入的末尾留白预算

API 36 的 1.6 倍字号复测显示，仅缩短编辑框仍会因为末尾留白而滚动。普通输入时，正文最小高度和尾部空白共用视口预算；如果正文自然行高可放下，尾部光标空间按剩余高度收缩。长文及打字机保留所需的滚动空间，未加主动回顶。验证范围为 JVM 测试与优化试用构建，设备观感待复测。

## 78. 液态玻璃浮动控件约定与独立试用验收（2026-12-28）

- [设计约定](docs/液态玻璃-浮动控件.md)已加入项目入口与玻璃手册。液态玻璃主题优先浮动控件，空隙露出原页面。小菜单保留自身可读底色。先在普通编辑器试用，其他页面、私密编辑器与正式包保持原样。
- 在 `codex/editor-floating-tools` 的 `ce17a9d` 构建 `app/build/outputs/apk/editor-preview/TimeTrace-0.9.9.4-editor-toolbar.apk`。包名 `com.timetrace.app.editorpreview`，版本 51 / 0.9.9.4-editor-preview-optimized，2,473,740 B。SHA-256 `41F91228BF127A72422E50C81D9C40B669C1222C3507472E892BA2A7597FCF5C`。试用调试签名、16 KiB 对齐和模拟器安装包哈希一致性已核验。
- 备忘、应用、数据层 JVM 测试分别为 28、15、79 项，共 122 项通过，0 失败、错误或跳过。应用设备测试源码编译通过。本轮用 API 36 模拟器的独立临时用户手动冒烟，未跑整套设备测试，未装到用户真机。
- 本轮验证了圆钮展开、选字自动展开与按钮切换、三种列表和多行转换、勾选与撤销重做、回车续行与空项退出、重启后内容保留。修复后重测菜单宽度与键盘留存，标准与 1.6 倍字号下短文标题均避开返回按钮。长文末尾能换行、继续输入和选字。模拟器截图留在本地 `build/editor-toolbar-1228/`，不入库。
- 大字号或选区靠近键盘时，小菜单可能暂时覆盖正文。下一步建议讨论菜单如何避开光标和选区手柄。小米 14、中文输入法组合输入和实际操作手感仍待真机体验。试用分支未合并。

## 79. 两级列表与悬浮排版工具试用（2026-12-29）

- 以 Gemini Neon 讨论定稿 Q20–Q48 为准：纯文本 Markdown 列表，严格两级，单项升降级，编号重排和清单主子项双向联动，分割线及批量转换，撤销重做一步完成；旧 Unicode 标记兼容。保留正文原文与既有自动保存。
- Claude Sonnet 5.5 提供初稿，Codex 原任务因额度中断，经 Dot 接手审查、备份及修复。修正缺失图标、工具圆钮默认在键盘右上、窄屏六格宽度、手动展开保持、勾选框水平触控边界；新增并修正对应设计的回归测试。
- 单篇只读锁定时不允许点勾选框；未锁定浏览态允许直接勾选。纯正文胶囊两动态位采用置灰 Aa 与置灰缩进占位。未增加待办联动、富文本实际格式、列表折叠。
- 离线运行 testDebugUnitTest、:app:compileDebugAndroidTestKotlin、:app:assembleEditorPreview。180 项 JVM 测试（app 15、core-data 79、core-ui 13、feature-note 55、feature-sync 18）全部通过，0 失败、0 跳过；Android 设备测试源码编译通过，未运行、未安装真机或模拟器。
- 本地独立试用包 dist/TimeTrace-0.9.9.4-editor-lists-preview.apk，包名 com.timetrace.app.editorpreview，版本 51 / 0.9.9.4-editor-preview-optimized，2,473,740 B；SHA-256 5B003030CE2B3AE78469D0833F6D6F3EBF14A42066710797E20BCA1FCCDC0D19；APK v2 签名及 16 KiB 对齐校验通过。
- 待真实设备验收：多级清单、光标/输入法、分割线点选与删除、窄屏和大字号、六格浮动工具拖动与收起、浏览态点勾选时键盘保持、重启保存和撤销重做。独立 codex/editor-lists 分支，不合并主分支、不推送、不公开发布。

## 80. dev 公私编辑器整合与唯一 GlassLab 试用包（2026-12-29）

测试开发统一到 `dev`（基线 `795287e`）。移除重复的 editorPreview，唯一优化测试任务为 `:app:assembleGlassLab`，沿用独立包名、R8、资源压缩和 debug 签名。未构建正式 APK，版本与 dist 保持原样。

- 按 D3–D12 复用阶段备份的模型、仓库、混合块与历史，在基线的 NoteEditorScreen 中提取 EditorCore。透明顶栏保留独立悬浮胶囊和可透传触摸的间隙。NoteOverflowMenu 保持编辑时的键盘，私密菜单使用安全窗口。复制全文输出 Markdown，私密剪贴板标为敏感。
- 顶栏、液态双胶囊底栏、键盘水滴及列表子胶囊共用正文 topBackdrop。液态模式下末尾留底栏高加 8dp，其他风格沿用裁剪。二位水滴保留拖动吸附、弹性及外滑和下滑收起，长按列表可切换三种单级列表，当前编辑会话默认勾选清单，另一位插入分割线。
- 正文按块转换搜索与公开阅读偏移，支持末尾续写、打字机和整篇撤销。沿用基线 900ms 合并窗口，结束组合输入保留文字。公开标签换行，转待办使用 todoTitle。
- 私密页不写阅读位置与只读偏好，禁止标签和转待办。保留安全窗口、取消私密确认和隐私回收站提示。返回和 Activity ON_STOP 先结算输入，仓库 prepareSave 先加密再排队。锁定清空草稿并丢弃晚到的加载结果。
- feature-note、core-data、app 三组 JVM 单测与 GlassLab 构建通过，aapt2 和 apksigner 核验通过。真机待验中文输入法、跨块光标、滚动取样、手势和后台上锁后重开。

## 81. v0.9.10 正式版发布：公私编辑器、隐私备份同步与全局悬浮顶栏（2026-12-29）

- **编辑器与备忘录体验**：公私编辑器统一收口至共享 `EditorCore` 与混合块模型（连续纯文本 + 1 级勾选清单/无序/有序列表 + 分割线），悬浮水滴工具栏保留三合一列表记忆钮与分割线。编辑器底部文件夹胶囊改为仅显示当前文件夹名（无分类显示「未分类」）。`NoteCard` / `NoteCompactRow` 对清单、无序列表与分割线做摘要符号渲染（`☐` / `☑` / `•` 并跳过 `---`），与编辑器观感对齐。备忘录与文件夹多选补齐系统返回键退出多选，备忘录多选新增批量「移动到文件夹」并修正删除确认文案；移除「转为待办」入口。
- **隐私、备份与同步可靠性**：公开同步改为专用公开查询与按上传版本确认，隔离 `isPrivate = 1`；下载校验类型与行数避免将损坏文件判为远端删除。本机导出与 WebDAV 整库备份升级为 `.zip`（兼容旧 `.json` v1/v2），支持 App 内选择云端快照预览恢复、含私密数据时恢复前强制口令验通、替换前自动写入私有留底快照与一键回滚，以及 Time Machine 梯度手动整理旧云端备份。WebDAV 连接配置改为统一草稿并在保存/测试未保存连接时要求生物识别或系统锁屏认证。普通转私密改为就地单次认证（开启指纹且未到 72 小时口令期时自动拉起指纹），支持可选自动同步撤除云端公开副本；同步冲突新增对比手选对话框。
- **视觉统一、设置整理与闪屏修复**：设置重构为「外观」与「备忘录」（去重并保留原有 DataStore key，新增编辑页日期「不显示」），清理零引用死字段 `dailyReviewReminder`。全 App 一二级页推广液态玻璃共用 `FloatingTopBar` / `FloatingScaffold`，补齐克制轻触觉与统一空态，转场改为无模糊的 97% 轻景深。修复进入/退出便签时的闪屏根因：移除 `NavHost` 上会瞬切纯黑底的 `dimUnderlay` 蒙版，改为让 `EditorCore` 与 `FloatingScaffold` 全屏绘制不透明 `tierPaper()`（同时修复编辑器 `topBackdrop` 半透明取样），并在 Tab 路由上保持稳定的 `LocalBottomBarInset`。
- **构建与验证**：`app/build.gradle.kts` 升至 `versionName = "0.9.10"` / `versionCode = 52`。全模块 JVM 单测、`:app:compileDebugAndroidTestKotlin`、`:app:lintVitalRelease`、`:app:assembleRelease` 全部通过；产物 `dist/TimeTrace-0.9.10-notes-backup.apk` 经 `aapt2` 与 `apksigner`（v2）核验通过，SHA-256 记于 `AGENTS.md`。本轮未跑仪器化测试套件；待办/专注/统计与下一阶段液态玻璃整体设计语言留待后续版本。

---

## §82 设置样式统一、全应用去底部面板与液态玻璃胶囊质感对齐（`dev`）

日期：2026-12-29

- **全应用禁止底部拉起面板（`ModalBottomSheet`）与设置页样式统一**：
  - 删除 `core-ui/components/AppActionSheet.kt`；外观页的「悬浮底栏」和「玻璃通透度」（原「底部玻璃通透度」）改为行内 Chip 与动态说明文字。
  - 在 `core-ui/components/Common.kt` 新增 `SettingsCard`、`SettingsCardDivider`、`SettingsChoiceHeader`，为 `SettingsRow` 补充文字与尾部控件间距；所有设置页统一采用分组卡片与组内细分割线，修正专注页重复分割线、补齐「最近记录」小节标题与可点击行右侧 `ChevronRight`、`ColorChoice` 改为展开/收起图标、「背景装饰」改为固定标题、补齐备忘录页排版说明。
  - 扩展 `core-ui/components/AccentControls.kt`（`AccentSlider`、`AccentButton`、`AccentTextButton`、`accentTextFieldColors`），让调试滑杆、弹窗操作与 `ConnectionDraft`（横排响应式 `FlowRow` 按钮）全面跟随 `LocalThemeAccent`。
- **液态玻璃胶囊材质统一与底栏/FAB 冻结红线**：
  - 将 `LocalBottomGlassMaterial` 上移至 `MainActivity.kt` 根壳，使清透/均衡/柔和通透度同步作用于底栏、FAB 及所有悬浮胶囊。
  - 底栏（`LiquidGlassBottomBar`）与 FAB（`FrostedFab`/`LiquidGlassFab`）在 `KyantGlass.kt` 中的光学与交互参数保持冻结不动（不启用整圈 `Highlight` 高光环，仅对 `showFixedEdgeLight` 做了圆角半径对齐）。
  - `FloatingCapsule` 默认复用 `KyantGlassRole.FLOATING_BUTTON` 的通透模糊与 24dp 折射参数，并新增非消费式按压弹性反馈（`FloatingCapsule` 与 `SelectionActionBar` 按下时沿中心对称微膨并降低遮罩透明度，减少动效时关闭）。
  - 备忘录列表 `FolderChipRow` 在液态玻璃下改为无边框同心标签（`16dp` 内丸 + `8dp` 均匀留白 = `24dp` 外胶囊）并用 `FloatingSelectedPill`（`SELECTED_TAB`）承载选中态；隐私页 `PrivacyFilterSwitch` 同样改用 `FloatingSelectedPill`；修复多选右上角 `"已选 N"` 左边距、`SelectionActionBar` 阴影裁切及 `FolderManagerScreen` 录制层缺失 `.tierPaper()`。
  - 优化 `NoteOverflowMenu`：圆角 `20dp` + 细描边 + 柔和阴影 + 锚定触发角弹性缩放展开（锁定仍立刻移出组合）。
- **设计规范沉淀与验证**：规范已同步写入 `AGENTS.md` §5.24、`docs/液态玻璃-浮动控件.md`、`docs/AI-项目导航.md` 与 `docs/液态玻璃-改造手册.md`；`dev` 上已跑通全模块 JVM 单测、`:app:compileDebugAndroidTestKotlin`、`:app:lintVitalGlassLab` 与 `:app:assembleGlassLab`。

---

## §83 液态玻璃交互深化、独立删除胶囊与文件夹栏自动收起（`dev`）

日期：2026-12-30

- **更多操作菜单（`NoteOverflowMenu`）与跨窗口玻璃取样**：
  - 在 `BackdropState` 新增 `originOnScreen` 与 `captureSnapshot(): ImageBitmap?`；`FloatingGlassMenuSurface` 通过屏幕坐标对齐的 `SnapshotBackdrop` 复用 FAB 档位通透折射（`vibrancy → blur → lens(12dp, 24dp)`，`highlight = null`），消除跨窗口 `RenderNode` 风险并补齐菜单边缘折射。
  - `NoteOverflowMenu` 将危险操作（如「删除」「移入回收站」）拆分至下方独立玻璃胶囊（单项自动 `CircleShape`，与主菜单间隔 `8.dp`、等宽对齐）；弹窗外围预留 `16.dp` 透明阴影区（并同步补偿定位偏移），解决阴影被弹窗边界裁切的问题。
- **单按钮微拖拽与滑块指示器**：
  - `FloatingCapsule` 新增 `draggable` 弹性微拖拽（`±6.dp` 位移 + 轴向微拉伸，超过 `touchSlop` 才消费事件不影响正常点击），已自动开启在 `FloatingTopBar` 返回圆钮、单项操作圆钮及编辑器独立圆钮上。
  - 备忘录列表 `FolderChipRow` 与隐私页 `PrivacyFilterSwitch` 在液态玻璃下升级为单枚平滑滑动的 `FloatingSelectedPill` 指示器（跟随 `motion.glassSelection` 与轻触觉反馈）。
- **主界面文件夹栏下滑收起至顶栏中部 + 设置开关**：
  - `FloatingTopBar` 新增可选 `middleContent` 插槽；备忘录列表下滑后第二行文件夹栏收起为顶栏中部紧凑玻璃胶囊（显示当前文件夹名 + 下拉图标），窄屏自动隐藏防挤压，点击随时展开。
  - 使用 `MutableTransitionState` 驱动第二行显隐，仅在完全展开且静止（`isIdle && currentState`）且无同步抽屉时刷新 `expandedChromeHeight`，消除点击展开时 `listTopPadding` 跳变导致的列表下移。
  - `AppSettings` / `SettingsRepository` 新增 `folderBarAutoCollapse: Boolean = true`（`folder_bar_auto_collapse`），并在「设置 → 外观 → 悬浮栏与玻璃」新增 **文件夹栏自动收起** 开关；开启时复用底栏阈值规则（`FolderBarCollapse.kt`：下滑 64dp 收起，智能收缩回滚 32dp 或回顶展开，沉浸模式仅回顶自动展开，且两种模式始终保留点击中间胶囊展开并清零累计距离）。
- **验证与协作**：本轮后半段（展开 0px 位移修复与自动收起设置）经 `team` 流程派由 Codex (`gpt-6.3-astra`) 实现并由主控复核；新增 `FolderBarCollapseTest` 5 条单测，`core-data`（82）、`core-ui`（13）、`feature-note`（56）、`app`（15）共 166 项 JVM 测试、`:app:compileDebugAndroidTestKotlin`、`:app:lintVitalGlassLab`、`:app:assembleGlassLab` 全绿，真机验收通过。底栏与 FAB 冻结红线全程未触碰。

---

## §84 隐私与普通备忘 UI 复用及二级页面对齐（`dev` 并入 `main`）

日期：2026-12-30

- **共享组件收口（`feature-note/NoteSharedUi.kt`）**：
  - 抽离 `NoteCollection`，统一 `NoteListScreen` 与 `PrivacyScreen` 的瀑布流 / 列表 / 紧凑三布局渲染，使隐私备忘一致遵循「首行作为标题」设置，保留主列表原有滚动状态、多选与文件夹栏折叠逻辑。
  - 抽离 `NoteTrashRow`，统一普通回收站（`NoteTrashScreen`）与隐私回收站的圆角卡片与恢复/彻底删除按钮。
  - 抽离 `GlassSegmentedSwitch`，统一隐私页（备忘 / 回收站）与搜索页（全部 / 备忘 / 待办）在液态玻璃下的同心滑动玻璃指示器与轻触觉反馈。
- **二级页面细节对齐**：`ArchiveScreen` 升级为同族圆角卡片；`SearchScreen` 液态标签改为无边框同心丸、搜索历史改为整行可点并接入 `AccentTextButton`；`PrivacyScreen` 创建/解锁/恢复码面板接入 `AccentButton` / `AccentTextButton` / `accentTextFieldColors()`，玻璃栏内搜索框改为轻透底色，隐私安全边界（`SecureWindowEffect`、`paperOnly = true`、`NoteOverflowMenu(secure = true)`）保持不变。
- **验证与合入**：由 Codex (`gpt-6.3-astra`) 实现并经主控复核，净减少 79 行重复代码；全模块 JVM 单测（166 项）、`:app:compileDebugAndroidTestKotlin`、`:app:lintVitalGlassLab`、`:app:assembleGlassLab` 全绿后并入 `main`。

---

## §85 隐私空便签修复、全线多选与卡片/弹窗视觉收口（`dev`）

日期：2026-12-30

- **隐私编辑器空便签懒落库**：`Routes.privateEditor(noteId: String? = null)` 与 `MainActivity` 路由支持可空 `noteId`；`PrivateEditorViewModel.load(null)` 仅在内存初始化草稿，`emptyDraft()` 守卫确保空便签退出、`onStop`、仅改颜色/置顶或点删除均不落库、不进回收站；输入实际内容后加密写入。新增 `RoutesTest` 2 条与 `EditorModelTest` 5 条单测。
- **隐私页、普通回收站与归档页长按多选**：
  - `NoteDao` / `PrivateNoteRepository` 新增 `isPrivate = 1` 限定的 `setPinned` / `setFolder`；`PrivacyScreen` 移除长按旧弹窗，接入与主列表一致的多选模式、顶部 `"已选 N"` + 单选安全玻璃菜单（含取消私密确认）与底部液态玻璃 `SelectionActionBar`，回收站更多菜单新增底部独立玻璃胶囊「清空回收站」。
  - `NoteTrashScreen` 与 `ArchiveScreen` 同步接入长按多选、顶部 `"已选 N"` 及底部 `SelectionActionBar`（回收站：批量恢复/彻底删除；归档：批量取消归档/移入回收站）。
- **卡片、搜索与弹窗视觉收口**：
  - `NoteSharedUi.kt` 抽离 `NotePreviewRow`，让隐私回收站、普通回收站、归档页统一复用 `NoteCard` 的 `panelShape()`、`panelColor(elevated = true)`、微弱强调色底染与细描边、颜色条、`notePreviewTitle` / `notePreviewSummary`（`☐`/`☑`/`•`）及横排克制线型操作按钮。
  - `SearchScreen` 接入 `LocalThemeAccent` 光标与格式化命中行摘要；`ConfirmDialog`、`FolderPickerDialog`、`FolderNameDialog` 及便签重命名弹窗统一接入 `AccentTextButton`、`accentTextFieldColors()` 与 `LocalThemeAccent`。
- **验证**：由多路 Codex (`gpt-6.3-astra`) 并行实现、主控复核；5 个模块 197 项 JVM 单测、`:app:compileDebugAndroidTestKotlin`、`:app:lintVitalGlassLab`、`:app:assembleGlassLab` 全绿，底栏与 FAB 冻结红线未触碰。


---

## §86 液态玻璃弹窗与状态栏、A+B 同步胶囊、多 Tab 视觉统一及正式版前收口（`dev`）

日期：2026-12-30

- **真实液态玻璃弹窗、丝滑单段入场与透明状态栏（`AppDialog.kt` / `NoteOverflowMenu.kt`）**：
  - 全应用弹窗统一切至 `AppDialogSurface` / `AppAlertDialog`：液态玻璃风格下基于根壳 `PageBackdropHost` 一次性快照走 `vibrancy → blur(18dp) → lens(12dp, 24dp)` + 柔霜底、无整圈高光环；非液态主题与 `secure = true` 隐私弹窗回退 100% 不透明苹果风容器。
  - 修复两段式弹出：快照采集移出 `Dialog(...)` 窗口挂载之前，首帧即用最终材质；一次性禁用系统 `windowAnimations` 与 `FLAG_DIM_BEHIND`，单条 `Animatable` 弹簧同步驱动遮罩、卡片透明度与缩放；卡片本体加 `.pointerInput(Unit) {}` 防止空白处点穿；`NoteOverflowMenu` 同步补齐锚点透明度与缩放绽放。
  - 修复打开弹窗时系统状态栏发黑：显式配置 `FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS`、透明状态栏/导航栏、禁用系统对比度强制加暗、刘海屏延展模式，并随深浅色同步 `WindowInsetsControllerCompat` 图标亮暗。
- **备忘录返回防位移、文件夹平滑收起与 A+B 同步胶囊（`NoteListScreen.kt` / `NoteListViewModel.kt` / `PrivacyViewModel.kt` / `SyncStatusRow.kt`）**：
  - 列表滚动状态托管至 ViewModel 并缓存静息顶栏高度、设置流改 `SharingStarted.Eagerly`，修复查看便签或进出设置返回后瀑布流短暂位移。
  - 文件夹栏收起改为单一 `collapseProgress` 驱动的连续缩小并上移入顶栏中段动画；新增 A+B 组合液态玻璃同步提示（A：独立居中下拉玻璃同步胶囊 + 顶栏设置图标未同步强调色小点；B：顶栏中段紧凑未同步胶囊，下滑收起文件夹时平滑淡出交接）。
- **待办、专注、统计、默认外观与设置反馈统一**：
  - 新增 `TodoDateTimeDialogs.kt` 替换原生 `DatePickerDialog` / `TimePickerDialog`；统一待办日视图/编辑器/回收站、专注页/记录页/圆环与统计页/热力图视觉样式；移除 `NoteEditorScreen` 最后一处原生 `SnackbarHost` 与原生「添加标题」`TextButton`，补齐隐私确认弹窗 `secure = true` 与颜色选板/文件夹管理行/备份冲突对比等全量遗漏弹窗。
  - 默认视觉风格切换为**液态玻璃 + 薰衣草主题色**；设置 · 关于新增「问题反馈与建议」入口（`xietao898022@outlook.com` + 模板）；设置 · 数据与备份及最近记录补充相对天数与 14 天定期备份提醒。
- **正式版前安全、清理与 8 模块全覆盖测试**：
  - `AndroidManifest.xml` 将 `android:allowBackup` 改为 `false`（本地优先且 Keystore 密钥无法随系统自动备份迁移）；删除残留空目录 `app/src/editorPreview`；清理设置页液态玻璃/FAB 旧描述中的内部库名与已移除的「高光环」字样；同步更新 `README.md` 与 `AGENTS.md`。
  - 补齐 `feature-todo`（10 项）、`feature-focus`（7 项）、`feature-stats`（6 项，并修正 `heatmapLevelOf` 在 `maxValue <= 0` 时返回 0）及 `app` `BackupRecencyTest`（5 项）JVM 单测。
- **验证**：全 8 个模块共 **253 项 JVM 单测全部通过**（app 22、core-data 86、core-ui 13、feature-note 85、feature-todo 10、feature-focus 7、feature-stats 6、feature-sync 24，0 失败 0 跳过）、`:app:compileDebugAndroidTestKotlin`、`:app:lintVitalRelease`、`:app:lintVitalGlassLab` 与 `:app:assembleGlassLab`（2,589,004 B）全绿；底栏与 FAB 冻结红线未触碰。


---

## §87 备份边界加固与正式版 v0.9.11 发布（`dev` 合入 `main`）

日期：2026-12-30

- **备份与恢复边界加固**：
  - `ImportSummary` 新增 `hasVault` 标记，`BackupImporter.restore` 改为只要备份携带 `vault`（即便 `privateNotes == 0`）就强制验证口令或恢复码，防止未验证的空 vault 意外覆盖本机隐私密钥；同步在 `SettingsScreen` 恢复预览弹窗补齐对应密码框触发条件与「恢复后再次同步会与云端公开数据合并」提示。
  - `BackupImporter.recoverPrevious` 与 `applyRestore` 共用 `reconcileReminders`，确保恢复中途被杀并在冷启动自动回滚后同样重建待办提醒。
  - `SettingsScreen` 本机导出改为通过 `dataOperations.withLock` 与恢复/同步/转私密串行化，写入失败时通过 `DocumentsContract.deleteDocument` 清理 SAF 半成品文件。
  - `BackupArchiveTest` 新增空私密含 `vault` 校验与提醒重建容错单测。
- **细节统一**：`NoteKeyboardToolbar` 选中态底色与图标/文字改为跟随 `LocalThemeAccent`。
- **正式版 v0.9.11（`versionCode = 53`）发布**：
  - 升级 `app/build.gradle.kts` 至 `0.9.11` / `53`；通过全 8 模块 JVM 单测、`:app:compileDebugAndroidTestKotlin`、`:app:lintVitalRelease`、`:app:assembleRelease`、`aapt2 dump badging` 与 `apksigner verify`（v2 签名通过），正式包归档至 `dist/TimeTrace-0.9.11-liquid-glass.apk`（体积、SHA-256 与测试数统一记录在 `AGENTS.md` §2）。
  - 提交 `dev`，通过 `--no-ff` 合入 `main` 并打标签 `v0.9.11`。


---

## §88 首个正式版 v1.0.0 发布与 Git 历史大日志清理（`dev` 合入 `main`）

日期：2026-12-30

- **开源协议合入**：从原 `origin/main` 检出 `LICENSE`（GPL-3.0-only）、`THIRD_PARTY_NOTICES.md` 与 `licenses/` 目录并纳入正式版仓库。
- **正式版 v1.0.0（`versionCode = 54`）**：经用户明确确认正式升至 `1.0.0`，通过全 8 模块 JVM 单测、`:app:compileDebugAndroidTestKotlin`、`:app:lintVitalRelease`、`:app:assembleRelease`、`aapt2 dump badging` 与 `apksigner verify`（v2 签名通过），正式产物归档于 `dist/TimeTrace-1.0.0-release.apk`（体积、SHA-256 与测试数记录在 `AGENTS.md` §2）。
- **仓库大文件历史清理与推送**：按用户确认采用方案 B，从本地 Git 历史中彻底移除早期误追踪的 `tools/logs/`（含 `emulator-install.log` 与 `sdk-packages.log`），清理悬空对象后将 `main`、`dev` 与标签 `v1.0.0` 强推同步至 GitHub 远端。
