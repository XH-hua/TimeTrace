# 工具链升级方案：为了 `backdrop 2.0.2`（完整液态玻璃）

> **本文只写方案，不动代码**。核验时间 2026-12-03；基线 = v0.8.7（AGP 9.2.1 / Kotlin 2.2.10 / compileSdk 36 / Compose BOM 2026.02.01）。
> 配套：`docs/液态玻璃-重构评估（Backdrop）.md`（要不要换、三套方案、集成兼容性）、`docs/液态玻璃-改造手册.md`（现有实现怎么改）。
> 一句话结论见 §1：**目标矩阵是明确的，但现在没有一条"稳定版"路径能走到 Kotlin 2.4——唯一的通道是预发布版 AGP。**

---

## 1. 结论（先看这段）

| 问题 | 答案 |
|---|---|
| "完整实现"到底需要什么？ | 能编译 `io.github.kyant0:backdrop:2.0.2`。它要求：**Kotlin ≥ 2.4**（元数据 2.4.0）、**compileSdk ≥ 37（minor 2）**、Compose 1.13.x、以及传递依赖 `shapes 1.2.1`（同样要 compileSdk 37）。 |
| 现在能升到吗？ | **能，但只能踩预发布**：AGP 最新稳定版 **9.5.3 捆绑的 Kotlin 仍是 2.2.10**（POM 实测），带 Kotlin 2.4.x 的只有 **AGP 9.6.0-alpha07**（POM 实测 KGP 2.4.20）。 |
| 第二个未知数 | **KSP**：现有 `2.2.10-2.0.2` 是旧式编号，KSP 现在走独立版本线（最新 `2.3.15`），**没有 2.4.x 编号**；Room 的代码生成要靠它，兼容性**未验证**。 |
| 建议 | **A（推荐）**：先不动，等 AGP 9.6 出稳定版 + KSP 明确支持 Kotlin 2.4，再按 §7 分阶段上。<br>**B**：只开一条实验分支用 `9.6.0-alpha07` 验证"能不能编过"，**不用于发版**。<br>**C**：不升级，用 `1.0.6` 拿到完整视觉，改写 60 行高光（评估文档 §12）。 |
| 升级能买到什么？ | 只有 "少改写 60 行 demo 代码 + 能用 `runtimeShaderEffect` 做渐变遮罩"。**用户可见的观感、可安装的版本覆盖，一点都不会变**（评估文档 §13）。 |

---

## 2. 目标版本矩阵

| 组件 | 现在 | 目标 | 为什么是它（依据） |
|---|---|---|---|
| **AGP** | 9.2.1 | **9.6.0-alpha07**（或等 9.6.x 稳定） | 唯一捆绑 Kotlin 2.4.x 的版本线。9.5.3 的 POM 里 `kotlin-gradle-plugin` 是 **2.2.10**，升了也到不了 2.4 |
| **Kotlin（AGP 内置）** | 2.2.10 | **2.4.20**（随 AGP） | AGP 9 自带 Kotlin，版本由 AGP 决定（AGENTS §6.4），`libs.versions.toml` 里的 `kotlin` 只负责 compose 插件 |
| **Compose 编译器插件** | `2.2.10` | **`2.4.20`** | 必须与 Kotlin 编译器同版本，否则构建直接失败 |
| **KSP** | `2.2.10-2.0.2` | **待定**（候选 `2.3.15`，需实测） | Maven 上 KSP 最新 `2.3.15`，走独立版本线，**没有 2.4.x 编号**；Room 处理器能否在 Kotlin 2.4 下工作未知 |
| **compileSdk** | 36 | **37**（`minorApiLevel = 2`） | `backdrop-android-2.0.2` 的 `aar-metadata.properties`：`minCompileSdk=37`、`minCompileMinorSdk=2` |
| **build-tools** | 36.0.0 | **37.0.0** | 库自身用 37.0.0 构建；本机未安装 |
| **Compose BOM** | 2026.02.01（ui 1.10.4） | **2026.12.00**（ui 1.13.1） | 库依赖 `org.jetbrains.compose.*:1.13.0`，Android 侧对应 androidx compose 1.13.x |
| **backdrop** | — | **2.0.2** | 目标库版本 |
| **shapes** | — | **1.2.1**（传递） | 2.0.2 依赖；自身也要求 `minCompileSdk 37` |
| **Gradle wrapper** | 9.4.1 | 先沿用，跑不通再升 | AGP 9.6 的最低 Gradle 未在文档中标注，实测优先 |
| **JDK** | 25 | **25 不变** | AGP 9 要求 JDK 17+，本机已满足 |
| **minSdk / targetSdk** | 26 / 36 | **26 / 36 不变** | 装机门槛与设备行为都不该被这次升级改变（§6） |

