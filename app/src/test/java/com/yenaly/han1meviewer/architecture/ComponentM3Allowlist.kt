package com.yenaly.han1meviewer.architecture

/**
 * R8 允许清单：ui/component 内允许保留的 Material 3 符号。
 *
 * 每一条都必须写明保留理由，且只允许收缩（P2H-1 收敛后的结果，共 35 条）：
 * - appbar 四文件：ColorOS 皮肤分支按设计仍以 M3 实现（P3/P4 换 COUI），
 *   且 TopAppBar* 系列是跨 29 处调用点的公开契约；
 * - list/HanimePullToRefreshBox：pulltorefresh 属 M3 Expressive API，Miuix 无等价物；
 * - settings/SettingItem：PawSwitch 依赖 M3 Switch 的 thumbContent 插槽与
 *   M3 LocalContentColor 自动着色；
 * - preview/ComponentPreview：预览壳需与生产嵌套一致，给 ColorOS 分支提供 M3 typography 兜底。
 */
internal object ComponentM3Allowlist {

    data class Entry(
        /** 相对 app/src/main/java/com/yenaly/han1meviewer/ 的路径。 */
        val path: String,
        /** 被 import 的 M3 符号全名。 */
        val symbol: String,
        /** 保留理由。 */
        val reason: String,
    )

