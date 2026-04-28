package com.socialnetwork.nativeapp.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.socialnetwork.nativeapp.net.AppSession

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfigScreen(
  onContinue: () -> Unit
) {
  var baseUrl by remember { mutableStateOf(AppSession.baseUrl) }
  var apiKey by remember { mutableStateOf(AppSession.apiKey) }

  Scaffold(
    topBar = {
      TopAppBar(title = { Text("配置") })
    }
  ) { innerPadding ->
    Column(
      modifier = Modifier.padding(innerPadding).padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Text("连接到你的后端服务", style = MaterialTheme.typography.titleLarge)
      Text("配置 Base URL 与 Company API Key 后即可开始使用。", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

      ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          OutlinedTextField(
            value = baseUrl,
            onValueChange = { baseUrl = it },
            label = { Text("Base URL") },
            supportingText = { Text("模拟器访问本机： http://10.0.2.2:8080/api") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
          )
          OutlinedTextField(
            value = apiKey,
            onValueChange = { apiKey = it },
            label = { Text("Company API Key") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
          )

          Spacer(modifier = Modifier.height(2.dp))
          Button(
            onClick = {
              AppSession.baseUrl = baseUrl.trim()
              AppSession.apiKey = apiKey.trim()
              onContinue()
            },
            enabled = baseUrl.isNotBlank() && apiKey.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
          ) {
            Text("继续")
          }
        }
      }
    }
  }
}
