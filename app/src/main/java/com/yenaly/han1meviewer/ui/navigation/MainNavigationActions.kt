package com.yenaly.han1meviewer.ui.navigation

import android.content.Intent
import androidx.navigation3.runtime.NavKey
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.feedback.GlobalToasts
import com.yenaly.han1meviewer.ui.navigation.settings.HomeSettingsRoute
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsCategory
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsCategoryRoute
import com.yenaly.han1meviewer.util.ext.application
import kotlinx.serialization.json.Json

/**
 * 切换顶层 Tab（底部 NavigationSuite）。目标 Tab 的返回栈与状态自动保留。
 */
fun Navigator.navigateTopLevelDestination(
    destination: MainTopLevelDestination,
    isLoggedIn: Boolean,
    onRequireLogin: () -> Unit,
): Boolean {
    if (destination.requiresLogin && !isLoggedIn) {
        onRequireLogin()
        return false
    }

    navigate(topLevelKeyFor(destination, state))
    return true
}

/**
 * 切换设置一级分类。
 *
 * 只保留“设置首页 + 当前分类”，避免平板双栏反复点击分类时不断入栈
 * （对应 Navigation 2 时代的 `popUpTo(HomeSettingsRoute){inclusive=false}`）。
 */
fun Navigator.navigateSettingsCategoryDestination(category: SettingsCategory) {
    val stack = state.currentStack
    val baseIndex = stack.indexOfFirst { it == HomeSettingsRoute }
    if (baseIndex >= 0) {
        // 保留设置首页及其以下的条目，替换其上的分类页
        while (stack.size > baseIndex + 1) {
            stack.removeAt(stack.size - 1)
        }
        stack.add(SettingsCategoryRoute(category.key))
    } else {
        navigateSafely(SettingsCategoryRoute(category.key))
    }
}

/**
 * 进入设置二级页面（普通入栈，保证返回时回到所属分类）。
 */
fun Navigator.navigateSettingsDestination(route: NavKey) {
    navigateSafely(route)
}

fun Navigator.handleMainIntent(intent: Intent) {
    // Intent/深链驱动改走 navigateSafely：同一条深链被重复投递（暖启动 onNewIntent、
    // 浏览器连点、多入口同时分发）时不再重复入栈。节流基准从 0 起步，
    // 冷启动的首条深链不会被拦掉。
    if (intent.action == Intent.ACTION_VIEW) {
        val uri = intent.data ?: return
        when (uri.scheme) {
            "http", "https" -> {
                // 站点分享出来的链接只有 watch?v= 一种能被应用定位到内容，
                // 其余路径给明确反馈，而不是静默丢弃让用户以为点空了。
                val videoCode = uri.getQueryParameter("v")
                if (videoCode.isNullOrBlank()) {
                    GlobalToasts.show(
                        application.getString(R.string.comment_audit_link_unsupported),
                        level = GlobalToasts.ToastLevel.WARNING,
                    )
                } else {
                    navigateSafely(VideoRoute(videoCode))
                }
            }

            "file", "content" -> {
                navigateSafely(VideoRoute("-1", uri.toString()))
            }
        }
        return
    }

    intent.getStringExtra("startSearchFromTag")?.let { tag ->
        intent.removeExtra("startSearchFromTag")
        navigate(SearchRoute(query = tag))
        return
    }

    @Suppress("UNCHECKED_CAST", "DEPRECATION")
    val map = intent.getSerializableExtra("startSearchFromMap") as? HashMap<String, String>
    if (map != null) {
        intent.removeExtra("startSearchFromMap")
        navigate(SearchRoute(advancedSearchJson = Json.encodeToString(map)))
        return
    }

    val videoCode = intent.getStringExtra("startVideoCode")
    if (!videoCode.isNullOrEmpty()) {
        intent.removeExtra("startVideoCode")
        navigate(VideoRoute(videoCode))
    }
}
