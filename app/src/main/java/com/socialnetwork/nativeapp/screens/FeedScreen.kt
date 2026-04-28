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
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.google.gson.Gson
import com.socialnetwork.nativeapp.net.ApiClient
import com.socialnetwork.nativeapp.net.AppSession
import com.socialnetwork.nativeapp.net.CreatePostBody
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
fun FeedScreen(
  onOpenPost: (Long) -> Unit,
  onOpenConfig: () -> Unit,
  onOpenProfile: () -> Unit
) {
  val context = LocalContext.current

  var loading by remember { mutableStateOf(false) }
  var error by remember { mutableStateOf("") }
  var posts by remember { mutableStateOf<List<PostDTO>>(emptyList()) }
  var newPostContent by remember { mutableStateOf("") }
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
    loading = true
    error = ""
    scope.launch {
      try {
        val api = ApiClient.retrofit().create(PostsApi::class.java)
        val page = withContext(Dispatchers.IO) { api.feed(page = 0, size = 50) }
        posts = page.content
      } catch (e: Exception) {
        error = e.message ?: "Load failed"
      } finally {
        loading = false
      }
    }
  }

  fun createPost() {
    val content = newPostContent.trim()
    if (content.isBlank()) return
    if (AppSession.token.isNullOrBlank()) {
      error = "请先登录后再发布"
      return
    }
    loading = true
    error = ""
    scope.launch {
      try {
        val api = ApiClient.retrofit().create(PostsApi::class.java)
        val json = Gson().toJson(CreatePostBody(content = content))
        val body = json.toRequestBody("application/json; charset=utf-8".toMediaType())
        val parts = withContext(Dispatchers.Default) { buildFilesParts(pickedUris) }
        withContext(Dispatchers.IO) { api.createPost(postJson = body, files = parts) }
        newPostContent = ""
        pickedUris = emptyList()
        pickedPreviews = emptyList()
        load()
      } catch (e: Exception) {
        error = e.message ?: "Create failed"
      } finally {
        loading = false
      }
    }
  }

  if (posts.isEmpty() && !loading && error.isBlank()) {
    load()
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("Feed") },
        actions = {
          TextButton(onClick = { load() }, enabled = !loading) { Text("刷新") }
          TextButton(onClick = onOpenProfile) { Text("我的") }
          TextButton(onClick = onOpenConfig) { Text("配置") }
        }
      )
    }
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      item {
        ElevatedCard(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
          elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("发布", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
              value = newPostContent,
              onValueChange = { newPostContent = it },
              label = { Text("写点什么…") },
              modifier = Modifier.fillMaxWidth(),
              minLines = 3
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
                  TextButton(
                    onClick = { pickedUris = emptyList(); pickedPreviews = emptyList() },
                    enabled = !loading
                  ) { Text("清空") }
                }
              }
              Button(
                onClick = { createPost() },
                enabled = !loading && newPostContent.trim().isNotBlank() && !AppSession.token.isNullOrBlank()
              ) {
                Text(if (loading) "请稍候..." else "发布")
              }
            }
            if (AppSession.token.isNullOrBlank()) {
              Text("登录后可发布与点赞。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        }
      }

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

      items(posts) { post ->
        ElevatedCard(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
          elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp)
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val initial = (post.username ?: "?").firstOrNull()?.uppercaseChar()?.toString() ?: "?"
                Card(
                  modifier = Modifier.size(40.dp),
                  shape = RoundedCornerShape(14.dp),
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                  Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
                  ) {
                    Text(initial, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                  }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(post.username ?: "Unknown", style = MaterialTheme.typography.titleMedium)
                  val dt = post.createdAt?.replace('T', ' ')?.take(19).orEmpty()
                  if (dt.isNotBlank()) {
                    Text(dt, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                }
              }
              TextButton(onClick = { onOpenPost(post.id) }) { Text("查看") }
            }

            if (!post.content.isNullOrBlank()) {
              Text(post.content ?: "", style = MaterialTheme.typography.bodyLarge)
            }

            val media = post.media.orEmpty()
            if (media.isNotEmpty()) {
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                media.take(3).forEach { m ->
                  val url = toAbsoluteMediaUrl(m.mediaUrl)
                  if (url != null) {
                    AsyncImage(
                      model = url,
                      contentDescription = "post media",
                      modifier = Modifier.size(96.dp).clip(RoundedCornerShape(16.dp)),
                      contentScale = ContentScale.Crop
                    )
                  }
                }
                if (media.size > 3) {
                  Column(
                    modifier = Modifier.size(96.dp).clip(RoundedCornerShape(16.dp)).padding(0.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
                  ) {
                    Text("+${media.size - 3}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                }
              }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(
                "Likes ${post.likesCount} · Comments ${post.commentsCount}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Spacer(modifier = Modifier.width(1.dp))
            }
          }
        }
      }
    }
  }
}