---

## 3. 为什么卡在 Kotlin 2.4（这是本次升级唯一不能绕的前提）

`backdrop 2.0.2` 的 `classes.jar` 里 Kotlin 元数据是 `mv=[2,4,0]`。Kotlin 编译器的规则是"最多读到自己 +1 个 minor"，2.2.10 的天花板是 2.3.0，所以实测报：

```
e: .../backdrop-api.jar!/META-INF/Glass_backdrop.kotlin_module
   Module was compiled with an incompatible version of Kotlin.
   The binary version of its metadata is 2.4.0, expected version is 2.2.0.
e: ... Class 'kotlin.Unit' was compiled with an incompatible version of Kotlin.
   The actual metadata version is 2.4.0, but the compiler version 2.2.0 can read versions up to 2.3.0.
```

- `-Xskip-metadata-version-check` 能压掉报错，但那只是把"读不了"变成"赌它读得对"，**不能作为发版方案**。
- 降到 `2.0.0`（元数据 2.3.0）虽然能被 2.2 读，但它同样要求 `minCompileSdk 37`，卡点只是从一个换成另一个。
- 结论：**Kotlin 2.4 是硬前提，而它只能随 AGP 来。**

## 4. 为什么卡在 compileSdk 37

AAR 会声明自己需要的最低编译 API，AGP 在消费依赖时会强制校验：

| 产物 | `minCompileSdk` | 备注 |
|---|---|---|
| `backdrop-android-2.0.2` | **37**（minor 2） | 主库 |
| `shapes-android-1.2.1` | **37** | 传递依赖，单独也会卡 |

所以 `compileSdk` 必须到 37，且要支持 "minor API level"（37.2）。本机现在只有 `platforms/android-36` 与 `build-tools/36.0.0`，**需要新增下载**（AGP 可自动拉，亦可 `sdkmanager "platforms;android-37" "build-tools;37.0.0"`）。

> `compileSdk` 只影响编译期；`targetSdk` 可以继续停在 36，设备覆盖面**一点不变**（`minSdk 26` 不变，可安装 99.0%，完整玻璃 68.1%）。

## 5. 为什么 Compose 要抬到 1.13

`backdrop 2.0.2` 的 Gradle module 元数据声明了 `org.jetbrains.compose.foundation/ui/ui-graphics : 1.13.0`；Android 目标解析到 androidx compose 1.13.x。当前 BOM `2026.02.01` 是 1.10.4，会被依赖冲突推高，届时会出现"库用新 API、应用侧旧 API"的混搭，所以**主动升 BOM 到 `2026.12.00`（ui 1.13.1）**，而不是靠解析器猜。

顺带影响：Compose 1.13 可能要求更高的 `activity-compose` / `lifecycle`，需要跟着看一次依赖报告。

---

## 6. 这次升级**不会**改变的东西（避免误解）

- **安卓覆盖不变**：`minSdk 26` 不动 → Android 8.0+ 全部可安装；玻璃仍要 **API 33+** 才是完整效果（API 31–32 只有模糊、26–30 无效果）。升级买的是"能编译 2.0.2"，不是"更多设备能看到玻璃"。
- **发版行为不变**：`targetSdk` 保持 36，Android 17（API 37）的适配不在这件事里。
- **视觉不会自动变好**：升级完只是"库能进来了"；真正要做的集成（底栏胶囊、顶栏形状化、insets、手势、主题、动效、取样层合并）仍然要 8–12 人日（评估文档 §5/§11）。

