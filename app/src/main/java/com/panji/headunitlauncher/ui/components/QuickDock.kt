package com.panji.headunitlauncher.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.panji.headunitlauncher.data.apps.AppEntry
import com.panji.headunitlauncher.data.apps.AppIconCache
import com.panji.headunitlauncher.data.prefs.DockIconStyle
import com.panji.headunitlauncher.data.prefs.DockPosition
import com.panji.headunitlauncher.data.topway.ResolvedTopwaySlot
import com.panji.headunitlauncher.data.topway.TopwaySlot
import com.panji.headunitlauncher.ui.LauncherDestination
import com.panji.headunitlauncher.ui.theme.HeadunitRadii
import com.panji.headunitlauncher.ui.theme.LocalHeadunitColors
import com.panji.headunitlauncher.ui.theme.liquidGlass

@Composable
fun QuickDock(
    position: DockPosition,
    iconStyle: DockIconStyle = DockIconStyle.MONOCHROME,
    currentDestination: LauncherDestination,
    dockTopwaySlots: List<TopwaySlot>,
    topwaySlots: Map<TopwaySlot, ResolvedTopwaySlot>,
    pinnedApps: List<AppEntry>,
    iconRevision: Int = 0,
    hasUpdateAvailable: Boolean = false,
    onNavigate: (LauncherDestination) -> Unit,
    onLaunchSlot: (TopwaySlot) -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalHeadunitColors.current
    val isVertical = position == DockPosition.LEFT || position == DockPosition.RIGHT

    val dockShape = RoundedCornerShape(HeadunitRadii.large)
    val containerModifier = when (position) {
        DockPosition.RIGHT -> modifier
            .padding(top = 16.dp, bottom = 16.dp, end = 16.dp)
            .width(100.dp)
            .fillMaxHeight()
            .liquidGlass(shape = dockShape, elevated = true, borderWidth = 1.dp)
            .padding(vertical = 8.dp, horizontal = 8.dp)
        DockPosition.LEFT -> modifier
            .padding(top = 16.dp, bottom = 16.dp, start = 16.dp)
            .width(100.dp)
            .fillMaxHeight()
            .liquidGlass(shape = dockShape, elevated = true, borderWidth = 1.dp)
            .padding(vertical = 8.dp, horizontal = 8.dp)
        DockPosition.BOTTOM -> modifier
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
            .fillMaxWidth()
            .height(92.dp)
            .liquidGlass(shape = dockShape, elevated = true, borderWidth = 1.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    }

    if (isVertical) {
        Column(
            modifier = containerModifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            DockActionButton(
                icon = Icons.Rounded.Home,
                label = "Home",
                selected = currentDestination == LauncherDestination.DASHBOARD,
                onClick = { onNavigate(LauncherDestination.DASHBOARD) },
            )

            val vScrollState = rememberScrollState()
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 4.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(vScrollState),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    dockTopwaySlots.forEach { slot ->
                        val (icon, defaultLabel) = slotIconAndLabel(slot)
                        val resolved = topwaySlots[slot]
                        val label = if (resolved?.isOverride == true && !resolved.resolvedAppLabel.isNullOrBlank()) {
                            resolved.resolvedAppLabel
                        } else {
                            defaultLabel
                        }
                        DockActionButton(
                            icon = icon,
                            label = label,
                            selected = false,
                            onClick = { onLaunchSlot(slot) },
                        )
                    }
                    pinnedApps.forEach { app ->
                        PinnedAppDockButton(
                            app = app,
                            iconStyle = iconStyle,
                            iconRevision = iconRevision,
                            onClick = { onLaunchApp(app) },
                        )
                    }
                }
                if (vScrollState.canScrollForward) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .width(26.dp)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(colors.accent.copy(alpha = 0.65f)),
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                DockActionButton(
                    icon = Icons.Rounded.Apps,
                    label = "Apps",
                    selected = currentDestination == LauncherDestination.APP_DRAWER,
                    onClick = { onNavigate(LauncherDestination.APP_DRAWER) },
                )
                DockActionButton(
                    icon = Icons.Rounded.Tune,
                    label = "Atur",
                    selected = currentDestination == LauncherDestination.SETTINGS,
                    showBadge = hasUpdateAvailable,
                    onClick = { onNavigate(LauncherDestination.SETTINGS) },
                )
            }
        }
    } else {
        Row(
            modifier = containerModifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            DockActionButton(
                icon = Icons.Rounded.Home,
                label = "Home",
                selected = currentDestination == LauncherDestination.DASHBOARD,
                onClick = { onNavigate(LauncherDestination.DASHBOARD) },
            )

            val hScrollState = rememberScrollState()
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp),
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(hScrollState),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    dockTopwaySlots.forEach { slot ->
                        val (icon, defaultLabel) = slotIconAndLabel(slot)
                        val resolved = topwaySlots[slot]
                        val label = if (resolved?.isOverride == true && !resolved.resolvedAppLabel.isNullOrBlank()) {
                            resolved.resolvedAppLabel
                        } else {
                            defaultLabel
                        }
                        DockActionButton(
                            icon = icon,
                            label = label,
                            selected = false,
                            onClick = { onLaunchSlot(slot) },
                        )
                    }
                    pinnedApps.forEach { app ->
                        PinnedAppDockButton(
                            app = app,
                            iconStyle = iconStyle,
                            iconRevision = iconRevision,
                            onClick = { onLaunchApp(app) },
                        )
                    }
                }
                if (hScrollState.canScrollForward) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(3.dp)
                            .height(26.dp)
                            .clip(CircleShape)
                            .background(colors.accent.copy(alpha = 0.65f)),
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                DockActionButton(
                    icon = Icons.Rounded.Apps,
                    label = "Apps",
                    selected = currentDestination == LauncherDestination.APP_DRAWER,
                    onClick = { onNavigate(LauncherDestination.APP_DRAWER) },
                )
                DockActionButton(
                    icon = Icons.Rounded.Tune,
                    label = "Atur",
                    selected = currentDestination == LauncherDestination.SETTINGS,
                    showBadge = hasUpdateAvailable,
                    onClick = { onNavigate(LauncherDestination.SETTINGS) },
                )
            }
        }
    }
}

