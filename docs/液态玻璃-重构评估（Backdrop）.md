# 评估：把液态玻璃重构成 Kyant0/AndroidLiquidGlass（Backdrop）

> **落地状态（2026-12-15）**：已按本文件方案 A 的 `io.github.kyant0:backdrop:1.0.6` 完成。视觉档「液态玻璃」的顶栏、悬浮胶囊底栏、选中片和 FAB 都改走库；仍复用 TimeTrace 的 `BackdropState` 录制层，没有为每块玻璃新增全屏录制。毛玻璃继续使用旧渐变模糊。实现、验证和限制见 `HANDOFF.md` §61；当前代码地图见 `docs/液态玻璃-改造手册.md`。下面的成本、API 与工具链结论保留为 2026-12-03 的历史评估，其中“尚未开工/需要拍板”已不再代表工作区现状。

> **本轮只做方案评估，没有改任何程序代码**。评估时间 2026-12-03；基线 = 工作区 v0.8.6（未提交）。
> 配套文档：`docs/液态玻璃-改造手册.md`（现有实现的参数与改动地图）。
> 事实核验方式见 §8（含一次真实编译实验，不是"看文档猜"）。

---

## 1. 结论（TL;DR）

| 问题 | 答案 |
|---|---|
| 那个仓库是什么？ | **不是 App，是一个库**：`io.github.kyant0:backdrop`（Apache-2.0，4.9k★）。iOS 26 风格"液态玻璃"：**离散的圆角/胶囊玻璃面 + 边缘折射（lens）+ SDF 高光环 + 内外阴影**，Compose Multiplatform。 |
| 能否直接依赖？ | **能，但不能用最新版**。最新 `2.0.2` 要求 `compileSdk 37` + Kotlin 2.4（实测报错，§8.2）；`1.0.6` 是普通 Android AAR、`minCompileSdk 36`、Kotlin 2.3 元数据，**已实测能在本项目现有工具链上编译通过**。 |
| 值不值得"完全"重构成它？ | **不建议一步到位**。它是"另一个物种"：换掉的不只是模糊算法，而是**栏的形状、位置、避让、交互和四档视觉的定位**；而且它**没有**本项目赖以生存的两个东西——渐变带、降采样抗闪烁。 |
| 建议路线 | **C（先做融合）→ 视观感再决定 A（1.0.6）**：保留现有取样+渐变带+降采样引擎，按它的思路补"按形状取样（padding）、边缘折射、SDF 高光环"；若用户要的就是"和它一模一样"的胶囊外观，再按 §6 的方案 A、§10 的第 3 步走 1.0.6。 |
| 阻塞项 | ① 会在慢滑时闪的那台设备必须参与验收（库走的就是平台高斯）；② 底栏改成浮起胶囊会动布局/insets/交互；③ 需要拍板四档视觉怎么收（§7）。 |

---

## 2. 目标仓库拆解（它到底提供了什么）

- **包名**：`com.kyant.backdrop`；文档 `kyant.gitbook.io/backdrop`；demo catalog APK 在仓库 `androidApp/release/androidApp-release.apk`（1.1 MB，装上就能看目标观感）。
- **它不提供现成组件**（最容易误解的一点）：README 原话是 "The library does not include any high-level components; you will need to create your own"。已发布的 AAR 只有 5 个包（`backdrop`/`backdrops`/`effects`/`highlight`/`shadow`），**没有** Button/Toggle/Slider/BottomTabs。那些 `Liquid*` 组件在仓库的 **demo app 模块**里（`app/src/commonMain/.../catalog/components/`，约 40 KB），是"示例代码，自己抄"；其中 `LiquidBottomTabs` 还要连带 `utils/DampedDragAnimation`、`utils/InteractiveHighlight`（约 10 KB）。抄它们能省观感调参（约 1–1.5 人日），**省不掉本项目的集成**（路由/insets/避让/档位/降级）。
- **API 骨架**（`backdrop/src/commonMain`，1.0.6 与 2.0.2 基本同构）：

| 概念 | 用法 | 作用 |
|---|---|---|
| `Backdrop` 接口 | `rememberLayerBackdrop()` / `CanvasBackdrop` / `CombinedBackdrop` / `EmptyBackdrop` | "取样源"的抽象 |
| 录制 | `Modifier.layerBackdrop(backdrop)` 挂在**内容**上 | 每帧把内容录进 `GraphicsLayer`（默认 `onDraw = { drawContent() }`） |
| 玻璃面 | `Modifier.drawBackdrop(backdrop, shape) { effects }` | 按**形状**取样、加效果链、画高光/阴影 |
| 效果 | `blur(radius)` / `lens(高, 量, depthEffect, chromaticAberration)` / `vibrancy()` / `colorControls()` / `opacity()` / `effect(任意 RenderEffect)` | 效果链 = 依次套在取样层的 `RenderEffect` 上 |
| 装饰 | `highlight: Highlight`（Default/Ambient/Plain，AGSL SDF 环）、`shadow: Shadow`、`innerShadow: InnerShadow` | 玻璃的"唇线/厚度" |
| 钩子 | `onDrawBehind` / `onDrawBackdrop` / `onDrawSurface` / `onDrawFront` / `exportedBackdrop` | 把自绘内容塞进正确的图层位置（本项目可用来画渐变带遮罩） |

