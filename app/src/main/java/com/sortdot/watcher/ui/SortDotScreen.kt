package com.sortdot.watcher.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sortdot.watcher.model.FileCategory
import com.sortdot.watcher.model.SortEvent
import com.sortdot.watcher.ui.components.CategoryNothingIcon
import com.sortdot.watcher.ui.components.DotDivider
import com.sortdot.watcher.ui.components.DotGridBackground
import com.sortdot.watcher.ui.components.DotMatrixText
import com.sortdot.watcher.ui.components.NothingPowerRingIcon
import com.sortdot.watcher.ui.components.PulsingStatusDot
import com.sortdot.watcher.ui.theme.NothingColors
import kotlinx.coroutines.delay
import java.util.Locale

private val CATEGORY_ROWS = FileCategory.entries.chunked(2)

@Composable
fun SortDotScreen(
    state: SortDotUiState,
    onRequestStoragePermission: () -> Unit,
    onToggleWatcher: () -> Unit,
    onSortNow: () -> Unit,
    onToggleCategory: (FileCategory) -> Unit,
    onToggleAutoSortOnStart: () -> Unit,
    onUndoEvent: (SortEvent) -> Unit,
    onClearHistory: () -> Unit,
    onDismissBanner: () -> Unit
) {
    LaunchedEffect(state.statusBanner) {
        if (state.statusBanner != null) {
            delay(2800)
            onDismissBanner()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NothingColors.Black)
            .statusBarsPadding()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Header
            item(key = "header", contentType = "header") {
                TopHeader(isWatcherRunning = state.isWatcherRunning)
            }

            // Storage Permission Banner
            if (!state.hasStorageAccess) {
                item(key = "permission", contentType = "permission") {
                    PermissionCard(onRequestClick = onRequestStoragePermission)
                }
            }

            // Hero Watcher Control Card
            item(key = "hero", contentType = "hero") {
                WatcherHeroCard(
                    state = state,
                    onToggleWatcher = onToggleWatcher,
                    onSortNow = onSortNow,
                    onToggleAutoSortOnStart = onToggleAutoSortOnStart
                )
            }

            // Categories Section Header
            item(key = "categories_header", contentType = "section") {
                Spacer(modifier = Modifier.height(4.dp))
                SectionHeader(
                    title = "CATEGORIES",
                    trailing = "${state.enabledCategories.size}/${FileCategory.entries.size} ON"
                )
            }

            // 2-Column Category Grid (flattened into LazyColumn rows)
            items(
                items = CATEGORY_ROWS,
                key = { row -> row.joinToString("_") { it.name } },
                contentType = { "category_row" }
            ) { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { category ->
                        CategoryCard(
                            category = category,
                            enabled = category in state.enabledCategories,
                            count = state.categoryCounts[category] ?: 0,
                            onClick = { onToggleCategory(category) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            // Recent Activity Section
            item(key = "activity_header", contentType = "section") {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeader(
                        title = "RECENT ACTIVITY",
                        trailing = if (state.recentEvents.isEmpty()) "EMPTY" else "${state.recentEvents.size}",
                        modifier = Modifier.weight(1f)
                    )
                    if (state.recentEvents.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "CLEAR",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            letterSpacing = 1.2.sp,
                            color = NothingColors.Muted,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onClearHistory)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (state.recentEvents.isEmpty()) {
                item(key = "empty_activity", contentType = "empty") {
                    EmptyActivityCard()
                }
            } else {
                items(
                    items = state.recentEvents,
                    key = { it.id },
                    contentType = { "activity_row" }
                ) { event ->
                    ActivityRow(
                        event = event,
                        onUndo = { onUndoEvent(event) }
                    )
                }
            }

            item(key = "bottom_spacer", contentType = "spacer") {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }

        // Floating Minimal Status Toast
        AnimatedVisibility(
            visible = state.statusBanner != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp)
        ) {
            state.statusBanner?.let { message ->
                Surface(
                    color = NothingColors.SurfaceElevated,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, NothingColors.BorderStrong)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(NothingColors.Red)
                        )
                        Text(
                            text = message,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp,
                            color = NothingColors.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TopHeader(isWatcherRunning: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            DotMatrixText(
                text = "SORT.",
                dotSize = 3.2.dp,
                dotSpacing = 1.5.dp,
                charSpacing = 5.dp,
                activeColor = NothingColors.White,
                accentLastDotColor = NothingColors.Red
            )
            Text(
                text = "DOWNLOADS WATCHER",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                letterSpacing = 1.8.sp,
                color = NothingColors.Muted
            )
        }

        Surface(
            color = NothingColors.Surface,
            shape = RoundedCornerShape(50),
            border = BorderStroke(
                1.dp,
                if (isWatcherRunning) NothingColors.Red.copy(alpha = 0.6f) else NothingColors.Border
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                PulsingStatusDot(isActive = isWatcherRunning)
                Text(
                    text = if (isWatcherRunning) "ACTIVE" else "IDLE",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    letterSpacing = 1.4.sp,
                    color = if (isWatcherRunning) NothingColors.White else NothingColors.Muted
                )
            }
        }
    }
}

@Composable
private fun PermissionCard(onRequestClick: () -> Unit) {
    Surface(
        color = NothingColors.Surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, NothingColors.Red.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(NothingColors.Red)
                )
                Text(
                    text = "STORAGE ACCESS REQUIRED",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.3.sp,
                    color = NothingColors.White
                )
            }
            Text(
                text = "Allow All Files Access so SORT. can watch /Download and move files into category folders.",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                lineHeight = 16.sp,
                color = NothingColors.Muted
            )
            Surface(
                color = NothingColors.Red,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onRequestClick)
            ) {
                Text(
                    text = "GRANT ACCESS",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp,
                    color = NothingColors.White,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                )
            }
        }
    }
}

@Composable
private fun WatcherHeroCard(
    state: SortDotUiState,
    onToggleWatcher: () -> Unit,
    onSortNow: () -> Unit,
    onToggleAutoSortOnStart: () -> Unit
) {
    Surface(
        color = NothingColors.Surface,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, NothingColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            DotGridBackground(modifier = Modifier.matchParentSize())

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "TOTAL SORTED",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            letterSpacing = 1.5.sp,
                            color = NothingColors.Muted
                        )
                        DotMatrixText(
                            text = String.format(Locale.US, "%03d", state.totalSorted.coerceAtMost(999)),
                            dotSize = 4.dp,
                            dotSpacing = 2.dp,
                            charSpacing = 6.dp,
                            activeColor = NothingColors.White,
                            inactiveColor = NothingColors.Dim.copy(alpha = 0.25f)
                        )
                        Text(
                            text = "PATH: /STORAGE/DOWNLOAD",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            letterSpacing = 0.8.sp,
                            color = NothingColors.Muted
                        )
                    }

                    // Tactile Nothing Power Ring Button
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape)
                            .background(
                                if (state.isWatcherRunning) NothingColors.RedSoft
                                else NothingColors.SurfaceElevated
                            )
                            .border(
                                width = 1.dp,
                                color = if (state.isWatcherRunning) NothingColors.Red else NothingColors.BorderStrong,
                                shape = CircleShape
                            )
                            .clickable(onClick = onToggleWatcher),
                        contentAlignment = Alignment.Center
                    ) {
                        NothingPowerRingIcon(
                            isActive = state.isWatcherRunning,
                            size = 60.dp
                        )
                    }
                }

                DotDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Auto-sort on start minimal toggle
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onToggleAutoSortOnStart)
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NothingPillSwitch(checked = state.autoSortOnStart)
                        Text(
                            text = "AUTO-SCAN",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            letterSpacing = 1.2.sp,
                            color = NothingColors.Muted
                        )
                    }

                    // Immediate Sort Now button
                    Surface(
                        color = NothingColors.SurfaceElevated,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, NothingColors.BorderStrong),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(enabled = !state.isSortingNow, onClick = onSortNow)
                    ) {
                        Text(
                            text = if (state.isSortingNow) "SORTING..." else "SORT NOW",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 1.4.sp,
                            color = NothingColors.White,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryCard(
    category: FileCategory,
    enabled: Boolean,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (enabled) NothingColors.Surface else NothingColors.Black,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (enabled) NothingColors.BorderStrong else NothingColors.Border
        ),
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryNothingIcon(
                    category = category,
                    tint = if (enabled) NothingColors.White else NothingColors.Dim,
                    accent = if (enabled) NothingColors.Red else NothingColors.Dim,
                    size = 24.dp
                )
                NothingPillSwitch(checked = enabled)
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = category.displayLabel,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.2.sp,
                    color = if (enabled) NothingColors.White else NothingColors.Muted
                )
                Text(
                    text = category.subtitle,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    letterSpacing = 0.5.sp,
                    color = NothingColors.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "/${category.folderName}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = NothingColors.Dim
                )
                Text(
                    text = "$count",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = if (enabled) NothingColors.White else NothingColors.Dim
                )
            }
        }
    }
}

