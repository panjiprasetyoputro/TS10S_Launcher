package com.panji.headunitlauncher.ui.drawer

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.panji.headunitlauncher.data.apps.AppEntry
import com.panji.headunitlauncher.data.apps.AppIconCache
import com.panji.headunitlauncher.data.topway.CandidateTarget
import com.panji.headunitlauncher.data.topway.TopwaySlot
import com.panji.headunitlauncher.ui.HeadunitUiState
import com.panji.headunitlauncher.ui.theme.HeadunitRadii
import com.panji.headunitlauncher.ui.theme.LocalHeadunitColors
import com.panji.headunitlauncher.ui.theme.liquidGlass

private enum class DrawerFilter(val label: String) {
    ALL("Semua"),
    NAV("Navigasi"),
    MEDIA("Media"),
    PINNED("Favorit"),
    HIDDEN("Tersembunyi"),
}

private fun isNavApp(pkg: String): Boolean {
    val lower = pkg.lowercase()
    return lower.contains("maps") || lower.contains("waze") || lower.contains("nav") || lower.contains("gps")
}

private fun isMediaApp(pkg: String): Boolean {
    val lower = pkg.lowercase()
    return lower.contains("spotify") || lower.contains("music") || lower.contains("youtube") ||
        lower.contains("radio") || lower.contains("audio") || lower.contains("vlc") || lower.contains("plex")
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerScreen(
    uiState: HeadunitUiState,
    onLaunchApp: (AppEntry) -> Unit,
    onTogglePin: (String) -> Unit,
    onToggleHide: (String) -> Unit,
    onMapToTopwaySlot: (TopwaySlot, CandidateTarget) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onManageDock: () -> Unit = {},
    onLaunchSplitScreen: (String, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val colors = LocalHeadunitColors.current
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(DrawerFilter.ALL) }
    var selectedAppForOptions by remember { mutableStateOf<AppEntry?>(null) }

    val pinnedSet = uiState.preferences.pinnedPackages.toSet()
    val hiddenSet = uiState.preferences.hiddenPackages

    val filteredApps = remember(uiState.installedApps, searchQuery, activeFilter, pinnedSet, hiddenSet) {
        uiState.installedApps.filter { app ->
            val matchesQuery = searchQuery.isBlank() ||
                app.label.contains(searchQuery, ignoreCase = true) ||
                app.packageName.contains(searchQuery, ignoreCase = true)
            val matchesFilter = when (activeFilter) {
                DrawerFilter.ALL -> !hiddenSet.contains(app.packageName)
                DrawerFilter.NAV -> !hiddenSet.contains(app.packageName) && isNavApp(app.packageName)
                DrawerFilter.MEDIA -> !hiddenSet.contains(app.packageName) && isMediaApp(app.packageName)
                DrawerFilter.PINNED -> pinnedSet.contains(app.packageName)
                DrawerFilter.HIDDEN -> hiddenSet.contains(app.packageName)
            }
            matchesQuery && matchesFilter
        }
    }

    val indexLetters = remember(filteredApps) {
        filteredApps.mapNotNull { it.label.firstOrNull()?.uppercaseChar() }
            .filter { it in 'A'..'Z' }
            .distinct()
            .sorted()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Cari aplikasi...", color = colors.secondaryText) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.secondaryText) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Hapus pencarian",
                                tint = colors.secondaryText,
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.cardSurface.copy(alpha = 0.62f),
                    unfocusedContainerColor = colors.cardSurface.copy(alpha = 0.50f),
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = colors.cardBorder.copy(alpha = 0.55f),
                    focusedTextColor = colors.primaryText,
                    unfocusedTextColor = colors.primaryText,
                ),
                modifier = Modifier.weight(1f),
            )

            DrawerFilter.entries.forEach { filter ->
                val selected = activeFilter == filter
                Box(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .liquidGlass(
                            shape = RoundedCornerShape(HeadunitRadii.small),
                            elevated = !selected,
                            accentTint = if (selected) colors.accent else null,
                        )
                        .clickable(role = Role.Tab) { activeFilter = filter }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = filter.label,
                        color = if (selected) colors.accent else colors.primaryText,
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .liquidGlass(
                        shape = RoundedCornerShape(HeadunitRadii.small),
                        elevated = true,
                    )
                    .clickable(role = Role.Button, onClick = onManageDock)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = "Kelola Dock",
                    tint = colors.accent,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "Kelola Dock",
                    color = colors.accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        if (uiState.isLoadingApps && uiState.installedApps.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .liquidGlass(shape = RoundedCornerShape(HeadunitRadii.large)),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(color = colors.accent)
                    Text(
                        text = "Memuat daftar aplikasi...",
                        color = colors.secondaryText,
                        fontSize = 15.sp,
                    )
                }
            }
        } else if (filteredApps.isEmpty()) {
            val emptyMessage = when {
                searchQuery.isNotBlank() -> "Tidak ada aplikasi yang cocok dengan \"$searchQuery\"."
                activeFilter == DrawerFilter.PINNED -> "Belum ada aplikasi favorit. Tekan lama ikon aplikasi untuk pin ke Favorit."
                activeFilter == DrawerFilter.HIDDEN -> "Belum ada aplikasi yang disembunyikan."
                else -> "Belum ada aplikasi terpasang yang ditemukan."
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .liquidGlass(shape = RoundedCornerShape(HeadunitRadii.large))
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = emptyMessage,
                    color = colors.secondaryText,
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(5),
                    contentPadding = PaddingValues(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                items(filteredApps, key = { it.packageName }) { app ->
                    val isPinned = pinnedSet.contains(app.packageName)
                    val shape = RoundedCornerShape(18.dp)
                    val context = LocalContext.current
                    val bitmap by produceState<ImageBitmap?>(
                        initialValue = null,
                        key1 = app.packageName,
                        key2 = uiState.iconRevision,
                    ) {
                        value = withContext(Dispatchers.IO) {
                            AppIconCache.getOrLoad(context, app.packageName, 128)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .height(126.dp)
                            .liquidGlass(shape = shape, elevated = true)
                            .combinedClickable(
                                onClick = { onLaunchApp(app) },
                                onLongClick = { selectedAppForOptions = app },
                            )
                            .padding(12.dp),
                    ) {
                        if (isPinned) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = "Pinned",
                                tint = colors.accent,
                                modifier = Modifier
                                    .size(16.dp)
                                    .align(Alignment.TopEnd),
                            )
                        }

                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            val currentBitmap = bitmap
                            if (currentBitmap != null) {
                                Image(
                                    bitmap = currentBitmap,
                                    contentDescription = app.label,
                                    modifier = Modifier.size(54.dp),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(colors.accentSoft),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = app.label.take(2).uppercase(),
                                        color = colors.accent,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = app.label,
                                color = colors.primaryText,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                        }
                    }
                }

                if (indexLetters.size > 2) {
                    Column(
                        modifier = Modifier
                            .width(26.dp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.cardSurface.copy(alpha = 0.55f))
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        indexLetters.forEach { letter ->
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .clickable(role = Role.Button) {
                                        val idx = filteredApps.indexOfFirst {
                                            it.label.firstOrNull()?.uppercaseChar() == letter
                                        }
                                        if (idx >= 0) {
                                            scope.launch { gridState.animateScrollToItem(idx) }
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = letter.toString(),
                                    color = colors.secondaryText,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    selectedAppForOptions?.let { app ->
        val isPinned = pinnedSet.contains(app.packageName)
        val isHidden = hiddenSet.contains(app.packageName)

        AlertDialog(
            onDismissRequest = { selectedAppForOptions = null },
            title = { Text(text = app.label, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = app.packageName, fontSize = 12.sp, color = colors.secondaryText)
                    Spacer(modifier = Modifier.height(4.dp))
                    TextButton(onClick = {
                        onTogglePin(app.packageName)
                        selectedAppForOptions = null
                    }) {
                        Text(if (isPinned) "Lepas dari Dock" else "Pin ke Dock")
                    }
                    TextButton(onClick = {
                        onToggleHide(app.packageName)
                        selectedAppForOptions = null
                    }) {
                        Text(if (isHidden) "Tampilkan di App Drawer" else "Sembunyikan dari App Drawer")
                    }
                    Text(
                        text = "Petakan ke Slot Quick Hub:",
                        color = colors.secondaryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        TopwaySlot.entries.take(3).forEach { slot ->
                            TextButton(
                                onClick = {
                                    onMapToTopwaySlot(slot, CandidateTarget(app.packageName))
                                    selectedAppForOptions = null
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(slot.displayName.substringBefore(' '), fontSize = 12.sp)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        TopwaySlot.entries.drop(3).forEach { slot ->
                            TextButton(
                                onClick = {
                                    onMapToTopwaySlot(slot, CandidateTarget(app.packageName))
                                    selectedAppForOptions = null
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(slot.displayName.substringBefore(' '), fontSize = 12.sp)
                            }
                        }
                    }
                    if (app.packageName != "com.google.android.apps.maps") {
                        TextButton(onClick = {
                            onLaunchSplitScreen("com.google.android.apps.maps", app.packageName)
                            selectedAppForOptions = null
                        }) {
                            Text("Buka Split-Screen dengan Google Maps")
                        }
                    }
                    TextButton(onClick = {
                        onOpenAppInfo(app.packageName)
                        selectedAppForOptions = null
                    }) {
                        Text("Info Aplikasi")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedAppForOptions = null }) {
                    Text("Tutup")
                }
            },
        )
    }
}
