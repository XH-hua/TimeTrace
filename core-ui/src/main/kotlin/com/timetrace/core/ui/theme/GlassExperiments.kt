package com.timetrace.core.ui.theme

import android.graphics.RenderEffect
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.staticCompositionLocalOf
import com.kyant.backdrop.BackdropEffectScope

data class GlassExperiments(val mask: Int = 0) {
    val dispersion get() = mask and 1 != 0
    val magnification get() = mask and 2 != 0
    val connection get() = mask and 4 != 0
}

val LocalGlassExperiments = staticCompositionLocalOf { GlassExperiments() }

// Maximum travel per channel in dp, independent of press refraction.
internal fun glassChannelOffset(role: KyantGlassRole): Float = when (role) {
    KyantGlassRole.CHROME -> 0.384f
    KyantGlassRole.SELECTED_TAB -> 1.2768f
    KyantGlassRole.FLOATING_BUTTON -> 0.9f
    KyantGlassRole.TOP_CHROME -> 0f
}

internal fun centerMagnification(press: Float): Float = 1.03f + 0.05f * press.coerceIn(0f, 1f)

// A capsule-specific lens. R/G/B are sampled at distinct coordinates around the same
// refracted point. Center zoom shares this pass and fades to identity before the rim.
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal fun BackdropEffectScope.experimentalCapsuleLens(
    height: Float,
    amount: Float,
    channelOffsetPx: Float,
    colorRimPx: Float,
    magnification: Float
) {
    padding = (padding - height).coerceAtLeast(0f)
    val shader = obtainRuntimeShader("TimeTraceCapsuleOptics", capsuleOptics).apply {
        setFloatUniform("halfSize", size.width / 2f, size.height / 2f)
        setFloatUniform("padding", padding)
        setFloatUniform("rim", height)
        setFloatUniform("bend", amount)
        setFloatUniform("channelOffset", channelOffsetPx)
        setFloatUniform("colorRim", colorRimPx)
        setFloatUniform("zoom", magnification)
    }
    val lens = RenderEffect.createRuntimeShaderEffect(shader, "content")
    renderEffect = renderEffect?.let { RenderEffect.createChainEffect(lens, it) } ?: lens
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal fun BackdropEffectScope.experimentalCenterZoom(magnification: Float) {
    val shader = obtainRuntimeShader("TimeTraceCenterZoom", centerZoom).apply {
        setFloatUniform("halfSize", size.width / 2f, size.height / 2f)
        setFloatUniform("padding", padding)
        setFloatUniform("zoom", magnification)
    }
    val warp = RenderEffect.createRuntimeShaderEffect(shader, "content")
    renderEffect = renderEffect?.let { RenderEffect.createChainEffect(warp, it) } ?: warp
}

private const val centerZoom = """
uniform shader content;
uniform float2 halfSize;
uniform float padding;
uniform float zoom;

half4 main(float2 pixel) {
    float2 local = pixel - (halfSize + padding);
    float distance = length(local / max(halfSize, float2(1.0)));
    float weight = 1.0 - smoothstep(0.0, 0.84, distance);
    return content.eval(pixel - local * (1.0 - 1.0 / zoom) * weight);
}
"""

private const val capsuleOptics = """
uniform shader content;
uniform float2 halfSize;
uniform float padding;
uniform float rim;
uniform float bend;
uniform float channelOffset;
uniform float colorRim;
uniform float zoom;

half4 main(float2 pixel) {
    float2 local = pixel - (halfSize + padding);
    float radius = min(halfSize.x, halfSize.y);
    float2 axis = max(halfSize - radius, float2(0.0));
    float2 radial = local - clamp(local, -axis, axis);
    float radialLength = length(radial);
    float depth = radius - radialLength;
    float2 normal = radial / max(radialLength, 0.001);
    float edge = 1.0 - smoothstep(0.0, rim, depth);

    float2 relative = local / max(halfSize, float2(1.0));
    float centerWeight = 1.0 - smoothstep(0.0, 0.84, length(relative));
    float2 samplePoint = pixel - local * (1.0 - 1.0 / zoom) * centerWeight;
    samplePoint -= normal * bend * edge * edge;

    float colorEdge = 1.0 - smoothstep(0.0, colorRim, depth);
    float2 split = normal * colorEdge * colorEdge * channelOffset;
    half4 green = content.eval(samplePoint);
    half4 red = content.eval(samplePoint + split);
    half4 blue = content.eval(samplePoint - split);
    return half4(min(red.r, green.a), green.g, min(blue.b, green.a), green.a);
}
"""
