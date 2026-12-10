// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalContext
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.navigation.Navigator
import com.yenaly.han1meviewer.util.ext.findActivityOrNull
import kotlinx.coroutines.delay

/**
 * 取当前窗口的 [Navigator]。
 *
 * [MainActivity.navigator] 是 lateinit 属性，由宿主在首个组合的 LaunchedEffect 里注入，
 * 页面首次组合时可能还没就绪；未就绪读取会抛 UninitializedPropertyAccessException，
 * 因此这里用 runCatching 兜底。注入可能晚于首帧，所以在拿到实例之前一直重试：先按帧补读
 * （覆盖正常的一帧注入），仍缺失时退化为低频重试，直到 [NAVIGATOR_PROBE_TIMEOUT_MS] 为止；
 * 超时说明宿主不是本应用主界面，再返回 null，页面按 "不支持导航" 降级（回调 no-op）。
 */
@Composable
fun rememberCouiNavigator(): Navigator? {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivityOrNull<MainActivity>() }
    var navigator by remember(activity) { mutableStateOf(readNavigator(activity)) }
    LaunchedEffect(activity) {
        if (activity == null) return@LaunchedEffect
        var waitedMs = 0L
        while (navigator == null && waitedMs < NAVIGATOR_PROBE_TIMEOUT_MS) {
            withFrameNanos { }
            navigator = readNavigator(activity)
            if (navigator == null) {
                delay(NAVIGATOR_PROBE_RETRY_MS)
                waitedMs += NAVIGATOR_PROBE_RETRY_MS
            }
        }
    }
    return navigator
}

/** 缺失 navigator 时的重试间隔；注入窗口实际只有首帧附近，低频重试只用于兜底。 */
private const val NAVIGATOR_PROBE_RETRY_MS = 100L

/** 超过该窗口仍未注入，视为页面不在 [MainActivity] 的导航宿主内，停止探测。 */
private const val NAVIGATOR_PROBE_TIMEOUT_MS = 10_000L

private fun readNavigator(activity: MainActivity?): Navigator? =
    activity?.let { runCatching { it.navigator }.getOrNull() }

/** 安全返回：没有导航栈或已到栈底时静默不动作。 */
fun Navigator?.couiGoBack() {
    this?.goBack()
}