- **能力门槛**（代码里写死的）：`RenderEffect` → **API 31+**；`lens` 的折射 shader、`Highlight.Default/Ambient` → **API 33+**。低于门槛时效果**静默不生效**，`drawBackdrop` 仍会把取样**原样**画出来（即：**没有模糊，也没有替代的淡出**）。
- **它没有的东西**（对本项目是硬缺口）：
  1. **渐变/渐进模糊**：官方 demo 的 progressive blur 是**自己写 AGSL 遮罩**（`ProgressiveBlurContent.kt`，且要 2.0.2 的 `runtimeShaderEffect`）。本项目"从内容进入那一边由清晰渐入重模糊"的招牌做法，库不提供。
  2. **降采样金字塔**：库的 `blur()` 直接就是平台高斯（`RenderEffect.createBlurEffect` 或 Compose `BlurEffect`）——**正是本项目在报告设备上会闪的那条路**（HANDOFF 41.7/42.1）。
  3. 边缘到边的整条栏：库的一切都围绕"一个确定形状的浮起面板"设计。

---

## 3. 现状 vs 目标（逐项对照）

| 维度 | 现在（TimeTrace v0.8.6） | Backdrop | 差异性质 |
|---|---|---|---|
| 取样 | 自己的 `BackdropState`（`GraphicsLayer`）+ `positionInRoot` 相减对齐 | `LayerBackdrop` + `LayoutCoordinates.localPositionOf`（含逆变换） | 库更稳（嵌套变换/滚动容器），迁移即收益 |
| 面板形状 | 无形状：整条栏宽的矩形，靠渐变遮罩"溶进"页面 | 必须有 `Shape`（圆角/胶囊），按形状裁剪+折射 | **视觉语言不同** |
| 模糊 | 双半径 + 遮罩渐变（薄端→重端），可切降采样金字塔 | 单一半径（可链多档），无渐变 | **本项目会丢招牌效果** |
| 边缘 | `BlurredEdgeTreatment.Rectangle`（夹边） | 录制时留 `padding = 半径`，避免夹边 | 库更干净，可单独抄（C 方案） |
| 边缘折射 | 无 | `lens()`：AGSL 沿 SDF 法线位移取样，可选色散 | 这是"液态玻璃"最像 iOS 的那一笔 |
| 高光 | 一条竖向白色渐变（`chromeHighlight`）或 1dp 唇线 | SDF 高光环（角度/衰减可调，Plus 混合） | 库明显更好 |
| 阴影 | 无（FAB 用 1dp 边框定位） | 外阴影 + 内阴影，可随按压缩放 | 库更好，但会改变卡片/栏的"浮起"观感 |
| 遮罩色 | 可配（当前两侧 α=0） | `onDrawSurface` 自绘 | 等价 |
| 降级 | <31 半透明+淡出；<33 液态→毛玻璃 | <31 效果全失效（原样清晰）；<33 无折射/高光 | **库的降级更难看**，必须自留分支 |
| 调参 | 3 个持久化 key + 2 处默认值 + 调试页 3 项 | 无（参数在代码里） | 迁移要重做调参面 |
| 依赖 | 零第三方 UI 库 | +1 库 +1 传递依赖（`io.github.kyant0:shapes`） | 可接受，但 R8/体积要过一遍 |

---

## 4. 工具链兼容性（**实测**，不是推测）

| 候选 | 发布形态 | `minCompileSdk` | Kotlin 元数据 | Compose 依赖 | 在本项目（AGP 9.2.1 / Kotlin 2.2.10 / compileSdk 36 / BOM 2026.02.01） |
|---|---|---|---|---|---|
| **2.0.2**（最新，2026-12-02） | KMP：`backdrop` + `backdrop-android` | **37**（minor 2） | `mv=[2,4,0]` | JetBrains compose 1.13.0 + stdlib 2.4.21 | ❌ **编译失败**（原文见 §8.2） |
| 2.0.1 | 同上 | 37 | 2.4 | 同上 | ❌ 同因 |
| 2.0.0 | 同上 | 37 | 2.3 | 同上 | ❌ `minCompileSdk 37` |
| **1.0.6** | **普通 AAR**（Android-only） | **36** ✅ | `mv=[2,3,0]`（2.2 编译器可读到 2.3） | androidx compose **1.10.3**（本项目 BOM 是 1.10.4） | ✅ **实测编译通过**（含 `lens`/`highlight`/`shadow`/`innerShadow` 全部符号） |

