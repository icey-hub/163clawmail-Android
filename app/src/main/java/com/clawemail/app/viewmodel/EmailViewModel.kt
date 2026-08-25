package com.clawemail.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.clawemail.app.api.ApiClient
import com.clawemail.app.model.*
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class EmailViewModel : ViewModel() {

    private val _emails = MutableStateFlow<List<Email>>(emptyList())
    val emails: StateFlow<List<Email>> = _emails.asStateFlow()

    private val _emailsLoading = MutableStateFlow(false)
    val emailsLoading: StateFlow<Boolean> = _emailsLoading.asStateFlow()

    private val _emailsError = MutableStateFlow<String?>(null)
    val emailsError: StateFlow<String?> = _emailsError.asStateFlow()

    private val _selectedEmail = MutableStateFlow<Email?>(null)
    val selectedEmail: StateFlow<Email?> = _selectedEmail.asStateFlow()

    private val _emailBody = MutableStateFlow("")
    val emailBody: StateFlow<String> = _emailBody.asStateFlow()

    private val _bodyLoading = MutableStateFlow(false)
    val bodyLoading: StateFlow<Boolean> = _bodyLoading.asStateFlow()

    private val _folders = MutableStateFlow<List<Folder>>(emptyList())
    val folders: StateFlow<List<Folder>> = _folders.asStateFlow()

    private val _currentFolderId = MutableStateFlow("1")
    val currentFolderId: StateFlow<String> = _currentFolderId.asStateFlow()

    private val _sendState = MutableStateFlow<SendState>(SendState.Idle)
    val sendState: StateFlow<SendState> = _sendState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _mailboxes = MutableStateFlow<List<Mailbox>>(emptyList())
    val mailboxes: StateFlow<List<Mailbox>> = _mailboxes.asStateFlow()

    private val _currentMailboxUid = MutableStateFlow("")
    val currentMailboxUid: StateFlow<String> = _currentMailboxUid.asStateFlow()

    private val _mailboxesError = MutableStateFlow<String?>(null)
    val mailboxesError: StateFlow<String?> = _mailboxesError.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _mailboxOpState = MutableStateFlow<MailboxOpState>(MailboxOpState.Idle)
    val mailboxOpState: StateFlow<MailboxOpState> = _mailboxOpState.asStateFlow()

    sealed class MailboxOpState {
        data object Idle : MailboxOpState()
        data object Loading : MailboxOpState()
        data class Success(val message: String) : MailboxOpState()
        data class Error(val message: String) : MailboxOpState()
    }

    sealed class SendState {
        data object Idle : SendState()
        data object Sending : SendState()
        data class Success(val message: String) : SendState()
        data class Error(val message: String) : SendState()
    }

    fun loadEmails(unreadOnly: Boolean = false) {
        viewModelScope.launch { loadEmailsInternal(unreadOnly) }
    }

    private suspend fun loadEmailsInternal(unreadOnly: Boolean = false) {
        _emailsLoading.value = true
        _emailsError.value = null
        try {
            _emails.value = ApiClient.listMessages(
                fid = _currentFolderId.value,
                limit = 100,
                unread = if (unreadOnly) true else null
            )
        } catch (e: Exception) {
            _emailsError.value = "加载失败: ${e.message}"
        } finally {
            _emailsLoading.value = false
        }
    }

    fun searchEmails(keyword: String) {
        _searchQuery.value = keyword
        if (keyword.isBlank()) { loadEmails(); return }
        viewModelScope.launch {
            _emailsLoading.value = true
            _emailsError.value = null
            try {
                _emails.value = ApiClient.searchMessages(
                    fid = _currentFolderId.value,
                    keyword = keyword
                )
            } catch (e: Exception) {
                _emailsError.value = "搜索失败: ${e.message}"
            } finally {
                _emailsLoading.value = false
            }
        }
    }

    fun selectEmail(email: Email) {
        _selectedEmail.value = email
        _emailBody.value = ""
        viewModelScope.launch {
            _bodyLoading.value = true
            try {
                _emailBody.value = ApiClient.readMessage(email.id)
            } catch (e: Exception) {
                _emailBody.value = "加载失败: ${e.message}"
            } finally {
                _bodyLoading.value = false
            }
        }
    }

    fun clearSelection() {
        _selectedEmail.value = null
        _emailBody.value = ""
    }

    fun markRead(id: String) {
        viewModelScope.launch {
            try {
                ApiClient.markRead(id, _currentFolderId.value)
                _emails.value = _emails.value.map { if (it.id == id) it.copy(read = true) else it }
            } catch (_: Exception) {}
        }
    }

    fun markUnread(id: String) {
        viewModelScope.launch {
            try {
                ApiClient.markUnread(id, _currentFolderId.value)
                _emails.value = _emails.value.map { if (it.id == id) it.copy(read = false) else it }
            } catch (_: Exception) {}
        }
    }

    fun selectFolder(id: String) {
        _currentFolderId.value = id
        loadEmails()
    }

    fun loadFolders() {
        viewModelScope.launch { loadFoldersInternal() }
    }

    private suspend fun loadFoldersInternal() {
        try {
            _folders.value = ApiClient.listFolders()
        } catch (_: Exception) {}
    }

    fun loadMailboxes() {
        viewModelScope.launch { loadMailboxesInternal() }
    }

    private suspend fun loadMailboxesInternal() {
        try {
            val list = ApiClient.listMailboxes()
            _mailboxes.value = list
            _mailboxesError.value = null
            if (_currentMailboxUid.value.isBlank()) {
                _currentMailboxUid.value = ApiClient.getUid()
            }
        } catch (e: Exception) {
            _mailboxesError.value = e.message
        }
    }

    fun switchMailbox(uid: String) {
        if (uid == _currentMailboxUid.value) return
        _currentMailboxUid.value = uid
        ApiClient.switchMailbox(uid)
        // Reset folder to inbox and reload everything
        _currentFolderId.value = "1"
        _emails.value = emptyList()
        _folders.value = emptyList()
        loadFolders()
        loadEmails()
    }

    fun sendEmail(to: String, subject: String, body: String) {
        viewModelScope.launch {
            _sendState.value = SendState.Sending
            try {
                ApiClient.sendMessage(to, subject, body)
                _sendState.value = SendState.Success("发送成功！")
            } catch (e: Exception) {
                _sendState.value = SendState.Error("发送失败: ${e.message}")
            }
        }
    }

    fun resetSendState() {
        _sendState.value = SendState.Idle
    }

    /** 并发刷新：同时加载邮箱列表、文件夹、邮件 */
    fun refreshAll() {
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                coroutineScope {
                    async { loadMailboxesInternal() }
                    async { loadFoldersInternal() }
                    async { loadEmailsInternal() }
                }
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun deleteEmail(id: String) {
        viewModelScope.launch {
            try {
                ApiClient.deleteMessage(id, _currentFolderId.value)
                _emails.value = _emails.value.filter { it.id != id }
            } catch (e: Exception) {
                _emailsError.value = "删除失败: ${e.message}"
            }
        }
    }

    fun moveEmail(id: String, toFid: String) {
        viewModelScope.launch {
            try {
                ApiClient.moveMessage(listOf(id), _currentFolderId.value, toFid)
                _emails.value = _emails.value.filter { it.id != id }
            } catch (e: Exception) {
                _emailsError.value = "移动失败: ${e.message}"
            }
        }
    }

    fun createMailbox(prefix: String, displayName: String = "") {
        viewModelScope.launch {
            _mailboxOpState.value = MailboxOpState.Loading
            try {
                val mailbox = ApiClient.createMailbox(prefix, displayName)
                _mailboxOpState.value = MailboxOpState.Success("邮箱 ${mailbox.email} 创建成功")
                loadMailboxesInternal()
            } catch (e: Exception) {
                _mailboxOpState.value = MailboxOpState.Error("创建失败: ${e.message}")
            }
        }
    }

    fun deleteMailbox(mailboxId: String) {
        viewModelScope.launch {
            _mailboxOpState.value = MailboxOpState.Loading
            try {
                ApiClient.deleteMailbox(mailboxId)
                _mailboxOpState.value = MailboxOpState.Success("邮箱已删除")
                loadMailboxesInternal()
            } catch (e: Exception) {
                _mailboxOpState.value = MailboxOpState.Error("删除失败: ${e.message}")
            }
        }
    }

    fun resetMailboxOpState() {
        _mailboxOpState.value = MailboxOpState.Idle
    }
}
