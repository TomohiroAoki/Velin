package com.velin.launcher.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.velin.launcher.model.HomeAlignment
import com.velin.launcher.model.LauncherPreferences
import com.velin.launcher.model.PaperFont
import com.velin.launcher.model.PaperTone
import com.velin.launcher.ui.theme.PaperSurface
import com.velin.launcher.ui.theme.PaperTheme
import com.velin.launcher.util.SystemActions

/**
 * 書籍の「奥付（COLOPHON）」をモチーフにした装丁・ランチャー設定画面。
 * ホーム画面の長押し、または索引ドロワー右上の「設定」から開く。
 */
@Composable
fun SettingsSheet(
    preferences: LauncherPreferences,
    onClose: () -> Unit,
    onSelectPaperTone: (PaperTone) -> Unit,
    onSelectPaperFont: (PaperFont) -> Unit,
    onSelectHomeAlignment: (HomeAlignment) -> Unit,
    onToggle24HourClock: (Boolean) -> Unit,
    onToggleBattery: (Boolean) -> Unit,
    onToggleStatusBar: (Boolean) -> Unit,
    onToggleAutoLaunchSingle: (Boolean) -> Unit,
    onToggleAutoKeyboard: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = PaperTheme.colors
    val typography = PaperTheme.typography
    var isDefaultHome by remember { mutableStateOf(SystemActions.isDefaultLauncher(context)) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isDefaultHome = SystemActions.isDefaultLauncher(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    PaperSurface {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 20.dp)
        ) {
            // ヘッダー
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "COLOPHON",
                        style = typography.sectionCap,
                        color = colors.bookmarkAccent
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "装丁と設定",
                        style = typography.drawerTitle,
                        color = colors.inkPrimary
                    )
                }

                Text(
                    text = "閉じる",
                    style = typography.body,
                    color = colors.inkSecondary,
                    modifier = Modifier
                        .clickable(onClick = onClose)
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(thickness = 0.75.dp, color = colors.ruleLine)
            Spacer(modifier = Modifier.height(20.dp))

            // デフォルトのホームアプリ設定案内
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = colors.paperElevated,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isDefaultHome) colors.ruleLine else colors.bookmarkAccent.copy(alpha = 0.65f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { SystemActions.openDefaultHomeSettings(context) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isDefaultHome) {
                                "標準のホームアプリに設定済み"
                            } else {
                                "標準のホームアプリに設定する"
                            },
                            style = typography.body,
                            color = if (isDefaultHome) colors.inkPrimary else colors.bookmarkAccent
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isDefaultHome) {
                                "タップしてシステムのホーム設定を開く"
                            } else {
                                "ホームボタンでいつでもこの紙面に戻れます"
                            },
                            style = typography.caption,
                            color = colors.inkSecondary
                        )
                    }
                    Text(
                        text = "→",
                        style = typography.body,
                        color = if (isDefaultHome) colors.inkMuted else colors.bookmarkAccent
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // 1. 紙質（テーマ）
            SectionLabel("用紙の色合い")
            Spacer(modifier = Modifier.height(10.dp))
            PaperTone.entries.forEach { tone ->
                val selected = preferences.paperTone == tone
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectPaperTone(tone) }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PaperSwatchDot(tone = tone, selected = selected)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tone.titleJa,
                            style = typography.body,
                            color = if (selected) colors.inkPrimary else colors.inkSecondary
                        )
                        Text(
                            text = tone.subtitleJa,
                            style = typography.caption,
                            color = colors.inkMuted
                        )
                    }
                    if (selected) {
                        Text(
                            text = "栞",
                            style = typography.caption,
                            color = colors.bookmarkAccent
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))
            HorizontalDivider(thickness = 0.75.dp, color = colors.ruleLine)
            Spacer(modifier = Modifier.height(22.dp))

            // 2. 書体（フォント）
            SectionLabel("活字の書体")
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PaperFont.entries.forEach { font ->
                    val selected = preferences.paperFont == font
                    ChoicePill(
                        label = font.titleJa,
                        selected = selected,
                        onClick = { onSelectPaperFont(font) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // 3. ホーム画面の組版位置
            SectionLabel("ホームの文字揃え")
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HomeAlignment.entries.forEach { alignment ->
                    val selected = preferences.homeAlignment == alignment
                    ChoicePill(
                        label = alignment.titleJa,
                        selected = selected,
                        onClick = { onSelectHomeAlignment(alignment) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(26.dp))
            HorizontalDivider(thickness = 0.75.dp, color = colors.ruleLine)
            Spacer(modifier = Modifier.height(22.dp))

            // 4. 表示と操作の細部
            SectionLabel("紙面と操作")
            Spacer(modifier = Modifier.height(8.dp))

            EditorialToggleRow(
                title = "24時間表記の時計",
                subtitle = "オフにすると12時間表記で時刻を表示します",
                checked = preferences.use24HourClock,
                onCheckedChange = onToggle24HourClock
            )
            EditorialToggleRow(
                title = "日付の横にバッテリー残量を表示",
                subtitle = "主張を抑えた活字で残量を添えます",
                checked = preferences.showBatteryInHeader,
                onCheckedChange = onToggleBattery
            )
            EditorialToggleRow(
                title = "システムのステータスバーを表示",
                subtitle = "オフにすると紙面だけの没入表示になります",
                checked = preferences.showStatusBar,
                onCheckedChange = onToggleStatusBar
            )
            EditorialToggleRow(
                title = "検索が1件に絞られたら自動で開く",
                subtitle = "索引で文字入力中、候補が1つになった瞬間に起動します",
                checked = preferences.autoLaunchSingleMatch,
                onCheckedChange = onToggleAutoLaunchSingle
            )
            EditorialToggleRow(
                title = "索引を開いたとき自動でキーボードを表示",
                subtitle = "上スワイプ直後にすぐ文字検索を始められます",
                checked = preferences.autoKeyboardInDrawer,
                onCheckedChange = onToggleAutoKeyboard
            )

            Spacer(modifier = Modifier.height(28.dp))
            HorizontalDivider(thickness = 0.75.dp, color = colors.ruleLine)
            Spacer(modifier = Modifier.height(18.dp))

            // 奥付（操作ガイドの控えめな記載）
            Text(
                text = "操作の栞 — 上スワイプで全アプリ索引 / 下スワイプで通知パネル / アプリ長押しで並び替えと改名 / 紙面長押しでこの装丁設定を開きます。",
                style = typography.caption,
                color = colors.inkMuted
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Velin · Edition 1.0",
                style = typography.sectionCap,
                color = colors.inkMuted
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SectionLabel(title: String) {
    Text(
        text = title,
        style = PaperTheme.typography.caption,
        color = PaperTheme.colors.inkSecondary
    )
}

@Composable
private fun PaperSwatchDot(tone: PaperTone, selected: Boolean) {
    val colors = PaperTheme.colors
    val fill = when (tone) {
        PaperTone.WARM_CREAM -> Color(0xFFF5EFE4)
        PaperTone.CRISP_IVORY -> Color(0xFFFAF8F3)
        PaperTone.NIGHT_INK -> Color(0xFF1A1816)
        PaperTone.AUTO_DAY_NIGHT -> Color(0xFFD8CEBE)
    }
    Box(
        modifier = Modifier
            .size(22.dp)
            .background(fill, CircleShape)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) colors.bookmarkAccent else colors.inkMuted.copy(alpha = 0.5f),
                shape = CircleShape
            )
    )
}

@Composable
private fun ChoicePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PaperTheme.colors
    val typography = PaperTheme.typography
    Surface(
        shape = RoundedCornerShape(3.dp),
        color = if (selected) colors.paperElevated else Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) colors.bookmarkAccent else colors.ruleLine
        ),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                style = typography.caption,
                color = if (selected) colors.inkPrimary else colors.inkSecondary
            )
        }
    }
}

@Composable
private fun EditorialToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = PaperTheme.colors
    val typography = PaperTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
            Text(
                text = title,
                style = typography.body,
                color = colors.inkPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = typography.caption,
                color = colors.inkMuted
            )
        }
        Text(
            text = if (checked) "入" else "切",
            style = typography.body,
            color = if (checked) colors.bookmarkAccent else colors.inkMuted
        )
    }
}