> 代价写在明处：**想用最新 2.0.2，就得把整个项目抬到 AGP 9.5.x + Kotlin 2.4.x + KSP 同步 + compileSdk 37 + Compose 1.13**——8 个模块、75 个 JVM 单测、12 条设备测试都要重新验证一遍。这条路的成本比"换玻璃实现"本身大得多。
> 用 1.0.6 则**零工具链改动**，代价是少了 2.x 的少量新 API（`runtimeShaderEffect`、`BackdropEffectScope` 的细节整理），折射/高光/阴影能力都在。

---

## 5. 如果照做：逐组件工作量（按 1.0.6）

| 组件 | 现在 | 迁移后 | 工作量 | 主要风险 |
|---|---|---|---|---|
| 底栏 | `Scaffold.bottomBar` 里 `FrostedFill` + 透明 `NavigationBar`，全宽 80dp | 浮起胶囊（圆角/间距/选中指示器），`drawBackdrop{blur+lens+vibrancy}` + highlight + 阴影 | **2–3 人日** | inset（`LocalBottomBarInset` 80dp）与各列表留白全要重算；snackbar 避让 |
| 顶栏 | `FrostedTopChrome`，全宽、高度随内容（文件夹 chip / 日期选择器）变化，含状态栏 inset | 形状化面板：要么"上方圆角、下方直角"的自定义 Shape，要么改成浮起胶囊（会挤掉 chip 行空间） | **3–4 人日** | 变高栏 + 形状裁剪 + 取样对齐（状态栏 inset）；`TopChrome.height` 是布局契约 |
| FAB | `FrostedFab`（独立取样层 + 1dp 边框） | `drawBackdrop` 胶囊 + 内/外阴影 + 按压折射（demo 的 `LiquidButton` 可直接抄） | 0.5–1 人日 | 最低，建议第一个试 |
| 卡片 | 不加模糊（AGENTS §5.10） | 库的卖点之一是"每个面板都能玻璃化"，**仍然不要给卡片上** | 0 | 若被"全都玻璃化"的观感诱惑，会踩 10.3 的性能红线 |
| 调参 | 3 key + 2 处默认 + 调试页 | 渐变带参数失效（除非自写 AGSL 遮罩）；调试页要重做或撤掉 | 1–2 人日 | `BarTuningTest` 断言、`SettingsScreenTest` 都会动 |
| 四档视觉 | 简约/M3/毛玻璃/液态玻璃，靠参数区分 | 液态玻璃 = 新观感；毛玻璃要不要也切成胶囊？不切就出现两种几何 | 1 人日（决策） | 产品定位问题，见 §7 |
| 主题擦除 | `snapshotSource` 抓整窗快照 | 不受影响（与 `LayerBackdrop` 无关，都是 `GraphicsLayer`） | 0 | — |
| 回归 | 75 JVM + 12 设备测试 | 设备测试里 `ThemeStyleTest` 需扩一条"玻璃面能画" | 0.5 人日 | — |

**合计 ≈ 8–12 人日**（不含 2.0.2 的工具链升级；那条再加 3–5 人日且是全项目风险）。

---

## 6. 三套方案

### A. 完全重构（依赖 `backdrop:1.0.6`，按 §5 全换）
- **得到**：最接近仓库 demo 的观感（折射边、SDF 高光、内外阴影、按压缩放）。
- **失去**：渐变带（除非另写 AGSL 遮罩）、降采样金字塔（**闪烁可能回归**）、现有调参面、四档之间的一致性。
- **适合**：用户明确要"就是那个样子"，且愿意接受底栏/顶栏几何与交互一起改。
- **前置条件**：会闪的设备参与验收；低 API 降级分支自己写；先在底栏做 A/B。

### B. 内联库源码（Apache-2.0，粘进 `core-ui/glass/`）
- **得到**：无依赖墙、可任意改（甚至把渐变带塞进效果链）、不怕作者升级。
- **失去**：15 个文件 / ~60 KB 要自己维护；2.0.2 源码可能用到 2.4 语法，需降级改写；升级靠手工同步。
- **判断**：只有在"要用 2.0.2 的新能力又不想升工具链"时才值得；否则 A 或 C 更省。