---

## 7. 分阶段升级步骤（每一步都能单独回归、单独回滚）

> 铁律：**一步一个提交、每步都跑全量回归、任何一步红了就停**。不要把"升工具链"和"换玻璃"放进同一个版本。

### P0 · 可行性探针（0.5 天，实验分支，不合并）
1. 新分支 `spike/toolchain-2.0.2`。
2. `libs.versions.toml`：`agp=9.6.0-alpha07`、`kotlin=2.4.20`、`ksp=2.3.15`（先按候选值试）。
3. `app/build.gradle.kts` / `core-ui/build.gradle.kts`：`compileSdk = 37`，加 `minorApiLevel`（按 AGP 9.6 的 DSL 写法）。
4. 只加依赖 `implementation("io.github.kyant0:backdrop:2.0.2")` + 一个空引用，**不改任何 UI**。
5. 跑 `.\tools\build.ps1 -Tasks ':app:assembleDebug'`。
   - ✅ 编过 → 记下实际解析到的 Kotlin/KSP 版本，进 P1。
   - ❌ 报 KSP/Room/R8 相关 → **停**，把错误原文记进 HANDOFF，回到"等 KSP 支持 2.4"。

**验收**：`assembleDebug` 成功，且 `./gradlew buildEnvironment` 里 Kotlin 实际是 2.4.x。

### P1 · 工具链落地（1–2 天，仍不改 UI）
1. 全模块跑 `:app:testDebugUnitTest`、`:core-data:testDebugUnitTest`（77 条）。
2. `:app:assembleRelease` + `:app:lintVitalRelease`：AGP 9.6 的 lint/R8 是新版本，**新检查项要逐条确认**（能否修复、是否新增抑制）。
3. 装机冒烟：启动 → 四个 Tab → 设置 → 调试选项 → 搜索 → 切一次视觉风格。
4. 记录 APK 体积、启动时间、`dumpsys gfxinfo` 基线（与 v0.8.7 对比）。

**验收**：单测全绿、lint 通过、冒烟通过、体积/帧时间偏差可解释。**此时用户看到的一切都和升级前一致。**

### P2 · 引入库、只做底栏（2–3 天）
按评估文档 §11 的 10 条清单做，重点先解决：取样层合并（别变成三份全屏录制）、`InteractiveHighlight` **不需要改写**（2.0.2 有 `RuntimeShader`，这是升级带来的唯一实惠）、API 33 gate、主题取色、`Motion` 接入。

### P3 · 顶栏 + FAB + 收尾（3–5 天）
顶栏形状化（变高 + 状态栏 inset）、四档视觉重新定位、调试选项增删参数、`BarTuningTest`/`ThemeStyleTest` 更新、文档（AGENTS §2/§5、HANDOFF 新节、改造手册参数表）。

### 回滚
- 每个阶段一个提交；P0/P1 只改构建文件，回滚 = `git revert` 单个提交。
- P2 起把新底栏放在**开关后面**（沿用 0.8.7 的"实验模式"思路），回滚 = 关开关，不需要回滚代码。

---

## 8. 风险清单（按"会不会毁掉发版"排序）

| # | 风险 | 等级 | 对策 |
|---|---|---|---|
| 1 | **只能踩 AGP 9.6.0-alpha07**（预发布构建工具） | 🔴 高 | 不用于发版；等 9.6 稳定版；alpha 只验可行性 |
| 2 | **KSP 与 Kotlin 2.4 未验证**（无 2.4.x 编号） | 🔴 高 | P0 先用 `2.3.15` 试；失败就停（Room 不能没有 KSP） |
| 3 | Room 2.8.5 的处理器在新 KSP 下行为变化 | 🟡 中 | P1 必须跑迁移测试（12 条设备测试里就有） |
| 4 | AGP 9.6 的 lint/R8 新检查导致 `lintVitalRelease` 卡住 | 🟡 中 | P1 预留一天处理 lint；必要时记录抑制理由 |
| 5 | JDK/Gradle 最低版本不满足 | 🟡 中 | P0 报错即知；Gradle wrapper 最后手段升到 AGP 要求的最低版 |
| 6 | `android.disallowKotlinSourceSets=false`（AGP 9 逃生门）在 9.6 是否还在 | 🟡 中 | P0 会立刻暴露（KSP 注册源码集时报错） |
| 7 | Compose 1.13 与 activity/lifecycle 版本错配 | 🟢 低 | P1 看 `dependencies` 报告，按提示抬 |
| 8 | 体积/性能回退 | 🟢 低 | P1 记录基线；P2 用 `dumpsys gfxinfo` 对比 |
| 9 | 升级收益极小（只省 60 行） | 🟡 中 | 见 §1：纯视觉需求根本不需要升级 |

