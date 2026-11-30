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
 * The developer page no longer exposes these as sliders (0.8.3): they were tuned to settle
 * the flicker, and the values are now fixed. Persisted values from older builds still drive
 * rendering, which is why the type and its DataStore keys stay; 恢复默认值 writes
 * [DEFAULTS] back.
 *
 * Units: radii are dp, alphas are 0..1, ramp fractions are the share of the bar's height the
 * blur gradient covers (0..1).
 *
 * The top bar's four numbers are the set the app's own user settled on while tuning them on a
 * device (0.7.6, HANDOFF 39.11): a light blur with a thin scrim, which is a different look from
 * the 10/80/0.85/0.10 that shipped through 0.7.5 — that one was chosen for a bar that had to
 * stay legible over anything, and it hides what is behind the glass almost completely. The
 * bottom bar still carries the older set: its geometry is not the same (content climbs in
 * through the top edge, and its ramp is the entry zone), so its numbers have to be tuned
 * separately rather than copied.
 *
 * The ramp fractions were widened in 0.8.5 (top 25%→80%, bottom 40%→70%) after the user
 * reported the tab bar reading as a flat panel: with the gradient squeezed into the lower
 * third, everything below it is one constant heavy blur under a 0.85 scrim, and a flat blur
 * is indistinguishable from a flat fill. Widening the ramp puts the light→heavy dissolve
 * across most of the bar, which is what makes the frost visible at all.
 */
data class BarTuning(
    val topBlur: Float = 3f,
    val topHeavyBlur: Float = 15f,
    val topTintAlpha: Float = 0.30f,
    val topRampFromEdge: Float = 0.80f,
    val bottomBlur: Float = 10f,
    val bottomHeavyBlur: Float = 45f,
    val bottomTintAlpha: Float = 0.55f,
    val bottomRampFromEdge: Float = 0.70f,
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