### C. 融合（**推荐**）：保留自家引擎，抄它的三笔
1. **取样留 padding**（`BlurEffect`/`TileMode.Clamp` 前留出半径）：消掉栏边缘"夹边"发暗，也让折射有像素可取。改动集中在 `FrostedFill` 277–417，约 30 行。
2. **SDF 高光环 / 内侧阴影**：用本项目的 `GraphicsLayer` + 一条 AGSL（API 33+，低版本回落到现有唇线/高光渐变）。约 80–120 行。
3. **胶囊/圆角形状**（可选）：把 `FrostedFill` 的矩形裁剪换成 `Shape` 裁剪 + 每端的圆角参数，就能在不换引擎的前提下做出"浮起胶囊"。
- **得到**：80% 的观感收益，0 工具链改动，0 新依赖，**保留渐变带与降采样**，随时可回退。
- **工作量 ≈ 3–5 人日**，且每一步都能单独上线、单独截图验收。

---

## 7. 需要用户拍板的事（影响方案选择）

1. **要"实现方式换掉"还是"观感换成 iOS 液态玻璃（胶囊+折射边）"？** —— 前者只有 A/B 能满足，后者 C 就能做到大半。
2. **底栏是否接受从"贴边整条"改成"浮起胶囊"？** 这会让列表留白、snackbar 避让、四个 Tab 的可点区域全变。
3. **顶栏怎么办？** 它高度会变（文件夹 chip、日期选择器），形状化之后视觉上会和底栏"两种语言"；要统一就得重排 chip 行。
4. **四档视觉保留几档？** 现在毛玻璃与液态玻璃靠"哑光 vs 通透 + 唇线/高光"区分；换成形状化玻璃后，两档的差别要重新定义（否则只是同一套的两个半径）。
5. **是否愿意为 2.0.2 升级 AGP/Kotlin/compileSdk？** 若不愿意，就必须锁 1.0.6（或内联源码）。
6. **那台会闪的设备还能测吗？** 这是硬门槛：库走平台高斯，闪不闪只有那台机器能回答。

---

## 8. 附录：本次核验的原始证据

### 8.1 Maven 侧事实（`repo1.maven.org`，2026-12-03）
- `2.0.2` 是 KMP 发布：`backdrop-2.0.2.jar`（metadata）+ `backdrop-android-2.0.2.aar`；`aar-metadata.properties` 内 `minCompileSdk=37`、`minCompileMinorSdk=2`；Gradle module 元数据里 `kotlin-stdlib 2.4.21`、`org.jetbrains.compose.* 1.13.0`、`io.github.kyant0:shapes 1.2.1`。
- `1.0.6` 是普通 AAR：`minCompileSdk=36`、`kotlin-stdlib 2.3.10`、`androidx.compose.* 1.10.3`、`shapes 1.2.0`；`classes.jar` 的 Kotlin 元数据 `mv=[2,3,0]`。
- 本项目 BOM `2026.02.01` 对应 `androidx.compose 1.10.4`（与库要求的 1.10.3 兼容，解析取高版本）。

### 8.2 编译实验（隔离的临时工程，复用本项目完全相同的工具链；**没有碰仓库代码**）
- 工程：`%TEMP%\bdspike`（AGP 9.2.1 + `org.jetbrains.kotlin.plugin.compose 2.2.10` + `compileSdk 36` + BOM 2026.02.01），一个 `SpikeGlass.kt` 只用公开 API：`rememberLayerBackdrop` / `layerBackdrop` / `drawBackdrop` / `blur` / `lens` / `vibrancy` / `Highlight.Default` / `Shadow` / `InnerShadow`。

**`backdrop:1.0.6` → 编译成功（exit 0）。**

**`backdrop:2.0.2` → 编译失败**，原文：

```
e: Incompatible classes were found in dependencies. Remove them from the classpath or use '-Xskip-metadata-version-check' to suppress errors
e: .../backdrop-api.jar!/META-INF/Glass_backdrop.kotlin_module Module was compiled with an incompatible version of Kotlin.
   The binary version of its metadata is 2.4.0, expected version is 2.2.0.
e: ... Class 'kotlin.Unit' was compiled with an incompatible version of Kotlin. The actual metadata version is 2.4.0,
   but the compiler version 2.2.0 can read versions up to 2.3.0.
```

> 结论：2.0.2 必须在 Kotlin ≥ 2.4（且 `compileSdk ≥ 37`）下才能用；`-Xskip-metadata-version-check` 只是压掉报错，不是可用方案。