private fun slotIconAndLabel(slot: TopwaySlot): Pair<ImageVector, String> = when (slot) {
    TopwaySlot.NAVIGATION -> Icons.Rounded.Navigation to "Nav"
    TopwaySlot.RADIO -> Icons.Rounded.Radio to "Radio"
    TopwaySlot.BLUETOOTH -> Icons.Rounded.Bluetooth to "BT"
    TopwaySlot.DSP_EQ -> Icons.Rounded.Equalizer to "DSP"
    TopwaySlot.ZLINK_CARPLAY -> Icons.Rounded.CastConnected to "ZLink"
    TopwaySlot.CAMERA_360 -> Icons.Rounded.CameraAlt to "Kamera"
}

@Composable
private fun DockActionButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    showBadge: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = LocalHeadunitColors.current
    val shape = RoundedCornerShape(HeadunitRadii.medium)
    val bg = if (selected) colors.accentSoft else colors.cardSurface
    val borderColor = if (selected) colors.accent.copy(alpha = 0.65f) else colors.cardBorder.copy(alpha = 0.45f)
    val tint = if (selected) colors.accent else colors.primaryText

    Box(
        modifier = Modifier
            .size(72.dp)
            .clip(shape)
            .background(bg)
            .border(0.75.dp, borderColor, shape)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(30.dp),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                color = tint,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (showBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(colors.warning),
            )
        }
    }
}

@Composable
private fun PinnedAppDockButton(
    app: AppEntry,
    iconStyle: DockIconStyle,
    iconRevision: Int,
    onClick: () -> Unit,
) {
    val colors = LocalHeadunitColors.current
    val context = LocalContext.current
    val shape = RoundedCornerShape(HeadunitRadii.medium)
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = app.packageName, key2 = iconRevision) {
        value = withContext(Dispatchers.IO) {
            AppIconCache.getOrLoad(context, app.packageName, 128)
        }
    }
    val monotonePaletteFilter = remember(colors.accent, colors.isDark, iconStyle) {
        if (iconStyle == DockIconStyle.COLORED_FRAME) {
            null
        } else {
            val grayscale = ColorMatrix().apply { setToSaturation(0f) }
            if (colors.isDark) {
                val r = colors.accent.red.coerceAtLeast(0.55f)
                val g = colors.accent.green.coerceAtLeast(0.55f)
                val b = colors.accent.blue.coerceAtLeast(0.55f)
                val tint = ColorMatrix(
                    floatArrayOf(
                        r * 0.65f, 0f, 0f, 0f, r * 255f * 0.35f,
                        0f, g * 0.65f, 0f, 0f, g * 255f * 0.35f,
                        0f, 0f, b * 0.65f, 0f, b * 255f * 0.35f,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                )
                tint.timesAssign(grayscale)
                ColorFilter.colorMatrix(tint)
            } else {
                ColorFilter.colorMatrix(grayscale)
            }
        }
    }

    Column(
        modifier = Modifier
            .size(72.dp)
            .clip(shape)
            .background(colors.cardSurface)
            .border(0.75.dp, colors.cardBorder.copy(alpha = 0.45f), shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        val currentBitmap = bitmap
        if (currentBitmap != null) {
            val useBadge = !colors.isDark || iconStyle == DockIconStyle.COLORED_FRAME
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .then(
                        if (useBadge) {
                            Modifier
                                .background(
                                    if (colors.isDark) colors.cardSurfaceElevated else androidx.compose.ui.graphics.Color(0xFFF3F6FA),
                                )
                                .border(0.75.dp, colors.cardBorder.copy(alpha = 0.7f), CircleShape)
                        } else {
                            Modifier
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    bitmap = currentBitmap,
                    contentDescription = app.label,
                    colorFilter = monotonePaletteFilter,
                    modifier = Modifier
                        .size(if (useBadge) 24.dp else 30.dp)
                        .clip(CircleShape),
                )
            }
        } else {
            Text(
                text = app.label.take(2).uppercase(),
                color = colors.primaryText,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = app.label,
            color = colors.primaryText,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
