// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.video

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import com.itos.coui.theme.CouiTheme
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.coui.component.CouiErrorState
import com.yenaly.han1meviewer.ui.navigation.VideoRoute
import com.yenaly.han1meviewer.ui.video.screen.VideoRouteHostScreen
import com.yenaly.han1meviewer.util.ext.findActivityOrNull

/**
 * 视频播放页的 ColorOS 实现（B 路线：COUI 外观 + 沿用 HyperOS 业务内核）。
 *
 * 播放内核、全屏/PiP/手势、简介与相关影片仍集中在 [VideoRouteHostScreen]，
 * 这里通过宿主的三个外观槽位注入 COUI 外观，不复制任何业务逻辑：
 * - 折叠栏：头部收起后由 COUI 顶栏接管标题与返回（[CouiVideoCollapsedBar]）；
 * - 标签行：Miuix TabRow 换成 COUI 胶囊分类栏（[CouiVideoTabRow]）；
 * - 评论段：COUI 评论卡列表 + COUI 子评论面板（[CouiVideoCommentSection]）。
 *
 * 展开态（头部仍显示播放器）不叠加任何顶栏：播放器自带控制条已承载返回与标题，
 * 再叠一条固定顶栏会压缩折叠头的展开高度、重复避让状态栏，并在全屏时与播放器画布冲突。
 * 因此 COUI 顶栏只在折叠到顶部后出现，高度随折叠比例连续增长，正文平滑让位。
 */
@Composable
fun CouiVideoScreen(key: VideoRoute) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivityOrNull<MainActivity>() }
    val density = LocalDensity.current
    val collapsedBarHeightPx = remember(density) {
        with(density) { CouiVideoCollapsedBarHeight.roundToPx() }
    }

    CouiVideoContent {
        if (activity == null) {
            // 宿主未就绪时给出明确降级，不抛异常
            CouiErrorState(message = stringResource(R.string.page_host_not_ready))
        } else {
            VideoRouteHostScreen(
                activity = activity,
                route = key,
                collapsedBarHeightPx = collapsedBarHeightPx,
                collapsedBar = { title, onBack ->
                    CouiVideoCollapsedBar(title = title, onBack = onBack)
                },
                tabRow = { tabs, selectedIndex, onSelected ->
                    CouiVideoTabRow(
                        tabs = tabs,
                        selectedIndex = selectedIndex,
                        onSelected = onSelected,
                    )
                },
                commentPage = { commentViewModel, videoCode ->
                    CouiVideoCommentSection(viewModel = commentViewModel, videoCode = videoCode)
                },
            )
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
