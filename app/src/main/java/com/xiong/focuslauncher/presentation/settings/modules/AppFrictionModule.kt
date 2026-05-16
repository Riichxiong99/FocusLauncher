package com.xiong.focuslauncher.presentation.settings.modules

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.xiong.focuslauncher.data.local.entity.FrictionType
import com.xiong.focuslauncher.domain.model.AppInfo
import com.xiong.focuslauncher.presentation.settings.getFrictionLabel

/**
 * Settings module: per-app friction.
 *
 * To add a new settings module:
 *   1. Create a new file in this package: `fun LazyListScope.myModule(...) { ... }`
 *   2. Add a `item(key = "settings_my_title") { SettingsSectionTitle(...) }` as the header.
 *   3. Add your rows with `items(...)` or `item(...)` below it.
 *   4. Call `myModule(...)` from SettingsScreen's LazyColumn.
 */
fun LazyListScope.appFrictionModule(
    apps: List<AppInfo>,
    frictionSettings: Map<Pair<String, Long>, FrictionType>,
    onAppClick: (AppInfo) -> Unit
) {
    item(key = "settings_friction_title") {
        SettingsSectionTitle(
            title = "App Friction",
            description = "Add a delay, confirmation, or breathing exercise before opening an app"
        )
    }

    items(
        items = apps,
        key = { "friction_${it.packageName}:${it.userSerial}" }
    ) { app ->
        FrictionAppRow(
            app = app,
            currentFriction = frictionSettings[app.packageName to app.userSerial]
                ?: FrictionType.NONE,
            onClick = { onAppClick(app) }
        )
    }
}

@Composable
fun SettingsSectionTitle(title: String, description: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    HorizontalDivider()
}

@Composable
private fun FrictionAppRow(
    app: AppInfo,
    currentFriction: FrictionType,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = app.name,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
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
            Text(
                text = getFrictionLabel(currentFriction),
                style = MaterialTheme.typography.bodySmall,
                color = if (currentFriction == FrictionType.NONE)
                    MaterialTheme.colorScheme.onSurfaceVariant
                else
                    MaterialTheme.colorScheme.primary
            )
        }
    }
    HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
}
