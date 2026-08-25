package com.clawemail.app.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.clawemail.app.model.Folder

@Composable
fun FolderBar(
    folders: List<Folder>,
    currentFolderId: String,
    onFolderSelected: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        folders.forEach { folder ->
            val isSelected = folder.id == currentFolderId
            FilterChip(
                selected = isSelected,
                onClick = { onFolderSelected(folder.id) },
                label = {
                    Text(
                        text = if (folder.unreadCount > 0) "${folder.name} (${folder.unreadCount})" else folder.name,
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    }
}
