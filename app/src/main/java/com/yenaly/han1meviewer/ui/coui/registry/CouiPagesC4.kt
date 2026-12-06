// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.registry

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavKey
import com.yenaly.han1meviewer.ui.coui.page.comment.CouiPreviewCommentScreen
import com.yenaly.han1meviewer.ui.coui.page.video.CouiVideoScreen
import com.yenaly.han1meviewer.ui.navigation.PreviewCommentRoute
import com.yenaly.han1meviewer.ui.navigation.VideoRoute
import kotlin.reflect.KClass

/**
 * P4-C4 批次的 ColorOS 页面表：视频播放页与预览页评论区。
 *
 * 除本文件外本批次不触碰任何注册表；缺项路由由 SkinRoute 回落 HyperOS。
 */
internal fun couiPagesC4(): Map<KClass<out NavKey>, @Composable (NavKey) -> Unit> = mapOf(
    VideoRoute::class to { key -> CouiVideoScreen(key as VideoRoute) },
    PreviewCommentRoute::class to { key -> CouiPreviewCommentScreen(key as PreviewCommentRoute) },
)
