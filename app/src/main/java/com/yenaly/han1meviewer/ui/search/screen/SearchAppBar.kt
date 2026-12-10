package com.yenaly.han1meviewer.ui.search.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.button.HanimeIconButton
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.component.text.rememberSyncedTextFieldState
import com.yenaly.han1meviewer.ui.skin.currentSkinShapes
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

// ─────────────────────────────────────────────
// 搜索 App Bar
// ─────────────────────────────────────────────

@Composable
fun SearchAppBar(
    query: String, onQueryChange: (String) -> Unit, onSearch: () -> Unit,
    onBack: () -> Unit, onOpenAdvancedSearch: () -> Unit,
    onFocusChanged: (Boolean) -> Unit, focusRequester: FocusRequester,
    modifier: Modifier = Modifier,
    showWatchedFilter: Boolean = false,
    hideWatched: Boolean = false,
    onToggleHideWatched: () -> Unit = {},
) {
    val kb = LocalSoftwareKeyboardController.current
    Surface(
        color = MiuixTheme.colorScheme.surface,
        shadowElevation = 2.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                // 搜索页不走 HanimeScaffold，顶栏自己画到状态栏下：外层 Surface 铺满状态栏区，
                // 内容在这里让出状态栏高度。
                .statusBarsPadding()
                .padding(horizontal = 4.dp, vertical = 4.dp)
        ) {
            HanimeIconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = MiuixTheme.colorScheme.onSurface,
                )
            }
            // 搜索框：M3 BasicTextField + 手写 placeholder → Miuix TextField（内建 label 占位）
            val queryState = rememberSyncedTextFieldState(query, onQueryChange)
            TextField(
                state = queryState,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester)
                    .onFocusChanged { onFocusChanged(it.isFocused) },
                insideMargin = DpSize(16.dp, 8.dp),
                cornerRadius = 28.dp,
                label = stringResource(R.string.search_video_hint),
                useLabelAsPlaceholder = true,
                textStyle = MiuixTheme.textStyles.body1.copy(color = MiuixTheme.colorScheme.onSurface),
                lineLimits = TextFieldLineLimits.SingleLine,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                onKeyboardAction = KeyboardActionHandler { kb?.hide(); onSearch() },
                cursorBrush = SolidColor(MiuixTheme.colorScheme.primary),
            )
            if (query.isNotEmpty()) HanimeIconButton(onClick = { onQueryChange("") }) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.clear_checkin),
                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
            // 右侧按钮：隐藏/显示已观看的搜索结果
            if (showWatchedFilter) {
                HanimeIconButton(onClick = onToggleHideWatched) {
                    Icon(
                        imageVector = if (hideWatched) Icons.Filled.VisibilityOff else Icons.Outlined.VisibilityOff,
                        contentDescription = stringResource(
                            if (hideWatched) R.string.show_watched else R.string.hide_watched
                        ),
                        tint = if (hideWatched) MiuixTheme.colorScheme.primary
                        else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
            Text(
                text = stringResource(R.string.advanced),
                style = MiuixTheme.textStyles.button,
                color = MiuixTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(currentSkinShapes().cardCorner))
                    .clickable { onOpenAdvancedSearch() }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}

@Preview(showBackground = true, name = "搜索页顶栏")
@Composable
private fun SearchAppBarPreview() {
    ComponentPreview { SearchAppBar("", {}, {}, {}, {}, {}, remember { FocusRequester() }) }
}
