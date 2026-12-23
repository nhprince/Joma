package com.drdisagree.teledrive.presentation.settings.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.data.repository.ActiveChannel
import com.drdisagree.teledrive.domain.repository.StorageHealthReport
import com.drdisagree.teledrive.domain.repository.StorageHealthRepository
import com.drdisagree.teledrive.domain.repository.StorageHealthSeverity
import com.drdisagree.teledrive.presentation.settings.SettingsSectionTitle
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/**
 * Read-only Storage Health Audit card (`REL-10`).
 * Never modifies Room tables or remote Telegram messages; repair actions are preview-only.
 */
@Composable
internal fun StorageHealthCard(
    repository: StorageHealthRepository = koinInject(),
    activeChannel: ActiveChannel = koinInject()
) {
    val scope = rememberCoroutineScope()
    var running by remember { mutableStateOf(false) }
    var report by remember { mutableStateOf<StorageHealthReport?>(null) }
    var previewSteps by remember { mutableStateOf<List<String>>(emptyList()) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    SettingsSectionTitle("Storage Health")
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Filled.HealthAndSafety,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Read-only integrity check",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Scans local index for missing parts, orphans, and pending backlogs.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    enabled = !running,
                    onClick = {
                        running = true
                        errorMessage = null
                        scope.launch {
                            runCatching {
                                val chatId = activeChannel.id()
                                val audit = repository.audit(chatId)
                                val preview = repository.previewRepair(audit)
                                audit to preview
                            }.onSuccess { (audit, preview) ->
                                report = audit
                                previewSteps = preview
                            }.onFailure { err ->
                                errorMessage = err.message ?: "Audit failed"
                            }
                            running = false
                        }
                    }
                ) {
                    if (running) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(if (report == null) "Run Audit" else "Re-run")
                    }
                }
            }

            errorMessage?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            report?.let { r ->
                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val icon = when {
                        r.errorCount > 0 -> Icons.Filled.Error
                        r.warningCount > 0 -> Icons.Filled.Warning
                        else -> Icons.Filled.CheckCircle
                    }
                    val tint = when {
                        r.errorCount > 0 -> MaterialTheme.colorScheme.error
                        r.warningCount > 0 -> MaterialTheme.colorScheme.tertiary
                        else -> MaterialTheme.colorScheme.primary
                    }
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (r.isHealthy) {
                            "Healthy · ${r.totalFiles} files (${r.multipartFiles} split)"
                        } else {
                            "${r.issues.size} issue(s) · ${r.totalFiles} files (${r.multipartFiles} split)"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = tint
                    )
                }

                r.issues.forEach { issue ->
                    val color = when (issue.severity) {
                        StorageHealthSeverity.ERROR -> MaterialTheme.colorScheme.error
                        StorageHealthSeverity.WARNING -> MaterialTheme.colorScheme.tertiary
                        StorageHealthSeverity.INFO -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Text(
                        text = "• [${issue.severity.name}] ${issue.summary} (${issue.count})",
                        style = MaterialTheme.typography.bodySmall,
                        color = color
                    )
                }

                if (previewSteps.isNotEmpty()) {
                    Text(
                        text = "Repair preview (non-destructive):",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    previewSteps.forEach { step ->
                        Text(
                            text = "  – $step",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
