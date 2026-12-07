package com.yenaly.han1meviewer.ui.main

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.layout.WindowWidthExpandedLowerBound
import com.yenaly.han1meviewer.ui.component.layout.WindowWidthMediumLowerBound
import com.yenaly.han1meviewer.ui.component.layout.rememberWindowWidthDp
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.coui.component.CouiBarItem
import com.yenaly.han1meviewer.ui.coui.component.CouiFloatingBar
import com.yenaly.han1meviewer.ui.navigation.MainTopLevelDestination
import com.yenaly.han1meviewer.ui.skin.LocalUiSkin
import com.yenaly.han1meviewer.ui.skin.UiSkin
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.FloatingNavigationBar
import top.yukonga.miuix.kmp.basic.FloatingNavigationBarItem
import top.yukonga.miuix.kmp.basic.NavigationRail
import top.yukonga.miuix.kmp.basic.NavigationRailItem
import top.yukonga.miuix.kmp.basic.NavigationRailValue
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.rememberNavigationRailState
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 底栏滚动隐藏的判定阈值，小于一帧滚动距离时保持原状。 */
private val BottomBarHideThreshold = 4.dp

/**
 * 主界面外壳：手机使用可自动隐藏的底部导航，平板/折叠屏使用导航轨。
 *
 * 窄宽度（< 600dp）下按 [LocalUiSkin] 切换底栏：HyperOS 使用 Miuix [FloatingNavigationBar]，
 * ColorOS 使用包装层 [CouiFloatingBar]。中等宽度起换成侧边 Miuix [NavigationRail]，
 * 展开宽度（≥ 840dp）下导航轨自动展开标签。
 *
 * 外层 [Scaffold] 显式置 `contentWindowInsets = WindowInsets(0)`，状态栏等系统栏内边距
 * 交给内层页面顶栏各自处理，防止与主壳产生双重留白；底栏隐藏时同步裁剪占位高度，
 * 避免底部残留空白死区。
 *
 * 详情页通过 [showNavigationSuite] 控制导航组件显示或隐藏。
 */
