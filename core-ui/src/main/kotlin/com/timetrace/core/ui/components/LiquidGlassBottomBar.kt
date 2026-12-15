package com.timetrace.core.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.timetrace.core.ui.theme.BackdropState
import com.timetrace.core.ui.theme.KyantGlassRole
import com.timetrace.core.ui.theme.KyantGlassSurface
import com.timetrace.core.ui.theme.LocalMotion
import com.timetrace.core.ui.theme.MotionDurations

data class LiquidGlassBottomBarItem(
    val label: String,
    val icon: ImageVector,
    val selected: Boolean,
    val onClick: () -> Unit
)

/** Height of the capsule itself. The shell adds this to the navigation inset and bottom gap. */
const val LIQUID_GLASS_BOTTOM_BAR_HEIGHT_DP = 64

/** Gap below the capsule, before the system navigation inset. */
const val LIQUID_GLASS_BOTTOM_BAR_GAP_DP = 8

/**
 * Bottom navigation in the AndroidLiquidGlass shape language: a floating capsule sampled
 * from [state], with a second, smaller glass body sliding behind the selected tab.
 *
 * The library deliberately ships the effects and backdrop primitives rather than a finished
 * navigation component. This keeps TimeTrace's four routes and accessibility semantics while
 * using the same 64dp capsule, 24dp edge lens and 8dp blur as the library's 1.0.6 example.
 */
@Composable
fun LiquidGlassBottomBar(
    state: BackdropState,
    items: List<LiquidGlassBottomBarItem>,
    modifier: Modifier = Modifier
) {
    require(items.isNotEmpty()) { "LiquidGlassBottomBar needs at least one item" }

    val selectedIndex = items.indexOfFirst { it.selected }.coerceAtLeast(0)
    val shape = remember { RoundedCornerShape(32.dp) }
    val interactionSources = remember(items) {
        List(items.size) { MutableInteractionSource() }
    }
    val motion = LocalMotion.current
    val layoutDirection = LocalLayoutDirection.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth().height(64.dp)
        ) {
            KyantGlassSurface(
                state = state,
                shape = shape,
                role = KyantGlassRole.CHROME,
                modifier = Modifier.fillMaxSize()
            )

            val itemWidth = maxWidth / items.size
            val indicatorWidth = itemWidth - 8.dp
            val selectedStart = itemWidth * selectedIndex
            val targetX = if (layoutDirection == LayoutDirection.Ltr) {
                selectedStart + 4.dp
            } else {
                maxWidth - selectedStart - itemWidth + 4.dp
            }
            val indicatorX by animateDpAsState(
                targetValue = targetX,
                animationSpec = motion.tween(MotionDurations.BASE),
                label = "liquidBottomBarSelection"
            )

            Box(
                modifier = Modifier
                    .offset(x = indicatorX, y = 4.dp)
                    .width(indicatorWidth)
                    .height(56.dp)
            ) {
                KyantGlassSurface(
                    state = state,
                    shape = shape,
                    role = KyantGlassRole.SELECTED_TAB,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Row(
                modifier = Modifier.fillMaxSize().selectableGroup(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEachIndexed { index, item ->
                    val tint = if (item.selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .selectable(
                                selected = item.selected,
                                interactionSource = interactionSources[index],
                                indication = null,
                                onClick = item.onClick,
                                role = Role.Tab
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = tint
                        )
                        Text(
                            text = item.label,
                            color = tint,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }
    }
}
