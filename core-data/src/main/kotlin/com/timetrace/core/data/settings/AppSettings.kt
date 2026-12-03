package com.timetrace.core.data.settings

import com.timetrace.core.data.model.NoteSort

/** How the app picks between light, dark and the system theme. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Note list presentation, switchable from the memo screen. */
enum class NoteLayout { WATERFALL, LIST, COMPACT }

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
    MODIFIED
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
 * **0.8.6: the tint alphas are 0.** Both bars are now pure blur: no colour wash sits between
 * the sample and the eye, so what you see is the recorded content, blurred. That changes what
 * the ramp *looks like* and the two bars no longer share a value:
 *
 * - the ramp fades the sample out toward the edge content enters through, so the strip near
 *   that edge shows the live, sharp pixels. A wide ramp therefore means "a large part of the
 *   bar looks unfrosted" — which a scrim used to hide and nothing hides now.
 * - the top bar's chip row lives at that edge, so its ramp stays wide only because the user
 *   asked for 80% (0.8.5); it is the one place where sharp content reaches behind the labels.
 * - the bottom bar's labels sit in the middle of the bar, so its ramp was cut to 10% (0.8.6):
 *   the bars read as one frosted pane with a soft enter edge, instead of text going sharp
 *   halfway down the tab bar.
 *
 * The radii: top 3 → 15, bottom 10 → 45. The heavy end is what makes each bar legible without
 * a scrim, and the light end is what a card is smeared by the instant it crosses the edge.
 */
data class BarTuning(
    val topBlur: Float = 3f,
    val topHeavyBlur: Float = 15f,
    val topTintAlpha: Float = 0f,
    val topRampFromEdge: Float = 0.80f,
    val bottomBlur: Float = 10f,
    val bottomHeavyBlur: Float = 25f,
    val bottomTintAlpha: Float = 0f,
    val bottomRampFromEdge: Float = 0.10f,
    /**
     * The floating action button. Its blur and tint ride the same path as the top bar's own
     * numbers, so a tuned top bar and its FAB stay the same material; there are no separate
     * FAB sliders yet, which is why this pair is documented rather than exposed.
     */
    val fabBlur: Float = 10f,
    val fabTintAlpha: Float = 0.85f,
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
        /** What 恢复默认值 writes back. */
        val DEFAULTS = BarTuning()
    }
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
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

    /**
     * Show the colour mark inside the note editor, not just on the list card. On by
     * default; the user asked for it, and it can be turned off for a plainer page.
     */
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
    val dailyReviewReminder: Boolean = false,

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
    val lastSyncAt: Long? = null,

    /**
     * Whether 调试选项 is unlocked. Off by default and re-confirmed with a disclaimer every
     * time it is turned on. The page's contents are always visible; this flag only gates
     * whether they can be edited. The DataStore key was renamed in 0.8.4, so an upgrade
     * starts locked even if the old 开发者模式 switch had been left on.
     */
    val developerMode: Boolean = false,

    /** The bars' rendering numbers. Always applied; see [BarTuning]. */
    val barTuning: BarTuning = BarTuning()
)
