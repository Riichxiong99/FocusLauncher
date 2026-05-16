package com.xiong.focuslauncher.presentation.friction

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.xiong.focuslauncher.data.local.entity.FrictionType
import kotlinx.coroutines.delay

@Composable
fun FrictionDialog(
    appName: String,
    frictionType: FrictionType,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    when (frictionType) {
        FrictionType.NONE -> {
            // No friction, launch immediately
            LaunchedEffect(Unit) {
                onConfirm()
            }
        }
        FrictionType.TYPE_NAME -> {
            TypeNameDialog(appName, onDismiss, onConfirm)
        }
        FrictionType.DELAY_3S -> {
            DelayDialog(appName, 3, onDismiss, onConfirm)
        }
        FrictionType.DELAY_5S -> {
            DelayDialog(appName, 5, onDismiss, onConfirm)
        }
        FrictionType.DELAY_10S -> {
            DelayDialog(appName, 10, onDismiss, onConfirm)
        }
        FrictionType.CONFIRMATION -> {
            ConfirmationDialog(appName, onDismiss, onConfirm)
        }
        FrictionType.BREATHING -> {
            BreathingDialog(appName, onDismiss, onConfirm)
        }
    }
}

@Composable
fun TypeNameDialog(
    appName: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    var input by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Type to open") },
        text = {
            Column {
                Text("Type \"$appName\" to open this app")
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text(appName) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = input.equals(appName, ignoreCase = true)
            ) {
                Text("Open")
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
fun DelayDialog(
    appName: String,
    seconds: Int,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    var remaining by remember { mutableStateOf(seconds) }

    LaunchedEffect(Unit) {
        while (remaining > 0) {
            delay(1000)
            remaining--
        }
        onConfirm()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Wait to open") },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Opening $appName in...")
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "$remaining",
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { (seconds - remaining).toFloat() / seconds },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun ConfirmationDialog(
    appName: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Open $appName?") },
        text = {
            Text("Are you sure you want to open this app?")
        },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text("Yes, open")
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
fun BreathingDialog(
    appName: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    var phase by remember { mutableStateOf("Breathe in") }
    var count by remember { mutableStateOf(4) }
    var cycle by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        // 4-7-8 breathing: Breathe in 4s, hold 7s, out 8s
        while (cycle < 1) {  // One complete cycle
            // Breathe in (4 seconds)
            phase = "Breathe in"
            for (i in 4 downTo 1) {
                count = i
                delay(1000)
            }

            // Hold (7 seconds)
            phase = "Hold"
            for (i in 7 downTo 1) {
                count = i
                delay(1000)
            }

            // Breathe out (8 seconds)
            phase = "Breathe out"
            for (i in 8 downTo 1) {
                count = i
                delay(1000)
            }

            cycle++
        }
        onConfirm()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Take a breath") },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Before opening $appName")
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = phase,
                    style = MaterialTheme.typography.headlineSmall
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Skip")
            }
        }
    )
}
