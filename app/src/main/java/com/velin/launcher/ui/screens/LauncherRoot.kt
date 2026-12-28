package com.velin.launcher.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.velin.launcher.model.AppEntry
import com.velin.launcher.ui.LauncherViewModel
import com.velin.launcher.ui.components.AppActionSheet
import com.velin.launcher.ui.components.SettingsSheet
import com.velin.launcher.ui.theme.PaperSurface
import com.velin.launcher.util.SystemActions
import kotlinx.coroutines.flow.StateFlow

private data class SelectedAppContext(
    val app: AppEntry,
    val fromHomeScreen: Boolean
)

/**
 * ホーム画面・全アプリ索引ドロワー・装丁設定・アプリ操作カードを統合するルート画面。
 * ホームアプリとして戻るボタンによるアプリ終了を防ぎ、ホームボタン押下時に紙面トップへ戻す。
 */
@Composable
fun LauncherRoot(
    viewModel: LauncherViewModel,
    homeButtonSignal: StateFlow<Long>
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val homeSignal by homeButtonSignal.collectAsStateWithLifecycle()

    var isDrawerOpen by remember { mutableStateOf(false) }
    var isSettingsOpen by remember { mutableStateOf(false) }
    var selectedAppContext by remember { mutableStateOf<SelectedAppContext?>(null) }

    // システムのホームボタンが押されたら、開いているドロワーや設定を閉じて静かにホーム紙面へ戻る
    LaunchedEffect(homeSignal) {
        if (homeSignal > 0L) {
            selectedAppContext = null
            isSettingsOpen = false
            isDrawerOpen = false
        }
    }

    // ランチャーアプリとして、ホーム画面上で戻る操作をしてもアクティビティが閉じないようにする
    BackHandler(enabled = true) {
        when {
            selectedAppContext != null -> selectedAppContext = null
            isSettingsOpen -> isSettingsOpen = false
            isDrawerOpen -> isDrawerOpen = false
            else -> Unit // ホーム画面では何もしない
        }
    }

    val favoriteKeys = remember(uiState.preferences.favorites) {
        uiState.preferences.favorites.toSet()
    }

    PaperSurface {
        HomeScreen(
            preferences = uiState.preferences,
            favoriteApps = uiState.favoriteApps,
            onAppClick = { app -> viewModel.launchApp(app) },
            onAppLongClick = { app ->
                selectedAppContext = SelectedAppContext(app = app, fromHomeScreen = true)
            },
            onSwipeUpToDrawer = {
                viewModel.dismissHint()
                isDrawerOpen = true
            },
            onSwipeDownNotifications = {
                SystemActions.expandNotificationShade(context)
            },
            onLongPressEmptySpace = {
                viewModel.dismissHint()
                isSettingsOpen = true
            },
            onClockClick = { SystemActions.openClockApp(context) },
            onDateClick = { SystemActions.openCalendarApp(context) },
            onDismissHint = { viewModel.dismissHint() }
        )

        // 全アプリ索引ドロワー（ページをめくるような落ち着いたフェード＆スライド）
        AnimatedVisibility(
            visible = isDrawerOpen,
            enter = fadeIn(animationSpec = tween(180)) +
                slideInVertically(animationSpec = tween(210)) { fullHeight -> fullHeight / 12 },
            exit = fadeOut(animationSpec = tween(150)) +
                slideOutVertically(animationSpec = tween(170)) { fullHeight -> fullHeight / 14 }
        ) {
            AppDrawerScreen(
                allApps = uiState.allApps,
                favoriteKeys = favoriteKeys,
                preferences = uiState.preferences,
                onClose = { isDrawerOpen = false },
                onOpenSettings = { isSettingsOpen = true },
                onLaunchApp = { app ->
                    isDrawerOpen = false
                    viewModel.launchApp(app)
                },
                onAppLongClick = { app ->
                    selectedAppContext = SelectedAppContext(app = app, fromHomeScreen = false)
                },
                onQuickToggleFavorite = { app ->
                    viewModel.toggleFavorite(app.componentKey)
                }
            )
        }

        // 装丁と設定（奥付画面）
        AnimatedVisibility(
            visible = isSettingsOpen,
            enter = fadeIn(animationSpec = tween(160)),
            exit = fadeOut(animationSpec = tween(140))
        ) {
            SettingsSheet(
                preferences = uiState.preferences,
                onClose = { isSettingsOpen = false },
                onSelectPaperTone = viewModel::setPaperTone,
                onSelectPaperFont = viewModel::setPaperFont,
                onSelectHomeAlignment = viewModel::setHomeAlignment,
                onToggle24HourClock = viewModel::setUse24HourClock,
                onToggleBattery = viewModel::setShowBatteryInHeader,
                onToggleStatusBar = viewModel::setShowStatusBar,
                onToggleAutoLaunchSingle = viewModel::setAutoLaunchSingleMatch,
                onToggleAutoKeyboard = viewModel::setAutoKeyboardInDrawer
            )
        }

        // アプリ長押し操作カード
        val activeSelection = selectedAppContext
        if (activeSelection != null) {
            val favList = uiState.preferences.favorites
            val favIndex = favList.indexOf(activeSelection.app.componentKey)
            AppActionSheet(
                app = activeSelection.app,
                isFavorite = favIndex >= 0,
                favoriteIndex = favIndex,
                favoriteCount = favList.size,
                fromHomeScreen = activeSelection.fromHomeScreen,
                onDismiss = { selectedAppContext = null },
                onToggleFavorite = {
                    viewModel.toggleFavorite(activeSelection.app.componentKey)
                },
                onMoveUp = {
                    viewModel.moveFavoriteUp(activeSelection.app.componentKey)
                },
                onMoveDown = {
                    viewModel.moveFavoriteDown(activeSelection.app.componentKey)
                },
                onRename = { newName ->
                    viewModel.setCustomLabel(activeSelection.app.componentKey, newName)
                },
                onAppInfo = {
                    viewModel.openAppInfo(activeSelection.app)
                },
                onUninstall = {
                    viewModel.requestUninstall(activeSelection.app)
                }
            )
        }
    }
}
