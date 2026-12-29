package com.timetrace.core.data.settings

import com.timetrace.core.data.model.NoteSort

/** How the app picks between light, dark and the system theme. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Note list presentation, switchable from the memo screen. */
enum class NoteLayout { WATERFALL, LIST, COMPACT }

/**
 * How the floating new-memo button is drawn. Persisted by name, so entries may be added
 * but an existing name must not change.
 *
 * [LIQUID_GLASS] is opt-in and only renders where the device and the current visual tier
 * can feed it a recorded backdrop (Android 13+, 毛玻璃/液态玻璃); everywhere else the
 * button keeps the [DEFAULT] look rather than showing a clear rectangle.
 */
enum class BottomGlassClarity {
    CLEAR, BALANCED, SOFT;

    companion object {
        fun fromPreference(value: String?): BottomGlassClarity =
            entries.firstOrNull { it.name == value } ?: BALANCED
    }
}

enum class FloatingBarMode { SMART, IMMERSIVE;
    companion object {
        fun fromPreference(value: String?): FloatingBarMode =
            entries.firstOrNull { it.name == value } ?: SMART
    }
}

enum class FabStyle { DEFAULT, LIQUID_GLASS }

/**
 * Visual style tier; heavier effects are reserved for capable devices. The name is
 * persisted in DataStore, so entries may be added but an existing name must not change.
 */
enum class VisualStyle { MINIMAL, MATERIAL3, GLASS, LIQUID_GLASS }

/**
 * What happens when a pomodoro phase ends.
 *
 * A plain boolean could not express the middle case, which is the one most people
 * want: roll straight into the break, but wait for a tap before the next focus round.
 */
/** Which timestamp a memo card prints in the list. */
enum class NoteBodyLayout(val fontSizeSp: Int, val lineHeightSp: Int, val horizontalPaddingDp: Int) {
    COMPACT(16, 24, 16),
    BALANCED(17, 28, 20),
    ROOMY(18, 32, 22);

    companion object {
        fun fromStored(value: String?): NoteBodyLayout = entries.firstOrNull { it.name == value } ?: BALANCED
    }
}

enum class NoteListTime {
    /** 修改时间 — what the list has always shown. */
    UPDATED,

    /** 创建时间 — stable, so cards do not jump around while you write. */
    CREATED
}

/** Which timestamps the note editor prints under the title. */
enum class NoteDateDisplay {
    /** 创建于 … · 修改于 … */
    BOTH,

    /** 创建于 … only. */
    CREATED,

    /** 修改于 … only. */
    MODIFIED,
    NONE
}

enum class FocusFlow {
    /** Focus ends -> its break starts by itself. The next focus waits for a tap. */
    AUTO_BREAK,

    /** Every phase waits for a tap. */
    MANUAL,

    /** The whole cycle runs hands-free until stopped. */
    AUTO_ALL
}

/**
 * The frosted bars' rendering numbers.
 *
 * 调试选项 only exposes two of them since 0.8.3 — the two ramp widths and the blur
 * implementation — but the whole record is what the bars draw with, and 恢复默认值 writes
 * [DEFAULTS] back.
 *
 * Units: radii are dp, alphas are 0..1, ramp fractions are the share of the bar's height the
 * blur gradient covers (0..1).
 *
 * **The tint alphas are 0 (0.8.6), the FAB's included (0.8.7).** Chrome is pure blur: no
 * colour wash between the sample and the eye. Consequence worth knowing before touching the
 * ramps: the ramp fades the sample out toward the edge content enters through, so near that
 * edge the live, sharp pixels show through. A wide ramp therefore reads as "the bar is
 * transparent at its enter edge" — a scrim used to hide that.
 *
 * Two complete sets exist, and the experimental switch picks between them:
 *
 * - [DEFAULTS] — the shipping one: a wide gradient on both bars (80% top / 70% bottom) and
 *   the heavy ends the user settled on (15 / 45 dp).
 * - [EXPERIMENTAL] — "no gradient at all": one short 10% ramp, both bars the same numbers,
 *   the heavy end pulled back to 25 dp so content is still visible through the frost. Chosen
 *   in 调试选项 · 实验模式.
 *
 * Both are measured from the same units and both drive the same rendering path; the switch
 * only swaps which record reaches `VisualTuningState`.
 */
