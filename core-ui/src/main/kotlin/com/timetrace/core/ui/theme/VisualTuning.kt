package com.timetrace.core.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * The frosted bars' rendering numbers, as the theme sees them.
 *
 * This mirrors `core-data`'s persisted `BarTuning` — core-ui must not depend on core-data —
 * and exists so the bars never have to reach for a settings snapshot to draw. The app shell
 * keeps one of these in step with DataStore; the developer page writes through the repository
 * and the change flows back in, so a slider drag and a restored default travel the same path.
 *
 * These are the values the bars actually draw with. 开发者模式 only gates *editing* them, so
 * switching developer mode off never silently changes the look.
 *
 * Units: radii are dp, alphas are 0..1, ramp fractions are the share of the bar's height that
 * the blur gradient covers (0..1). Negative values mean "not configured" and are ignored.
 */
data class VisualTuningState(
    val topBlur: Float = -1f,
    val topHeavyBlur: Float = -1f,
    val topTintAlpha: Float = -1f,
    val topRampFromEdge: Float = -1f,
    val bottomBlur: Float = -1f,
    val bottomHeavyBlur: Float = -1f,
    val bottomTintAlpha: Float = -1f,
    val bottomRampFromEdge: Float = -1f,
    val fabBlur: Float = -1f,
    val fabTintAlpha: Float = -1f,
    /**
     * Diagnostic: hold the frosted bars' sample where it is instead of re-recording it every
     * frame. See `BarTuning.freezeSample` and HANDOFF 39.14.
     */
    val freezeSample: Boolean = false,
    /**
     * Diagnostic: blur the bars by drawing a downsampled copy of the sample instead of asking
     * the platform for a `RenderEffect`. See `BarTuning.downsampleBlur` and HANDOFF 40.4.
     */
    val downsampleBlur: Boolean = false
) {
    companion object {
        /**
         * What 恢复默认值 restores, and what every install ships with. **This is the one
         * place to edit when a set of numbers is agreed** — the tier table no longer carries
         * its own copy of the bar numbers.
         *
         * Kept in step with `BarTuning` in core-data, field for field: that one is what gets
         * persisted, this one is what the theme falls back to. The top bar's numbers are the
         * set the app's own user settled on (0.7.6, HANDOFF 39.11) — a light blur under a thin
         * scrim, which shows what is behind the glass instead of hiding it. The bottom bar
         * still carries the earlier set, because its geometry is not the same.
         *
         * The FAB has no sliders of its own yet; its pair exists so that a frosted FAB stays
         * the same material as the top bar it sits under.
         */
        val DEFAULTS = VisualTuningState(
            topBlur = 3f,
            topHeavyBlur = 15f,
            topTintAlpha = 0.30f,
            topRampFromEdge = 0.25f,
            bottomBlur = 10f,
            bottomHeavyBlur = 80f,
            bottomTintAlpha = 0.85f,
            bottomRampFromEdge = 0.40f,
            fabBlur = 10f,
            fabTintAlpha = 0.85f,
            freezeSample = false,
            downsampleBlur = false
        )
    }
}

/**
 * The tuning in force, held above the theme so one instance feeds the bars, the FAB and the
 * developer page. Null means "the tiers are on their own numbers", which is what keeps the
 * frosted tiers usable without any snapshot at all.
 */
val LocalVisualTuning = staticCompositionLocalOf<VisualTuningState?> { null }

/** Remembers a tuning snapshot for the session. */
@Composable
fun rememberVisualTuningState(tuning: VisualTuningState?): VisualTuningState? =
    remember(tuning) { tuning }

/** The configured value when there is one, otherwise the tier's own. */
internal fun tuned(configured: Float, fallback: Float): Float =
    if (configured >= 0f) configured else fallback
