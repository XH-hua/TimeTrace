package com.timetrace.core.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.CompositionLocalProvider
import com.timetrace.core.ui.components.LocalTopBackdrop
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Only for one-shot snapshots in separate windows. Never sample a page inside its own recording. */
val LocalPageBackdrop = staticCompositionLocalOf<BackdropState?> { null }

/**
 * Tracks the currently active screen's backdrop so sibling dialogs declared outside
 * [FrostedTopChrome] / `FloatingScaffold` can still capture a one-shot glass snapshot.
 * Private screens register `null` on top of the stack so nothing behind them leaks through.
 */
class PageBackdropHost {
    private val stack = mutableListOf<Pair<Any, BackdropState?>>()
    var active by mutableStateOf<BackdropState?>(null)
        private set

    fun push(token: Any, backdrop: BackdropState?) {
        stack.removeAll { it.first === token }
        stack.add(token to backdrop)
        active = stack.lastOrNull()?.second
    }

    fun pop(token: Any) {
        stack.removeAll { it.first === token }
        active = stack.lastOrNull()?.second
    }
}

val LocalPageBackdropHost = staticCompositionLocalOf<PageBackdropHost?> { null }

@Composable
fun RegisterPageBackdrop(backdrop: BackdropState?) {
    val host = LocalPageBackdropHost.current ?: return
    val token = remember { Any() }
    DisposableEffect(host, token, backdrop) {
        host.push(token, backdrop)
        onDispose { host.pop(token) }
    }
}

/**
 * Where a screen's top chrome ended up — measured, not assumed.
 *
 * Every tab screen hands its bar to [FrostedTopChrome] and reads its insets back from here.
 * Two things are worth knowing before using it:
 *
 * - [height] includes the status bar, because the bar applies that inset itself, and it is
 *   *measured*: a bar that grows a second row (the memo page's folder chips, the todo page's
 *   day selector) pushes the list down instead of hiding the top of it.
 * - [frosted] decides how the content clears the chrome, and that is not a cosmetic choice.
 *   Frosted, the chrome floats and the content owns the inset, so cards slide under the
 *   glass — the whole effect. Flat, the chrome is opaque and the scroll area simply starts
 *   below it: a card sliding under a bar with no blur to dissolve it reads as a glitch, and
 *   the memo page's chip row has no surface of its own for it to pass behind.
 */
class TopChrome internal constructor(
    /** True when the tier blurs — exactly when the chrome is translucent. */
    val frosted: Boolean,
    seedHeight: Dp
) {
    /** Height of the chrome, status bar included. Seeded, then corrected by measurement. */
    var height by mutableStateOf(seedHeight)
        internal set

    internal var originInRoot by mutableStateOf(Offset.Zero)
}

/** Padding for the scrolling container: zero when frosted, the chrome's height when flat. */
val TopChrome.containerTopPadding: Dp get() = if (frosted) 0.dp else height

/** Padding for the scrolling content: the chrome's height when frosted, zero when flat. */
val TopChrome.contentTopPadding: Dp get() = if (frosted) height else 0.dp

/**
 * What the bar paints itself. Transparent while the panel behind it is frosted: the glass
 * roles are translucent by design, and painting one here would wash the blur out from under
 * the title.
 */
@Composable
fun TopChrome.barContainerColor(): Color =
    if (frosted) Color.Transparent else MaterialTheme.colorScheme.background

/**
 * Remembers the chrome geometry, seeded so the first frame is already laid out correctly.
 *
 * [seedHeight] is the height the page is designed around — status bar plus whatever rows its
 * bar has. The measurement corrects it on the first pass, and correcting *from* a realistic
 * number is what keeps the list from jumping on the first frame.
 */
@Composable
fun rememberTopChrome(seedHeight: Dp): TopChrome {
    val frosted = chromeBlurRadius() != null
    return remember(frosted) { TopChrome(frosted = frosted, seedHeight = seedHeight) }
}

/**
 * Draws [content] and then the top chrome over it, frosting whatever slides underneath.
 *
 * The chrome is a *later sibling* of the content, and that is not a style choice: Material
 * 3's Scaffold paints its topBar slot before its content, so a bar handed to that slot always
 * ends up underneath the list it is supposed to float over (measured — card text drew
 * straight over the title, and zIndex did not help, because Scaffold places its slots
 * itself). Drawn as a sibling the bar is also *outside* the recorded node, which is what
 * makes sampling that recording legal: a layer cannot be sampled while it is being recorded.
 *
 * [content] is the recording. It has to be everything that scrolls and nothing that floats,
 * and the caller has to be a `BoxScope` for the bar to be aligned to the top.
 */
@Composable
fun BoxScope.FrostedTopChrome(
    state: TopChrome,
    backdrop: BackdropState,
    /**
     * Record [content] even when the chrome itself is flat.
     *
     * The liquid-glass FAB samples the same recording as the chrome; on 简约 / Material 3
     * the chrome has no blur and would otherwise skip recording, leaving the button with
     * an empty backdrop. Opting into that FAB style is what turns the extra pass on.
     */
    forceRecording: Boolean = false,
    bar: @Composable ColumnScope.() -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    val liquidGlass = LocalVisualSpec.current.style == VisualStyle.LIQUID_GLASS
    RegisterPageBackdrop(backdrop.takeIf { liquidGlass })
    Box(
        modifier = Modifier
            .fillMaxSize()
            // The paper has to be painted *inside* the recorded node, which in a modifier
            // chain means after the source. Painted before, the sample comes out half
            // transparent, the sharp live pixels win against the blur, and the bar stops
            // looking frosted at all.
            .then(
                if (state.frosted || forceRecording) {
                    Modifier.backdropSource(backdrop)
                } else {
                    Modifier
                }
            )
            .then(Modifier.tierPaper())
            .decoratePage(protectStatus = state.frosted, protectNavigation = state.frosted)
    ) {
        CompositionLocalProvider(LocalPageBackdrop provides backdrop.takeIf { liquidGlass }) {
            content()
        }
    }

    val density = LocalDensity.current
    Box(
        modifier = Modifier
            .align(Alignment.TopStart)
            .fillMaxWidth()
            .onGloballyPositioned {
                state.originInRoot = it.positionInRoot()
                state.height = with(density) { it.size.height.toDp() }
            }
    ) {
        // Composed before the bar so it is drawn behind it: the frost is the chrome's
        // background, not a wash over its text.
        if (state.frosted && !liquidGlass) {
            FrostedFill(
                state = backdrop,
                panelOriginInRoot = state.originInRoot,
                blurRadius = topBarBlurRadius() ?: 0.dp,
                heavyBlurRadius = topBarHeavyBlurRadius(),
                ramp = topBarBlurRamp(ChromeEdge.BOTTOM),
                scrim = chromeFill(ChromeEdge.BOTTOM),
                highlight = chromeHighlight()
            )
        }
        CompositionLocalProvider(LocalTopBackdrop provides backdrop.takeIf { liquidGlass }) {
            Column(content = bar)
        }
    }
}