data class BarTuning(
    val topBlur: Float = 3f,
    val topHeavyBlur: Float = 15f,
    val topTintAlpha: Float = 0f,
    val topRampFromEdge: Float = 0.80f,
    val bottomBlur: Float = 10f,
    val bottomHeavyBlur: Float = 45f,
    val bottomTintAlpha: Float = 0f,
    val bottomRampFromEdge: Float = 0.70f,
    /**
     * The floating action button. Its blur and tint ride the same path as the top bar's own
     * numbers, so a tuned top bar and its FAB stay the same material; there are no separate
     * FAB sliders yet, which is why this pair is documented rather than exposed.
     *
     * The tint is 0 as well: the button is a blurred cut-out with a 1 dp hairline, which is
     * what lifts it off the page now that no colour fills it.
     */
    val fabBlur: Float = 10f,
    val fabTintAlpha: Float = 0f,
    /**
     * Render the frosted bars with a hand-drawn blur instead of the platform's `RenderEffect`.
     *
     * On by default since 0.8.4. The experiment it was added for (HANDOFF 41.7) ended with
     * the reporting device still flickering on the platform Gaussian and not flickering on
     * the downsample path, so the path that does not shimmer is the default. It stays a
     * switch in 调试选项: another GPU may prefer the platform path, and turning it off is a
     * one-tap rollback.
     */
    val downsampleBlur: Boolean = true
) {
    companion object {
        /** What 恢复默认值 writes back, and what ships. */
        val DEFAULTS = BarTuning()

        /**
         * 实验模式 · 无渐变带的那一套：两条栏用同一组数（10 → 25 dp、短 10% 过渡），
         * 重端比默认轻，因为短带基本等于"整条栏一个恒定模糊"，45 dp 在那里就是一团白雾。
         */
        val EXPERIMENTAL = BarTuning(
            topBlur = 10f,
            topHeavyBlur = 25f,
            topTintAlpha = 0f,
            topRampFromEdge = 0.10f,
            bottomBlur = 10f,
            bottomHeavyBlur = 25f,
            bottomTintAlpha = 0f,
            bottomRampFromEdge = 0.10f,
            fabBlur = 10f,
            fabTintAlpha = 0f,
            downsampleBlur = true
        )
    }
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val brandPalette: String = "TEAL",
    val themeAccents: Map<String, String> = emptyMap(),
    val sakuraBackground: Boolean = false,
    // 简约 is the default on purpose: it is the tier that reads as "just a notebook",
    // works on every device without a blur budget, and is the least surprising first
    // impression. The other two tier up from here, and picking one says so out loud.
    val visualStyle: VisualStyle = VisualStyle.MINIMAL,

    /**
     * Collapse every animation to an instant swap.
     *
     * Off by default: the app is quiet enough that its motion is not a nuisance. It is
     * OR-ed with the system's 移除动画 accessibility setting rather than replacing it, so
     * either switch is enough to stop the app moving (see core-ui `Motion`).
     */
    val reduceMotion: Boolean = false,

    val focusMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val longBreakInterval: Int = 4,
    val dailyFocusGoalMinutes: Int = 120,
    val focusFlow: FocusFlow = FocusFlow.AUTO_BREAK,

    val noteSort: NoteSort = NoteSort.UPDATED_DESC,
    val noteLayout: NoteLayout = NoteLayout.WATERFALL,

    /** 设置 · 样式 → 悬浮按钮样式. */
    val bottomGlassClarity: BottomGlassClarity = BottomGlassClarity.BALANCED,
    val floatingBarMode: FloatingBarMode = FloatingBarMode.SMART,
    val folderBarAutoCollapse: Boolean = true,
    val fabStyle: FabStyle = FabStyle.DEFAULT,

    /**
     * Show the colour mark inside the note editor, not just on the list card. On by
     * default; the user asked for it, and it can be turned off for a plainer page.
     */
    val noteBodyLayout: NoteBodyLayout = NoteBodyLayout.BALANCED,
    val noteTypewriter: Boolean = false,
    val firstLineAsTitle: Boolean = false,
    val readOnlyNoteIds: Set<String> = emptySet(),
    val showNoteColorInEditor: Boolean = true,
    val noteDateDisplay: NoteDateDisplay = NoteDateDisplay.BOTH,
    val noteListTime: NoteListTime = NoteListTime.UPDATED,

    /**
     * Heat-map preference, stored by enum name because HeatmapMetric / HeatmapRange
     * live in feature-stats and core-data must not depend on a feature module.
     */
    val heatmapMetric: String = "FOCUS_MINUTES",
    val heatmapRange: String = "MONTH",

    val trashRetentionDays: Int = 30,

    /**
     * 坚果云 WebDAV. The application password is deliberately absent — it is encrypted
     * with a Keystore key and read through SettingsRepository.syncPassword(); only the
     * "is one set" flag travels in this snapshot.
     */
    val syncUrl: String = "https://dav.jianguoyun.com/dav/",
    val syncAccount: String = "",
    val syncFolder: String = "时迹",
    val syncPasswordSet: Boolean = false,

    // There is deliberately no "Wi-Fi only" flag: sync never runs on its own, so the
    // only thing a gate could do is refuse a tap the user just made. The settings page
    // warns about the traffic instead.
    val removePublicCopy: Boolean = true,
    val conflicts: Set<String> = emptySet(),
    val cloudBackupAt: Long? = null,
    val lastSyncAt: Long? = null,
    val lastBackupExportAt: Long? = null,

    /**
     * Whether 调试选项 is unlocked. Off by default and re-confirmed with a disclaimer every
     * time it is turned on. The page's contents are always visible; this flag only gates
     * whether they can be edited. The DataStore key was renamed in 0.8.4, so an upgrade
     * starts locked even if the old 开发者模式 switch had been left on.
     */
    val developerMode: Boolean = false,

    /**
     * 实验模式 · 无渐变带的玻璃栏（0.8.7）.
     *
     * On: both bars switch to [BarTuning.EXPERIMENTAL] — one short 10% ramp, the same numbers
     * top and bottom, a 25 dp heavy end. Off: [barTuning] ships as usual (wide 80/70 ramps).
     * It is a look, not a behaviour, so it lives beside 调试选项 rather than in
     * [barTuning]: the sliders keep editing the *default* set and this switch picks which
     * set reaches the renderer. Off by default, and it does not survive `恢复默认值` as
     * anything special — that button only resets [barTuning].
     */
    val experimentalGlass: Boolean = false,

    /** The bars' rendering numbers, chosen by [experimentalGlass]; see [BarTuning]. */
    val barTuning: BarTuning = BarTuning()
)

/** Wallpaper colours have their own override, independent of the hidden preset. */
fun AppSettings.accentKey(supportsDynamic: Boolean): String =
    if (dynamicColor && supportsDynamic && visualStyle != VisualStyle.MINIMAL) "WALLPAPER" else brandPalette
