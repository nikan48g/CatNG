package com.v2ray.ang.ui.bento

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

val BentoDockHeight: Dp = 56.dp
val BentoDockMargin: Dp = 20.dp

@Composable
fun rememberBentoDockTabs(): List<BentoDestination> =
    BentoPreferences.dockTabsFlow().collectAsStateWithLifecycle().value

@Composable
fun BentoDockReservedHeight(): Dp {
    val nav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return BentoDockHeight + BentoDockMargin + nav + 8.dp
}

@Composable
fun BentoDock(
    tabs: List<BentoDestination>,
    current: BentoDestination?,
    onSelect: (BentoDestination) -> Unit,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
) {
    val c = Bento.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = BentoDockMargin),
        contentAlignment = Alignment.Center,
    ) {
        if (!visible) return@Box
        val design = BentoDesignState.design
        val shape = when (design) {
            BentoDesigns.GLASS -> RoundedCornerShape(50)
            BentoDesigns.NOIR -> RoundedCornerShape(18.dp)
            BentoDesigns.CLASSIC -> RoundedCornerShape(14.dp)
            else -> RoundedCornerShape(30.dp)
        }
        val elevation = when (design) {
            BentoDesigns.NOIR -> 0.dp
            BentoDesigns.CLASSIC -> 3.dp
            BentoDesigns.GLASS -> 18.dp
            else -> 10.dp
        }
        val shadowColor = if (design == BentoDesigns.GLASS) Color.Black.copy(alpha = if (c.dark) 0.5f else 0.14f) else c.ink.copy(alpha = 0.18f)
        val surface = if (design == BentoDesigns.GLASS) {
            Modifier.clip(shape).background(c.dock).glassSurface(shape, c.dark)
        } else {
            Modifier.clip(shape).background(c.dock).border(1.dp, c.dockLine, shape)
        }
        Row(
            modifier = Modifier
                .shadow(
                    elevation = elevation,
                    shape = shape,
                    ambientColor = shadowColor,
                    spotColor = shadowColor,
                )
                .then(surface)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEach { destination ->
                DockItem(
                    destination = destination,
                    active = destination == current,
                    onClick = { onSelect(destination) },
                )
            }
        }
    }
}

@Composable
private fun DockItem(
    destination: BentoDestination,
    active: Boolean,
    onClick: () -> Unit,
) {
    val c = Bento.colors
    val haptics = LocalHapticFeedback.current
    val label = stringResource(destination.titleRes())
    val bg by animateColorAsState(
        targetValue = if (active) c.lime else Color.Transparent,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "dock-bg",
    )
    val fg by animateColorAsState(
        targetValue = if (active) c.onLime else c.muted,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "dock-fg",
    )
    Row(
        modifier = Modifier
            .height(BentoDockHeight - 8.dp)
            .widthIn(min = 50.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(bg)
            .semantics {
                selected = active
                if (!active) contentDescription = label
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = fg),
                role = Role.Tab,
                onClick = {
                    if (!active) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onClick()
                },
            )
            .padding(horizontal = if (active) 16.dp else 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            painter = painterResource(destination.iconRes()),
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(22.dp),
        )
        if (active) {
            Spacer(Modifier.width(7.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 96.dp),
            )
        }
    }
}
