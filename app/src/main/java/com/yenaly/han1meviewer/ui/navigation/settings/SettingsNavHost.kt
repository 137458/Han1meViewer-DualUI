package com.yenaly.han1meviewer.ui.navigation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.component.appbar.HanimeScaffold
import com.yenaly.han1meviewer.ui.component.appbar.rememberPinnedAppBarScrollBehavior
import com.yenaly.han1meviewer.ui.component.layout.WindowWidthExpandedLowerBound
import com.yenaly.han1meviewer.ui.component.layout.rememberIsWidthAtLeast
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyColumn
import com.yenaly.han1meviewer.ui.navigation.navigateSettingsCategoryDestination
import com.yenaly.han1meviewer.ui.settings.screen.SettingsCategoryItem
import com.yenaly.han1meviewer.util.ext.findActivityOrNull
import com.yenaly.han1meviewer.util.analytics.logScreenViewEvent
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.VerticalDivider
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 双栏设置左栏的固定宽度：够放下分类标题与摘要，又不至于挤掉右侧内容。 */
private val SettingsListPaneWidth = 320.dp

@Composable
fun SettingsScaffold(
    navigator: com.yenaly.han1meviewer.ui.navigation.Navigator,
    fallbackDestination: androidx.navigation3.runtime.NavKey,
    actions: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val activity = context.findActivityOrNull<MainActivity>()
        ?: error("No MainActivity found")
    val currentScreen = navigator.state.currentKey.resolveSettingsScreenDestination()

    fun navigateBack() {
        // 返回手势/转场进行中时直接跳过：此时若 pop 失败去走 fallback 导航，
        // 会以另一种方式并发修改返回栈，重新引入与 NavDisplay 返回事件处理器的竞态。
        if (!navigator.goBack()) {
            navigator.navigate(fallbackDestination)
        }
    }

    LaunchedEffect(currentScreen) {
        activity.logScreenViewEvent(currentScreen.screenClassName)
    }

    val useTwoPane = rememberIsWidthAtLeast(WindowWidthExpandedLowerBound)

    if (useTwoPane) {
        SettingsTwoPaneScaffold(
            appNavigator = navigator,
            currentScreen = currentScreen,
            actions = actions,
            onBack = ::navigateBack,
            content = content,
        )
    } else {
        SettingsSinglePaneScaffold(
            currentScreen = currentScreen,
            actions = actions,
            onBack = ::navigateBack,
            content = content,
        )
    }
}

@Composable
private fun SettingsSinglePaneScaffold(
    currentScreen: SettingsScreenDestination,
    actions: @Composable () -> Unit,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    val scrollBehavior = rememberPinnedAppBarScrollBehavior()
    // 切换设置页会替换整个列表，但 contentOffset 不会自动归零，顶栏会一直保持染色
    LaunchedEffect(currentScreen) {
        scrollBehavior.state.contentOffset = 0f
    }

    HanimeScaffold(
        title = stringResource(currentScreen.titleRes),
        onBack = onBack,
        showTopBar = currentScreen.showToolbar,
        actions = actions,
        scrollBehavior = scrollBehavior,
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            content()
        }
    }
}

/**
 * 双栏设置：左栏固定宽度放分类列表，右栏放当前分类的内容。
 *
 * 与单栏共用同一个 [SettingsSinglePaneScaffold]（含顶栏与返回逻辑），因此两种宽度下
 * 页面的导航语义完全一致；两侧之间用一条分隔线区分。
 */
@Composable
private fun SettingsTwoPaneScaffold(
    appNavigator: com.yenaly.han1meviewer.ui.navigation.Navigator,
    currentScreen: SettingsScreenDestination,
    actions: @Composable () -> Unit,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    Row(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.width(SettingsListPaneWidth).fillMaxHeight()) {
            SettingsListPane(
                selectedCategory = currentScreen.category,
                onSelect = { category ->
                    appNavigator.navigateSettingsCategoryDestination(category)
                },
            )
        }
        VerticalDivider(modifier = Modifier.fillMaxHeight())
        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
            SettingsSinglePaneScaffold(
                currentScreen = currentScreen,
                actions = actions,
                onBack = onBack,
                content = content,
            )
        }
    }
}

@Composable
private fun SettingsListPane(
    selectedCategory: SettingsCategory?,
    onSelect: (SettingsCategory) -> Unit,
) {
    // 与单栏根页一致：无顶栏，状态栏内边距和背景由 Scaffold 提供
    HanimeScaffold(
        showTopBar = false,
        onBack = null,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Column(
                modifier = Modifier.padding(
                    start = 24.dp,
                    end = 24.dp,
                    top = 20.dp,
                    bottom = 12.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings),
                    style = MiuixTheme.textStyles.title2,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(R.string.settings_pane_subtitle),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onBackgroundVariant,
                )
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 12.dp,
                    end = 12.dp,
                    bottom = 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(
                    items = SettingsCategory.entries,
                    key = { it.key },
                ) { category ->
                    SettingsCategoryItem(
                        category = category,
                        selected = category == selectedCategory,
                        onClick = { onSelect(category) },
                    )
                }
            }
        }
    }
}
