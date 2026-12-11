package com.yenaly.han1meviewer.ui.navigation.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.component.appbar.HanimeScaffold
import com.yenaly.han1meviewer.ui.component.appbar.rememberPinnedAppBarScrollBehavior
import com.yenaly.han1meviewer.ui.theme.SpacingMedium
import com.yenaly.han1meviewer.ui.component.layout.WindowWidthExpandedLowerBound
import com.yenaly.han1meviewer.ui.component.layout.rememberIsWidthAtLeast
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyColumn
import com.yenaly.han1meviewer.ui.navigation.HomeRoute
import com.yenaly.han1meviewer.ui.navigation.navigateSettingsCategoryDestination
import com.yenaly.han1meviewer.ui.settings.screen.SettingsCategoryItem
import com.yenaly.han1meviewer.util.ext.findActivityOrNull
import com.yenaly.han1meviewer.util.analytics.logScreenViewEvent
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.VerticalDivider
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 双栏设置左栏的固定宽度：够放下分类标题与摘要，又不至于挤掉右侧内容。 */
private val SettingsListPaneWidth = 320.dp

/** 由设置单栏页面壳向下传递的顶/底栏内边距，供各设置页 LazyColumn 滚动穿透顶部模糊区。 */
val LocalSettingsContentPadding = compositionLocalOf { PaddingValues(0.dp) }

/** 合并页面壳 [LocalSettingsContentPadding] 与 Miuix 设置列表标准上下/左右边距。 */
@Composable
fun rememberSettingsListContentPadding(
    extraHorizontal: Dp = 0.dp,
    extraTop: Dp = SpacingMedium,
    extraBottom: Dp = 32.dp,
): PaddingValues {
    val shellPadding = LocalSettingsContentPadding.current
    val layoutDirection = LocalLayoutDirection.current
    return PaddingValues(
        start = shellPadding.calculateStartPadding(layoutDirection) + extraHorizontal,
        end = shellPadding.calculateEndPadding(layoutDirection) + extraHorizontal,
        top = shellPadding.calculateTopPadding() + extraTop,
        bottom = shellPadding.calculateBottomPadding() + extraBottom,
    )
}

@Composable
fun SettingsScaffold(
    navigator: com.yenaly.han1meviewer.ui.navigation.Navigator,
    entryKey: androidx.navigation3.runtime.NavKey,
    fallbackDestination: androidx.navigation3.runtime.NavKey,
    actions: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val activity = context.findActivityOrNull<MainActivity>()
    // 标题/顶栏/染色复位用本 entry 自己的 destination：转场期间新旧两个 entry 同时组合，
    // 取全局 currentKey 会让旧页立刻显示新页的标题与顶栏可见性。
    val entryScreen = entryKey.resolveSettingsScreenDestination()
    // 返回语义与双栏左栏选中态仍以真正位于栈顶的 entry 为准。
    val focusedScreen = navigator.state.currentKey.resolveSettingsScreenDestination()
    val useTwoPane = rememberIsWidthAtLeast(WindowWidthExpandedLowerBound)

    fun navigateBack() {
        // 双栏模式下 HomeSettingsRoute 只是右栏空占位页；从一级分类返回时跳过该占位页直接退出设置。
        if (useTwoPane && focusedScreen is SettingsScreenDestination.Category) {
            val stack = navigator.state.currentStack
            if (stack.size >= 2 &&
                stack[stack.lastIndex] is SettingsCategoryRoute &&
                stack[stack.lastIndex - 1] == HomeSettingsRoute
            ) {
                stack.removeAt(stack.lastIndex)
                if (!navigator.goBack()) {
                    val target = if (fallbackDestination == HomeSettingsRoute) {
                        HomeRoute
                    } else {
                        fallbackDestination
                    }
                    navigator.navigate(target)
                }
                return
            }
        }
        // 返回手势/转场进行中时直接跳过：此时若 pop 失败去走 fallback 导航，
        // 会以另一种方式并发修改返回栈，重新引入与 NavDisplay 返回事件处理器的竞态。
        if (!navigator.goBack()) {
            navigator.navigate(fallbackDestination)
        }
    }

    // 拦截平板双栏下选中一级分类后的系统返回，确保与顶栏返回按钮一样跳过空占位死页。
    BackHandler(enabled = useTwoPane && focusedScreen is SettingsScreenDestination.Category) {
        navigateBack()
    }

    LaunchedEffect(entryScreen, activity) {
        activity?.logScreenViewEvent(entryScreen.screenClassName)
    }

    // 单一稳定 Row 容器：窄屏时隐藏左栏与分隔线，右栏保持同组合位置，跨 840dp 不断裂状态。
    Row(modifier = Modifier.fillMaxSize()) {
        if (useTwoPane) {
            Box(modifier = Modifier.width(SettingsListPaneWidth).fillMaxHeight()) {
                SettingsListPane(
                    selectedCategory = focusedScreen.category,
                    onSelect = { category ->
                        navigator.navigateSettingsCategoryDestination(category)
                    },
                )
            }
            VerticalDivider(modifier = Modifier.fillMaxHeight())
        }
        key("settings_detail_pane") {
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                SettingsSinglePaneScaffold(
                    currentScreen = entryScreen,
                    actions = actions,
                    onBack = ::navigateBack,
                    content = content,
                )
            }
        }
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
        CompositionLocalProvider(LocalSettingsContentPadding provides innerPadding) {
            Box(modifier = Modifier.fillMaxSize()) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsListPane(
    selectedCategory: SettingsCategory?,
    onSelect: (SettingsCategory) -> Unit,
) {
    // 与单栏根页一致：顶栏槽为空，innerPadding.top 就是状态栏高度；背景由 Scaffold 的
    // containerColor 铺满整幅窗口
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
