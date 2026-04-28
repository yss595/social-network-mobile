package com.socialnetwork.nativeapp.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.socialnetwork.nativeapp.net.ApiClient
import com.socialnetwork.nativeapp.net.AppSession
import com.socialnetwork.nativeapp.net.AuthApi
import com.socialnetwork.nativeapp.net.LoginRequest
import com.socialnetwork.nativeapp.net.RegisterRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun LoginScreen(
  onAuthed: () -> Unit
) {
  var isLogin by remember { mutableStateOf(true) }
  var username by remember { mutableStateOf("") }
  var email by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }
  var error by remember { mutableStateOf("") }
  var loading by remember { mutableStateOf(false) }

  val scope = remember { CoroutineScope(Dispatchers.Main) }

  Scaffold(
    topBar = {
      TopAppBar(title = { Text("账号") })
    }
  ) { innerPadding ->
    Column(
      modifier = Modifier.padding(innerPadding).padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Text(if (isLogin) "欢迎回来" else "创建账号", style = MaterialTheme.typography.headlineSmall)
      Text(
        "Company API Key：${AppSession.apiKey}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )

      ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
              onClick = { isLogin = true; error = "" },
              enabled = !loading,
              modifier = Modifier.weight(1f),
              colors = if (isLogin) ButtonDefaults.buttonColors() else ButtonDefaults.filledTonalButtonColors()
            ) { Text("登录") }
            Button(
              onClick = { isLogin = false; error = "" },
              enabled = !loading,
              modifier = Modifier.weight(1f),
              colors = if (!isLogin) ButtonDefaults.buttonColors() else ButtonDefaults.filledTonalButtonColors()
            ) { Text("注册") }
          }

          if (!isLogin) {
            OutlinedTextField(
              value = username,
              onValueChange = { username = it },
              label = { Text("Username") },
              modifier = Modifier.fillMaxWidth(),
              singleLine = true
            )
          }
          OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
          )
          OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = if (password.isNotEmpty()) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
          )

          if (error.isNotBlank()) {
            Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
          }

          Spacer(modifier = Modifier.height(2.dp))
          Button(
            enabled = !loading && email.isNotBlank() && password.isNotBlank() && (isLogin || username.isNotBlank()),
            onClick = {
              loading = true
              error = ""
              scope.launch {
                try {
                  val api = ApiClient.retrofit().create(AuthApi::class.java)
                  val resp = withContext(Dispatchers.IO) {
                    if (isLogin) {
                      api.login(LoginRequest(email.trim(), password))
                    } else {
                      api.register(RegisterRequest(username.trim(), email.trim(), password))
                    }
                  }
                  val token = resp.accessToken
                  if (token.isNullOrBlank()) {
                    throw RuntimeException("No accessToken returned")
                  }
                  AppSession.token = token
                  AppSession.userId = resp.userId
                  AppSession.username = resp.username
                  AppSession.email = resp.email
                  AppSession.avatarUrl = resp.avatarUrl
                  AppSession.bio = resp.bio
                  AppSession.location = resp.location
                  AppSession.website = resp.website
                  AppSession.createdAt = resp.createdAt
                  AppSession.lastLogin = resp.lastLogin
                  onAuthed()
                } catch (e: Exception) {
                  error = e.message ?: "Auth failed"
                } finally {
                  loading = false
                }
              }
            },
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(if (loading) "请稍候..." else if (isLogin) "登录" else "注册")
          }
        }
      }
    }
  }
}
