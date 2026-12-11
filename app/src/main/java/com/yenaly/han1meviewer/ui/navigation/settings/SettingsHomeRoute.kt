package com.yenaly.han1meviewer.ui.navigation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.layout.WindowWidthExpandedLowerBound
import com.yenaly.han1meviewer.ui.component.layout.rememberIsWidthAtLeast
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyColumn
import com.yenaly.han1meviewer.ui.settings.screen.SettingsCategoryItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 设置首页。
 *
 * 手机展示一级分类列表；双栏模式下左栏已经展示分类，右侧只展示提示。
 */
@Composable
fun SettingsHomeRouteScreen(
    onOpenCategory: (SettingsCategory) -> Unit,
) {
    val useTwoPane = rememberIsWidthAtLeast(WindowWidthExpandedLowerBound)

    if (useTwoPane) {
        SettingsEmptyDetailPane()
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = rememberSettingsListContentPadding(
                extraHorizontal = 12.dp,
                extraTop = 12.dp,
                extraBottom = 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(
                items = SettingsCategory.entries,
                key = { it.key },
            ) { category ->
                SettingsCategoryItem(
                    category = category,
                    onClick = { onOpenCategory(category) },
                    showDescription = true,
                    showChevron = true,
                )
            }
        }
    }
}

@Composable
private fun SettingsEmptyDetailPane() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp),
            )
            Text(
                text = stringResource(R.string.settings_select_category_hint),
                style = MiuixTheme.textStyles.headline2,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.settings_pane_subtitle),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onBackgroundVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
