package com.xiong.focuslauncher.presentation.focus

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.xiong.focuslauncher.domain.model.AppInfo
import com.xiong.focuslauncher.presentation.home.HomeViewModel
import com.xiong.focuslauncher.presentation.home.SearchBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusScreen(
    onSessionStarted: () -> Unit = {},
    focusViewModel: FocusViewModel = viewModel(),
    homeViewModel: HomeViewModel = viewModel()
) {
    val selectedApps by focusViewModel.selectedApps.collectAsState()
    val apps by homeViewModel.apps.collectAsState()

    var showConfirmDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Focus Mode") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            SetupView(
                apps = apps,
                selectedApps = selectedApps,
                onToggleApp = { focusViewModel.toggleAppSelection(it) },
                onStartSession = { showConfirmDialog = true },
                onSelectAll = { focusViewModel.selectAllApps(apps) },
                onDeselectAll = { focusViewModel.deselectAllApps() }
            )
        }
    }

    if (showConfirmDialog) {
        ConfirmFocusDialog(
            onDismiss = { showConfirmDialog = false },
            onConfirm = { duration ->
                focusViewModel.startFocusSession(duration)
                showConfirmDialog = false
                onSessionStarted()
            }
        )
    }
}

@Composable
fun SetupView(
    apps: List<AppInfo>,
    selectedApps: Set<AppInfo>,
    onToggleApp: (AppInfo) -> Unit,
    onStartSession: () -> Unit,
    onSelectAll: () -> Unit,
    onDeselectAll: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredApps = remember(apps, searchQuery) {
        val trimmed = searchQuery.trim()
        if (trimmed.isBlank()) apps
        else apps.filter { it.name.contains(trimmed, ignoreCase = true) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Select apps to block:",
            style = MaterialTheme.typography.titleLarge
        )

        Spacer(modifier = Modifier.height(12.dp))

        SearchBar(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onSelectAll,
                modifier = Modifier.weight(1f)
            ) {
                Text("Select All")
            }

            OutlinedButton(
                onClick = onDeselectAll,
                modifier = Modifier.weight(1f)
            ) {
                Text("Deselect All")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "${selectedApps.size} apps selected",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filteredApps, key = { "${it.packageName}:${it.userSerial}" }) { app ->
                AppCheckboxItem(
                    app = app,
                    isSelected = selectedApps.contains(app),
                    onToggle = { onToggleApp(app) }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onStartSession,
            modifier = Modifier.fillMaxWidth(),
            enabled = selectedApps.isNotEmpty()
        ) {
            Text("Start Focus Session")
        }
    }
}

@Composable
fun ConfirmFocusDialog(
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var selectedDuration by remember { mutableStateOf(30) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Start Focus Session") },
        text = {
            Column {
                Text(
                    text = "Once started, this session cannot be stopped early.",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.error
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Duration",
                    style = MaterialTheme.typography.labelLarge
                )

                Spacer(modifier = Modifier.height(8.dp))

                listOf(1, 15, 30, 45, 60, 90, 120, 180, 480, 720, 1440).forEach { duration ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedDuration == duration,
                            onClick = { selectedDuration = duration }
                        )
                        if (duration < 60) {
                            Text("$duration minutes")
                        } else {
                            val hours = duration / 60
                            Text(if (hours == 1) "1 hour" else "$hours hours")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(selectedDuration) }) {
                Text("Start Session")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun AppCheckboxItem(
    app: AppInfo,
    isSelected: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = isSelected,
            onCheckedChange = { onToggle() }
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = app.name, modifier = Modifier.weight(1f, fill = false))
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
    }
}
