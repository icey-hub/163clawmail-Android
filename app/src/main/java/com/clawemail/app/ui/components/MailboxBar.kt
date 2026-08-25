package com.clawemail.app.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.clawemail.app.model.Mailbox

@Composable
fun MailboxBar(
    mailboxes: List<Mailbox>,
    currentMailboxUid: String,
    onMailboxSelected: (String) -> Unit
) {
    if (mailboxes.size <= 1) return // No need to show bar for single mailbox

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        mailboxes.forEach { mailbox ->
            val isSelected = mailbox.uid == currentMailboxUid
            val label = mailbox.email
            FilterChip(
                selected = isSelected,
                onClick = { onMailboxSelected(mailbox.uid) },
                label = {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondary,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                )
            )
        }
    }
}
