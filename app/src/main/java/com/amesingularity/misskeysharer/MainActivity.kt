package com.amesingularity.misskeysharer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.amesingularity.misskeysharer.ui.AboutScreen
import com.amesingularity.misskeysharer.ui.AppTheme
import com.amesingularity.misskeysharer.ui.LicensesScreen
import com.amesingularity.misskeysharer.ui.MainScreen
import com.amesingularity.misskeysharer.ui.Motion
import kotlinx.serialization.Serializable

/** 設定・認証を行うメイン画面 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // システムバーを透明にし、ライト/ダークテーマに応じてアイコン色を自動調整する
        enableEdgeToEdge()
        setContent {
            AppTheme {
                MainApp()
            }
        }
    }
}

@Serializable
private data object MainRoute

@Serializable
private data object AboutRoute

@Serializable
private data object LicensesRoute

/** Main(設定) と About・ライセンスの遷移を管理する NavHost */
@Composable
private fun MainApp() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = MainRoute,
        modifier = Modifier.fillMaxSize(),
        // predictive back ジェスチャ: 既定の縮小（scaleOut）ではなく、shared axis の
        // pop 遷移と同じ左右スライドを使う。方向は階層ベース（ボタン戻りと同じ方向）
        // のため swipeEdge は無視する。LinearEasing はジェスチャ中（seek 駆動）に
        // アニメーションが指の動きに 1:1 で追従するため
        predictivePopEnterTransition = {
            slideInHorizontally(
                animationSpec = tween(Motion.SCREEN_TRANSITION_DURATION_MS, easing = LinearEasing),
                initialOffsetX = { fullWidth -> -fullWidth }
            )
        },
        predictivePopExitTransition = {
            slideOutHorizontally(
                animationSpec = tween(Motion.SCREEN_TRANSITION_DURATION_MS, easing = LinearEasing),
                targetOffsetX = { fullWidth -> fullWidth }
            )
        }
    ) {
        composable<MainRoute>(
            // 順方向遷移（About へ）: 設定画面は左へスライドして退出する
            exitTransition = {
                slideOutHorizontally(
                    animationSpec = tween(
                        Motion.SCREEN_TRANSITION_DURATION_MS,
                        easing = Motion.EMPHASIZED_ACCELERATE_EASING
                    ),
                    targetOffsetX = { fullWidth -> -fullWidth }
                )
            },
            // 後方遷移（About から戻る）: 設定画面は左からスライドインする
            popEnterTransition = {
                slideInHorizontally(
                    animationSpec = tween(
                        Motion.SCREEN_TRANSITION_DURATION_MS,
                        easing = Motion.EMPHASIZED_DECELERATE_EASING
                    ),
                    initialOffsetX = { fullWidth -> -fullWidth }
                )
            }
        ) {
            MainScreen(onAbout = {
                navController.navigate(AboutRoute) {
                    // ボタン2連続タップなどでAbout画面が複数積み重なるの(多重遷移)を防ぐ
                    launchSingleTop = true
                }
            })
        }
        composable<AboutRoute>(
            // 順方向遷移（Main から）: About画面は右からスライドインする
            enterTransition = {
                slideInHorizontally(
                    animationSpec = tween(
                        Motion.SCREEN_TRANSITION_DURATION_MS,
                        easing = Motion.EMPHASIZED_DECELERATE_EASING
                    ),
                    initialOffsetX = { fullWidth -> fullWidth }
                )
            },
            // 順方向遷移（Licenses へ）: About画面は左へスライドして退出する
            exitTransition = {
                slideOutHorizontally(
                    animationSpec = tween(
                        Motion.SCREEN_TRANSITION_DURATION_MS,
                        easing = Motion.EMPHASIZED_ACCELERATE_EASING
                    ),
                    targetOffsetX = { fullWidth -> -fullWidth }
                )
            },
            // 後方遷移（Licenses から戻る）: About画面は左からスライドインする
            popEnterTransition = {
                slideInHorizontally(
                    animationSpec = tween(
                        Motion.SCREEN_TRANSITION_DURATION_MS,
                        easing = Motion.EMPHASIZED_DECELERATE_EASING
                    ),
                    initialOffsetX = { fullWidth -> -fullWidth }
                )
            },
            // 後方遷移（About を pop）: About画面は右へスライドして退出する
            popExitTransition = {
                slideOutHorizontally(
                    animationSpec = tween(
                        Motion.SCREEN_TRANSITION_DURATION_MS,
                        easing = Motion.EMPHASIZED_ACCELERATE_EASING
                    ),
                    targetOffsetX = { fullWidth -> fullWidth }
                )
            }
        ) {
            AboutScreen(
                onBack = { navController.popBackStack() },
                onOpenThirdPartyLicenses = {
                    navController.navigate(LicensesRoute) {
                        // 多重遷移を防ぐ
                        launchSingleTop = true
                    }
                },
            )
        }
        composable<LicensesRoute>(
            // 順方向遷移（About から）: ライセンス画面は右からスライドインする
            enterTransition = {
                slideInHorizontally(
                    animationSpec = tween(
                        Motion.SCREEN_TRANSITION_DURATION_MS,
                        easing = Motion.EMPHASIZED_DECELERATE_EASING
                    ),
                    initialOffsetX = { fullWidth -> fullWidth }
                )
            },
            // 後方遷移（Licenses を pop）: ライセンス画面は右へスライドして退出する
            popExitTransition = {
                slideOutHorizontally(
                    animationSpec = tween(
                        Motion.SCREEN_TRANSITION_DURATION_MS,
                        easing = Motion.EMPHASIZED_ACCELERATE_EASING
                    ),
                    targetOffsetX = { fullWidth -> fullWidth }
                )
            }
        ) {
            LicensesScreen(onBack = { navController.popBackStack() })
        }
    }
}
