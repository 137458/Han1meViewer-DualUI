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

/**
 * 取当前窗口的 [Navigator]。
 *
 * [MainActivity.navigator] 是 lateinit 属性，由宿主在首个组合的 LaunchedEffect 里注入，
 * 页面首次组合时可能还没就绪；未就绪读取会抛 UninitializedPropertyAccessException，
 * 因此这里用 runCatching 兜底，并在下一帧重试一次。仍拿不到时返回 null，页面须按
 * "不支持导航"降级（回调 no-op），不得抛异常。
 */
@Composable
fun rememberCouiNavigator(): Navigator? {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivityOrNull<MainActivity>() }
    var navigator by remember(activity) { mutableStateOf(readNavigator(activity)) }
    LaunchedEffect(activity) {
        // 注入发生在首个组合帧之后，只在缺失时补读一次，避免每帧轮询。
        if (navigator == null) {
            withFrameNanos { }
            navigator = readNavigator(activity)
        }
    }
    return navigator
}

private fun readNavigator(activity: MainActivity?): Navigator? =
    activity?.let { runCatching { it.navigator }.getOrNull() }

/** 安全返回：没有导航栈或已到栈底时静默不动作。 */
fun Navigator?.couiGoBack() {
    this?.goBack()
}
