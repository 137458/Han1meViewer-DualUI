package com.yenaly.han1meviewer.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.BuildConfig
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.layout.WindowWidthExpandedLowerBound
import com.yenaly.han1meviewer.ui.component.layout.WindowWidthMediumLowerBound
import com.yenaly.han1meviewer.ui.component.layout.rememberWindowWidthDp
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.coui.component.CouiBarItem
import com.yenaly.han1meviewer.ui.coui.component.CouiBodyBackdropHandle
import com.yenaly.han1meviewer.ui.coui.component.CouiFloatingBar
import com.yenaly.han1meviewer.ui.coui.component.CouiNavigationRail
import com.yenaly.han1meviewer.ui.coui.component.CouiRenderDiagnosticsInDebug
import com.yenaly.han1meviewer.ui.coui.component.couiBodyBackdrop
import com.yenaly.han1meviewer.ui.coui.component.couiRenderProbe
import com.yenaly.han1meviewer.ui.coui.component.rememberCouiBodyBackdrop
import com.yenaly.han1meviewer.ui.navigation.MainTopLevelDestination
import com.yenaly.han1meviewer.ui.skin.LocalUiSkin
import com.yenaly.han1meviewer.ui.skin.UiSkin
import top.yukonga.miuix.kmp.basic.NavigationRail
import top.yukonga.miuix.kmp.basic.NavigationRailItem
import top.yukonga.miuix.kmp.basic.NavigationRailValue
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.rememberNavigationRailState
import com.yenaly.han1meviewer.ui.component.appbar.isLiveBlurShaderSupported
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 底栏滚动隐藏的判定阈值，小于一帧滚动距离时保持原状。 */
private val BottomBarHideThreshold = 4.dp

/**
 * 底栏浮层高出系统导航栏的占位高度（单位 dp，不含导航栏留白）。
 *
 * 页面把该值折进滚动节点的 `contentPadding` 底部，内容才能滚到浮层之下而末尾条目
 * 不被浮层永久遮挡；导航栏留白由页面壳（`HanimeScaffold` / `CouiScaffold`）的
 * `contentWindowInsets` 负责，两者相加才是正文到底的完整距离。
 * 底栏未显示（详情页、导航轨布局）时为 0。
 */
val LocalNavigationSuiteBottomInset = compositionLocalOf<Dp> { 0.dp }

/**
 * 主界面外壳：手机使用可自动隐藏的底部导航，平板/折叠屏使用导航轨。
 *
 * 窗口层已 `enableEdgeToEdge()`，本外壳只规定版式分工，不替页面避让系统栏：
 * - [Scaffold] 的 `contentWindowInsets` 取零，正文按整幅窗口绘制到状态栏与导航栏下，
 *   不再施加 `innerPadding`，也不消费窗口 inset；
 * - 顶栏背景与正文底色的系统栏避让由页面壳（`HanimeScaffold` / `CouiScaffold`）负责，
 *   `PaddingValues.top` 已含状态栏与顶栏高度；
 * - 底栏浮层叠在正文之上，自身高度经 [LocalNavigationSuiteBottomInset] 暴露给页面；
 *   ColorOS 底栏的玻璃材质只采样正文节点（[rememberCouiBodyBackdrop] + [couiBodyBackdrop]），
 *   底栏自身不再铺一层不透明采样背景。
 *
 * 窄宽度（< 600dp）下按 [LocalUiSkin] 切换底栏：HyperOS 使用 Miuix [FloatingNavigationBar]，
 * ColorOS 使用包装层 [CouiFloatingBar]。中等宽度起换成侧轨，同样按皮肤分派：HyperOS 用
 * Miuix [NavigationRail]，ColorOS 用 [CouiNavigationRail]；展开宽度（≥ 840dp）下侧轨显示标签。
 *
 * 详情页通过 [showNavigationSuite] 控制导航组件显示或隐藏。
 *
 * @param onBottomBarOccupiedHeightChange 底栏当前占位高度（不含导航栏留白）变化时的回调。
 * 该值随底栏滚动收起归零、重新显现回满，供 [Scaffold] 之外的浮层（如 ActionPromptHost）
 * 贴着胶囊上沿摆放；正文底部留白仍用 [LocalNavigationSuiteBottomInset]（取最大实测高度，
 * 不随显隐逐帧重排）。
 */