### 8.3 接入时会踩的 5 个 API 细节（读源码得出，迁移前先知道）
1. **`blur()` 的 padding 有条件**：`edgeTreatment == Clamp` 且此前没有任何 effect 时**不留 padding**（会夹边）。demo 里都先 `vibrancy()` 再 `blur()`，正是靠"已有 effect"触发 padding；顺序写反就会出现边缘发暗。
2. **`lens()` 只认 `CornerBasedShape` / `RoundedRectangularShape` / `AbsoluteRoundedCornerShape`**，否则抛 `UnsupportedOperationException`（"Only RoundedRectangularShape or CornerBasedShape is supported"）。自定义 Shape 必须能给出四角半径。
3. **低版本静默失效**：API 31/33 门槛以下，效果链整体不生效，面板退化成"清晰内容的副本"，**必须自留降级分支**（现成的做法是 `chromeBlur == null` 的淡出路径）。
4. **默认装饰是两个额外图层**：`drawBackdrop` 的 `highlight`/`shadow` 默认非 null，每块玻璃面 = 取样层 + 面层 + 高光层 + 内阴影层 + 外阴影层。demo 的底栏一口气叠了 3 层玻璃面 + 3 个高光层——直接照抄到四 Tab 布局上会明显增加每帧离屏数，**必须用 `dumpsys gfxinfo` 量**。
5. **`layerBackdrop` 每帧画两遍**：`drawContent()` 到屏幕 + 录制时再 `drawContent()` 进层。这与现在的 `backdropSource` 同代价（不是新开销，但也不是免费的）。

---

## 9. 现场对照（2026-12-03 在 `emulator-5554` 上实测，非推断）

**它长什么样**：把仓库里的 demo `androidApp/release/androidApp-release.apk` 装到模拟器（包名 `com.kyant.backdrop.catalog`，已安装，可直接打开看），进 "Bottom tabs"：

- 底栏是**浮起胶囊**：左右各留 ~16dp，圆角全半径，栏内只有 blur+vibrancy，**边缘一圈折射（lens）+ 高光**，选中项是一个更亮的胶囊片；
- 关键前提：它垫在**一张彩色壁纸**上。折射、彩边、高光全靠"背后有内容可折"。

**本项目现在长什么样**（v0.8.6，同一台模拟器；档位是毛玻璃或液态玻璃——两者几何相同，截图未在设备上区分）：

- 栏是**贴边整条**，内容在栏下软掉，没有边界、没有折射、没有阴影——这是"雾面整条"的玻璃，不是"一块玻璃片"；
- 纸面是浅色渐变，**背后几乎没有结构**：把胶囊换上去，折射会几乎看不见，肉眼最先注意到的会是"栏变窄了、浮起来了"，而不是"玻璃变高级了"。

**这条对照直接决定了方案取舍**：
- 若目标只是"更像苹果的液态玻璃"，**C 方案（形状化 + 边缘折射/高光）**能拿到大部分收益，且不用动布局；
- 若目标是"和 demo 一模一样"，那本质是**换布局 + 换壁纸级背景**（栏要浮起、要给栏后面铺点有结构的东西），成本与风险都在几何和产品侧，不在模糊算法侧。

> 复现：`adb install -r androidApp-release.apk` → 打开 App → "Bottom tabs"；截图对比见本轮会话的 `catalog-bottomtabs.png` / `tt-home.png`（未入库）。

---

## 10. 建议的下一步（如果用户同意往下走）

1. **装 demo**：`androidApp/release/androidApp-release.apk` 装到模拟器，先让用户确认"是不是就要这个观感"——这是最便宜的决策方式。
2. **选 C**：先在 `FrostedFill` 里加 padding 取样（1 天，可单独提交、单独截图对比），验证边缘发暗是否消失；再加 SDF 高光环。
3. **若确认要 A**：只动**底栏**做 A/B（保留旧实现在一个分支/开关后面），在会闪的设备上各滑 30 秒；通过后再谈顶栏与四档。
4. **不要把 A 和 2.0.2 工具链升级捆在一轮**：两者风险叠加，出问题分不清是谁的。

---

## 11. 附：把 demo 组件"抄进来"的兼容性核对（2026-12-03 实测）

**先说结论**：底栏组件不是"复制一个文件"，而是一条 6 文件的依赖链，其中 **1 个文件必须改写**、**1 处要加 OptIn**；其余是"接进本项目"的契约问题（insets/手势/语义/动效/主题），不是编译问题。

### 11.1 依赖链（`LiquidBottomTabs` 拉进来的东西）

```
LiquidBottomTabs.kt            (12 KB, 组件本体)
├── LiquidBottomTab.kt          (1.7 KB)  ← LocalLiquidBottomTabScale + Role.Tab 点击项
├── utils/DampedDragAnimation.kt(5.2 KB)  ← 拖拽切 tab 的弹性动画
│   ├── utils/DragGestureInspector.kt (2.9 KB) ← inspectDragGestures
│   └── utils/Coroutines.kt            ← awaitFrame（android 实际实现用 kotlinx-coroutines-android）
├── utils/InteractiveHighlight.kt(4.8 KB)  ← 手指位置的高光；**用了 2.x 专有 API**
└── io.github.kyant0:shapes 的 `Capsule`
```

