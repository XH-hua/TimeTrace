package com.timetrace.core.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
class BottomGlassMaterial private constructor(
    internal val capsule: GlassSurfaceMaterial,
    internal val selection: GlassSurfaceMaterial,
    internal val fab: GlassSurfaceMaterial
) {
    companion object {
        val Clear = BottomGlassMaterial(
            capsule = GlassSurfaceMaterial(4.dp, restingAlpha = 0.24f, pressReduction = 0.08f),
            selection = GlassSurfaceMaterial(2.5.dp, restingAlpha = 0.16f, pressReduction = 0.11f),
            fab = GlassSurfaceMaterial(2.5.dp, restingAlpha = 0.22f, pressReduction = 0.08f)
        )
        val Balanced = BottomGlassMaterial(
            capsule = GlassSurfaceMaterial(7.dp, restingAlpha = 0.32f, pressReduction = 0.10f),
            selection = GlassSurfaceMaterial(4.dp, restingAlpha = 0.18f, pressReduction = 0.12f),
            fab = GlassSurfaceMaterial(3.5.dp, restingAlpha = 0.28f, pressReduction = 0.10f)
        )
        val Soft = BottomGlassMaterial(
            capsule = GlassSurfaceMaterial(10.dp, restingAlpha = 0.43f, pressReduction = 0.10f),
            selection = GlassSurfaceMaterial(6.dp, restingAlpha = 0.23f, pressReduction = 0.12f),
            fab = GlassSurfaceMaterial(5.dp, restingAlpha = 0.39f, pressReduction = 0.10f)
        )
    }
}

@Immutable
internal data class GlassSurfaceMaterial(
    val blur: Dp,
    val restingAlpha: Float,
    val pressReduction: Float
) {
    fun alpha(press: Float): Float = restingAlpha - pressReduction * press
}

// Provided at the app shell root so bottom bar, FAB, and all floating capsules share one glass clarity.
val LocalBottomGlassMaterial = compositionLocalOf { BottomGlassMaterial.Balanced }
