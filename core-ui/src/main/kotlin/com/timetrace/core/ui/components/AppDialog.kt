package com.timetrace.core.ui.components

import android.os.Build
import android.view.ViewGroup
import android.view.WindowManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.shadow.Shadow
import com.timetrace.core.ui.theme.*

@Composable
fun AppDialogSurface(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    secure: Boolean = false,
    properties: DialogProperties = DialogProperties(),
    content: @Composable () -> Unit
) {
    val isSecure = secure || properties.securePolicy == SecureFlagPolicy.SecureOn
    val pageBackdrop = if (isSecure) null else (LocalPageBackdrop.current ?: LocalPageBackdropHost.current?.active)
    val wantLiquid = pageBackdrop != null &&
        LocalVisualSpec.current.style == VisualStyle.LIQUID_GLASS &&
        LocalVisualCapabilities.current.liquidGlass
    // Resolve the backdrop before opening the window so the first frame uses the final surface.
    val source = pageBackdrop.takeIf { wantLiquid }
    var snapshot by remember(source) { mutableStateOf<ImageBitmap?>(null) }
    var ready by remember(source) { mutableStateOf(source == null) }
    if (source != null) {
        LaunchedEffect(source) {
            snapshot = source.captureSnapshot()
            ready = true
        }
    }
    if (!ready) return

    val image = snapshot
    val glass = source != null && image != null
    val effectiveProperties = DialogProperties(
        dismissOnBackPress = properties.dismissOnBackPress,
        dismissOnClickOutside = properties.dismissOnClickOutside,
        securePolicy = if (isSecure) SecureFlagPolicy.SecureOn else properties.securePolicy,
        usePlatformDefaultWidth = false,
        decorFitsSystemWindows = false,
        windowTitle = properties.windowTitle
    )
    Dialog(onDismissRequest = onDismissRequest, properties = effectiveProperties) {
        val view = LocalView.current
        val window = (view.parent as? DialogWindowProvider)?.window
        val darkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.35f
        var configuredWindow by remember { mutableStateOf<android.view.Window?>(null) }
        var appliedDark by remember { mutableStateOf<Boolean?>(null) }
        SideEffect {
            if (window != null && configuredWindow !== window) {
                configuredWindow = window
                if (window.attributes.windowAnimations != 0) window.setWindowAnimations(0)
                if (window.attributes.dimAmount != 0f) window.setDimAmount(0f)
                window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                @Suppress("DEPRECATION")
                window.clearFlags(
                    WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS or
                        WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION
                )
                window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
                @Suppress("DEPRECATION")
                window.statusBarColor = android.graphics.Color.TRANSPARENT
                @Suppress("DEPRECATION")
                window.navigationBarColor = android.graphics.Color.TRANSPARENT
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    window.isStatusBarContrastEnforced = false
                    window.isNavigationBarContrastEnforced = false
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    window.attributes = window.attributes.apply {
                        layoutInDisplayCutoutMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                        } else {
                            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                        }
                    }
                }
                window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                WindowCompat.setDecorFitsSystemWindows(window, false)
            }
            if (window != null && appliedDark != darkTheme) {
                appliedDark = darkTheme
                WindowInsetsControllerCompat(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }

        val motion = LocalMotion.current
        val progress = remember(motion.reduced) { Animatable(if (motion.reduced) 1f else 0f) }
        LaunchedEffect(progress, motion.reduced) {
            if (!motion.reduced) {
                progress.animateTo(1f, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 460f))
            }
        }
        val p = progress.value.coerceIn(0f, 1f)
        val cardAlpha = (p / 0.62f).coerceIn(0f, 1f)
        val cardScale = 0.92f + 0.08f * p
        val targetDim = if (glass) 0.24f else 0.36f
        val scrimAlpha = targetDim * cardAlpha

        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .matchParentSize()
                    .background(Color.Black.copy(alpha = scrimAlpha))
                    .then(
                        if (effectiveProperties.dismissOnClickOutside) {
                            Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onDismissRequest
                            )
                        } else Modifier
                    )
            )
            Box(
                Modifier.fillMaxSize().systemBarsPadding().imePadding(),
                contentAlignment = Alignment.Center
            ) {
                val entrance = if (!motion.reduced && p < 0.999f) {
                    Modifier.graphicsLayer {
                        alpha = cardAlpha
                        scaleX = cardScale
                        scaleY = cardScale
                    }
                } else Modifier
                val frame = modifier
                    .padding(if (glass) 16.dp else 24.dp)
                    .widthIn(max = 392.dp)
                    .fillMaxWidth()
                    .then(entrance)
                    .pointerInput(Unit) {}
                if (source != null && image != null) {
                    GlassDialogSurface(image, source.originOnScreen, frame, content)
                } else {
                    Surface(
                        modifier = frame,
                        shape = dialogShape(),
                        color = dialogContainerColor(),
                        tonalElevation = 0.dp,
                        shadowElevation = 12.dp,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                        content = content
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassDialogSurface(
    image: ImageBitmap,
    origin: Offset,
    modifier: Modifier,
    content: @Composable () -> Unit
) {
    val backdrop = remember(image, origin) { DialogSnapshotBackdrop(image, origin) }
    val shape = dialogShape()
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < 0.35f
    val base = scheme.surfaceContainerHigh.copy(alpha = 1f)
    val frost = if (dark) lerp(Color(0xFF1E1F24), base, 0.30f).copy(alpha = 0.74f)
        else lerp(Color.White, base, 0.12f).copy(alpha = 0.72f)
    val shadowSpec = Shadow(
        radius = 20.dp,
        offset = DpOffset(0.dp, 8.dp),
        color = Color.Black.copy(alpha = if (dark) 0.28f else 0.14f)
    )
    Box(modifier) {
        Box(
            Modifier.matchParentSize().drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                effects = {
                    vibrancy()
                    blur(18.dp.toPx())
                    lens(12.dp.toPx(), 24.dp.toPx())
                },
                highlight = null,
                shadow = { shadowSpec },
                onDrawSurface = { drawRect(frost) },
                onDrawFront = {
                    val radius = shape.topStart.toPx(size, this).coerceIn(0f, size.minDimension / 2f)
                    drawRoundRect(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.16f), Color.Transparent),
                            center = Offset(radius * 0.42f, radius * 0.18f),
                            radius = (radius * 0.72f).coerceAtLeast(1f)
                        ),
                        cornerRadius = CornerRadius(radius),
                        style = Stroke(width = 1.1.dp.toPx())
                    )
                }
            )
        )
        CompositionLocalProvider(LocalContentColor provides scheme.onSurface) {
            Box(Modifier.clip(shape)) { content() }
        }
    }
}

private class DialogSnapshotBackdrop(
    private val image: ImageBitmap,
    private val origin: Offset
) : Backdrop {
    override val isCoordinatesDependent = true

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?
    ) {
        val offset = (coordinates ?: return).positionOnScreen() - origin
        withTransform({ translate(-offset.x, -offset.y) }) { drawImage(image) }
    }
}

@Composable
fun AppAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    secure: Boolean = false,
    properties: DialogProperties = DialogProperties()
) {
    AppDialogSurface(onDismissRequest, modifier, secure, properties) {
        Column(Modifier.padding(24.dp)) {
            if (title != null) {
                ProvideTextStyle(MaterialTheme.typography.headlineSmall, content = title)
                Spacer(Modifier.height(12.dp))
            }
            if (text != null) {
                Box(Modifier.weight(1f, fill = false)) {
                    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant) {
                        ProvideTextStyle(MaterialTheme.typography.bodyMedium, content = text)
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                dismissButton?.invoke()
                confirmButton()
            }
        }
    }
}