    val entries: List<Entry> = listOf(
        Entry(
            path = "ui/component/preview/ComponentPreview.kt",
            symbol = "androidx.compose.material3.MaterialTheme",
            reason = "预览壳必须与生产 AppThemeHost 的 MiuixTheme → MaterialTheme 嵌套一致，否则仍以 M3 实现的 ColorOS 分支（appbar 四文件、pull-to-refresh）在预览与截图里失去 bodyLarge typography 与 LocalContentColor 兜底，字号会从 16sp 缩到 14sp 并与生产不一致",
        ),
        Entry(
            path = "ui/component/preview/ComponentPreview.kt",
            symbol = "androidx.compose.material3.Surface",
            reason = "同上：MaterialTheme 的容器与背景色来源，替换成 Miuix Surface 会改变预览底色与 LocalContentColor 链路",
        ),
        Entry(
            path = "ui/component/appbar/HanimeAppBarSurface.kt",
            symbol = "androidx.compose.material3.ExperimentalMaterial3Api",
            reason = "ColorOS 分支顶栏仍用 M3（P3/P4 换 COUI），opt-in 注解随 TopAppBar 契约保留",
        ),
        Entry(
            path = "ui/component/appbar/HanimeAppBarSurface.kt",
            symbol = "androidx.compose.material3.MaterialTheme",
            reason = "ColorOS 分支 surface/标题色取 M3 colorScheme，HyperOS 分支已走 MiuixTheme",
        ),
        Entry(
            path = "ui/component/appbar/HanimeAppBarSurface.kt",
            symbol = "androidx.compose.material3.Surface",
            reason = "ColorOS 分支顶栏底色容器；Miuix Surface 的 contentColor 语义不同，不可互换",
        ),
        Entry(
            path = "ui/component/appbar/HanimeAppBarSurface.kt",
            symbol = "androidx.compose.material3.TopAppBar",
            reason = "ColorOS 分支顶栏实现本体",
        ),
        Entry(
            path = "ui/component/appbar/HanimeAppBarSurface.kt",
            symbol = "androidx.compose.material3.TopAppBarColors",
            reason = "HanimeTopAppBarColors 返回类型是跨调用点的公开契约",
        ),
        Entry(
            path = "ui/component/appbar/HanimeAppBarSurface.kt",
            symbol = "androidx.compose.material3.TopAppBarDefaults",
            reason = "HanimeTopAppBarDefaults 依赖该默认值工厂",
        ),
        Entry(
            path = "ui/component/appbar/HanimeAppBarSurface.kt",
            symbol = "androidx.compose.material3.TopAppBarScrollBehavior",
            reason = "顶栏滚动行为是 29 处调用点共享的公开类型",
        ),
        Entry(
            path = "ui/component/appbar/HanimeTopAppBar.kt",
            symbol = "androidx.compose.material3.ExperimentalMaterial3Api",
            reason = "TopAppBar 相关 API 的 opt-in 注解",
        ),
        Entry(
            path = "ui/component/appbar/HanimeTopAppBar.kt",
            symbol = "androidx.compose.material3.FilledIconButton",
            reason = "ColorOS 分支顶栏动作按钮",
        ),
        Entry(
            path = "ui/component/appbar/HanimeTopAppBar.kt",
            symbol = "androidx.compose.material3.Icon",
            reason = "ColorOS 分支顶栏图标，tint 依赖 M3 LocalContentColor",
        ),
        Entry(
            path = "ui/component/appbar/HanimeTopAppBar.kt",
            symbol = "androidx.compose.material3.Text",
            reason = "ColorOS 分支顶栏标题，沿用 M3 LocalTextStyle 兜底",
        ),
        Entry(
            path = "ui/component/appbar/HanimeTopAppBar.kt",
            symbol = "androidx.compose.material3.TopAppBar",
            reason = "ColorOS 分支顶栏实现本体",
        ),
        Entry(
            path = "ui/component/appbar/HanimeTopAppBar.kt",
            symbol = "androidx.compose.material3.TopAppBarDefaults",
            reason = "ColorOS 分支顶栏默认高度/颜色来源",
        ),
        Entry(
            path = "ui/component/appbar/HanimeTopAppBar.kt",
            symbol = "androidx.compose.material3.TopAppBarScrollBehavior",
            reason = "公开签名参数类型",
        ),
        Entry(
            path = "ui/component/appbar/HanimePinnedScrollBehavior.kt",
            symbol = "androidx.compose.material3.ExperimentalMaterial3Api",
            reason = "TopAppBarState 构造需 opt-in",
        ),
        Entry(
            path = "ui/component/appbar/HanimePinnedScrollBehavior.kt",
            symbol = "androidx.compose.material3.TopAppBarScrollBehavior",
            reason = "rememberHanimePinnedScrollBehavior 返回类型契约",
        ),
        Entry(
            path = "ui/component/appbar/HanimePinnedScrollBehavior.kt",
            symbol = "androidx.compose.material3.TopAppBarState",
            reason = "状态类型契约，Miuix 无等价滚动状态",
        ),
        Entry(
            path = "ui/component/appbar/HanimePinnedScrollBehavior.kt",
            symbol = "androidx.compose.material3.rememberTopAppBarState",
            reason = "状态构造工厂，替换会破坏调用方缓存语义",
        ),
        Entry(
            path = "ui/component/appbar/HanimeScaffold.kt",
            symbol = "androidx.compose.material3.ExperimentalMaterial3Api",
            reason = "Scaffold/TopAppBar opt-in 注解",
        ),
        Entry(
            path = "ui/component/appbar/HanimeScaffold.kt",
            symbol = "androidx.compose.material3.FilledIconButton",
            reason = "ColorOS 分支导航返回按钮",
        ),
        Entry(
            path = "ui/component/appbar/HanimeScaffold.kt",
            symbol = "androidx.compose.material3.Icon",
            reason = "ColorOS 分支返回箭头图标",
        ),
        Entry(
            path = "ui/component/appbar/HanimeScaffold.kt",
            symbol = "androidx.compose.material3.MaterialTheme",
            reason = "ColorOS 分支 navigationIcon 颜色取 M3 colorScheme",
        ),
        Entry(
            path = "ui/component/appbar/HanimeScaffold.kt",
            symbol = "androidx.compose.material3.Scaffold",
            reason = "ColorOS 分支壳层实现本体",
        ),
        Entry(
            path = "ui/component/appbar/HanimeScaffold.kt",
            symbol = "androidx.compose.material3.Text",
            reason = "ColorOS 分支标题文字",
        ),
        Entry(
            path = "ui/component/appbar/HanimeScaffold.kt",
            symbol = "androidx.compose.material3.TopAppBarScrollBehavior",
            reason = "公开签名参数类型",
        ),
        Entry(
            path = "ui/component/list/HanimePullToRefreshBox.kt",
            symbol = "androidx.compose.material3.ExperimentalMaterial3ExpressiveApi",
            reason = "pulltorefresh 属 M3 Expressive API，Miuix 无下拉刷新等价物",
        ),
        Entry(
            path = "ui/component/list/HanimePullToRefreshBox.kt",
            symbol = "androidx.compose.material3.pulltorefresh.PullToRefreshBox",
            reason = "公开签名本体；HyperOS/ColorOS 共用同一实现",
        ),
        Entry(
            path = "ui/component/list/HanimePullToRefreshBox.kt",
            symbol = "androidx.compose.material3.pulltorefresh.PullToRefreshDefaults",
            reason = "颜色/指示器默认值来源",
        ),
        Entry(
            path = "ui/component/list/HanimePullToRefreshBox.kt",
            symbol = "androidx.compose.material3.pulltorefresh.PullToRefreshState",
            reason = "公开签名参数类型",
        ),
        Entry(
            path = "ui/component/list/HanimePullToRefreshBox.kt",
            symbol = "androidx.compose.material3.pulltorefresh.rememberPullToRefreshState",
            reason = "默认 state 工厂，属公开默认参数",
        ),
        Entry(
            path = "ui/component/settings/SettingItem.kt",
            symbol = "androidx.compose.material3.Icon",
            reason = "PawSwitch 猫爪必须读 M3 LocalContentColor 自动着色，与 Miuix Icon 的 composition-local 不互通",
        ),
        Entry(
            path = "ui/component/settings/SettingItem.kt",
            symbol = "androidx.compose.material3.Switch",
            reason = "PawSwitch 依赖 thumbContent 插槽与 rotationZ 甩尾动画，Miuix Switch 无 thumbContent 且轨道尺寸固定",
        ),
        Entry(
            path = "ui/component/settings/SettingItem.kt",
            symbol = "androidx.compose.material3.SwitchDefaults",
            reason = "M3 独有 checkedIconColor/IconSize 槽，Miuix SwitchDefaults 无 icon 色槽",
        ),
    )
}