@Composable
fun MainActivityScaffold(
    selectedDestination: MainTopLevelDestination?,
    showNavigationSuite: Boolean,
    onDestinationSelected: (MainTopLevelDestination) -> Boolean,
    content: @Composable () -> Unit,
) {
    val windowWidthDp = rememberWindowWidthDp()
    val isExpandedWidth = windowWidthDp >= WindowWidthExpandedLowerBound
    val isMediumWidth = windowWidthDp >= WindowWidthMediumLowerBound
    val isBottomNavigation = !isMediumWidth

    var bottomBarVisible by rememberSaveable { mutableStateOf(true) }

    LaunchedEffect(showNavigationSuite, selectedDestination) {
        if (showNavigationSuite) {
            bottomBarVisible = true
        }
    }
    LaunchedEffect(isBottomNavigation) {
        bottomBarVisible = true
    }

    val railState = rememberNavigationRailState(
        initialValue = if (isExpandedWidth) {
            NavigationRailValue.Expanded
        } else {
            NavigationRailValue.Collapsed
        }
    )
    LaunchedEffect(isExpandedWidth) {
        if (isExpandedWidth) railState.expand() else railState.collapse()
    }

    val density = LocalDensity.current
    val hideThreshold = with(density) { BottomBarHideThreshold.toPx() }
    val currentShowNavigationSuite by rememberUpdatedState(showNavigationSuite)
    val currentBottomNavigation by rememberUpdatedState(isBottomNavigation)
    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput ||
                    !currentBottomNavigation ||
                    !currentShowNavigationSuite
                ) {
                    return Offset.Zero
                }
                when {
                    available.y < -hideThreshold -> bottomBarVisible = false
                    available.y > hideThreshold -> bottomBarVisible = true
                }
                return Offset.Zero
            }
        }
    }

    // 1f = 完全隐藏。通过同步压缩测量高度与裁剪边界，避免仅做 offset 移出后留下底部死区。
    val slideFraction by animateFloatAsState(
        targetValue = if (isBottomNavigation && !bottomBarVisible) 1f else 0f,
        label = "bottomBarSlide",
    )
    val isColorOs = LocalUiSkin.current == UiSkin.COLOROS

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MiuixTheme.colorScheme.background,
        // 内层页面顶栏与脚手架各自处理系统栏 Insets，主壳清零以避免双重留白。
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (isBottomNavigation && showNavigationSuite) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clipToBounds()
                        .layout { measurable, constraints ->
                            val placeable = measurable.measure(constraints)
                            val visibleHeight = ((1f - slideFraction) * placeable.height)
                                .roundToInt()
                                .coerceIn(0, placeable.height)
                            if (visibleHeight == 0) {
                                layout(0, 0) {}
                            } else {
                                layout(placeable.width, visibleHeight) {
                                    placeable.placeRelative(0, 0)
                                }
                            }
                        },
                ) {
                    if (isColorOs) {
                        val couiItems = MainTopLevelDestination.entries.map { destination ->
                            CouiBarItem(
                                key = destination,
                                label = stringResource(destination.titleRes),
                                icon = destination.icon,
                            )
                        }
                        CouiFloatingBar(
                            items = couiItems,
                            selectedKey = selectedDestination,
                            onSelect = { key ->
                                (key as? MainTopLevelDestination)?.let(onDestinationSelected)
                            },
                            modifier = Modifier.navigationBarsPadding(),
                        )
                    } else {
                        FloatingNavigationBar {
                            MainTopLevelDestination.entries.forEach { destination ->
                                FloatingNavigationBarItem(
                                    selected = selectedDestination == destination,
                                    onClick = { onDestinationSelected(destination) },
                                    icon = destination.icon,
                                    label = stringResource(destination.titleRes),
                                )
                            }
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        ) {
            if (!isBottomNavigation && showNavigationSuite) {
                NavigationRail(
                    state = railState,
                    modifier = Modifier.fillMaxHeight(),
                    // 外层 Scaffold 已清零 contentWindowInsets，侧轨保留默认系统栏与挖孔避让。
                    defaultWindowInsetsPadding = true,
                    expandContentDescription = stringResource(R.string.expand_navigation),
                    collapseContentDescription = stringResource(R.string.collapse_navigation),
                ) {
                    MainTopLevelDestination.entries.forEach { destination ->
                        NavigationRailItem(
                            selected = selectedDestination == destination,
                            onClick = { onDestinationSelected(destination) },
                            icon = destination.icon,
                            label = stringResource(destination.titleRes),
                        )
                    }
                }
            }
            ScaffoldContent(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .then(
                        if (isBottomNavigation) {
                            Modifier.nestedScroll(nestedScrollConnection)
                        } else {
                            Modifier
                        }
                    ),
                content = content,
            )
        }
    }
}

@Composable
private fun ScaffoldContent(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.background),
    ) {
        content()
    }
}

@Preview(showBackground = true, widthDp = 420, heightDp = 900)
@Composable
private fun MainActivityScaffoldPhonePreview() {
    ComponentPreview {
        MainActivityScaffold(
            selectedDestination = MainTopLevelDestination.Home,
            showNavigationSuite = true,
            onDestinationSelected = { true },
        ) {
            Box(modifier = Modifier.fillMaxSize())
        }
    }
}

@Preview(showBackground = true, widthDp = 1000, heightDp = 700)
@Composable
private fun MainActivityScaffoldTabletPreview() {
    ComponentPreview {
        MainActivityScaffold(
            selectedDestination = MainTopLevelDestination.ContentLibrary,
            showNavigationSuite = true,
            onDestinationSelected = { true },
        ) {
            Box(modifier = Modifier.fillMaxSize())
        }
    }
}
