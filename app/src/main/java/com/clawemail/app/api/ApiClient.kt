package com.clawemail.app.api

import android.content.Context
import com.clawemail.app.model.Email
import com.clawemail.app.model.Folder
import com.clawemail.app.model.Mailbox
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.TimeUnit

object ApiClient {

    private const val PREFS = "clawemail_prefs"
    private const val KEY_API_KEY = "api_key"
    private const val KEY_UID = "uid"
    private const val HOST = "https://claw.163.com"
    private const val TOKEN_URL = "$HOST/claw-api-gateway/open/v1/mail/auth/token"

    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val jsonType = "application/json; charset=utf-8".toMediaType()

    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl("$HOST/")
        .client(okHttp)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    private val api = retrofit.create(ClawEmailApi::class.java)

    private var accessToken: String? = null
    private var tokenExpiresAt: Long = 0
    private var apiKey: String = ""
    private var uid: String = ""
    private val tokenMutex = Mutex()

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        apiKey = prefs.getString(KEY_API_KEY, "") ?: ""
        uid = prefs.getString(KEY_UID, "") ?: ""
    }

    fun saveCredentials(context: Context, apiKey: String, uid: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_API_KEY, apiKey)
            .putString(KEY_UID, uid)
            .apply()
        this.apiKey = apiKey
        this.uid = uid
        this.accessToken = null
    }

    fun getApiKey() = apiKey
    fun getUid() = uid
    fun hasCredentials() = apiKey.isNotBlank() && uid.isNotBlank()

    // ==================== Mailboxes ====================

    @Suppress("UNCHECKED_CAST")
    suspend fun listMailboxes(): List<Mailbox> {
        if (apiKey.isBlank()) throw Exception("未配置 API Key，请在设置中填写")
        val resp = api.listMailboxes("Bearer $apiKey")
        if (!resp.isSuccessful) {
            val err = resp.errorBody()?.string() ?: ""
            if (resp.code() == 403) {
                throw Exception("API Key 权限不足，无法获取邮箱列表")
            }
            throw Exception("获取邮箱列表失败: HTTP ${resp.code()} $err")
        }
        val body = resp.body() ?: throw Exception("邮箱列表响应为空")
        val success = body["success"] as? Boolean ?: false
        if (!success) {
            val code = body["code"]
            val msg = body["message"]?.toString() ?: "未知错误"
            throw Exception("获取邮箱列表失败 [$code]: $msg")
        }
        val result = body["result"] as? Map<*, *> ?: throw Exception("邮箱列表结果为空")
        val mailboxMap = result["mailbox"] as? Map<*, *> ?: throw Exception("mailbox 字段缺失")

        val mailboxes = mutableListOf<Mailbox>()

        // Primary mailbox
        val primary = Mailbox(
            uid = mailboxMap["uid"]?.toString() ?: "",
            email = mailboxMap["email"]?.toString() ?: "",
            displayName = mailboxMap["displayName"]?.toString() ?: "",
            mailboxType = mailboxMap["mailboxType"]?.toString() ?: "primary",
            status = mailboxMap["status"]?.toString() ?: "active"
        )
        mailboxes.add(primary)

        // Sub-mailboxes
        val subMailboxes = mailboxMap["subMailboxes"] as? List<*> ?: emptyList<Any>()
        for (sub in subMailboxes) {
            val subMap = sub as? Map<*, *> ?: continue
            mailboxes.add(
                Mailbox(
                    uid = subMap["uid"]?.toString() ?: "",
                    email = subMap["email"]?.toString() ?: "",
                    displayName = subMap["displayName"]?.toString() ?: "",
                    mailboxType = subMap["mailboxType"]?.toString() ?: "sub",
                    status = subMap["status"]?.toString() ?: "active"
                )
            )
        }
        return mailboxes
    }

    @Suppress("UNCHECKED_CAST")
    suspend fun createMailbox(prefix: String, displayName: String = ""): Mailbox {
        if (apiKey.isBlank()) throw Exception("未配置 API Key")
        val body = mapOf(
            "prefix" to prefix,
            "type" to "sub",
            "displayName" to (displayName.ifBlank { prefix })
        ).toJson().toRequestBody(jsonType)
        val resp = api.createMailbox("Bearer $apiKey", body)
        val respBody = resp.body()
        val respError = resp.errorBody()?.string()
        if (!resp.isSuccessful) {
            throw Exception("创建邮箱失败: HTTP ${resp.code()} $respError")
        }
        val result = respBody ?: throw Exception("响应为空")
        val success = result["success"] as? Boolean ?: false
        if (!success) {
            val code = result["code"]
            val msg = result["message"]?.toString() ?: "未知错误"
            val detail = result["detail"]?.toString() ?: ""
            throw Exception("创建邮箱失败 [$code]: $msg $detail")
        }
        val data = result["result"] as? Map<*, *> ?: throw Exception("结果为空")
        return Mailbox(
            uid = data["uid"]?.toString() ?: "",
            email = data["email"]?.toString() ?: "$prefix@claw.163.com",
            displayName = data["displayName"]?.toString() ?: displayName,
            mailboxType = data["mailboxType"]?.toString() ?: "sub",
            status = data["status"]?.toString() ?: "active"
        )
    }

    suspend fun deleteMailbox(mailboxId: String): Boolean {
        if (apiKey.isBlank()) throw Exception("未配置 API Key")
        val resp = api.deleteMailbox("Bearer $apiKey", mailboxId)
        if (!resp.isSuccessful) {
            val err = resp.errorBody()?.string() ?: ""
            throw Exception("删除邮箱失败: HTTP ${resp.code()} $err")
        }
        val body = resp.body() ?: throw Exception("响应为空")
        val success = body["success"] as? Boolean ?: false
        if (!success) {
            val code = body["code"]
            val msg = body["message"]?.toString() ?: "未知错误"
            throw Exception("删除邮箱失败 [$code]: $msg")
        }
        return true
    }

    fun switchMailbox(newUid: String) {
        uid = newUid
        accessToken = null
        tokenExpiresAt = 0
    }

    private suspend fun ensureToken(): String {
        tokenMutex.withLock {
            if (accessToken != null && System.currentTimeMillis() < tokenExpiresAt - 60_000) {
                return accessToken!!
            }
            if (apiKey.isBlank()) throw Exception("未配置 API Key，请在设置中填写")
            val tokenBody = mapOf("apiKey" to apiKey, "uid" to uid).toJson().toRequestBody(jsonType)
            val resp = api.fetchToken(TOKEN_URL, "Bearer $apiKey", tokenBody)
            if (!resp.isSuccessful) throw Exception("认证失败: HTTP ${resp.code()}")
            val body = resp.body() ?: throw Exception("认证响应为空")
            val success = body["success"] as? Boolean ?: false
            if (!success) {
                val code = body["code"]
                val msg = body["message"]?.toString() ?: "未知错误"
                throw Exception("认证失败 [$code]: $msg，请检查 API Key 和 UID 是否正确")
            }
            val result = body["result"] as? Map<*, *> ?: throw Exception("认证结果为空")
            val token = (result["accessToken"] ?: result["access_token"]) as? String
                ?: throw Exception("accessToken 缺失")
            val expiresIn = ((result["expiresIn"] ?: result["expires_in"]) as? Number)?.toLong() ?: 3600
            accessToken = token
            tokenExpiresAt = System.currentTimeMillis() + expiresIn * 1000
            return token
        }
    }

    private fun Map<String, Any?>.toJson(): String {
        return moshi.adapter<Map<String, Any?>>(
            Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
        ).toJson(this)
    }

    private fun List<Any?>.toJson(): String {
        return moshi.adapter<List<Any?>>(
            Types.newParameterizedType(List::class.java, Any::class.java)
        ).toJson(this)
    }

    @Suppress("UNCHECKED_CAST")
    private suspend fun callProxy(method: String, vararg args: Any?): Map<String, Any?> {
        val token = ensureToken()
        // body 只传方法参数（不含 uid），method 和 uid 通过 query params 传递
        val rawParams = if (args.isNotEmpty() && args[0] is Map<*, *>) {
            (args[0] as Map<String, Any?>).toMutableMap().apply { remove("uid") }
        } else {
            emptyMap()
        }
        val bodyJson = rawParams.toJson().toRequestBody(jsonType)
        val resp = api.proxy("Bearer $token", uid, method, bodyJson)
        if (!resp.isSuccessful) {
            val err = resp.errorBody()?.string() ?: ""
            if (resp.code() == 403 && err.contains("INSUFFICIENT_SCOPE")) {
                throw Exception("API Key 权限不足，请在 claw.163.com 控制台检查 API Key 的权限范围")
            }
            throw Exception("API 调用失败: ${resp.code()} $err")
        }
        val body = resp.body()
        return body ?: throw Exception("响应为空")
    }

    private fun extractResult(resp: Map<String, Any?>): Any? {
        return resp["var"] ?: resp["result"]
    }

    // ==================== Folder ====================

    suspend fun listFolders(): List<Folder> {
        val resp = callProxy("mbox:getAllFolders",
            mapOf("uid" to uid, "returnTotal" to true, "returnUnread" to true, "threads" to false))
        val data = extractResult(resp) as? List<*> ?: return emptyList()
        return data.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            val folder = Folder(
                id = (m["id"] as? Number)?.toInt()?.toString() ?: m["id"]?.toString() ?: "",
                name = m["name"]?.toString() ?: "",
                unreadCount = (m["unreadCount"] as? Number)?.toInt() ?: 0,
                totalCount = (m["total"] as? Number)?.toInt() ?: 0
            )
            folder
        }
    }

    // ==================== Email List ====================

    suspend fun listMessages(fid: String = "1", limit: Int = 100, start: Int = 0, unread: Boolean? = null): List<Email> {
        // fid 可能是数字("1")也可能是字符串("INBOX")，优先用数字，否则原样传递
        val fidValue: Any = fid.toIntOrNull() ?: fid
        val args = mutableMapOf<String, Any?>(
            "uid" to uid, "fid" to fidValue, "start" to start, "total" to limit,
            "order" to "date", "desc" to true
        )
        if (unread == true) args["filterFlags"] = mapOf("read" to false)
        val resp = callProxy("mbox:listMessages", args)
        val data = extractResult(resp) as? List<*> ?: return emptyList()
        return data.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            parseEmail(m)
        }
    }

    suspend fun searchMessages(fid: String = "1", keyword: String = "", limit: Int = 50): List<Email> {
        val fidValue: Any = fid.toIntOrNull() ?: fid
        val args = mutableMapOf<String, Any?>(
            "uid" to uid, "fid" to fidValue, "limit" to limit, "order" to "date", "desc" to true
        )
        if (keyword.isNotBlank()) args["keyword"] = keyword
        val resp = callProxy("mbox:searchMessages", args)
        val ids = extractResult(resp) as? List<*> ?: return emptyList()
        val idList = ids.mapNotNull { it?.toString() }
        if (idList.isEmpty()) return emptyList()
        // searchMessages 只返回 ID，需要再获取详情
        val infoResp = callProxy("mbox:getMessageInfos",
            mapOf("uid" to uid, "ids" to idList, "returnTotal" to true))
        val data = extractResult(infoResp) as? List<*> ?: return emptyList()
        return data.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            parseEmail(m)
        }
    }

    private fun parseEmail(m: Map<*, *>): Email {
        val fromList = m["from"] as? List<*>
        val from = if (fromList != null && fromList.isNotEmpty()) {
            val f = fromList[0]
            if (f is List<*> && f.size >= 2) f[1].toString() else f.toString()
        } else m["from"]?.toString() ?: ""
        val flags = m["flags"] as? Map<*, *>
        val isRead = flags?.get("read") as? Boolean ?: true
        return Email(
            id = (m["id"] as? Number)?.toInt()?.toString() ?: m["id"]?.toString() ?: "",
            from = from,
            to = m["to"]?.toString() ?: "",
            subject = m["subject"]?.toString() ?: "",
            date = m["sentDate"]?.toString() ?: m["receivedDate"]?.toString() ?: m["date"]?.toString() ?: "",
            read = isRead,
            attachSize = (m["attachSize"] as? Number)?.toInt() ?: 0,
            snippet = m["snippet"]?.toString() ?: ""
        )
    }

    // ==================== Email Body ====================

    suspend fun readMessage(id: String): String {
        val resp = callProxy("mbox:readMessage",
            mapOf("id" to id, "mode" to "html", "markRead" to true,
                "header" to true, "securityLevel" to 1,
                "filterLinks" to false, "filterImages" to false))
        val data = extractResult(resp) as? Map<*, *> ?: return "(无内容)"
        // SDK expects response.html.content and response.text.content
        val htmlPart = data["html"] as? Map<*, *>
        val textPart = data["text"] as? Map<*, *>
        val htmlContent = htmlPart?.get("content")?.toString()
        val textContent = textPart?.get("content")?.toString()
        return htmlContent ?: textContent ?: "(无内容)"
    }

    // ==================== Mark Read/Unread ====================

    suspend fun markRead(id: String, fid: String = "1") {
        val fidInt = fid.toIntOrNull() ?: 1
        callProxy("mbox:updateMessageInfos",
            mapOf("uid" to uid, "fid" to fidInt, "ids" to listOf(id),
                "attrs" to mapOf("flags" to mapOf("read" to true))))
    }

    suspend fun markUnread(id: String, fid: String = "1") {
        val fidInt = fid.toIntOrNull() ?: 1
        callProxy("mbox:updateMessageInfos",
            mapOf("uid" to uid, "fid" to fidInt, "ids" to listOf(id),
                "attrs" to mapOf("flags" to mapOf("read" to false))))
    }

    // ==================== Send ====================

    suspend fun sendMessage(to: String, subject: String, body: String): String {
        val attrs = mapOf(
            "to" to listOf(to),
            "subject" to subject,
            "content" to body,
            "isHtml" to false,
            "priority" to 3,
            "saveSentCopy" to true
        )

        // 步骤1: compose continue，获取 composeId
        val continueResp = callProxy("mbox:compose", mapOf(
            "action" to "continue",
            "attrs" to attrs
        ))

        val continueSuccess = continueResp["success"] as? Boolean
        if (continueSuccess == false) {
            val code = continueResp["code"]
            val msg = continueResp["message"]?.toString() ?: "未知错误"
            throw Exception("发送失败(continue) [$code]: $msg")
        }

        val composeId = extractResult(continueResp)?.toString()
            ?: throw Exception("发送失败: 未获取到 composeId")

        // 步骤2: compose deliver，完成发送
        val deliverResp = callProxy("mbox:compose", mapOf(
            "id" to composeId,
            "action" to "deliver",
            "attrs" to attrs
        ))

        val deliverSuccess = deliverResp["success"] as? Boolean
        if (deliverSuccess == false) {
            val code = deliverResp["code"]
            val msg = deliverResp["message"]?.toString() ?: "未知错误"
            throw Exception("发送失败(deliver) [$code]: $msg")
        }

        return "sent"
    }

    // ==================== Delete ====================

    suspend fun deleteMessage(id: String, fid: String = "1"): Boolean {
        val fidInt = fid.toIntOrNull() ?: 1
        val resp = callProxy("mbox:deleteMessage",
            mapOf("uid" to uid, "fid" to fidInt, "ids" to listOf(id)))
        val success = resp["success"] as? Boolean
        if (success == false) {
            val code = resp["code"]
            val msg = resp["message"]?.toString() ?: "未知错误"
            throw Exception("删除失败 [$code]: $msg")
        }
        return true
    }

    // ==================== Move ====================

    suspend fun moveMessage(ids: List<String>, fromFid: String = "1", toFid: String = "3"): Boolean {
        val fromFidInt = fromFid.toIntOrNull() ?: 1
        val toFidInt = toFid.toIntOrNull() ?: 3
        val resp = callProxy("mbox:moveMessages",
            mapOf("uid" to uid, "fid" to fromFidInt, "toFid" to toFidInt, "ids" to ids))
        val success = resp["success"] as? Boolean
        if (success == false) {
            val code = resp["code"]
            val msg = resp["message"]?.toString() ?: "未知错误"
            throw Exception("移动失败 [$code]: $msg")
        }
        return true
    }
}