---

## 9. 成本 / 收益 / 触发条件

| 项 | 数值 |
|---|---|
| P0 探针 | 0.5 人日 |
| P1 工具链落地 + 回归 | 1–2 人日 |
| P2 底栏 | 2–3 人日 |
| P3 顶栏 + FAB + 收尾 | 3–5 人日 |
| **合计（到"完整功能"）** | **约 7–11 人日**，其中 2–3 天纯粹在赌 alpha 工具链 |
| 收益 | 少改写 1 个 demo 文件（约 60 行）+ 可用 `runtimeShaderEffect` 做渐变遮罩 |
| 不升级的替代 | `backdrop:1.0.6`：0 工具链改动、0 新 SDK 下载、改写 60 行即可拿到同样的完整视觉（评估文档 §12.4） |

**建议的触发条件**（满足任意一条再启动 P0）：

1. AGP 9.6 **稳定版**发布，且其 POM 里的 `kotlin-gradle-plugin` 是 2.4.x；
2. KSP 发布明确支持 Kotlin 2.4 的版本（有版本号可查、有 release note）；
3. 出现"非 2.0.2 不可"的需求（例如必须自定义 AGSL 遮罩做渐进模糊），并确认 1.0.6 + 自写 shader 不可行。

在此之前：**1.0.6 足够，且不欠债。**

---

## 10. 附录：核验证据（2026-12-03，均可复现）

```text
# AGP 9.5.3 捆绑的 Kotlin（结论：还是 2.2.10）
https://dl.google.com/dl/android/maven2/com/android/tools/build/gradle/9.5.3/gradle-9.5.3.pom
  org.jetbrains.kotlin:kotlin-gradle-plugin:2.2.10
  com.google.devtools.ksp:symbol-processing-gradle-plugin:2.2.10-2.0.2

# AGP 9.6.0-alpha07 捆绑的 Kotlin（结论：2.4.20）
https://dl.google.com/dl/android/maven2/com/android/tools/build/gradle/9.6.0-alpha07/gradle-9.6.0-alpha07.pom
  org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.20

# backdrop 2.0.2 的编译要求
https://repo1.maven.org/maven2/io/github/kyant0/backdrop-android/2.0.2/backdrop-android-2.0.2.aar
  aar-metadata.properties: minCompileSdk=37, minCompileMinorSdk=2
  classes.jar Kotlin metadata: mv=[2,4,0]
  module 元数据: kotlin-stdlib 2.4.21 / compose 1.13.0 / shapes 1.2.1

# shapes 1.2.1
https://repo1.maven.org/maven2/io/github/kyant0/shapes-android/1.2.1/shapes-android-1.2.1.aar
  aar-metadata.properties: minCompileSdk=37

# 最新 Compose BOM
https://dl.google.com/dl/android/maven2/androidx/compose/compose-bom/2026.12.00/compose-bom-2026.12.00.pom
  androidx.compose.ui:1.13.1

# KSP 版本线（最新 2.3.15，无 2.4.x 编号）
https://repo1.maven.org/maven2/com/google/devtools/ksp/symbol-processing-gradle-plugin/maven-metadata.xml
```

本机环境：`platforms/` 只有 `android-36`，`build-tools/` 只有 `36.0.0` → compileSdk 37 需要新增下载。
