package com.xiong.focuslauncher.presentation.home

import android.content.Intent
import android.content.pm.LauncherApps
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.xiong.focuslauncher.domain.model.AppInfo
import com.xiong.focuslauncher.presentation.friction.FrictionDialog
import com.xiong.focuslauncher.presentation.stats.StatsViewModel
import kotlinx.coroutines.launch


@Composable
fun HomeScreen(
    onNavigateToSettings: () -> Unit = {},
    homeViewModel: HomeViewModel = viewModel(),
    statsViewModel: StatsViewModel = viewModel()
) {
    val apps by homeViewModel.filteredApps.collectAsState()
    val searchQuery by homeViewModel.searchQuery.collectAsState()
    val isLoading by homeViewModel.isLoading.collectAsState()
    val showFrictionDialog by homeViewModel.showFrictionDialog.collectAsState()
    val attemptCounts by homeViewModel.attemptCounts.collectAsState()

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val letterIndexMap = remember(apps) {
        buildMap {
            apps.forEachIndexed { index, app ->
                val ch = app.name.firstOrNull()?.uppercaseChar()
                    ?.takeIf { it.isLetter() } ?: '#'
                putIfAbsent(ch, index)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding()
    ) {
        StatsRow(statsViewModel = statsViewModel)

        if (isLoading) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            Box(modifier = Modifier.weight(1f)) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 8.dp)
                ) {
                    items(apps, key = { "${it.packageName}:${it.userSerial}" }) { app ->
                        AppListItem(
                            app = app,
                            onClick = { homeViewModel.launchApp(app) },
                            attemptCount = attemptCounts[app.packageName],
                            onPinToggle = { homeViewModel.togglePin(app) }
                        )
                    }

                    item(key = "settings_entry") {
                        SettingsRow(onClick = onNavigateToSettings)
                    }
                }

                if (searchQuery.isBlank() && letterIndexMap.isNotEmpty()) {
                    val hasPinnedApps = apps.any { it.isPinned }
                    AlphabetScrollBar(
                        letters = letterIndexMap.keys.sorted(),
                        modifier = Modifier.align(Alignment.CenterEnd),
                        onSettingsClick = onNavigateToSettings,
                        hasPinnedApps = hasPinnedApps,
                        onPinnedSectionClick = { coroutineScope.launch { listState.scrollToItem(0) } },
                        onLetterSelected = { letter ->
                            val index = letterIndexMap[letter] ?: return@AlphabetScrollBar
                            coroutineScope.launch { listState.scrollToItem(index) }
                        }
                    )
                }
            }
        }

        SearchBar(
            query = searchQuery,
            onQueryChange = { homeViewModel.onSearchQueryChange(it) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp)
        )
    }

    showFrictionDialog?.let { (appName, frictionType) ->
        FrictionDialog(
            appName = appName,
            frictionType = frictionType,
            onDismiss = { homeViewModel.dismissFrictionDialog() },
            onConfirm = { homeViewModel.confirmFrictionAndLaunch() }
        )
    }
}