`shapes:1.2.0` 已核：`minCompileSdk=36`、Kotlin 元数据 `mv=[2,3,0]`、`Capsule` 在 —— 可用，只是多一个传递依赖。

### 11.2 实测编译错误（隔离工程，AGP 9.2.1 / Kotlin 2.2.10 / compileSdk 36 / backdrop 1.0.6）

原样复制上面 4 个文件（暂不补 DragGestureInspector/Coroutines）后：

| 错误 | 原因 | 兜底 |
|---|---|---|
| `Unresolved reference: RuntimeShader / asComposeShader / isRuntimeShaderSupported`（`InteractiveHighlight.kt` 16–18、42–43、71–81 行） | 这三个是 **2.0.0 才有的 API**，1.0.6 的 AAR 里只有 `RuntimeShaderCache`（内部类），没有 `RuntimeShader`/`asComposeShader` | **改写 `InteractiveHighlight`**：把 AGSL 高光换成径向渐变 `Brush`（或直接用库的 `Highlight`），功能等价、观感略降。**这是 1.0.6 路线唯一的必改文件** |
| `This declaration needs opt-in… @kotlin.time.ExperimentalTime`（`DampedDragAnimation.kt:131`，`Clock.System.now()`） | `kotlin.time.Clock` 在 Kotlin 2.2.10 仍是实验 API | 文件或函数加 `@OptIn(kotlin.time.ExperimentalTime::class)`（或换成 `System.nanoTime()`） |
| `Unresolved reference: inspectDragGestures / awaitFrame / position` | 少两个 demo 工具文件（`DragGestureInspector.kt`、`Coroutines.kt`） | 一起复制（`awaitFrame` 的 android 实现要 `kotlinx-coroutines-android`，本项目已有） |

> 也就是说：**抄组件 ≈ 抄 6 个文件 + 改 1 个 + 加 1 个 OptIn**，之后才是集成。若用 2.0.2 就不必改写 `InteractiveHighlight`，但 2.0.2 本身进不来（§4）。

### 11.3 接进本项目才会暴露的兼容问题（按"会不会坏"排序）

| # | 问题 | 现象 | 兜底 |
|---|---|---|---|
| 1 | **minSdk 26 的效果失效** | API 31 以下整条效果链静默不生效，胶囊变成"清晰内容的副本"（看着像块亮玻璃，里面是实景）；API 33 以下没有折射/高光环 | 按档位 gate：沿用 `chromeBlurRadius() == null` 的降级路径，`<S` 走现在的淡出/半透明 |
| 2 | **主题取色写死** | demo 用 `isSystemInDarkTheme()` + 硬编码 `0xFF0088FF`/`0xFFFAFAFA@0.4`；时迹有 `ThemeMode`（可强制浅色）、莫奈取色、四档风格 | 全部换成 `MaterialTheme.colorScheme` + 档位参数；深浅色读 `darkTheme` 参数，不能读系统 |
| 3 | **动效绕过 `Motion.kt`** | 组件内直接 `spring(1f, 300f, 0.5f)` 与 `Animatable`；「减少动效」不会生效，违反 AGENTS §5.13 | 把 spec 收进 `LocalMotion`；`reduceMotion` 时关掉拖拽弹性（或整个拖拽） |
| 4 | **布局契约变了** | `LocalBottomBarInset` 仍是 80dp，胶囊只有 56dp + 内外边距 → 列表底部留白、`AppSnackbarHost` 避让、四个 Tab 的可点区域全部错位 | 一起改：inset 常量 + 4 个列表的 padding + snackbar 偏移；`TopChrome` 侧不受影响 |
| 5 | **手势抢事件** | `DragGestureInspector` 用 `awaitFirstDown(false, PointerEventPass.Initial)` 先看 down；栏内点击/长按的时序变了；屏幕右缘的拖拽还会被系统返回手势吃掉 | 栏内只保留点击，拖拽切 tab 作为可选行为；在真机上验"点击-滑动-边缘起手"三组 |
| 6 | **无障碍/测试语义变弱** | demo 的移动指示器叠了一层 `alpha=0f` + `clearAndSetSemantics{}` 的复制行；真实项用 `Role.Tab` 但没有 `selected` 语义 | 给 `LiquidBottomTab` 补 `Modifier.selectable(selected=…, role=Role.Tab)`；`ThemeStyleTest`/`SettingsScreenTest` 跑一遍 |
| 7 | **取样层变三份** | 现在 shell 的 `backdropSource` 录一份、每个屏幕的 `FrostedTopChrome` 又录一份；库的 `layerBackdrop` 再来一份 → 同一屏每帧 3 次全屏离屏 | 先合并取样（把顶栏也收到 shell 层），再引入库；**否则性能账算不清** |
| 8 | **性能** | 每块玻璃面 = 取样层 + 面层 + 高光层 + 内/外阴影层；demo 底栏叠了 3 个面 + 拖拽动画 | `dumpsys gfxinfo` 量；`<31` 虽然效果不生效但层照样建 |
| 9 | **R8/发版** | release 开 minify + shrinkResources；库的 `consumer-rules.pro` 是空的 | 先跑 `assembleRelease` + `lintVitalRelease` + 装机冒烟，再谈观感 |
| 10 | **许可** | demo 代码是 Apache-2.0 | 抄进仓库要保留版权头并在 `NOTICE`/README 注明来源 |

