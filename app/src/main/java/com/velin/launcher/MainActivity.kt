package com.velin.launcher

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.velin.launcher.ui.LauncherViewModel
import com.velin.launcher.ui.screens.LauncherRoot
import com.velin.launcher.ui.theme.VelinTheme
import com.velin.launcher.ui.theme.PaperTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class MainActivity : ComponentActivity() {

    private val _homeButtonSignal = MutableStateFlow(0L)
    private val homeButtonSignal = _homeButtonSignal.asStateFlow()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        setContent {
            val launcherViewModel: LauncherViewModel = viewModel()
            val uiState by launcherViewModel.uiState.collectAsStateWithLifecycle()
            val prefs = uiState.preferences

            VelinTheme(
                paperTone = prefs.paperTone,
                paperFont = prefs.paperFont
            ) {
                SyncSystemBars(
                    isDarkPaper = PaperTheme.colors.isDark,
                    showStatusBar = prefs.showStatusBar
                )
                LauncherRoot(
                    viewModel = launcherViewModel,
                    homeButtonSignal = homeButtonSignal
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // ホームボタン押下時にドロワーや設定を閉じて紙面トップへ戻すシグナルを発行
        _homeButtonSignal.value = System.currentTimeMillis()
    }

    override fun onResume() {
        super.onResume()
    }
}

@Composable
private fun SyncSystemBars(
    isDarkPaper: Boolean,
    showStatusBar: Boolean
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !isDarkPaper
            controller.isAppearanceLightNavigationBars = !isDarkPaper
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

            if (showStatusBar) {
                controller.show(WindowInsetsCompat.Type.statusBars())
            } else {
                controller.hide(WindowInsetsCompat.Type.statusBars())
            }
        }
    }
}
