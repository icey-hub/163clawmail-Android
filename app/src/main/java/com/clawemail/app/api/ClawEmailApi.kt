package com.clawemail.app.api

import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.*

interface ClawEmailApi {

    @POST
    suspend fun fetchToken(
        @Url url: String,
        @Header("Authorization") auth: String,
        @Body body: RequestBody
    ): Response<Map<String, Any?>>

    @POST("claw-api-gateway/api/coremail/proxy")
    suspend fun proxy(
        @Header("Authorization") auth: String,
        @Query("uid") uid: String,
        @Query("func") func: String,
        @Body body: RequestBody
    ): Response<Map<String, Any?>>

    @GET("claw-api-gateway/open/v1/mailboxes")
    suspend fun listMailboxes(
        @Header("Authorization") auth: String
    ): Response<Map<String, Any?>>

    @POST("claw-api-gateway/open/v1/mailboxes")
    suspend fun createMailbox(
        @Header("Authorization") auth: String,
        @Body body: RequestBody
    ): Response<Map<String, Any?>>

    @HTTP(method = "DELETE", path = "claw-api-gateway/open/v1/mailboxes/{id}", hasBody = false)
    suspend fun deleteMailbox(
        @Header("Authorization") auth: String,
        @Path("id") id: String
    ): Response<Map<String, Any?>>
}
