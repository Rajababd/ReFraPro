package com.dot.gallery.app.presentation.mediatags

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** Profile-scoped tag picker for narrowing the current album to media with any selected tag. */
@Composable
fun MediaTagFilterDialog(
    visible: Boolean,
    profileId: Long,
    selectedTagIds: Set<Long>,
    viewModel: MediaTagViewModel,
    onApply: (Set<Long>) -> Unit,
    onDismiss: () -> Unit,
) {
    if (!visible) return
    val tagFlow = remember(profileId) { viewModel.tags(profileId) }
    val tags by tagFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    var selected by remember(visible, selectedTagIds) { mutableStateOf(selectedTagIds) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Filter by tags") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "Media matching any selected tag will be shown.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (tags.isEmpty()) Text("No tags are available in this profile.")
                tags.forEach { tag ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Checkbox(
                            checked = tag.id in selected,
                            onCheckedChange = { checked ->
                                selected = if (checked) selected + tag.id else selected - tag.id
                            }
                        )
                        Column(modifier = Modifier.padding(top = 10.dp)) {
                            Text(tag.name)
                            Text(
                                if (tag.profileId == null) "Global" else "This profile only",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onApply(selected); onDismiss() }) { Text("Apply") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { onApply(emptySet()); onDismiss() }) { Text("Clear") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}
