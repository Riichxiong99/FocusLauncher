package com.xiong.focuslauncher.presentation.permission

import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

enum class PermissionStep {
    USAGE_STATS,
    OVERLAY,
    BATTERY
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionScreen(
    onPermissionGranted: () -> Unit
) {
    val context = LocalContext.current

    var currentStep by remember {
        mutableStateOf(getCurrentStep(context))
    }

    LaunchedEffect(Unit) {
        // Check permissions periodically
        while (true) {
            kotlinx.coroutines.delay(1000)
            val step = getCurrentStep(context)
            currentStep = step
            if (step == null) {
                onPermissionGranted()
                break
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Permission Required") }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Step indicator
            currentStep?.let { step ->
                Text(
                    text = "Step ${step.ordinal + 1} of 3",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(8.dp))

                LinearProgressIndicator(
                    progress = { (step.ordinal + 1) / 3f },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(32.dp))
            }

            when (currentStep) {
                PermissionStep.USAGE_STATS -> UsageStatsContent(context)
                PermissionStep.OVERLAY -> OverlayContent(context)
                PermissionStep.BATTERY -> BatteryContent(context)
                null -> {
                    Text(
                        text = "All permissions granted!",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun UsageStatsContent(context: Context) {
    PermissionContent(
        title = "Usage Access Permission",
        description = "FocusLauncher needs usage access permission to monitor app launches and block distracting apps during focus sessions.",
        buttonText = "Grant Usage Access",
        isGranted = hasUsageStatsPermission(context),
        onGrantClick = {
            val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            context.startActivity(intent)
        }
    )
}

@Composable
private fun OverlayContent(context: Context) {
    PermissionContent(
        title = "Display Over Other Apps",
        description = "FocusLauncher needs to display blocking screens over other apps when you try to open a blocked app during a focus session.",
        buttonText = "Grant Overlay Permission",
        isGranted = canDrawOverlays(context),
        onGrantClick = {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}")
            )
            context.startActivity(intent)
        }
    )
}

@Composable
private fun BatteryContent(context: Context) {
    PermissionContent(
        title = "Unrestricted Battery Usage",
        description = "To ensure focus sessions run reliably without interruption, please disable battery optimization for FocusLauncher. This prevents the system from stopping the app during focus sessions.",
        buttonText = "Disable Battery Optimization",
        isGranted = isIgnoringBatteryOptimizations(context),
        onGrantClick = {
            val intent = Intent(
                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                Uri.parse("package:${context.packageName}")
            )
            context.startActivity(intent)
        }
    )
}

@Composable
private fun PermissionContent(
    title: String,
    description: String,
    buttonText: String,
    isGranted: Boolean,
    onGrantClick: () -> Unit
) {
    Text(
        text = title,
        style = MaterialTheme.typography.headlineMedium,
        textAlign = TextAlign.Center
    )

    Spacer(modifier = Modifier.height(24.dp))

    Text(
        text = description,
        style = MaterialTheme.typography.bodyLarge,
        textAlign = TextAlign.Center
    )

    Spacer(modifier = Modifier.height(32.dp))

    Button(
        onClick = onGrantClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(buttonText)
    }

    Spacer(modifier = Modifier.height(16.dp))

    if (isGranted) {
        Text(
            text = "Permission granted!",
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

private fun getCurrentStep(context: Context): PermissionStep? {
    return when {
        !hasUsageStatsPermission(context) -> PermissionStep.USAGE_STATS
        !canDrawOverlays(context) -> PermissionStep.OVERLAY
        !isIgnoringBatteryOptimizations(context) -> PermissionStep.BATTERY
        else -> null
    }
}

fun hasUsageStatsPermission(context: Context): Boolean {
    val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
    val mode = appOps.checkOpNoThrow(
        AppOpsManager.OPSTR_GET_USAGE_STATS,
        Process.myUid(),
        context.packageName
    )
    return mode == AppOpsManager.MODE_ALLOWED
}

fun canDrawOverlays(context: Context): Boolean {
    return Settings.canDrawOverlays(context)
}

fun isIgnoringBatteryOptimizations(context: Context): Boolean {
    val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    return pm.isIgnoringBatteryOptimizations(context.packageName)
}

fun hasAllPermissions(context: Context): Boolean {
    return hasUsageStatsPermission(context) &&
           canDrawOverlays(context) &&
           isIgnoringBatteryOptimizations(context)
}

fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    } else {
        true
    }
}
