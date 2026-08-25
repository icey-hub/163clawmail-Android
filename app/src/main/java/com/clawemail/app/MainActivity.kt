package com.clawemail.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.clawemail.app.api.ApiClient
import com.clawemail.app.ui.screens.*
import com.clawemail.app.ui.theme.ClawEmailTheme
import com.clawemail.app.viewmodel.EmailViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ApiClient.init(this)
        enableEdgeToEdge()

        setContent {
            ClawEmailTheme {
                ClawEmailNavHost()
            }
        }
    }
}

@Composable
fun ClawEmailNavHost() {
    val navController = rememberNavController()
    val emailVm: EmailViewModel = viewModel()

    val emails by emailVm.emails.collectAsState()
    val folders by emailVm.folders.collectAsState()
    val currentFolderId by emailVm.currentFolderId.collectAsState()
    val isLoading by emailVm.emailsLoading.collectAsState()
    val error by emailVm.emailsError.collectAsState()
    val searchQuery by emailVm.searchQuery.collectAsState()
    val selectedEmail by emailVm.selectedEmail.collectAsState()
    val emailBody by emailVm.emailBody.collectAsState()
    val bodyLoading by emailVm.bodyLoading.collectAsState()
    val sendState by emailVm.sendState.collectAsState()
    val mailboxes by emailVm.mailboxes.collectAsState()
    val currentMailboxUid by emailVm.currentMailboxUid.collectAsState()
    val isRefreshing by emailVm.isRefreshing.collectAsState()
    val mailboxOpState by emailVm.mailboxOpState.collectAsState()

    // Load data when credentials are available
    LaunchedEffect(Unit) {
        if (ApiClient.hasCredentials()) {
            emailVm.refreshAll()
        }
    }

    NavHost(navController = navController, startDestination = "list") {
        composable("list") {
            if (!ApiClient.hasCredentials()) {
                LaunchedEffect(Unit) { navController.navigate("settings") }
            }
            EmailListScreen(
                emails = emails,
                folders = folders,
                currentFolderId = currentFolderId,
                isLoading = isLoading,
                errMessage = error,
                searchQuery = searchQuery,
                onSearch = { emailVm.searchEmails(it) },
                onFolderSelected = { emailVm.selectFolder(it) },
                onEmailSelected = {
                    emailVm.selectEmail(it)
                    navController.navigate("detail")
                },
                onRefresh = { emailVm.refreshAll() },
                onCompose = { navController.navigate("compose") },
                onSettings = { navController.navigate("settings") },
                selectedEmailId = null,
                mailboxes = mailboxes,
                currentMailboxUid = currentMailboxUid,
                onMailboxSelected = { emailVm.switchMailbox(it) },
                isRefreshing = isRefreshing
            )
        }

        composable("detail") {
            val email = selectedEmail
            if (email != null) {
                EmailDetailScreen(
                    email = email,
                    body = emailBody,
                    isBodyLoading = bodyLoading,
                    onBack = {
                        emailVm.clearSelection()
                        navController.popBackStack()
                    },
                    onMarkRead = { emailVm.markRead(email.id) },
                    onMarkUnread = { emailVm.markUnread(email.id) },
                    onRefresh = { emailVm.selectEmail(email) }
                )
            }
        }

        composable("compose") {
            ComposeScreen(
                sendState = sendState,
                onSend = { to, subject, body -> emailVm.sendEmail(to, subject, body) },
                onBack = { navController.popBackStack() },
                onResetSendState = { emailVm.resetSendState() }
            )
        }

        composable("settings") {
            LaunchedEffect(Unit) { emailVm.loadMailboxes() }
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onSaved = { emailVm.refreshAll() },
                mailboxes = mailboxes,
                mailboxOpState = mailboxOpState,
                onCreateMailbox = { prefix, name -> emailVm.createMailbox(prefix, name) },
                onDeleteMailbox = { emailVm.deleteMailbox(it) },
                onResetOpState = { emailVm.resetMailboxOpState() }
            )
        }
    }
}
