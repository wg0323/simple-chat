package com.simplechat.app.data

import com.simplechat.app.data.model.ApiEnvelope
import com.simplechat.app.data.model.CallDto
import com.simplechat.app.data.model.CallTokenDto
import com.simplechat.app.data.model.ConversationDto
import com.simplechat.app.data.model.FriendDto
import com.simplechat.app.data.model.FriendQrCodeDto
import com.simplechat.app.data.model.FriendQrProfileDto
import com.simplechat.app.data.model.FriendRequestDto
import com.simplechat.app.data.model.LoginRequest
import com.simplechat.app.data.model.MomentCommentDto
import com.simplechat.app.data.model.MomentDto
import com.simplechat.app.data.model.MomentLikeDto
import com.simplechat.app.data.model.MomentPageDto
import com.simplechat.app.data.model.LoginResponse
import com.simplechat.app.data.model.MediaDto
import com.simplechat.app.data.model.MessageDto
import com.simplechat.app.data.model.RefreshRequest
import com.simplechat.app.data.model.RefreshTokenResponse
import com.simplechat.app.data.model.RegisterRequest
import com.simplechat.app.data.model.UserDto
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {

    @POST("api/auth/login")
    suspend fun login(@Body body: LoginRequest): ApiEnvelope<LoginResponse>

    @POST("api/auth/register")
    suspend fun register(@Body body: RegisterRequest): ApiEnvelope<Any>

    @POST("api/auth/logout")
    suspend fun logout(@Body body: RefreshRequest): ApiEnvelope<Any>

    @GET("api/auth/me")
    suspend fun me(@Header("Authorization") authorization: String): ApiEnvelope<UserDto>

    @GET("api/conversations")
    suspend fun conversations(): ApiEnvelope<List<ConversationDto>>

    @GET("api/conversations/{id}/messages")
    suspend fun messages(
        @Path("id") conversationId: String,
        @Query("beforeSeq") beforeSeq: String?,
        @Query("afterSeq") afterSeq: String?,
        @Query("limit") limit: Int,
    ): ApiEnvelope<List<MessageDto>>

    @POST("api/messages")
    suspend fun sendMessage(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Header("Content-Digest") contentDigest: String,
        @Body body: RequestBody,
    ): ApiEnvelope<MessageDto>

    @POST("api/conversations/{id}/read")
    suspend fun markRead(
        @Path("id") conversationId: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Header("Content-Digest") contentDigest: String,
        @Body body: RequestBody,
    ): ApiEnvelope<Any>

    @GET("api/friends")
    suspend fun friends(): ApiEnvelope<List<FriendDto>>

    @GET("api/users/search")
    suspend fun searchUsers(@Query("keyword") keyword: String): ApiEnvelope<List<UserDto>>

    @GET("api/users/{id}")
    suspend fun userProfile(@Path("id") id: String): ApiEnvelope<UserDto>

    @POST("api/friends/requests")
    suspend fun sendFriendRequest(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Header("Content-Digest") contentDigest: String,
        @Body body: RequestBody,
    ): ApiEnvelope<Any>

    @GET("api/friends/requests")
    suspend fun friendRequests(@Query("type") type: String): ApiEnvelope<List<FriendRequestDto>>

    @POST("api/friends/requests/{id}/accept")
    suspend fun acceptFriendRequest(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Path("id") id: String,
    ): ApiEnvelope<Any>

    @POST("api/friends/requests/{id}/reject")
    suspend fun rejectFriendRequest(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Path("id") id: String,
    ): ApiEnvelope<Any>

    @GET("api/friends/qr-code")
    suspend fun myFriendQrCode(): ApiEnvelope<FriendQrCodeDto>

    @GET("api/friends/qr")
    suspend fun resolveFriendQr(@Query("token") token: String): ApiEnvelope<FriendQrProfileDto>

    @POST("api/friends/qr-code/reset")
    suspend fun resetFriendQrCode(
        @Header("Idempotency-Key") idempotencyKey: String,
    ): ApiEnvelope<Any>

    @Multipart
    @POST("api/media")
    suspend fun uploadMedia(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Header("Content-Digest") contentDigest: String,
        @Query("type") type: String,
        @Part file: MultipartBody.Part,
    ): ApiEnvelope<MediaDto>

    @GET("api/moments")
    suspend fun momentsFeed(
        @Query("beforeId") beforeId: String?,
        @Query("limit") limit: Int,
    ): ApiEnvelope<MomentPageDto>

    @GET("api/moments/mine")
    suspend fun myMoments(
        @Query("beforeId") beforeId: String?,
        @Query("limit") limit: Int,
    ): ApiEnvelope<MomentPageDto>

    @POST("api/moments")
    suspend fun createMoment(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Header("Content-Digest") contentDigest: String,
        @Body body: RequestBody,
    ): ApiEnvelope<MomentDto>

    @DELETE("api/moments/{id}")
    suspend fun deleteMoment(@Path("id") id: String): ApiEnvelope<Any>

    @POST("api/moments/{id}/like")
    suspend fun likeMoment(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Path("id") id: String,
    ): ApiEnvelope<MomentLikeDto>

    @DELETE("api/moments/{id}/like")
    suspend fun unlikeMoment(@Path("id") id: String): ApiEnvelope<MomentLikeDto>

    @GET("api/moments/{id}/comments")
    suspend fun momentComments(
        @Path("id") id: String,
        @Query("limit") limit: Int,
    ): ApiEnvelope<List<MomentCommentDto>>

    @POST("api/moments/{id}/comments")
    suspend fun createMomentComment(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Header("Content-Digest") contentDigest: String,
        @Path("id") id: String,
        @Body body: RequestBody,
    ): ApiEnvelope<MomentCommentDto>

    @DELETE("api/moments/comments/{id}")
    suspend fun deleteMomentComment(@Path("id") id: String): ApiEnvelope<Any>

    @POST("api/calls")
    suspend fun startCall(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Header("Content-Digest") contentDigest: String,
        @Body body: RequestBody,
    ): ApiEnvelope<CallDto>

    @POST("api/calls/{id}/accept")
    suspend fun acceptCall(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Path("id") id: String,
    ): ApiEnvelope<CallDto>

    @POST("api/calls/{id}/reject")
    suspend fun rejectCall(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Path("id") id: String,
    ): ApiEnvelope<CallDto>

    @POST("api/calls/{id}/cancel")
    suspend fun cancelCall(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Path("id") id: String,
    ): ApiEnvelope<CallDto>

    @POST("api/calls/{id}/end")
    suspend fun endCall(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Path("id") id: String,
    ): ApiEnvelope<CallDto>

    @GET("api/calls/{id}")
    suspend fun call(@Path("id") id: String): ApiEnvelope<CallDto>

    @GET("api/calls/{id}/token")
    suspend fun callToken(@Path("id") id: String): ApiEnvelope<CallTokenDto>
}

/**
 * 刷新接口独立客户端，避免请求拦截器与 401 重试共用同一条链路。
 */
interface RefreshApi {

    @POST("api/auth/refresh")
    suspend fun refresh(@Body body: RefreshRequest): ApiEnvelope<RefreshTokenResponse>
}
