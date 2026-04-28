package com.socialnetwork.nativeapp.net

import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface AuthApi {
  @POST("auth/login")
  suspend fun login(@Body body: LoginRequest): AuthResponse

  @POST("auth/register")
  suspend fun register(@Body body: RegisterRequest): AuthResponse

  @Multipart
  @POST("auth/profile")
  suspend fun updateProfile(
    @Part("username") username: RequestBody,
    @Part("email") email: RequestBody,
    @Part("bio") bio: RequestBody? = null,
    @Part("location") location: RequestBody? = null,
    @Part("website") website: RequestBody? = null,
    @Part avatar: MultipartBody.Part? = null
  ): AuthResponse
}

interface PostsApi {
  @GET("posts/feed")
  suspend fun feed(
    @Query("externalId") externalId: String? = null,
    @Query("page") page: Int = 0,
    @Query("size") size: Int = 20
  ): SpringPage<PostDTO>

  @GET("posts/{postId}")
  suspend fun getPost(@Path("postId") postId: Long): PostDTO

  @POST("posts/{postId}/like")
  suspend fun toggleLike(@Path("postId") postId: Long)

  @Multipart
  @POST("posts")
  suspend fun createPost(
    @Part("post") postJson: RequestBody,
    @Part files: List<MultipartBody.Part> = emptyList()
  ): PostDTO
}

interface CommentsApi {
  @GET("comments/post/{postId}")
  suspend fun list(@Path("postId") postId: Long): List<CommentDTO>

  @Multipart
  @POST("comments/post/{postId}")
  suspend fun add(
    @Path("postId") postId: Long,
    @Part("content") content: RequestBody,
    @Part("parentCommentId") parentCommentId: RequestBody? = null,
    @Part files: List<MultipartBody.Part> = emptyList()
  ): CommentDTO

  @POST("comments/{commentId}/like")
  suspend fun toggleLike(@Path("commentId") commentId: Long)
}
