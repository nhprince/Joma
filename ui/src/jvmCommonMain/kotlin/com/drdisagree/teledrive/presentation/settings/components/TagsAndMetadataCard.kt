package com.drdisagree.teledrive.presentation.settings.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drdisagree.teledrive.data.repository.ActiveChannel
import com.drdisagree.teledrive.domain.repository.FileTag
import com.drdisagree.teledrive.domain.repository.MetadataRepository
import com.drdisagree.teledrive.presentation.settings.SettingsSectionTitle
import java.util.UUID
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/**
 * Tags management card (`CORE-05`).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TagsAndMetadataCard(
    repository: MetadataRepository = koinInject(),
    activeChannel: ActiveChannel = koinInject()
) {
    val scope = rememberCoroutineScope()
    val chatId by activeChannel.observe().collectAsStateWithLifecycle(initialValue = null)
    val tags by remember(chatId) {
        repository.observeTags(chatId)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    var newTagName by remember { mutableStateOf("") }

    SettingsSectionTitle("Tags")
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
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = newTagName,
                    onValueChange = { newTagName = it },
                    label = { Text("New tag") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    enabled = newTagName.isNotBlank(),
                    onClick = {
                        val name = newTagName.trim()
                        newTagName = ""
                        scope.launch {
                            repository.saveTag(
                                FileTag(
                                    id = UUID.randomUUID().toString(),
                                    chatId = chatId,
                                    name = name,
                                    colorHex = "#EAB308",
                                    createdAt = System.currentTimeMillis()
                                )
                            )
                        }
                    }
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add tag")
                }
            }

            if (tags.isEmpty()) {
                Text(
                    text = "No tags yet. Create tags to organize files independent of folders.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    tags.forEach { tag ->
                        AssistChip(
                            onClick = {},
                            label = { Text(tag.name) },
                            trailingIcon = {
                                IconButton(
                                    onClick = { scope.launch { repository.deleteTag(tag.id) } }
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = "Delete tag")
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
