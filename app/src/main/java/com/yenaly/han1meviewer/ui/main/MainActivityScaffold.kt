package com.yenaly.han1meviewer.ui.main

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.layout.WindowWidthExpandedLowerBound
import com.yenaly.han1meviewer.ui.component.layout.WindowWidthMediumLowerBound
import com.yenaly.han1meviewer.ui.component.layout.rememberWindowWidthDp
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.navigation.MainTopLevelDestination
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
 * 双皮肤共用同一套 Miuix 壳层（[Scaffold] + [FloatingNavigationBar] + [NavigationRail]）：
 * HyperOS 与 ColorOS 的差异只体现在色板，壳层结构不再分叉。窄宽度（< 600dp）用底部导航，
 * 中等宽度起换成侧边导航轨，展开宽度（≥ 840dp）下导航轨自动展开标签。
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

    // 1f = 完全移出屏幕。乘实际测量高度，底栏整体（含底部 inset 补偿）一起滑出。
    val slideFraction by animateFloatAsState(
        targetValue = if (isBottomNavigation && !bottomBarVisible) 1f else 0f,
        label = "bottomBarSlide",
    )
    var bottomBarHeight by remember { mutableStateOf(0) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MiuixTheme.colorScheme.background,
        bottomBar = {
            if (isBottomNavigation && showNavigationSuite) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset { IntOffset(0, (slideFraction * bottomBarHeight).roundToInt()) }
                        .onSizeChanged { bottomBarHeight = it.height },
                ) {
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
        },
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (!isBottomNavigation && showNavigationSuite) {
                NavigationRail(
                    state = railState,
                    modifier = Modifier.fillMaxHeight(),
                    // 外层 Row 已应用 Scaffold 的系统栏 padding，轨道内部不再叠一层，
                    // 否则状态栏底下会多出一条背景带。
                    defaultWindowInsetsPadding = false,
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
