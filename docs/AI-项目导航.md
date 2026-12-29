# TimeTrace AI 项目导航

这份索引为 AI 协作者压缩查找路径。先读根目录 [`AGENTS.md`](../AGENTS.md) 获取当前版本、构建方式、禁止破坏的约束和待办；之后按任务只读对应页面，不要把完整历史文档塞进上下文。

## 任务入口

| 任务 | 先看 | 常见实现入口 |
|---|---|---|
| 主题、颜色、玻璃、FAB、动效 | `AGENTS.md` §5、`docs/液态玻璃-改造手册.md` | `core-ui/theme/Theme.kt`、`Styles.kt`、`KyantGlass.kt`、`Backdrop.kt`、`Motion.kt`、`core-ui/components/FrostedFab.kt` |
| 备忘录列表、编辑、文件夹、搜索 | 本文的模块边界与 §5 隐私约束 | `feature-note/`；数据操作在 `core-data/repository/NoteRepository.kt`、`FolderRepository.kt` |
| 隐私、指纹、口令、加密 | `docs/时迹-隐私加密方案.md`（必须看） | `core-data/security/`；隐私页面在 `feature-note/` |
| 备份、恢复、Room 迁移 | `AGENTS.md` §5/§6，按需看 HANDOFF 对应条目 | `core-data/backup/`、`core-data/local/`、`SettingsScreen.kt` |
| 待办、提醒、回收站 | `AGENTS.md` §5 第 5/6 条 | `feature-todo/`，调度器实现位于该模块 |
| 专注与记录 | `AGENTS.md` §3 | `feature-focus/`；会话查询在 `FocusSessionDao` / `FocusRepository` |
| 坚果云同步 | `AGENTS.md` §3/§5 第 19 条 | `feature-sync/` 与 `app/MainActivity.kt` 的注入边界 |
| 历史决策 / 故障根因 | 先 `rg -n "关键词" HANDOFF.md`，只打开命中条目 | HANDOFF 按 § 编号追加，禁止重写旧节 |

## 模块边界

- `app`：导航、Activity、应用级 DI 与设置页；依赖各 feature。
- `core-data`：Room、DataStore、仓库、安全、备份；不依赖 UI。
- `core-ui`：主题、玻璃采样、共用 Compose 控件。
- `feature-*`：自己的屏幕与 ViewModel；通过构造函数接收仓库，不反向依赖 `app`。
- `feature-note` 不依赖 `feature-sync`；同步由 app 传入 suspend lambda。

主路径为 `Compose → ViewModel → Repository → Room/DataStore/系统服务`。新业务优先把写入语义放入仓库，再让屏幕调用 ViewModel；不要从 Composable 直接操作 DAO 或系统存储。

## 必须保留的数据与安全约束

- 公开备忘查询始终排除 `isPrivate = 1`；私密明文只在解锁后的内存中。
- 删除统一软删除；文件夹删除只删除文件夹，并将公开便签改为未分类。
- 备份导入是整库替换；私密数据仍是密文，并由备份 vault 参数保护。
- 待办提醒由 `TodoReminderScheduler` 统一调度；写路径和备份恢复都要维护闹钟。
- 不将搜索切换到 FTS；不为列表卡片增加背景模糊。
- 版本号只改 `app/build.gradle.kts`；0.9.9 修复阶段按 `.1`、`.2` 延续，只有用户明确提出发版 1.0.0 才能升主版本。

## UI 约定

- 使用 Material 语义颜色与 `LocalThemeAccent`；不写死黑白主题色。开关、筛选 Chip、滑杆、按钮和输入框焦点色统一走 `AccentControls.kt`。
- 普通信息卡片与设置分组卡片（`SettingsCard`）使用 16–20dp 圆角、至少 60dp 行高、8–12dp 卡片间距、约 16dp 水平内边距。卡片与底色要有可辨识的明度差；必要时加低透明强调色描边。
- **禁止使用底部拉起面板（`ModalBottomSheet`）**：设置项单选统一用行内 Chip 或行内折叠展开，三点操作统一用锚定按钮的 `NoteOverflowMenu`，多选使用长按进入、明确选中态和固定底部胶囊操作栏 `SelectionActionBar`。
- **液态玻璃胶囊规范**：所有悬浮胶囊与圆钮控件在液态玻璃下统一通过 `KyantGlassSurface` 呈现与底栏 / FAB 一致的玻璃折射与边缘高光（`showFixedEdgeLight = true`，不叠扁平边框），并共享根壳提供的 `LocalBottomGlassMaterial` 通透度设置；滚动内容区卡片不逐卡做模糊。
- 壁纸和预设的强调色偏好由 `AppSettings.accentKey` 区分；主题色/强调色由 `Theme.kt` 提供；玻璃表面只从共享 backdrop 录制层取样（且录制节点内必须带 `.tierPaper()`）。
- 普通与隐私备忘编辑器共享 EditorCore；隐私页可以保留独立列表布局。

## 验证与文档维护

- 用户明确允许测试时，用根 `tools/build.ps1`；测试范围按改动选择，不要为无关模块扩大。
- release 版本须核对 `aapt2 dump badging`；APK 放 `dist/`，不得提交 APK/签名材料。
- 改实现时同步更新 `AGENTS.md` 的当前状态和 `HANDOFF.md` 的最新追加节；HANDOFF 保持历史追加，不全文重排。
- 不用 PowerShell `Get-Content`/`Set-Content` 改中文文件；使用补丁编辑，或以字节安全的工具做定点操作。
