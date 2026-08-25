package com.clawemail.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.clawemail.app.model.Email
import com.clawemail.app.model.Folder
import com.clawemail.app.model.Mailbox
import com.clawemail.app.ui.components.EmailItem
import com.clawemail.app.ui.components.FolderBar
import com.clawemail.app.ui.components.MailboxBar
import com.google.accompanist.swiperefresh.SwipeRefresh
import com.google.accompanist.swiperefresh.rememberSwipeRefreshState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmailListScreen(
    emails: List<Email>,
    folders: List<Folder>,
    currentFolderId: String,
    isLoading: Boolean,
    errMessage: String?,
    searchQuery: String,
    onSearch: (String) -> Unit,
    onFolderSelected: (String) -> Unit,
    onEmailSelected: (Email) -> Unit,
    onRefresh: () -> Unit,
    onCompose: () -> Unit,
    onSettings: () -> Unit,
    selectedEmailId: String?,
    mailboxes: List<Mailbox> = emptyList(),
    currentMailboxUid: String = "",
    onMailboxSelected: (String) -> Unit = {},
    isRefreshing: Boolean = false
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("ClawEmail") },
                actions = {
                    IconButton(onClick = onSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "设置")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCompose,
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Default.Edit, contentDescription = "写邮件")
            }
        }
    ) { padding ->
        SwipeRefresh(
            state = rememberSwipeRefreshState(isRefreshing),
            onRefresh = onRefresh,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearch,
                    placeholder = { Text("搜索邮件...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearch("") }) {
                                Icon(Icons.Default.Clear, contentDescription = "清除")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    shape = MaterialTheme.shapes.medium
                )

                if (mailboxes.size > 1) {
                    MailboxBar(
                        mailboxes = mailboxes,
                        currentMailboxUid = currentMailboxUid,
                        onMailboxSelected = onMailboxSelected
                    )
                }

                if (folders.isNotEmpty()) {
                    FolderBar(
                        folders = folders,
                        currentFolderId = currentFolderId,
                        onFolderSelected = onFolderSelected
                    )
                }

                if (errMessage != null) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = errMessage,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                if (isLoading && !isRefreshing) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (emails.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.MailOutline, contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("暂无邮件", style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(emails, key = { it.id }) { email ->
                            EmailItem(
                                email = email,
                                isSelected = email.id == selectedEmailId,
                                onClick = { onEmailSelected(email) }
                            )
                        }
                    }
                }
            }
        }
    }
}
