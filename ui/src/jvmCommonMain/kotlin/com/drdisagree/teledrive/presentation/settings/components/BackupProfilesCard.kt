package com.drdisagree.teledrive.presentation.settings.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drdisagree.teledrive.data.repository.ActiveChannel
import com.drdisagree.teledrive.domain.repository.BackupProfile
import com.drdisagree.teledrive.domain.repository.BackupProfileRepository
import com.drdisagree.teledrive.presentation.settings.SettingsSectionTitle
import java.util.UUID
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/**
 * Named Backup Profiles management card (`CORE-04`).
 */
@Composable
internal fun BackupProfilesCard(
    repository: BackupProfileRepository = koinInject(),
    activeChannel: ActiveChannel = koinInject()
) {
    val scope = rememberCoroutineScope()
    val chatId by activeChannel.observe().collectAsStateWithLifecycle(initialValue = null)
    val profiles by remember(chatId) {
        repository.observeProfiles(chatId)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    var showCreate by remember { mutableStateOf(false) }

    if (showCreate && chatId != null) {
        var name by remember { mutableStateOf("") }
        var sourcePath by remember { mutableStateOf("") }
        var wifiOnly by remember { mutableStateOf(true) }
        var chargingOnly by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("New backup profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Profile name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = sourcePath,
                        onValueChange = { sourcePath = it },
                        label = { Text("Source folder path") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = wifiOnly, onCheckedChange = { wifiOnly = it })
                        Text("Wi-Fi only", style = MaterialTheme.typography.bodyMedium)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = chargingOnly, onCheckedChange = { chargingOnly = it })
                        Text("Only while charging", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank(),
                    onClick = {
                        val now = System.currentTimeMillis()
                        val sources = sourcePath.trim().takeIf(String::isNotEmpty)?.let(::listOf).orEmpty()
                        val profile = BackupProfile(
                            id = UUID.randomUUID().toString(),
                            name = name.trim(),
                            chatId = chatId!!,
                            sourcePaths = sources,
                            enabled = true,
                            wifiOnly = wifiOnly,
                            chargingOnly = chargingOnly,
                            createdAt = now,
                            updatedAt = now
                        )
                        showCreate = false
                        scope.launch { repository.save(profile) }
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreate = false }) { Text("Cancel") }
            }
        )
    }

    SettingsSectionTitle("Backup Profiles")
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (profiles.isEmpty()) {
                Text(
                    text = if (chatId == null) {
                        "Select a storage drive to create named backup profiles."
                    } else {
                        "No named backup profiles yet."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                profiles.forEach { profile ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val ruleSummary = buildList {
                                add("${profile.sourcePaths.size} folder(s)")
                                if (profile.wifiOnly) add("Wi-Fi")
                                if (profile.chargingOnly) add("Charging")
                            }.joinToString(" · ")
                            Text(
                                text = ruleSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = profile.enabled,
                            onCheckedChange = { enabled ->
                                scope.launch {
                                    repository.setEnabled(profile.id, enabled, System.currentTimeMillis())
                                }
                            }
                        )
                        IconButton(
                            onClick = { scope.launch { repository.delete(profile.id) } }
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete profile")
                        }
                    }
                }
            }

            OutlinedButton(
                enabled = chatId != null,
                onClick = { showCreate = true }
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Text("Add profile", modifier = Modifier.padding(start = 6.dp))
            }
        }
    }
}
