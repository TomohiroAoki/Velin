package com.velin.launcher.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.velin.launcher.model.AppEntry
import com.velin.launcher.model.LauncherPreferences
import com.velin.launcher.ui.theme.PaperTheme

/**
 * アプリ長押し時に表示される、書籍の「別刷り栞カード」風のコンテキストアクションモーダル。
 */
@Composable
fun AppActionSheet(
    app: AppEntry,
    isFavorite: Boolean,
    favoriteIndex: Int,
    favoriteCount: Int,
    fromHomeScreen: Boolean,
    onDismiss: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRename: (String?) -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit
) {
    val colors = PaperTheme.colors
    val typography = PaperTheme.typography
    var isEditingName by remember(app.componentKey) { mutableStateOf(false) }
    var draftName by remember(app.componentKey) { mutableStateOf(app.displayLabel) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(isEditingName) {
        if (isEditingName) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (colors.isDark) 0.62f else 0.28f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .imePadding()
            .padding(horizontal = 28.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(4.dp),
            color = colors.paperElevated,
            border = BorderStroke(1.dp, colors.ruleLine),
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {} // カード内タップの透過防止
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 22.dp)
            ) {
                // タイトルと元のアプリ名
                Text(
                    text = app.displayLabel,
                    style = typography.drawerTitle,
                    color = colors.inkPrimary
                )
                if (app.customLabel != null && app.customLabel != app.originalLabel) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "元の名称: ${app.originalLabel}",
                        style = typography.caption,
                        color = colors.inkMuted
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(thickness = 0.75.dp, color = colors.ruleLine)

                if (isEditingName) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "表示名の変更",
                        style = typography.caption,
                        color = colors.inkSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    BasicTextField(
                        value = draftName,
                        onValueChange = { draftName = it },
                        singleLine = true,
                        textStyle = typography.drawerItem.copy(color = colors.inkPrimary),
                        cursorBrush = SolidColor(colors.bookmarkAccent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                onRename(draftName)
                                onDismiss()
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .padding(vertical = 8.dp)
                    )
                    HorizontalDivider(thickness = 1.dp, color = colors.bookmarkAccent.copy(alpha = 0.6f))

                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "初期名に戻す",
                            style = typography.caption,
                            color = colors.inkSecondary,
                            modifier = Modifier
                                .clickable {
                                    onRename(null)
                                    onDismiss()
                                }
                                .padding(vertical = 6.dp)
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                            Text(
                                text = "キャンセル",
                                style = typography.body,
                                color = colors.inkMuted,
                                modifier = Modifier
                                    .clickable { isEditingName = false }
                                    .padding(vertical = 6.dp)
                            )
                            Text(
                                text = "保存",
                                style = typography.body,
                                color = colors.bookmarkAccent,
                                modifier = Modifier
                                    .clickable {
                                        onRename(draftName)
                                        onDismiss()
                                    }
                                    .padding(vertical = 6.dp)
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(6.dp))

                    if (fromHomeScreen && isFavorite) {
                        if (favoriteIndex > 0) {
                            ActionRow(label = "ひとつ上へ移動") {
                                onMoveUp()
                                onDismiss()
                            }
                        }
                        if (favoriteIndex in 0 until (favoriteCount - 1)) {
                            ActionRow(label = "ひとつ下へ移動") {
                                onMoveDown()
                                onDismiss()
                            }
                        }
                    }

                    if (isFavorite) {
                        ActionRow(label = "ホーム画面から外す") {
                            onToggleFavorite()
                            onDismiss()
                        }
                    } else if (favoriteCount < LauncherPreferences.MAX_FAVORITES) {
                        ActionRow(
                            label = "ホーム画面に並べる（残り${LauncherPreferences.MAX_FAVORITES - favoriteCount}枠）",
                            accent = true
                        ) {
                            onToggleFavorite()
                            onDismiss()
                        }
                    } else {
                        Text(
                            text = "ホーム画面の上限（${LauncherPreferences.MAX_FAVORITES}件）に達しています",
                            style = typography.caption,
                            color = colors.inkMuted,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                    }

                    ActionRow(label = "表示名を変更") {
                        isEditingName = true
                    }

                    ActionRow(label = "アプリ情報") {
                        onAppInfo()
                        onDismiss()
                    }

                    if (!fromHomeScreen) {
                        ActionRow(label = "アンインストール") {
                            onUninstall()
                            onDismiss()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionRow(
    label: String,
    accent: Boolean = false,
    onClick: () -> Unit
) {
    val colors = PaperTheme.colors
    val typography = PaperTheme.typography
    Text(
        text = label,
        style = typography.body,
        color = if (accent) colors.bookmarkAccent else colors.inkPrimary,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp)
    )
}