> 一句话：**编译层只有 2 个坑（2.x API、ExperimentalTime），集成层有 8 个**。真正决定成败的是第 1、2、3、4、7 条——它们全是"时迹自己已有的契约"，不是库的毛病。

---

## 12. "高级特性 + 预声明 + 降级"能不能替代工具链升级？（结论：两件事要分开）

### 12.1 先分清两个"API"

| | 是什么 | 谁能感知 | 代价 |
|---|---|---|---|
| **运行时 API 级别** | 用户设备的 `Build.VERSION.SDK_INT`（26/31/33…） | 用户看得见（玻璃有没有折射） | 小，已有降级机制 |
| **构建工具链** | AGP 9.2.1→9.5.x、Kotlin 2.2.10→2.4.x、KSP、compileSdk 36→37、Compose 1.13 | 用户看不见，但**所有用户**都要承担风险 | 大，全项目 |

"在设置里提前声明、设备不支持就降级"只能覆盖第一行。它**不能**为第二行背书：工具链升级不是某个设备的能力问题，而是我们所有构建产物的风险问题。

### 12.2 运行时 API 级别：可以按你说的做，但建议把门槛定在 33

| 设备 | 现在 | 换成胶囊 + 折射后会得到 | 建议 |
|---|---|---|---|
| API 33+ | 毛玻璃 / 液态玻璃栏 | 完整效果（模糊 + 折射 + 高光环） | ✅ 启用新外观 |
| API 31–32 | 毛玻璃（有模糊） | **只有模糊、没有折射与高光环**——胶囊退化成"圆角半透明板"，比现在的渐变栏更普通 | ❌ 保留现在的栏 |
| API ≤30 | 半透明 + 淡出 | 效果链静默失效，胶囊 = 一张清晰的内容副本 | ❌ 保留现在的栏 |

关键判断：新外观的**识别点全在折射和高光环**（§9 的对照图），而它们要 API 33。所以"31–32 半残启用"是最差的选择——既没有新观感，又丢了现在的渐变带。把新几何也 gate 在 33，和现有 `Capabilities.liquidGlass`（`RenderEffect` 且 API≥33）正好同一条线，**不需要发明新规则**；声明文案也就一句：「折射玻璃需要 Android 13 及以上，当前设备显示毛玻璃栏」。

声明位置现成，不用新做页面：设置·视觉风格（`isDegradedOn` 已有降级判断）、高开销档的耗电提示对话框、`README` 的"与需求文档的差异"。加一句即可。

### 12.3 构建工具链升级：这才是"有后果"的那一半（2026-12-03 实地核对）

| 后果 | 具体 | 谁承担 |
|---|---|---|
| **本地 SDK 不够** | 只装了 `platforms/android-36` + `build-tools/36.0.0`；2.0.2 要 compileSdk 37（minor 2）→ 得装 platform 37 + build-tools 37 + AGP 9.5.3 + Compose 1.13 | 一切构建（含 CI/你的机器） |
| **KSP 可能没有 2.4 线** | 现用 `2.2.10-2.0.2`；Maven 上 KSP 最新是 `2.3.15`，**没有 2.4.x**（旧式 `<kotlin>-<ksp>` 编号也不存在）。Room 的代码生成依赖 KSP | 8 个模块里的 Room 代码生成（core-data 起步） |
| **Kotlin 版本其实由 AGP 决定** | AGP 9 自带 Kotlin（§6.4），所以"升 Kotlin"实质是"升 AGP"，`libs.versions.toml` 里的 `kotlin` 只管 compose 插件 | 全部源码编译 |
| **回归面** | 77 个 JVM 单测 + 12 条设备测试全跑；`lintVitalRelease` 会有 AGP 9.5 的新检查项（发版流程第 3 步直接卡这里）；R8/资源压缩换版本 → APK 体积与启动要重量 | 发版 |
| **收益** | 只是拿到 2.x 的新 API（`RuntimeShader`/`runtimeShaderEffect`…），能少改写 1 个 demo 文件；**和"用户能不能看到玻璃"零关系** | — |

