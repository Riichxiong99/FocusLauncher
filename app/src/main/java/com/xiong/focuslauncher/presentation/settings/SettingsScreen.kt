package com.xiong.focuslauncher.presentation.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.xiong.focuslauncher.data.local.entity.FrictionType
import com.xiong.focuslauncher.domain.model.AppInfo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToAppFriction: () -> Unit,
    onNavigateToFocus: () -> Unit,
    viewModel: SettingsViewModel = viewModel()
) {
    val strictModeEnabled by viewModel.strictModeEnabled.collectAsState()
    val rootAvailable by viewModel.isRootAvailable.collectAsState()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // ── Add new settings menu items here ──────────────────────────────
            item(key = "menu_app_friction") {
                SettingsMenuItem(
                    title = "App Friction",
                    description = "Add delays or prompts before opening specific apps",
                    onClick = onNavigateToAppFriction
                )
            }

            item(key = "menu_focus_mode") {
                SettingsMenuItem(
                    title = "Focus Mode",
                    description = "Block distracting apps for a set duration",
                    onClick = onNavigateToFocus
                )
            }

            item(key = "menu_strict_mode") {
                SettingsToggleItem(
                    title = "Strict Mode",
                    description = if (rootAvailable)
                        "Use root to fully disable blocked apps during focus sessions"
                    else
                        "Requires a rooted device",
                    checked = strictModeEnabled,
                    enabled = rootAvailable,
                    onCheckedChange = { viewModel.setStrictMode(it) }
                )
            }
        }
    }
}

@Composable
fun SettingsMenuItem(
    title: String,
    description: String,
    onClick: () -> Unit
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }
        HorizontalDivider()
    }
}

@Composable
fun SettingsToggleItem(
    title: String,
    description: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled) { onCheckedChange(!checked) }
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                        .copy(alpha = if (enabled) 1f else 0.38f)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled
            )
        }
        HorizontalDivider()
    }
}

// ── Shared friction utilities (used by AppFrictionScreen) ──────────────────────

@Composable
fun FrictionTypeDialog(
    app: AppInfo,
    currentType: FrictionType,
    onDismiss: () -> Unit,
    onSelect: (FrictionType) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set friction for ${app.name}") },
        text = {
            Column {
                FrictionType.entries.forEach { type ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(type) }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = currentType == type, onClick = { onSelect(type) })
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = getFrictionLabel(type),
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = getFrictionDescription(type),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}



fun getFrictionLabel(type: FrictionType): String = when (type) {
    FrictionType.NONE -> "No friction"
    FrictionType.TYPE_NAME -> "Type app name"
    FrictionType.DELAY_3S -> "3 second delay"
    FrictionType.DELAY_5S -> "5 second delay"
    FrictionType.DELAY_10S -> "10 second delay"
    FrictionType.CONFIRMATION -> "Confirmation dialog"
    FrictionType.BREATHING -> "Breathing exercise"
}

fun getFrictionDescription(type: FrictionType): String = when (type) {
    FrictionType.NONE -> "Open immediately"
    FrictionType.TYPE_NAME -> "Must type the full app name to open"
    FrictionType.DELAY_3S -> "Wait 3 seconds before opening"
    FrictionType.DELAY_5S -> "Wait 5 seconds before opening"
    FrictionType.DELAY_10S -> "Wait 10 seconds before opening"
    FrictionType.CONFIRMATION -> "Show confirmation before opening"
    FrictionType.BREATHING -> "Complete a breathing exercise first"
}
