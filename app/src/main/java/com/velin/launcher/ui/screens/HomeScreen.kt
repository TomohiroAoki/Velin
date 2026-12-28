package com.velin.launcher.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.velin.launcher.model.AppEntry
import com.velin.launcher.model.HomeAlignment
import com.velin.launcher.model.LauncherPreferences
import com.velin.launcher.ui.components.EditorialHeader
import com.velin.launcher.ui.theme.PaperTheme

/**
 * 時計・日付とお気に入りアプリ名だけで構成された、上質紙の扉ページのようなストイックなホーム画面。
 * - 上スワイプ: 全アプリ索引ドロワーを開く
 * - 下スワイプ: Android の通知パネルを下ろす
 * - 紙面の長押し: 装丁・設定画面を開く
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    preferences: LauncherPreferences,
    favoriteApps: List<AppEntry>,
    onAppClick: (AppEntry) -> Unit,
    onAppLongClick: (AppEntry) -> Unit,
    onSwipeUpToDrawer: () -> Unit,
    onSwipeDownNotifications: () -> Unit,
    onLongPressEmptySpace: () -> Unit,
    onClockClick: () -> Unit,
    onDateClick: () -> Unit,
    onDismissHint: () -> Unit
) {
    val colors = PaperTheme.colors
    val typography = PaperTheme.typography
    val density = LocalDensity.current
    val swipeThresholdPx = remember(density) { with(density) { 58.dp.toPx() } }

    var dragAccumulated by remember { mutableFloatStateOf(0f) }

    val horizontalAlign = when (preferences.homeAlignment) {
        HomeAlignment.START -> Alignment.Start
        HomeAlignment.CENTER -> Alignment.CenterHorizontally
        HomeAlignment.END -> Alignment.End
    }

    val textAlign = when (preferences.homeAlignment) {
        HomeAlignment.START -> TextAlign.Start
        HomeAlignment.CENTER -> TextAlign.Center
        HomeAlignment.END -> TextAlign.End
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
                onLongClick = onLongPressEmptySpace
            )
            .pointerInput(swipeThresholdPx) {
                detectVerticalDragGestures(
                    onDragStart = { dragAccumulated = 0f },
                    onDragEnd = {
                        if (dragAccumulated <= -swipeThresholdPx) {
                            onSwipeUpToDrawer()
                        } else if (dragAccumulated >= swipeThresholdPx) {
                            onSwipeDownNotifications()
                        }
                        dragAccumulated = 0f
                    },
                    onDragCancel = { dragAccumulated = 0f },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        dragAccumulated += dragAmount
                    }
                )
            }
            .windowInsetsPadding(WindowInsets.systemBars)
            .padding(horizontal = 36.dp, vertical = 28.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = horizontalAlign
        ) {
            Spacer(modifier = Modifier.weight(0.22f))

            // 書籍の扉見出しのような時計と日付
            EditorialHeader(
                use24HourClock = preferences.use24HourClock,
                showBattery = preferences.showBatteryInHeader,
                homeAlignment = preferences.homeAlignment,
                onClockClick = onClockClick,
                onDateClick = onDateClick
            )

            Spacer(modifier = Modifier.weight(0.28f))

            // テキストのみのお気に入りアプリ一覧
            if (favoriteApps.isEmpty()) {
                Text(
                    text = "上へスワイプしてアプリを選ぶ",
                    style = typography.body,
                    color = colors.inkMuted,
                    textAlign = textAlign,
                    modifier = Modifier
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onSwipeUpToDrawer
                        )
                        .padding(vertical = 12.dp)
                )
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = horizontalAlign,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    favoriteApps.forEach { app ->
                        FavoriteTextItem(
                            app = app,
                            textAlign = textAlign,
                            onClick = { onAppClick(app) },
                            onLongClick = { onAppLongClick(app) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(0.50f))
        }

        // 初回のみ画面最下部に脚注として控えめに表示する一行ガイド（確認後は完全に消える）
        if (!preferences.hasDismissedHint) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismissHint
                    )
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "↑ 上スワイプで索引  ·  紙面長押しで設定  ×",
                    style = typography.caption,
                    color = colors.inkMuted
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavoriteTextItem(
    app: AppEntry,
    textAlign: TextAlign,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = PaperTheme.colors
    val typography = PaperTheme.typography
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    // 電子的な丸い波紋エフェクトを避け、押下時は万年筆インクの濃淡変化だけで静かに応答する
    Text(
        text = app.displayLabel,
        style = typography.favoriteItem,
        color = if (isPressed) colors.bookmarkAccent else colors.inkPrimary,
        textAlign = textAlign,
        maxLines = 1,
        modifier = Modifier
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(vertical = 10.dp)
    )
}
