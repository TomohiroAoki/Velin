package com.velin.launcher.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.velin.launcher.data.JapaneseSearchNormalizer
import com.velin.launcher.model.AppEntry
import com.velin.launcher.model.LauncherPreferences
import com.velin.launcher.ui.theme.PaperSurface
import com.velin.launcher.ui.theme.PaperTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private sealed interface DrawerRowItem {
    val key: String

    data class SectionHeader(val heading: String) : DrawerRowItem {
        override val key: String = "header_$heading"
    }

    data class AppRow(val app: AppEntry) : DrawerRowItem {
        override val key: String = "app_${app.componentKey}"
    }
}

/**
 * 書籍の巻末「索引（INDEX）」をモチーフにした全アプリ検索ドロワー。
 * ひらがな・カタカナ・英数字のインクリメンタル検索と、五十音・アルファベット索引ジャンプに対応する。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerScreen(
    allApps: List<AppEntry>,
    favoriteKeys: Set<String>,
    preferences: LauncherPreferences,
    onClose: () -> Unit,
    onOpenSettings: () -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onAppLongClick: (AppEntry) -> Unit,
    onQuickToggleFavorite: (AppEntry) -> Unit
) {
    val colors = PaperTheme.colors
    val typography = PaperTheme.typography
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    var query by remember { mutableStateOf("") }

    LaunchedEffect(preferences.autoKeyboardInDrawer) {
        if (preferences.autoKeyboardInDrawer) {
            delay(90)
            runCatching {
                focusRequester.requestFocus()
                keyboardController?.show()
            }
        }
    }

    val filteredApps = remember(allApps, query) {
        if (query.isBlank()) {
            allApps
        } else {
            allApps.filter { app ->
                JapaneseSearchNormalizer.matches(app.normalizedSearchText, query)
            }
        }
    }

    // セクション見出し付きのフラット行リストとジャンプ先インデックスを構築
    val (rows, headingIndexMap) = remember(filteredApps, query) {
        if (query.isNotBlank()) {
            val simpleRows = filteredApps.map { DrawerRowItem.AppRow(it) }
            simpleRows to emptyMap<String, Int>()
        } else {
            val builtRows = mutableListOf<DrawerRowItem>()
            val jumpMap = linkedMapOf<String, Int>()
            var lastHeading: String? = null
            for (app in filteredApps) {
                val heading = JapaneseSearchNormalizer.extractIndexHeading(app.displayLabel)
                if (heading != lastHeading) {
                    jumpMap[heading] = builtRows.size
                    builtRows.add(DrawerRowItem.SectionHeader(heading))
                    lastHeading = heading
                }
                builtRows.add(DrawerRowItem.AppRow(app))
            }
            builtRows to jumpMap
        }
    }

    PaperSurface {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars)
                .imePadding()
                .padding(top = 18.dp)
        ) {
            // 上部バー（INDEX 見出し + 設定 / 戻る）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "INDEX  ·  全 ${allApps.size} 項目",
                    style = typography.sectionCap,
                    color = colors.inkMuted
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "設定",
                        style = typography.caption,
                        color = colors.inkSecondary,
                        modifier = Modifier
                            .clickable(onClick = onOpenSettings)
                            .padding(vertical = 6.dp)
                    )
                    Text(
                        text = "閉じる",
                        style = typography.caption,
                        color = colors.inkSecondary,
                        modifier = Modifier
                            .clickable {
                                keyboardController?.hide()
                                onClose()
                            }
                            .padding(vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 検索入力欄（アンダーラインのみの活字フィールド）
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text(
                                text = "索引を検索（かな・英数）…",
                                style = typography.drawerItem,
                                color = colors.inkMuted
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { nextValue ->
                                val isTypingForward = nextValue.length > query.length
                                query = nextValue

                                if (isTypingForward &&
                                    preferences.autoLaunchSingleMatch &&
                                    nextValue.isNotBlank()
                                ) {
                                    val matches = allApps.filter { app ->
                                        JapaneseSearchNormalizer.matches(
                                            app.normalizedSearchText,
                                            nextValue
                                        )
                                    }
                                    if (matches.size == 1) {
                                        keyboardController?.hide()
                                        onLaunchApp(matches.first())
                                    }
                                }
                            },
                            singleLine = true,
                            textStyle = typography.drawerItem.copy(color = colors.inkPrimary),
                            cursorBrush = SolidColor(colors.bookmarkAccent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(
                                onGo = {
                                    val first = filteredApps.firstOrNull()
                                    if (first != null) {
                                        keyboardController?.hide()
                                        onLaunchApp(first)
                                    }
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                        )
                    }

                    if (query.isNotEmpty()) {
                        Text(
                            text = "消去",
                            style = typography.caption,
                            color = colors.inkSecondary,
                            modifier = Modifier
                                .clickable { query = "" }
                                .padding(start = 12.dp, top = 4.dp, bottom = 4.dp)
                        )
                    }
                }

                HorizontalDivider(
                    thickness = 0.85.dp,
                    color = if (query.isNotEmpty()) {
                        colors.bookmarkAccent.copy(alpha = 0.7f)
                    } else {
                        colors.ruleLine
                    }
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // メインリスト + 右端のツメ見出し（クイックジャンプ）
            Box(modifier = Modifier.fillMaxSize()) {
                if (filteredApps.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "該当する項目が見つかりません",
                            style = typography.body,
                            color = colors.inkMuted
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(
                            start = 28.dp,
                            end = if (headingIndexMap.size > 2) 44.dp else 28.dp,
                            top = 8.dp,
                            bottom = 36.dp
                        ),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(
                            items = rows,
                            key = { it.key }
                        ) { row ->
                            when (row) {
                                is DrawerRowItem.SectionHeader -> {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 18.dp, bottom = 4.dp)
                                    ) {
                                        Text(
                                            text = if (row.heading == "漢") "漢字" else row.heading,
                                            style = typography.sectionCap,
                                            color = colors.bookmarkAccent
                                        )
                                    }
                                }
                                is DrawerRowItem.AppRow -> {
                                    val app = row.app
                                    val isFav = app.componentKey in favoriteKeys
                                    DrawerAppTextRow(
                                        app = app,
                                        isFavorite = isFav,
                                        onClick = {
                                            keyboardController?.hide()
                                            onLaunchApp(app)
                                        },
                                        onLongClick = {
                                            keyboardController?.hide()
                                            onAppLongClick(app)
                                        },
                                        onToggleFavorite = { onQuickToggleFavorite(app) }
                                    )
                                }
                            }
                        }
                    }
                }

                // 書籍のツメ見出し（サムインデックス）風クイックジャンプバー
                if (headingIndexMap.size > 2) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .width(32.dp)
                            .padding(vertical = 12.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        headingIndexMap.forEach { (heading, targetIdx) ->
                            Text(
                                text = heading,
                                style = typography.sectionCap,
                                color = colors.inkMuted,
                                modifier = Modifier
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        keyboardController?.hide()
                                        coroutineScope.launch {
                                            listState.scrollToItem(targetIdx)
                                        }
                                    }
                                    .padding(vertical = 2.5.dp, horizontal = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerAppTextRow(
    app: AppEntry,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val colors = PaperTheme.colors
    val typography = PaperTheme.typography
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(vertical = 11.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = app.displayLabel,
            style = typography.drawerItem,
            color = if (isPressed) colors.bookmarkAccent else colors.inkPrimary,
            maxLines = 1,
            modifier = Modifier.weight(1f)
        )

        // 右端の控えめな栞トグル（お気に入りは臙脂色の「栞」、未登録は極淡の「·」）
        Text(
            text = if (isFavorite) "栞" else "·",
            style = typography.caption,
            color = if (isFavorite) colors.bookmarkAccent else colors.inkMuted.copy(alpha = 0.45f),
            modifier = Modifier
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onToggleFavorite
                )
                .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
        )
    }
}
