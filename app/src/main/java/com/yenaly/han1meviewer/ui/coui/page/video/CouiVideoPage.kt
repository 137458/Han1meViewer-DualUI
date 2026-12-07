// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.video

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.itos.coui.theme.CouiTheme
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.coui.component.CouiErrorState
import com.yenaly.han1meviewer.ui.navigation.VideoRoute
import com.yenaly.han1meviewer.ui.video.screen.VideoRouteHostScreen
import com.yenaly.han1meviewer.util.ext.findActivityOrNull

/**
 * 视频播放页的 ColorOS 实现（P4-C4，B 路线：COUI 外壳 + 沿用 HyperOS 宿主内容）。
 *
 * 不重写播放内核、折叠头、全屏/PiP/手势：这些都集中在 VideoRouteHostScreen 及其
 * ui/player 依赖里，任何改写都会让两套皮肤行为漂移。
 *
 * 这里**不叠加 COUI 顶栏**：宿主自带的折叠头已经承载返回（播放器控制条 onBack）与标题
 * （简介页），再叠一条固定顶栏会压缩折叠头的展开高度、重复避让状态栏，并在全屏时与
 * 播放器画布冲突。因此 COUI 侧只提供底色与全屏容器，其余交给宿主。
 */
@Composable
fun CouiVideoScreen(key: VideoRoute) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivityOrNull<MainActivity>() }

    CouiVideoContent {
        if (activity == null) {
            // 宿主未就绪时给出明确降级，不抛异常
            CouiErrorState(message = stringResource(R.string.page_host_not_ready))
        } else {
            VideoRouteHostScreen(activity = activity, route = key)
        }
    }
}

/**
 * 无状态内容壳：只提供 COUI 页面底色与全屏容器，播放器与页面内容由调用方注入。
 *
 * 无顶栏、无 padding 消费——正文必须占满整屏，否则折叠头高度按窗口尺寸算的播放器
 * 会与容器尺寸不符。
 */
@Composable
fun CouiVideoContent(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CouiTheme.colorScheme.background)
    ) {
        content()
    }
}