@Composable
fun MainActivityScaffold(
    selectedDestination: MainTopLevelDestination?,
    showNavigationSuite: Boolean,
    onDestinationSelected: (MainTopLevelDestination) -> Boolean,
    onBottomBarOccupiedHeightChange: (Dp) -> Unit = {},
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
    // hideThreshold 是随 LocalDensity 变化的像素值：字体缩放/显示大小改动后必须重建连接，
    // 否则底栏仍按旧 density 的 4dp 阈值判定显隐。
    val nestedScrollConnection = remember(hideThreshold) {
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

    val isColorOs = LocalUiSkin.current == UiSkin.COLOROS

    // 底栏实测高度（px）。显隐动画不改测量高度，这里只记最大值：正文底部留白不随动画逐帧变化，
    // 依赖它的 contentPadding 也就不会带着正文整体重排。
    var bottomBarHeightPx by remember { mutableIntStateOf(0) }
    val navigationBarBottomDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val navigationSuiteBottomInset = if (isBottomNavigation && showNavigationSuite) {
        with(density) {
            (bottomBarHeightPx.toDp() - navigationBarBottomDp).coerceAtLeast(0.dp)
        }
    } else {
        0.dp
    }

    // 浮层用的是「当前」占位高度而不是最大实测值：底栏滚动收起后归零，
    // 提示条才能落到导航栏之上，而不是停在底栏曾经的高度悬空。
    val bottomBarOccupiedHeight = if (bottomBarVisible) navigationSuiteBottomInset else 0.dp
    LaunchedEffect(bottomBarOccupiedHeight) {
        onBottomBarOccupiedHeightChange(bottomBarOccupiedHeight)
    }

    // ColorOS 底栏的玻璃材质只采样正文：正文节点是唯一采样源，底栏自身是消费者。
    // 底栏不在场（详情页、导航轨布局）或走的是 API 34 以下的实心降级条时不建源，
    // 避免整幅正文白记一帧离屏图层。
    val bodyBackdrop = rememberCouiBodyBackdrop(
        enabled = isColorOs && isBottomNavigation && showNavigationSuite,
        diagnosticName = "main.body",
    )
    // HyperOS 液态玻璃底栏采样源：仅在 API 33+（RuntimeShader 可用）且底栏在场时建立。
    val miuixBackdrop = if (!isColorOs && isBottomNavigation && showNavigationSuite && isLiveBlurShaderSupported()) {
        rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface)
    } else {
        null
    }

    // 底栏逐帧重排的排查入口（T-F-20 ③）：只在 debug 打开，release 连探针节点都不挂。
    CouiRenderDiagnosticsInDebug(enabled = BuildConfig.DEBUG)

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        // 状态栏区由外壳底色填充；取 surface 与顶栏背景同色，消除浅色「白状态栏 + 灰顶栏」、
        // 深色「#242424 状态栏 + 纯黑顶栏」的异色带。
        containerColor = MiuixTheme.colorScheme.surface,
        // 正文全幅绘制：系统栏留白交给页面壳与底栏自己负责，这里既不加 innerPadding 也不消费 inset。
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (isBottomNavigation && showNavigationSuite) {
                // 底栏是叠在正文之上的浮层：槽位高度始终等于底栏真实高度，显隐只做位移或交给
                // 库内动画，正文与正文底部留白都不会随显隐重排。
                val measureBottomBar = Modifier
                    .fillMaxWidth()
                    // 显隐动画区间的重排诊断探针（debug only）。
                    .couiRenderProbe(name = "bottom-bar", enabled = BuildConfig.DEBUG)
                    .onSizeChanged { size ->
                        if (size.height > bottomBarHeightPx) bottomBarHeightPx = size.height
                    }
                if (isColorOs) {
                    CouiFloatingBar(
                        items = MainTopLevelDestination.entries.map { destination ->
                            CouiBarItem(
                                key = destination,
                                label = stringResource(destination.titleRes),
                                icon = destination.icon,
                            )
                        },
                        selectedKey = selectedDestination,
                        onSelect = { key ->
                            (key as? MainTopLevelDestination)?.let(onDestinationSelected)
                        },
                        modifier = measureBottomBar,
                        visible = bottomBarVisible,
                        backdrop = bodyBackdrop,
                    )
                } else {
                    val destinations = MainTopLevelDestination.entries
                    val glassItems = destinations.map { destination ->
                        GlassNavigationItem(
                            icon = destination.icon,
                            label = stringResource(destination.titleRes),
                        )
                    }
                    val selectedIndex = destinations.indexOf(selectedDestination)
                    GlassNavigationBar(
                        items = glassItems,
                        selectedIndex = selectedIndex.coerceAtLeast(0),
                        onSelect = { index -> onDestinationSelected(destinations[index]) },
                        backdrop = miuixBackdrop,
                        visible = bottomBarVisible && selectedIndex in destinations.indices,
                        defaultWindowInsetsPadding = true,
                        modifier = measureBottomBar.padding(horizontal = 24.dp),
                    )
                }
            }
        },
    ) { _ ->
        // 忽略 innerPadding：正文按整幅窗口布置，系统栏避让由页面壳自己负责。
        CompositionLocalProvider(LocalNavigationSuiteBottomInset provides navigationSuiteBottomInset) {
            Row(modifier = Modifier.fillMaxSize()) {
                if (!isBottomNavigation && showNavigationSuite) {
                    // 侧轨同样按皮肤分派：ColorOS 走 COUI 薄侧轨，其余走 Miuix 导航轨。
                    // 两套侧轨共用同一份目的地图标、选中判定与点击回调，登录守卫
                    // 仍由 onDestinationSelected 在调用方执行。
                    if (isColorOs) {
                        CouiNavigationRail(
                            items = MainTopLevelDestination.entries.map { destination ->
                                CouiBarItem(
                                    key = destination,
                                    label = stringResource(destination.titleRes),
                                    icon = destination.icon,
                                )
                            },
                            selectedKey = selectedDestination,
                            onSelect = { key ->
                                (key as? MainTopLevelDestination)?.let(onDestinationSelected)
                            },
                            expanded = isExpandedWidth,
                        )
                    } else {
                        NavigationRail(
                            state = railState,
                            modifier = Modifier.fillMaxHeight(),
                            // 外壳的 contentWindowInsets 取零，侧轨保留自己的系统栏与挖孔避让。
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
                    backdrop = bodyBackdrop,
                    miuixBackdrop = miuixBackdrop,
                    content = content,
                )
            }
        }
    }
}

@Composable
private fun ScaffoldContent(
    modifier: Modifier = Modifier,
    backdrop: CouiBodyBackdropHandle,
    miuixBackdrop: LayerBackdrop?,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            // 采样源必须排在底色之前：玻璃底栏要采到的正是页面底色与滚到它下面的内容。
            .couiBodyBackdrop(backdrop)
            .then(if (miuixBackdrop != null) Modifier.layerBackdrop(miuixBackdrop) else Modifier)
            .background(MiuixTheme.colorScheme.surface),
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

@Preview(showBackground = true, widthDp = 1000, heightDp = 700)
@Composable
private fun MainActivityScaffoldColorOsTabletPreview() {
    ComponentPreview(uiSkin = UiSkin.COLOROS) {
        MainActivityScaffold(
            selectedDestination = MainTopLevelDestination.ContentLibrary,
            showNavigationSuite = true,
            onDestinationSelected = { true },
        ) {
            Box(modifier = Modifier.fillMaxSize())
        }
    }
}
