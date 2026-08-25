package com.clawemail.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.clawemail.app.api.ApiClient
import com.clawemail.app.model.Mailbox
import com.clawemail.app.viewmodel.EmailViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    mailboxes: List<Mailbox> = emptyList(),
    mailboxOpState: EmailViewModel.MailboxOpState = EmailViewModel.MailboxOpState.Idle,
    onCreateMailbox: (String, String) -> Unit = { _, _ -> },
    onDeleteMailbox: (String) -> Unit = {},
    onResetOpState: () -> Unit = {}
) {
    val context = LocalContext.current
    var apiKey by remember { mutableStateOf(ApiClient.getApiKey()) }
    var uid by remember { mutableStateOf(ApiClient.getUid()) }
    var showKey by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }
    var newPrefix by remember { mutableStateOf("") }
    var newDisplayName by remember { mutableStateOf("") }
    var showDeleteConfirm by remember { mutableStateOf<Mailbox?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("设置") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("ClawEmail 账号配置", style = MaterialTheme.typography.titleMedium)

            OutlinedTextField(
                value = apiKey,
                onValueChange = { apiKey = it; saved = false },
                label = { Text("API Key") },
                placeholder = { Text("ck_live_xxxxxxxxxxxxxxxx") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showKey = !showKey }) {
                        Icon(
                            if (showKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (showKey) "隐藏" else "显示"
                        )
                    }
                },
                supportingText = { Text("在 claw.163.com 控制台获取") }
            )

            OutlinedTextField(
                value = uid,
                onValueChange = { uid = it; saved = false },
                label = { Text("邮箱地址 (UID)") },
                placeholder = { Text("yourname@claw.163.com") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                supportingText = { Text("你的 ClawEmail 主邮箱地址") }
            )

            Button(
                onClick = {
                    ApiClient.saveCredentials(context, apiKey.trim(), uid.trim())
                    saved = true
                },
                enabled = apiKey.isNotBlank() && uid.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("保存")
            }

            if (saved) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        "已保存",
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            HorizontalDivider()

            // ========== 邮箱管理 ==========
            Text("邮箱管理", style = MaterialTheme.typography.titleMedium)

            // 邮箱列表
            if (mailboxes.isNotEmpty()) {
                mailboxes.forEach { mailbox ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    mailbox.email,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    "${mailbox.mailboxType} · ${mailbox.status}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (mailbox.mailboxType != "primary") {
                                IconButton(onClick = { showDeleteConfirm = mailbox }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "删除",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 创建邮箱
            OutlinedTextField(
                value = newPrefix,
                onValueChange = { newPrefix = it },
                label = { Text("新邮箱前缀") },
                placeholder = { Text("mybot") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                supportingText = { Text("将创建 mybot@claw.163.com") }
            )

            OutlinedTextField(
                value = newDisplayName,
                onValueChange = { newDisplayName = it },
                label = { Text("显示名称（可选）") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    onCreateMailbox(newPrefix.trim(), newDisplayName.trim())
                    newPrefix = ""
                    newDisplayName = ""
                },
                enabled = newPrefix.isNotBlank() && mailboxOpState !is EmailViewModel.MailboxOpState.Loading,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (mailboxOpState is EmailViewModel.MailboxOpState.Loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("创建中...")
                } else {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("创建邮箱")
                }
            }

            // 操作状态反馈
            when (mailboxOpState) {
                is EmailViewModel.MailboxOpState.Success -> {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                mailboxOpState.message,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onResetOpState) {
                                Icon(Icons.Default.Close, contentDescription = "关闭", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                is EmailViewModel.MailboxOpState.Error -> {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                mailboxOpState.message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onResetOpState) {
                                Icon(Icons.Default.Close, contentDescription = "关闭", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                else -> {}
            }

            HorizontalDivider()

            OutlinedButton(
                onClick = {
                    val intent = android.content.Intent(
                        android.content.Intent.ACTION_VIEW,
                        android.net.Uri.parse("https://claw.163.com/projects/dashboard/")
                    )
                    context.startActivity(intent)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.OpenInBrowser, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("打开控制台")
            }

            Text("关于", style = MaterialTheme.typography.titleMedium)
            Text(
                "ClawEmail Android v1.0.0\n直连 claw.163.com API",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    // 删除确认弹窗
    showDeleteConfirm?.let { mailbox ->
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = null },
            title = { Text("删除邮箱") },
            text = { Text("确定要删除 ${mailbox.email} 吗？此操作不可撤销。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteMailbox(mailbox.uid)
                        showDeleteConfirm = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("删除")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = null }) {
                    Text("取消")
                }
            }
        )
    }
}
