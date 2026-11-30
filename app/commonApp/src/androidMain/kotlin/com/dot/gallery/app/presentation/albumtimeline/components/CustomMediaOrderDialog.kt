package com.dot.gallery.app.presentation.albumtimeline.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dot.gallery.domain.model.UriMedia

@Composable
fun CustomMediaOrderDialog(
    media: List<UriMedia>,
    initialOrder: List<String>,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit,
) {
    val mediaByUri = remember(media) { media.associateBy { it.uri.toString() } }
    val currentKeys = remember(media) { media.map { it.uri.toString() } }
    val orderedKeys = remember(media, initialOrder) {
        val existing = initialOrder.filter { it in mediaByUri }.distinct()
        val newKeys = currentKeys.filterNot { it in existing }
        (newKeys + existing).toMutableStateList()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Custom media order") },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                itemsIndexed(orderedKeys, key = { _, uri -> uri }) { index, uri ->
                    val item = mediaByUri[uri]
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item?.label?.ifBlank { uri } ?: uri,
                            modifier = Modifier.weight(1f),
                            maxLines = 1
                        )
                        IconButton(
                            enabled = index > 0,
                            onClick = {
                                val moved = orderedKeys.removeAt(index)
                                orderedKeys.add(index - 1, moved)
                            }
                        ) {
                            Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = "Move up")
                        }
                        IconButton(
                            enabled = index < orderedKeys.lastIndex,
                            onClick = {
                                val moved = orderedKeys.removeAt(index)
                                orderedKeys.add(index + 1, moved)
                            }
                        ) {
                            Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "Move down")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(orderedKeys.toList()) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
