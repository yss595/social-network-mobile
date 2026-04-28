package com.socialnetwork.nativeapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.socialnetwork.nativeapp.net.AppSession
import com.socialnetwork.nativeapp.screens.ConfigScreen
import com.socialnetwork.nativeapp.screens.FeedScreen
import com.socialnetwork.nativeapp.screens.LoginScreen
import com.socialnetwork.nativeapp.screens.PostDetailScreen
import com.socialnetwork.nativeapp.screens.ProfileScreen
import com.socialnetwork.nativeapp.ui.theme.AppTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContent {
      AppTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
          AppRoot()
        }
      }
    }
  }
}

@Composable
private fun AppRoot() {
  val navController = rememberNavController()

  NavHost(navController = navController, startDestination = Routes.Config) {
    composable(Routes.Config) {
      ConfigScreen(
        onContinue = {
          if (AppSession.token.isNullOrBlank()) {
            navController.navigate(Routes.Login)
          } else {
            navController.navigate(Routes.Feed)
          }
        }
      )
    }
    composable(Routes.Login) {
      LoginScreen(
        onAuthed = { navController.navigate(Routes.Feed) { popUpTo(Routes.Config) { inclusive = false } } }
      )
    }
    composable(Routes.Feed) {
      FeedScreen(
        onOpenPost = { postId -> navController.navigate(Routes.postDetail(postId)) },
        onOpenConfig = { navController.navigate(Routes.Config) },
        onOpenProfile = { navController.navigate(Routes.Profile) }
      )
    }
    composable(Routes.Profile) {
      ProfileScreen(
        onBack = { navController.popBackStack() },
        onLogout = {
          AppSession.token = null
          AppSession.userId = null
          AppSession.username = null
          AppSession.email = null
          AppSession.avatarUrl = null
          AppSession.bio = null
          AppSession.location = null
          AppSession.website = null
          AppSession.createdAt = null
          AppSession.lastLogin = null
          navController.navigate(Routes.Login) { popUpTo(Routes.Feed) { inclusive = true } }
        }
      )
    }
    composable(Routes.PostDetail) { backStackEntry ->
      val postId = backStackEntry.arguments?.getString("postId")?.toLongOrNull()
      PostDetailScreen(
        postId = postId,
        onBack = { navController.popBackStack() }
      )
    }
  }
}

object Routes {
  const val Config = "config"
  const val Login = "login"
  const val Feed = "feed"
  const val Profile = "profile"
  const val PostDetail = "post/{postId}"

  fun postDetail(id: Long) = "post/$id"
}
