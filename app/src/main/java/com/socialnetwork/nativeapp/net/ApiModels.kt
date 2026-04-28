package com.socialnetwork.nativeapp.net

data class LoginRequest(
  val email: String,
  val password: String
)

data class RegisterRequest(
  val username: String,
  val email: String,
  val password: String
)

data class AuthResponse(
  val accessToken: String?,
  val refreshToken: String?,
  val tokenType: String?,
  val userId: Long?,
  val username: String?,
  val email: String?,
  val avatarUrl: String?,
  val bio: String?,
  val location: String?,
  val website: String?,
  val createdAt: String?,
  val lastLogin: String?
)

data class MediaDTO(
  val id: Long,
  val mediaType: String,
  val mediaUrl: String,
  val thumbnailUrl: String?
)

data class PostDTO(
  val id: Long,
  val userId: Long?,
  val username: String?,
  val userAvatar: String?,
  val content: String?,
  val postType: String?,
  val externalId: String?,
  val rating: Int?,
  val createdAt: String?,
  val media: List<MediaDTO>?,
  val likesCount: Long,
  val commentsCount: Long,
  val likedByCurrentUser: Boolean
)

data class CommentDTO(
  val id: Long,
  val userId: Long?,
  val username: String?,
  val userAvatar: String?,
  val content: String?,
  val createdAt: String?,
  val parentCommentId: Long?,
  val likesCount: Long,
  val likedByCurrentUser: Boolean,
  val media: List<MediaDTO>?,
  val replies: List<CommentDTO>?
)

data class SpringPage<T>(
  val content: List<T>,
  val totalElements: Long,
  val totalPages: Int,
  val number: Int,
  val size: Int,
  val first: Boolean,
  val last: Boolean
)

data class CreatePostBody(
  val content: String,
  val externalId: String? = null,
  val rating: Int? = null
)

