package com.photobooth.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.photobooth.app.data.model.CaptureMode
import com.photobooth.app.ui.screens.capture.CaptureScreen
import com.photobooth.app.ui.screens.frontpage.FrontpageScreen
import com.photobooth.app.ui.screens.gallery.GalleryScreen
import com.photobooth.app.ui.screens.result.ResultScreen
import com.photobooth.app.ui.screens.settings.SettingsScreen
import com.photobooth.app.ui.screens.editor.LayoutEditorScreen

sealed class Screen(val route: String) {
    object Frontpage : Screen("frontpage")
    object Capture : Screen("capture/{sessionId}/{mode}") {
        fun createRoute(sessionId: String, mode: CaptureMode) = "capture/$sessionId/${mode.name}"
    }
    object Result : Screen("result/{mediaId}") {
        fun createRoute(mediaId: String) = "result/$mediaId"
    }
    object Gallery : Screen("gallery")
    object Settings : Screen("settings")
    object LayoutEditor : Screen("editor/{templateId}") {
        fun createRoute(templateId: String) = "editor/$templateId"
    }
}

@Composable
fun PhotoboothNavGraph() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Screen.Frontpage.route) {

        composable(Screen.Frontpage.route) {
            FrontpageScreen(
                onStartCapture = { sessionId, mode ->
                    navController.navigate(Screen.Capture.createRoute(sessionId, mode))
                },
                onOpenGallery = { navController.navigate(Screen.Gallery.route) },
                onOpenSettings = { navController.navigate(Screen.Settings.route) }
            )
        }

        composable(
            route = Screen.Capture.route,
            arguments = listOf(
                navArgument("sessionId") { type = NavType.StringType },
                navArgument("mode") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val sessionId = backStackEntry.arguments?.getString("sessionId") ?: ""
            val modeStr = backStackEntry.arguments?.getString("mode") ?: CaptureMode.COLLAGE.name
            val mode = try { CaptureMode.valueOf(modeStr) } catch (e: Exception) { CaptureMode.COLLAGE }
            CaptureScreen(
                sessionId = sessionId,
                captureMode = mode,
                onCaptureComplete = { mediaId ->
                    navController.navigate(Screen.Result.createRoute(mediaId)) {
                        popUpTo(Screen.Frontpage.route)
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.Result.route,
            arguments = listOf(navArgument("mediaId") { type = NavType.StringType })
        ) { backStackEntry ->
            val mediaId = backStackEntry.arguments?.getString("mediaId") ?: ""
            ResultScreen(
                mediaId = mediaId,
                onRetake = { navController.popBackStack(Screen.Frontpage.route, false) },
                onApprove = { navController.navigate(Screen.Gallery.route) { popUpTo(Screen.Frontpage.route) } },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Gallery.route) {
            GalleryScreen(onBack = { navController.popBackStack() })
        }

        composable(Screen.Settings.route) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onOpenLayoutEditor = { templateId ->
                    navController.navigate(Screen.LayoutEditor.createRoute(templateId))
                }
            )
        }

        composable(
            route = Screen.LayoutEditor.route,
            arguments = listOf(navArgument("templateId") { type = NavType.StringType })
        ) { backStackEntry ->
            val templateId = backStackEntry.arguments?.getString("templateId") ?: ""
            LayoutEditorScreen(sessionId = templateId, onBack = { navController.popBackStack() })
        }
    }
}
