package com.socialnetwork.nativeapp.screens

import android.graphics.ImageDecoder
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.socialnetwork.nativeapp.net.ApiClient
import com.socialnetwork.nativeapp.net.AppSession
import com.socialnetwork.nativeapp.net.CommentDTO
import com.socialnetwork.nativeapp.net.CommentsApi
import com.socialnetwork.nativeapp.net.PostDTO
import com.socialnetwork.nativeapp.net.PostsApi
import com.socialnetwork.nativeapp.net.toAbsoluteMediaUrl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MultipartBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun PostDetailScreen(
  postId: Long?,
  onBack: () -> Unit
) {
  val context = LocalContext.current

  var loading by remember { mutableStateOf(false) }
  var error by remember { mutableStateOf("") }
  var post by remember { mutableStateOf<PostDTO?>(null) }
  var comments by remember { mutableStateOf<List<CommentDTO>>(emptyList()) }
  var newComment by remember { mutableStateOf("") }
  var replyingTo by remember { mutableStateOf<CommentDTO?>(null) }
  var pickedUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
  var pickedPreviews by remember { mutableStateOf<List<androidx.compose.ui.graphics.ImageBitmap>>(emptyList()) }

  val scope = remember { CoroutineScope(Dispatchers.Main) }

  val pickImages = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.GetMultipleContents()
  ) { uris ->
    pickedUris = uris
    pickedPreviews = uris.mapNotNull { uri ->
      try {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        ImageDecoder.decodeBitmap(source).asImageBitmap()
      } catch (e: Exception) {
        null
      }
    }
  }

  fun buildFilesParts(uris: List<Uri>): List<MultipartBody.Part> {
    val resolver = context.contentResolver
    return uris.map { uri ->
      val mime = (resolver.getType(uri) ?: "application/octet-stream").toMediaType()
      val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: throw RuntimeException("无法读取图片文件")
      val body: RequestBody = bytes.toRequestBody(mime)
      MultipartBody.Part.createFormData("files", "upload", body)
    }
  }

  fun load() {
    val id = postId ?: return
    loading = true
    error = ""
    scope.launch {
      try {
        val postsApi = ApiClient.retrofit().create(PostsApi::class.java)
        val commentsApi = ApiClient.retrofit().create(CommentsApi::class.java)
        val loadedPost = withContext(Dispatchers.IO) { postsApi.getPost(id) }
        val loadedComments = withContext(Dispatchers.IO) { commentsApi.list(id) }
        post = loadedPost
        comments = loadedComments
      } catch (e: Exception) {
        error = e.message ?: "Load failed"
      } finally {
        loading = false
      }
    }
  }

  fun togglePostLike() {
    val id = postId ?: return
    if (AppSession.token.isNullOrBlank()) {
      error = "请先登录后再点赞"
      return
    }
    loading = true
    error = ""
    scope.launch {
      try {
        val api = ApiClient.retrofit().create(PostsApi::class.java)
        withContext(Dispatchers.IO) { api.toggleLike(id) }
        load()
      } catch (e: Exception) {
        error = e.message ?: "Like failed"
      } finally {
        loading = false
      }
    }
  }

  fun toggleCommentLike(commentId: Long) {
    if (AppSession.token.isNullOrBlank()) {
      error = "请先登录后再点赞"
      return
    }
    loading = true
    error = ""
    scope.launch {
      try {
        val api = ApiClient.retrofit().create(CommentsApi::class.java)
        withContext(Dispatchers.IO) { api.toggleLike(commentId) }
        load()
      } catch (e: Exception) {
        error = e.message ?: "Like failed"
      } finally {
        loading = false
      }
    }
  }

  fun submitComment() {
    val id = postId ?: return
    val content = newComment.trim()
    if (content.isBlank()) return
    if (AppSession.token.isNullOrBlank()) {
      error = "请先登录后再评论"
      return
    }
    loading = true
    error = ""
    scope.launch {
      try {
        val api = ApiClient.retrofit().create(CommentsApi::class.java)
        val contentBody = content.toRequestBody("text/plain; charset=utf-8".toMediaType())
        val parentBody = replyingTo?.id?.toString()?.toRequestBody("text/plain; charset=utf-8".toMediaType())
        val parts = withContext(Dispatchers.Default) { buildFilesParts(pickedUris) }
        withContext(Dispatchers.IO) { api.add(postId = id, content = contentBody, parentCommentId = parentBody, files = parts) }
        newComment = ""
        pickedUris = emptyList()
        pickedPreviews = emptyList()
        replyingTo = null
        load()
      } catch (e: Exception) {
        error = e.message ?: "Comment failed"
      } finally {
        loading = false
      }
    }
  }

  LaunchedEffect(postId) {
    if (postId != null) {
      load()
    }
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("帖子") },
        navigationIcon = { TextButton(onClick = onBack) { Text("返回") } },
        actions = {
          TextButton(onClick = { load() }, enabled = !loading && postId != null) { Text("刷新") }
        }
      )
    }
  ) { innerPadding ->
    if (postId == null) {
      Column(modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp)) {
        Text("无效的帖子 ID", color = MaterialTheme.colorScheme.error)
      }
      return@Scaffold
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      if (error.isNotBlank()) {
        item {
          ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 0.dp)
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Text("出错了", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onErrorContainer)
              Spacer(modifier = Modifier.height(6.dp))
              Text(error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
            }
          }
        }
      }

      item {
        ElevatedCard(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
          elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(post?.username ?: "Unknown", style = MaterialTheme.typography.titleMedium)
                val dt = post?.createdAt?.replace('T', ' ')?.take(19).orEmpty()
                if (dt.isNotBlank()) {
                  Text(dt, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
              }
              TextButton(onClick = { togglePostLike() }, enabled = !loading) {
                Text(if (post?.likedByCurrentUser == true) "取消赞" else "点赞")
              }
            }

            if (!post?.content.isNullOrBlank()) {
              Text(post?.content ?: "", style = MaterialTheme.typography.bodyLarge)
            }

            val postMedia = post?.media.orEmpty()
            if (postMedia.isNotEmpty()) {
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                postMedia.take(3).forEach { m ->
                  val url = toAbsoluteMediaUrl(m.mediaUrl)
                  if (url != null) {
                    AsyncImage(
                      model = url,
                      contentDescription = "post media",
                      modifier = Modifier.size(108.dp).clip(RoundedCornerShape(18.dp)),
                      contentScale = ContentScale.Crop
                    )
                  }
                }
                if (postMedia.size > 3) {
                  Column(
                    modifier = Modifier.size(108.dp).clip(RoundedCornerShape(18.dp)),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
                  ) {
                    Text("+${postMedia.size - 3}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                }
              }
            }

            Text(
              "Likes ${post?.likesCount ?: 0} · Comments ${post?.commentsCount ?: 0}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }

      item {
        ElevatedCard(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
          elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp)
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text("评论", style = MaterialTheme.typography.titleLarge)
              if (replyingTo != null) {
                TextButton(onClick = { replyingTo = null }) { Text("取消回复") }
              }
            }

            if (replyingTo != null) {
              Text("回复：${replyingTo?.username ?: "Unknown"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            OutlinedTextField(
              value = newComment,
              onValueChange = { newComment = it },
              label = { Text(if (replyingTo != null) "回复内容" else "评论内容") },
              modifier = Modifier.fillMaxWidth(),
              minLines = 2
            )

            if (pickedPreviews.isNotEmpty()) {
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pickedPreviews.take(4).forEach { bmp ->
                  Image(
                    bitmap = bmp,
                    contentDescription = "picked image",
                    modifier = Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Crop
                  )
                }
                if (pickedPreviews.size > 4) {
                  Text("+${pickedPreviews.size - 4}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
              }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(onClick = { pickImages.launch("image/*") }, enabled = !loading) { Text("添加图片") }
                if (pickedUris.isNotEmpty()) {
                  TextButton(onClick = { pickedUris = emptyList(); pickedPreviews = emptyList() }, enabled = !loading) { Text("清空") }
                }
              }

              Button(
                onClick = { submitComment() },
                enabled = !loading && newComment.trim().isNotBlank() && !AppSession.token.isNullOrBlank()
              ) {
                Text(if (loading) "请稍候..." else "发送")
              }
            }

            if (AppSession.token.isNullOrBlank()) {
              Text("登录后可评论与点赞。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        }
      }

      items(comments) { c ->
        CommentItem(
          comment = c,
          indent = 0,
          onReply = { replyingTo = it },
          onLike = { toggleCommentLike(it) },
          enabled = !loading
        )
      }
    }
  }
}

@Composable
private fun CommentItem(
  comment: CommentDTO,
  indent: Int,
  onReply: (CommentDTO) -> Unit,
  onLike: (Long) -> Unit,
  enabled: Boolean
) {
  val containerColor = if (indent == 0) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant
  val textColor = if (indent == 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant

  ElevatedCard(
    modifier = Modifier.fillMaxWidth().padding(start = (indent * 14).dp),
    colors = CardDefaults.elevatedCardColors(containerColor = containerColor),
    elevation = CardDefaults.elevatedCardElevation(defaultElevation = if (indent == 0) 1.dp else 0.dp)
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(comment.username ?: "Unknown", style = MaterialTheme.typography.titleSmall, color = textColor)
        val dt = comment.createdAt?.replace('T', ' ')?.take(19).orEmpty()
        if (dt.isNotBlank()) {
          Text(dt, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
      if (!comment.content.isNullOrBlank()) {
        Text(comment.content ?: "", style = MaterialTheme.typography.bodyMedium, color = textColor)
      }
      val media = comment.media.orEmpty()
      if (media.isNotEmpty()) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          media.take(2).forEach { m ->
            val url = toAbsoluteMediaUrl(m.mediaUrl)
            if (url != null) {
              AsyncImage(
                model = url,
                contentDescription = "comment media",
                modifier = Modifier.size(88.dp).clip(RoundedCornerShape(14.dp)),
                contentScale = ContentScale.Crop
              )
            }
          }
          if (media.size > 2) {
            Text("+${media.size - 2}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }
      }
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("Likes ${comment.likesCount}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          TextButton(onClick = { onLike(comment.id) }, enabled = enabled) {
            Text(if (comment.likedByCurrentUser) "取消赞" else "点赞")
          }
          TextButton(onClick = { onReply(comment) }, enabled = enabled) { Text("回复") }
        }
      }
    }
  }

  val replies = comment.replies.orEmpty()
  if (replies.isNotEmpty()) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      replies.forEach { r ->
        CommentItem(
          comment = r,
          indent = indent + 1,
          onReply = onReply,
          onLike = onLike,
          enabled = enabled
        )
      }
    }
  }
}
