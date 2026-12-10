package com.yenaly.han1meviewer.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.serialization.NavKeySerializer
import androidx.savedstate.compose.serialization.serializers.MutableStateSerializer

/**
 * Navigation 3 导航状态：每个顶层 Tab 一条独立返回栈（对应 Navigation 2 时代的
 * `popUpTo(Home){saveState=true} + restoreState` 语义），栈内容跨配置变更与进程死亡保留。
 */
class NavigationState(
    val startRoute: NavKey,
    topLevelRoute: MutableState<NavKey>,
    val backStacks: Map<NavKey, NavBackStack<NavKey>>,
) {
    var topLevelRoute: NavKey by topLevelRoute

    /** 重复点当前 Tab 时的自增信号，根页列表消费后滚回顶部。 */
    var tabReselectTick: Int by mutableStateOf(0)
        private set

    /** 通知当前 Tab 根页放下滚动位置。 */
    fun requestTabReselect() {
        tabReselectTick++
    }

    /** 当前顶层 Tab 的返回栈。 */
    val currentStack: NavBackStack<NavKey>
        get() = backStacks.getValue(topLevelRoute)

    /** 当前栈顶 key（无栈时返回 null）。 */
    val currentKey: NavKey?
        get() = backStacks[topLevelRoute]?.lastOrNull()

    /**
     * 需要交给 NavDisplay 渲染的条目：Home 栈 + 当前 Tab 栈。
     * SinglePaneScene 只渲染最后一个，其余仅保留状态。
     */
    val entriesInUse: List<NavKey>
        get() = if (topLevelRoute == startRoute) {
            backStacks.getValue(startRoute).toList()
        } else {
            backStacks.getValue(startRoute) + backStacks.getValue(topLevelRoute)
        }
}

/** 重复点当前 Tab 时的自增信号；根页列表观察它滚回顶部，首次组合不触发。 */
val LocalTabReselectTick: ProvidableCompositionLocal<Int> = compositionLocalOf { 0 }

/**
 * 处理导航事件的唯一入口（单向数据流：Navigator 改 [NavigationState]，NavDisplay 观察渲染）。
 *
 * Navigation 2 时代 `navigateSafely` 的 RESUMED 门槛防的是库内部
 * “捕获过期 entry 再 pop”的竞态；Navigation 3 的返回栈由应用自己持有，
 * 该竞态结构性消失，这里只保留 450ms 节流用于吸收转场中的重复点击。
 */
class Navigator(val state: NavigationState) {

    private var lastNavigateAtMillis = 0L

    /** 顶层 Tab 集合。 */
    val topLevelRoutes: Set<NavKey> = state.backStacks.keys

    /**
     * 常规导航：目标为顶层 Tab 时仅切换栈；否则压入当前 Tab 的栈。
     *
     * 目标就是当前 Tab（重复点已选中的底栏项）时连带把该栈修剪到根页：
     * 只切 topLevelRoute 的话这次点击等于什么都没发生，用户得不到任何反馈。
     */
    fun navigate(route: NavKey) {
        if (route !in state.backStacks.keys) {
            state.currentStack.add(route)
            return
        }
        val reselect = route == state.topLevelRoute
        state.topLevelRoute = route
        // 只在重复点当前 Tab 时修剪：切到别的 Tab 要保留它自己的浏览进度。
        if (reselect) {
            state.currentStack.trimToRoot()
            state.requestTabReselect()
        }
    }

    /** 带节流的安全导航：吸收 450ms 转场内的重复点击，并跳过与栈顶相同的目标。 */
    fun navigateSafely(route: NavKey) {
        val now = System.currentTimeMillis()
        if (now - lastNavigateAtMillis < NAVIGATE_THROTTLE_MILLIS) return
        if (route == state.currentStack.lastOrNull()) return
        lastNavigateAtMillis = now
        navigate(route)
    }

    /**
     * 返回：弹出当前栈顶；若当前 Tab 已在栈底则回到起始 Tab。
     * 在 Home 栈底时不会被执行（NavDisplay 的返回处理在该状态下不启用），
     * 系统返回自然落到 Activity 默认行为（退出确认 / finish）。
     */
    fun goBack(): Boolean {
        val stack = state.currentStack
        if (stack.size > 1) {
            stack.removeLastOrNull()
            return true
        }
        if (state.topLevelRoute != state.startRoute) {
            // 只改 topLevelRoute 会停在 Home 栈顶（可能是上一次浏览留下的视频详情页），
            // 非 Home Tab 按返回的预期是首页根页，故走 goHome 一并修剪 Home 栈。
            goHome()
            return true
        }
        return false
    }

    /**
     * 替换栈顶（自动连播：弹掉当前视频页、压入下一集），
     * 对应 Navigation 2 时代 `popUpTo(currentDestination.id){inclusive=true}`。
     */
    fun replaceTop(route: NavKey) {
        val stack = state.currentStack
        if (stack.isNotEmpty()) {
            stack[stack.lastIndex] = route
        } else {
            stack.add(route)
        }
    }

    /**
     * 回到主页：切换到 Home 栈并把 Home 栈修剪到栈底。
     * 其他 Tab 的栈保留（用户点返回主页按钮通常是结束当前浏览，而非清空全部 Tab 状态）。
     */
    fun goHome() {
        state.topLevelRoute = state.startRoute
        state.backStacks.getValue(state.startRoute).trimToRoot()
    }

    /** 修剪到栈底：只保留根页。 */
    private fun NavBackStack<NavKey>.trimToRoot() {
        while (size > 1) removeLastOrNull()
    }

    /** 当前是否在某个顶层 Tab 的栈底。 */
    fun isAtTabRoot(): Boolean = state.currentStack.size <= 1

    companion object {
        private const val NAVIGATE_THROTTLE_MILLIS = 450L
    }
}

/**
 * 创建跨配置变更与进程死亡保留的导航状态。
 */
@Composable
fun rememberNavigationState(
    startRoute: NavKey = HomeRoute,
    topLevelRoutes: Set<NavKey>,
): NavigationState {
    val topLevelRoute = rememberSerializable(
        startRoute,
        topLevelRoutes,
        serializer = MutableStateSerializer(NavKeySerializer()),
    ) {
        mutableStateOf(startRoute)
    }

    val backStacks = topLevelRoutes.associateWith { key -> rememberNavBackStack(key) }

    return remember(startRoute, topLevelRoutes) {
        NavigationState(
            startRoute = startRoute,
            topLevelRoute = topLevelRoute,
            backStacks = backStacks,
        )
    }
}

/**
 * 由顶层 Tab 推导 NavigationSuite 应选中的目标。
 */
fun topLevelKeyFor(destination: MainTopLevelDestination, state: NavigationState): NavKey =
    state.backStacks.keys.first { key ->
        MainDestinationSpec.fromKey(key)?.topLevelDestination == destination
    }
