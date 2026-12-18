package com.dot.gallery.app.presentation.mediatags

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dot.gallery.domain.model.Profile
import kotlinx.coroutines.launch

/**
 * Assigns existing tags to the selected media and creates new global or profile-only tags.
 * A tag is checked when at least one selected item has it; partial assignment counts are shown.
 * Toggling applies the change to the entire current selection.
 */
@Composable
fun MediaTagEditorDialog(
    visible: Boolean,
    mediaIds: List<Long>,
    profileId: Long,
    viewModel: MediaTagViewModel,
    onDismiss: () -> Unit,
) {
    if (!visible || mediaIds.isEmpty() || profileId < Profile.ALL_PHOTOS_ID) return
    val tagFlow = remember(profileId) { viewModel.tags(profileId) }
    val tags by tagFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val assignmentFlow = remember(mediaIds, profileId) {
        viewModel.tagAssignmentCountsForMedia(mediaIds, profileId)
    }
    val assignmentCounts by assignmentFlow.collectAsStateWithLifecycle(initialValue = emptyMap())
    var newName by remember(visible) { mutableStateOf("") }
    var editingTagId by remember(visible) { mutableStateOf<Long?>(null) }
    var editingTagName by remember(visible) { mutableStateOf("") }
    var editingTagError by remember(visible) { mutableStateOf<String?>(null) }
    var deletingTagId by remember(visible) { mutableStateOf<Long?>(null) }
    val scope = rememberCoroutineScope()
    var createPrivate by remember(visible, profileId) {
        mutableStateOf(profileId != Profile.ALL_PHOTOS_ID)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manage tags") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (tags.isEmpty()) Text(
                    "No tags yet. Create a tag below.",
                    style = MaterialTheme.typography.bodyMedium
                )
                tags.forEach { tag ->
                    val assignedCount = assignmentCounts[tag.id] ?: 0
                    val checked = assignedCount > 0
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { enabled ->
                                if (enabled) viewModel.addTags(mediaIds, listOf(tag.id), profileId)
                                else viewModel.removeTags(mediaIds, listOf(tag.id), profileId)
                            }
                        )
                        Column(modifier = Modifier.weight(1f).padding(top = 10.dp)) {
                            Text(tag.name)
                            Text(
                                buildString {
                                    append(if (tag.profileId == null) "Global" else "This profile only")
                                    if (assignedCount in 1 until mediaIds.distinct().size) {
                                        append(" · ")
                                        append("${assignedCount} of ${mediaIds.distinct().size} selected")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column {
                            TextButton(onClick = {
                                editingTagId = tag.id
                                editingTagName = tag.name
                                editingTagError = null
                            }) { Text("Rename") }
                            TextButton(onClick = { deletingTagId = tag.id }) { Text("Delete") }
                        }
                    }
                }
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("New tag") }
                )
                if (profileId != Profile.ALL_PHOTOS_ID) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { createPrivate = false }) {
                            Text(if (!createPrivate) "✓ Global" else "Global")
                        }
                        TextButton(onClick = { createPrivate = true }) {
                            Text(if (createPrivate) "✓ This profile" else "This profile")
                        }
                    }
                } else {
                    Text(
                        "Tags created here are global.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = newName.trim().isNotEmpty(),
                onClick = {
                    val tagScope = if (profileId == Profile.ALL_PHOTOS_ID || !createPrivate) null else profileId
                    val name = newName
                    scope.launch {
                        val tagId = viewModel.createTag(name, tagScope)
                        viewModel.addTags(mediaIds, listOf(tagId), profileId)
                    }
                    newName = ""
                }
            ) { Text("Create tag") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
    editingTagId?.let { tagId ->
        AlertDialog(
            onDismissRequest = {
                editingTagId = null
                editingTagError = null
            },
            title = { Text("Rename tag") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editingTagName,
                        onValueChange = { editingTagName = it; editingTagError = null },
                        singleLine = true,
                        label = { Text("Tag name") }
                    )
                    editingTagError?.let { error ->
                        Text(error, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = editingTagName.trim().isNotEmpty(),
                    onClick = {
                        scope.launch {
                            val renamed = runCatching {
                                viewModel.renameTag(tagId, editingTagName)
                            }.getOrDefault(false)
                            if (renamed) {
                                editingTagId = null
                                editingTagError = null
                            } else {
                                editingTagError = "Name is empty or already used in this tag scope."
                            }
                        }
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = {
                    editingTagId = null
                    editingTagError = null
                }) { Text("Cancel") }
            }
        )
    }

    deletingTagId?.let { tagId ->
        val tag = tags.firstOrNull { it.id == tagId }
        if (tag != null) {
            AlertDialog(
                onDismissRequest = { deletingTagId = null },
                title = { Text("Delete tag?") },
                text = {
                    Text(
                        if (tag.profileId == null) {
                            "This global tag and all its media assignments will be deleted for every profile."
                        } else {
                            "This profile-only tag and all its media assignments will be deleted."
                        }
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        viewModel.deleteTag(tagId)
                        deletingTagId = null
                    }) { Text("Delete") }
                },
                dismissButton = {
                    TextButton(onClick = { deletingTagId = null }) { Text("Cancel") }
                }
            )
        } else {
            deletingTagId = null
        }
    }

}
