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
 * The frosted bars' rendering numbers, exposed through 开发者模式.
 *
 * Stored as a group because they are only meaningful together, and because keeping them in
 * one object gives a single place to describe "the shipped values" — [DEFAULTS] is what 恢复
 * 默认值 restores. Values here are always the ones the bars draw with; 开发者模式 only gates
 * whether they can be *edited*, so turning the switch off never silently changes the look.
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
 */
data class BarTuning(
    val topBlur: Float = 3f,
    val topHeavyBlur: Float = 15f,
    val topTintAlpha: Float = 0.30f,
    val topRampFromEdge: Float = 0.25f,
    val bottomBlur: Float = 10f,
    val bottomHeavyBlur: Float = 80f,
    val bottomTintAlpha: Float = 0.85f,
    val bottomRampFromEdge: Float = 0.40f,
    /**
     * The floating action button. Its blur and tint ride the same path as the top bar's own
     * numbers, so a tuned top bar and its FAB stay the same material; there are no separate
     * FAB sliders yet, which is why this pair is documented rather than exposed.
     */
    val fabBlur: Float = 10f,
    val fabTintAlpha: Float = 0.85f,
    /**
     * Diagnostic, not a look: stop re-recording the content the frosted bars sample, so a bar
     * goes on sampling whatever it last held however the list moves.
     *
     * If a frozen bar is perfectly still while the list scrolls, then what moved it was
     * re-deriving the sample every frame. If it still moves, nothing is being re-derived and the
     * movement is the compositor's — which says a hand-rolled blur, composited the same way, is
     * unlikely to be worth writing. HANDOFF 39.14 is the whole argument.
     */
    val freezeSample: Boolean = false,
    /**
     * Render the frosted bars with a hand-drawn blur instead of the platform's `RenderEffect`.
     *
     * Not a look, an experiment (HANDOFF 39.14 / 40.4): the flicker reported on one device has
     * survived every parameter, the sample history and both GL and Vulkan, which leaves the
     * platform blur path itself. A downsample pyramid touches no `RenderEffect` at all — it
     * records the sample at half size, halves it again, and draws the result back up — so if the
     * flicker is the platform's tile-based blur, this makes it go away, and if it is the
     * compositor's, this changes nothing. Off by default: the platform blur is the better one
     * when it does not flicker.
     */
    val downsampleBlur: Boolean = false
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
     * Whether the developer section is unlocked. Off by default and re-confirmed with a
     * disclaimer every time it is turned on — the numbers inside ship as experiments.
     */
    val developerMode: Boolean = false,

    /** The bars' rendering numbers. Always applied; see [BarTuning]. */
    val barTuning: BarTuning = BarTuning()
)