@Composable
private fun AlphabetScrollBar(
    letters: List<Char>,
    onLetterSelected: (Char) -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
    hasPinnedApps: Boolean = false,
    onPinnedSectionClick: () -> Unit = {},
) {
    var activeLetter by remember { mutableStateOf<Char?>(null) }
    var activeLetterFraction by remember { mutableStateOf(0f) }

    Column(
        modifier = modifier.fillMaxHeight(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (hasPinnedApps) {
            IconButton(
                onClick = onPinnedSectionClick,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = "Pinned apps",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            // Letter strip
            Box(
                modifier = Modifier
                    .width(28.dp)
                    .fillMaxHeight()
                    .pointerInput(letters) {
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            down.consume()
                            fun processY(y: Float) {
                                val fraction = (y / size.height).coerceIn(0f, 1f)
                                val index = (fraction * letters.size)
                                    .toInt()
                                    .coerceIn(0, letters.size - 1)
                                activeLetter = letters[index]
                                activeLetterFraction = fraction
                                onLetterSelected(letters[index])
                            }
                            processY(down.position.y)
                            do {
                                val event = awaitPointerEvent()
                                event.changes.forEach { it.consume() }
                                event.changes.firstOrNull()?.let { processY(it.position.y) }
                            } while (event.changes.any { it.pressed })
                            activeLetter = null
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    letters.forEach { letter ->
                        Text(
                            text = letter.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (activeLetter == letter)
                                MaterialTheme.colorScheme.primary
                            else
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    }
                }
            }


            activeLetter?.let { letter ->
                Surface(
                    modifier = Modifier
                        .size(56.dp)
                        .align(Alignment.TopEnd)
                        .offset(x = (-36).dp, y = (activeLetterFraction * 1f).dp),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary,
                    tonalElevation = 4.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = letter.toString(),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }

        IconButton(
            onClick = onSettingsClick,
            modifier = Modifier.size(28.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = "Settings",
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun StatsRow(statsViewModel: StatsViewModel) {
    val hasPermission by statsViewModel.hasPermission.collectAsState()
    val unlockCount by statsViewModel.unlockCountToday.collectAsState()
    val screenTimeMs by statsViewModel.screenTimeToday.collectAsState()
    val context = LocalContext.current

    if (!hasPermission) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    context.startActivity(
                        Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Tap to grant Usage Access for stats",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            StatItem(
                value = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P)
                    "$unlockCount" else "—",
                label = "unlocks today"
            )
            StatItem(
                value = formatScreenTime(screenTimeMs),
                label = "screen time"
            )
        }
    }
}

@Composable
private fun StatItem(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, style = MaterialTheme.typography.titleLarge)
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun formatScreenTime(ms: Long): String {
    val totalMinutes = ms / 60_000
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
}

@Composable
private fun SettingsRow(onClick: () -> Unit) {
    Column {
        HorizontalDivider(modifier = Modifier.padding(top = 8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(text = "Settings", style = MaterialTheme.typography.titleMedium)
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier,
        placeholder = { Text("Search apps...") },
        singleLine = true,
        shape = RoundedCornerShape(50.dp),
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        colors = TextFieldDefaults.colors(
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
        )
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppListItem(
    app: AppInfo,
    onClick: () -> Unit,
    attemptCount: Int? = null,
    onPinToggle: () -> Unit = {}
) {
    var showMenu by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = { showMenu = true }
            )
            .padding(vertical = 12.dp, horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f, fill = false)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (app.isPinned) {
                    Icon(
                        imageVector = Icons.Filled.PushPin,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(14.dp)
                            .padding(end = 4.dp)
                    )
                }
                Text(
                    text = app.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (app.isBlocked)
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    else
                        MaterialTheme.colorScheme.onSurface
                )
            }
            if (app.isBlocked) {
                val label = if ((attemptCount ?: 0) > 0)
                    "$attemptCount attempt${if (attemptCount == 1) "" else "s"} this session"
                else
                    "Blocked"
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                )
            }
        }
        if (app.isWorkProfile) {
            Spacer(modifier = Modifier.width(6.dp))
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(
                    text = "Work",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
        }

        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false }
        ) {
            DropdownMenuItem(
                text = { Text(if (app.isPinned) "Unpin" else "Pin to top") },
                onClick = {
                    onPinToggle()
                    showMenu = false
                }
            )

            DropdownMenuItem(
                text = { Text("App info") },
                onClick = {
                    try {
                        val launcherApps = context.getSystemService(LauncherApps::class.java)
                        val activities = launcherApps.getActivityList(app.packageName, app.userHandle)
                        if (activities.isNotEmpty()) {
                            launcherApps.startAppDetailsActivity(
                                activities[0].componentName,
                                app.userHandle,
                                null,
                                null
                            )
                        }
                    } catch (_: Exception) { }
                    showMenu = false
                }
            )
        }
    }
}