> 结论：**运行时 gating 是产品问题，工具链升级是工程问题**。前者按你的方案做（一句声明 + 33 门槛），后者不该被"反正是高级特性"说服——它一分钱都不买用户可见的东西。

### 12.4 建议的落地组合

1. **外观**：胶囊 + 折射 **API 33+ 启用**；31 及以下保留现在的渐变栏（不做"半残胶囊"）。
2. **依赖**：用 `backdrop:1.0.6`（零工具链改动，1.0.6 已实测编译通过）；改写 `InteractiveHighlight`（约 60 行）替代 2.x 的 shader 高光。
   > "1.0.6 的完整效果"指什么：它已经导出 `drawBackdrop(shape, effects, highlight, shadow, innerShadow)` + `blur` + `lens(折射/色散)` + `Highlight.Plain/Default/Ambient`（SDF 高光环）+ `Shadow`/`InnerShadow` + `LayerBackdrop`/`CombinedBackdrop` —— **demo 里那根胶囊底栏的全部视觉组成都在**。1.0.6 缺的只是**公开的 shader API**（`RuntimeShader`/`asComposeShader`/`runtimeShaderEffect`），它只影响两件事：① demo 的"手指跟随高光"要改写；② 想自己写 AGSL 遮罩做渐进模糊时没有现成 helper（仍可绕过 `effect(android RenderEffect.createRuntimeShaderEffect(...))`，需自己加 API 33 守卫）。
3. **声明**：设置 · 视觉风格里加一行"当前设备不支持折射玻璃，显示毛玻璃栏"，只在 `SDK_INT < 33` 且用户选了胶囊档时出现。
4. **2.x / compileSdk 37**：等 KSP 出 2.4 线、且当作**独立工程**做（单独分支、单独版本号、单独回归），不要和视觉改版捆在一个提交/一个版本里。

---

## 13. 安卓版本覆盖（数据 2026-10-01，Google Play 7 天活跃设备）

> 来源：Android Studio 分发包（Google 只公布累计值，各家按累计反推单版本），转载整理见 [composables.com/android-distribution-chart](https://composables.com/android-distribution-chart)。**口径是"连过 Play 的设备"**；国行无 GMS 的设备不在样本里，且通常更新更激进，所以这是保守估计，不是时迹的真实受众分布。

### 13.1 工具链升级**不会**改变覆盖

| 升级项 | 会不会改变"能装/能看到玻璃" |
|---|---|
| `compileSdk 36 → 37` | ❌ 不影响。compileSdk 只是编译期 API 表 |
| AGP 9.2.1 → 9.5.x / Kotlin 2.2.10 → 2.4.x | ❌ 不影响。装机门槛由 `minSdk` 决定 |
| 库 `2.0.2` 的 `minSdk 21` | ❌ 不影响。项目仍是 `minSdk 26`，覆盖不变 |
| `targetSdk 36 → 37`（若跟进） | ⚠️ 只影响 Android 17 用户的实际行为（当前 0.9%），与玻璃无关 |

**结论：升级买到的是"构建期能力"，不是"设备覆盖面"。覆盖面只由 `minSdk` 与 `Build.VERSION.SDK_INT` 门槛决定。**

### 13.2 玻璃的覆盖（按现在的门槛）

| 设备区间 | 占比（同上口径） | 装得上 | 能看到什么 |
|---|---|---|---|
| **API 33+**（Android 13 及以上） | **68.1%** | ✅ | 完整效果：模糊 + 折射 + 高光环 + 内外阴影 |
| API 31–32（Android 12 / 12L） | 9.6% | ✅ | 只有模糊，没有折射和高光环（建议按 §12.2 保留现有栏） |
| API 26–30（Android 8–11） | 22.3% | ✅ | 效果链静默失效，只能走现有半透明 + 淡出 |
| API ≤25 | 1.0% | ❌（`minSdk 26`） | 装不上 |

累计：`minSdk 26` → 可安装 **99.0%**；能看到完整玻璃 → **68.1%**；能至少看到模糊 → **77.7%**。

### 13.3 对"先做完基础功能再考虑"的判断

- 现在不做玻璃，**一点技术债都不欠**：改动面全部在 `core-ui` 的 4 个文件里，`docs/液态玻璃-改造手册.md` 已把参数与陷阱写死，隔几个月再接手成本不变。
- 真要动的那天，最便宜的决策点仍然是"装 demo 看一眼"+"底栏 1 天 A/B 试装"（§10），不是先升级工具链。
- 覆盖率不构成理由：68% 已经不是小众，而且这个 App 是自用/侧载为主，实际受众就是你自己那几台设备——**先问"你自己那台主力机是不是 33+"**，比看大盘百分比有用。