@Composable
private fun NothingPillSwitch(checked: Boolean) {
    Box(
        modifier = Modifier
            .width(34.dp)
            .height(18.dp)
            .clip(RoundedCornerShape(50))
            .background(NothingColors.SurfaceElevated)
            .border(
                width = 1.dp,
                color = if (checked) NothingColors.BorderStrong else NothingColors.Border,
                shape = RoundedCornerShape(50)
            )
            .padding(horizontal = 3.dp),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(if (checked) NothingColors.Red else NothingColors.Dim)
        )
    }
}

@Composable
private fun SectionHeader(
    title: String,
    trailing: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            letterSpacing = 1.6.sp,
            color = NothingColors.Muted
        )
        Text(
            text = trailing,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            letterSpacing = 1.2.sp,
            color = NothingColors.Dim
        )
    }
}

@Composable
private fun EmptyActivityCard() {
    Surface(
        color = NothingColors.Surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, NothingColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "NO FILES MOVED YET",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                letterSpacing = 1.4.sp,
                color = NothingColors.Muted
            )
            Text(
                text = "Enable the watcher or tap SORT NOW",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = NothingColors.Dim
            )
        }
    }
}

@Composable
private fun ActivityRow(
    event: SortEvent,
    onUndo: () -> Unit
) {
    Surface(
        color = NothingColors.Surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, NothingColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CategoryNothingIcon(
                category = event.category,
                tint = NothingColors.White,
                accent = NothingColors.Red,
                size = 20.dp
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                val subtitle = remember(event.category, event.sizeBytes, event.timestampMillis) {
                    "-> /${event.category.folderName} · ${formatBytes(event.sizeBytes)} · ${formatRelativeTime(event.timestampMillis)}"
                }
                Text(
                    text = event.fileName,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = NothingColors.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = NothingColors.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                color = NothingColors.SurfaceElevated,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, NothingColors.Border),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onUndo)
            ) {
                Text(
                    text = "UNDO",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    letterSpacing = 1.sp,
                    color = NothingColors.Muted,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "${bytes}B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format(Locale.US, "%.0fKB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format(Locale.US, "%.1fMB", mb)
    val gb = mb / 1024.0
    return String.format(Locale.US, "%.2fGB", gb)
}

private fun formatRelativeTime(timestampMillis: Long): String {
    val diffSec = ((System.currentTimeMillis() - timestampMillis) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60 -> "just now"
        diffSec < 3600 -> "${diffSec / 60}m ago"
        diffSec < 86400 -> "${diffSec / 3600}h ago"
        else -> "${diffSec / 86400}d ago"
    }
}
