package com.clawemail.app.model

data class Email(
    val id: String = "",
    val from: String = "",
    val to: String = "",
    val subject: String = "",
    val date: String = "",
    val read: Boolean = false,
    val attachSize: Int = 0,
    val snippet: String = ""
)

data class Folder(
    val id: String = "",
    val name: String = "",
    val unreadCount: Int = 0,
    val totalCount: Int = 0
)

data class ClawEmailAccount(
    val apiKey: String = "",
    val uid: String = "",
    val host: String = "https://claw.163.com"
)

data class Mailbox(
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val mailboxType: String = "", // "primary" or "sub"
    val status: String = ""       // "active" or "disabled"
)
