package com.timetrace.core.ui.theme

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * What this device can actually afford, as opposed to what the user picked.
 *
 * The design doc asks for device tiering (10.2) and for the glass tiers to degrade rather
 * than stutter. Only the parts that change what the UI *can* do are modelled here; there
 * is no scoring, no "high end / mid range" label, because nothing else in the app needs
 * one.
 */
data class VisualCapabilities(
    /** `RenderEffect` — real backdrop blur — exists from API 31. */
    val realBlur: Boolean,
    /** 液态玻璃 also wants Android 13+, matching the doc's 10.1. */
    val liquidGlass: Boolean
) {
    companion object {
        fun detect(context: Context): VisualCapabilities {
            val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val api = Build.VERSION.SDK_INT
            // A low-RAM device would spend its frame budget on the offscreen pass before
            // it ever got to the blur, so it keeps the flat tiers.
            val blur = api >= Build.VERSION_CODES.S && manager?.isLowRamDevice != true
            return VisualCapabilities(
                realBlur = blur,
                liquidGlass = blur && api >= Build.VERSION_CODES.TIRAMISU
            )
        }
    }
}

val LocalVisualCapabilities = staticCompositionLocalOf {
    VisualCapabilities(realBlur = false, liquidGlass = false)
}

/**
 * The tier this device can run. 液态玻璃 without its blur is just a slightly rounder
 * 毛玻璃, so it falls back to that instead of pretending.
 */
fun VisualStyle.effectiveFor(capabilities: VisualCapabilities): VisualStyle = when {
    this == VisualStyle.LIQUID_GLASS && !capabilities.liquidGlass -> VisualStyle.GLASS
    else -> this
}

/** True for the tiers that pay for a blur every frame. */
val VisualStyle.isHeavy: Boolean
    get() = this == VisualStyle.GLASS || this == VisualStyle.LIQUID_GLASS

/** What the user picked versus what is actually rendering, for the settings page. */
fun VisualStyle.isDegradedOn(capabilities: VisualCapabilities): Boolean = when (this) {
    VisualStyle.LIQUID_GLASS -> !capabilities.liquidGlass
    VisualStyle.GLASS -> !capabilities.realBlur
    else -> false
}
