package com.yenaly.han1meviewer.ui.navigation

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 底部导航状态机（T-e-03 / T-e-04 / T-e-05 的节流）。
 *
 * 数据分两类：常规（Home 栈里有视频详情页、非 Home Tab 有二级页）与边界（各栈已在根页、空返回值）。
 */
class Nav3NavigatorTest {

    private fun stackOf(vararg keys: NavKey): NavBackStack<NavKey> =
        NavBackStack(mutableStateListOf(*keys))

    private fun navigationState(
        home: List<NavKey> = listOf(HomeRoute),
        subscription: List<NavKey> = listOf(SubscriptionRoute),
        library: List<NavKey> = listOf(ContentLibraryRoute),
        profile: List<NavKey> = listOf(ProfileRoute),
        topLevel: NavKey = HomeRoute,
    ): NavigationState = NavigationState(
        startRoute = HomeRoute,
        topLevelRoute = mutableStateOf(topLevel),
        backStacks = mapOf(
            HomeRoute to stackOf(*home.toTypedArray()),
            SubscriptionRoute to stackOf(*subscription.toTypedArray()),
            ContentLibraryRoute to stackOf(*library.toTypedArray()),
            ProfileRoute to stackOf(*profile.toTypedArray()),
        ),
    )

    // 常规：Home 栈残留视频详情页时，从「我的」根页返回应落到首页根页
    @Test
    fun `back from a non home tab root returns to the home root`() {
        val state = navigationState(
            home = listOf(HomeRoute, VideoRoute("v1")),
            topLevel = ProfileRoute,
        )
        val navigator = Navigator(state)

        assertTrue(navigator.goBack())
        assertEquals(HomeRoute, state.topLevelRoute)
        assertEquals(listOf(HomeRoute), state.backStacks.getValue(HomeRoute).toList())
    }

    // 常规：非 Home Tab 里还有二级页时只弹一层，Home 栈不受影响
    @Test
    fun `back inside a non home tab pops only that stack`() {
        val state = navigationState(
            home = listOf(HomeRoute, VideoRoute("v1")),
            profile = listOf(ProfileRoute, AccountRoute),
            topLevel = ProfileRoute,
        )
        val navigator = Navigator(state)

        assertTrue(navigator.goBack())
        assertEquals(ProfileRoute, state.topLevelRoute)
        assertEquals(listOf(ProfileRoute), state.backStacks.getValue(ProfileRoute).toList())
        assertEquals(
            listOf(HomeRoute, VideoRoute("v1")),
            state.backStacks.getValue(HomeRoute).toList(),
        )
    }

    // 边界：Home 栈已在根页时返回交回系统处理（返回键不能被吞掉）
    @Test
    fun `back at the home root is not consumed`() {
        val state = navigationState(home = listOf(HomeRoute), topLevel = HomeRoute)
        val navigator = Navigator(state)

        assertFalse(navigator.goBack())
        assertEquals(HomeRoute, state.topLevelRoute)
        assertEquals(listOf(HomeRoute), state.backStacks.getValue(HomeRoute).toList())
    }

    // 常规：重复点当前 Tab 回到该 Tab 根页
    @Test
    fun `reselecting the current tab pops it to its root`() {
        val state = navigationState(
            library = listOf(ContentLibraryRoute, SearchRoute(query = "abc")),
            topLevel = ContentLibraryRoute,
        )
        val navigator = Navigator(state)

        navigator.navigate(ContentLibraryRoute)

        assertEquals(ContentLibraryRoute, state.topLevelRoute)
        assertEquals(
            listOf(ContentLibraryRoute),
            state.backStacks.getValue(ContentLibraryRoute).toList(),
        )
    }

    // 边界：已在根页时重复点当前 Tab 不抛错、也清不掉别的 Tab
    @Test
    fun `reselecting a tab already at its root keeps everything as is`() {
        val state = navigationState(
            home = listOf(HomeRoute, VideoRoute("v1")),
            topLevel = ProfileRoute,
        )
        val navigator = Navigator(state)

        navigator.navigate(ProfileRoute)

        assertEquals(ProfileRoute, state.topLevelRoute)
        assertEquals(listOf(ProfileRoute), state.backStacks.getValue(ProfileRoute).toList())
        assertEquals(
            listOf(HomeRoute, VideoRoute("v1")),
            state.backStacks.getValue(HomeRoute).toList(),
        )
    }

    // 边界：首次切到别的 Tab 保留它自己的浏览进度，不能顺手修剪
    @Test
    fun `switching to another tab keeps that tab stack`() {
        val state = navigationState(
            library = listOf(ContentLibraryRoute, SearchRoute(query = "abc")),
            topLevel = HomeRoute,
        )
        val navigator = Navigator(state)

        navigator.navigate(ContentLibraryRoute)

        assertEquals(ContentLibraryRoute, state.topLevelRoute)
        assertEquals(2, state.backStacks.getValue(ContentLibraryRoute).size)
    }

    // 常规：450ms 节流窗口内重复触发的深链只入栈一次（T-e-05 依赖的节流契约）
    @Test
    fun `navigateSafely swallows repeated navigation within the throttle window`() {
        val state = navigationState()
        val navigator = Navigator(state)

        navigator.navigateSafely(VideoRoute("v1"))
        navigator.navigateSafely(VideoRoute("v2"))

        assertEquals(
            listOf(HomeRoute, VideoRoute("v1")),
            state.backStacks.getValue(HomeRoute).toList(),
        )
    }
}
