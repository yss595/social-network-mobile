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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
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
import com.socialnetwork.nativeapp.net.AuthApi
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
fun ProfileScreen(
  onBack: () -> Unit,
  onLogout: () -> Unit
) {
  val context = LocalContext.current

  var username by remember { mutableStateOf(AppSession.username.orEmpty()) }
  var email by remember { mutableStateOf(AppSession.email.orEmpty()) }
  var bio by remember { mutableStateOf(AppSession.bio.orEmpty()) }
  var location by remember { mutableStateOf(AppSession.location.orEmpty()) }
  var website by remember { mutableStateOf(AppSession.website.orEmpty()) }
  var avatarUri by remember { mutableStateOf<Uri?>(null) }
  var avatarPreview by remember { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }

  var loading by remember { mutableStateOf(false) }
  var error by remember { mutableStateOf("") }
  var savedHint by remember { mutableStateOf("") }

  val scope = remember { CoroutineScope(Dispatchers.Main) }

  val pickAvatar = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.GetContent()
  ) { uri ->
    avatarUri = uri
    savedHint = ""
    error = ""
    avatarPreview = if (uri == null) {
      null
    } else {
      try {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        ImageDecoder.decodeBitmap(source).asImageBitmap()
      } catch (e: Exception) {
        error = e.message ?: "头像读取失败"
        null
      }
    }
  }

  fun toTextBody(value: String): RequestBody {
    return value.toRequestBody("text/plain; charset=utf-8".toMediaType())
  }

  fun buildAvatarPart(uri: Uri): MultipartBody.Part {
    val resolver = context.contentResolver
    val mime = (resolver.getType(uri) ?: "image/*").toMediaType()
    val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: throw RuntimeException("无法读取头像文件")
    val body = bytes.toRequestBody(mime)
    return MultipartBody.Part.createFormData("avatar", "avatar", body)
  }

  fun save() {
    if (AppSession.token.isNullOrBlank()) {
      error = "请先登录"
      return
    }
    val u = username.trim()
    val e = email.trim()
    if (u.isBlank() || e.isBlank()) {
      error = "Username 和 Email 不能为空"
      return
    }

    loading = true
    error = ""
    savedHint = ""
    scope.launch {
      try {
        val api = ApiClient.retrofit().create(AuthApi::class.java)
        val resp = withContext(Dispatchers.IO) {
          val avatarPart = avatarUri?.let { buildAvatarPart(it) }
          api.updateProfile(
            username = toTextBody(u),
            email = toTextBody(e),
            bio = bio.trim().takeIf { it.isNotBlank() }?.let(::toTextBody),
            location = location.trim().takeIf { it.isNotBlank() }?.let(::toTextBody),
            website = website.trim().takeIf { it.isNotBlank() }?.let(::toTextBody),
            avatar = avatarPart
          )
        }
        AppSession.userId = resp.userId ?: AppSession.userId
        AppSession.username = resp.username ?: u
        AppSession.email = resp.email ?: e
        AppSession.avatarUrl = resp.avatarUrl ?: AppSession.avatarUrl
        AppSession.bio = resp.bio ?: bio.trim().takeIf { it.isNotBlank() }
        AppSession.location = resp.location ?: location.trim().takeIf { it.isNotBlank() }
        AppSession.website = resp.website ?: website.trim().takeIf { it.isNotBlank() }
        AppSession.createdAt = resp.createdAt ?: AppSession.createdAt
        AppSession.lastLogin = resp.lastLogin ?: AppSession.lastLogin
        savedHint = "已保存"
      } catch (ex: Exception) {
        error = ex.message ?: "保存失败"
      } finally {
        loading = false
      }
    }
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("个人主页") },
        navigationIcon = { TextButton(onClick = onBack) { Text("返回") } },
        actions = { TextButton(onClick = onLogout) { Text("退出") } }
      )
    }
  ) { innerPadding ->
    Column(
      modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      if (error.isNotBlank()) {
        ElevatedCard(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
          elevation = CardDefaults.elevatedCardElevation(defaultElevation = 0.dp)
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Text(error, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall)
          }
        }
      }

      if (savedHint.isNotBlank()) {
        ElevatedCard(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
          elevation = CardDefaults.elevatedCardElevation(defaultElevation = 0.dp)
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Text(savedHint, color = MaterialTheme.colorScheme.onSecondaryContainer, style = MaterialTheme.typography.bodySmall)
          }
        }
      }

      ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(AppSession.username ?: "User", style = MaterialTheme.typography.titleLarge)
              Text("UserId：${AppSession.userId ?: "-"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TextButton(onClick = { pickAvatar.launch("image/*") }, enabled = !loading) { Text("选择头像") }
          }

          if (avatarPreview != null) {
            Image(
              bitmap = avatarPreview!!,
              contentDescription = "Avatar preview",
              modifier = Modifier.size(96.dp).clip(RoundedCornerShape(20.dp)),
              contentScale = ContentScale.Crop
            )
          } else {
            val avatarUrl = toAbsoluteMediaUrl(AppSession.avatarUrl)
            if (avatarUrl != null) {
              AsyncImage(
                model = avatarUrl,
                contentDescription = "Avatar",
                modifier = Modifier.size(96.dp).clip(RoundedCornerShape(20.dp)),
                contentScale = ContentScale.Crop
              )
            } else {
              ElevatedCard(
                modifier = Modifier.size(96.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 0.dp)
              ) {
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                  Text((AppSession.username ?: "U").firstOrNull()?.uppercaseChar()?.toString() ?: "U", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(4.dp))
          OutlinedTextField(
            value = username,
            onValueChange = { username = it; savedHint = "" },
            label = { Text("Username") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
          )
          OutlinedTextField(
            value = email,
            onValueChange = { email = it; savedHint = "" },
            label = { Text("Email") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
          )
          OutlinedTextField(
            value = bio,
            onValueChange = { bio = it; savedHint = "" },
            label = { Text("Bio") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3
          )
          OutlinedTextField(
            value = location,
            onValueChange = { location = it; savedHint = "" },
            label = { Text("Location") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
          )
          OutlinedTextField(
            value = website,
            onValueChange = { website = it; savedHint = "" },
            label = { Text("Website") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
          )
          Button(
            onClick = { save() },
            enabled = !loading,
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(if (loading) "请稍候..." else "保存")
          }
        }
      }
    }
  }
}
