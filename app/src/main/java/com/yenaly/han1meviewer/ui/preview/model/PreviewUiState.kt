package com.yenaly.han1meviewer.ui.preview.model

import androidx.compose.runtime.saveable.listSaver
import com.yenaly.han1meviewer.logic.model.HanimePreview
import com.yenaly.han1meviewer.logic.state.PageState

/**
 * 预览页面路由状态。
 *
 * @param selectedIndex 当前选中的预览项索引
 */
data class PreviewRouteUiState(
    val selectedIndex: Int = 0,
) {
    companion object {
        val Saver = listSaver<PreviewRouteUiState, Any>(
            save = { listOf(it.selectedIndex) },
            restore = {
                PreviewRouteUiState(
                    selectedIndex = it[0] as Int,
                )
            },
        )
    }
}

/**
 * 预览页面的月份头部展示状态。
 *
 * @param dateCode 日期码
 * @param headerImageUrl 顶部横幅图片 URL
 */
data class PreviewMonthHeaderState(
    val dateCode: String,
    val headerImageUrl: String?,
)

/**
 * 图片查看器状态。
 *
 * @param imageUrls 图片 URL 列表
 * @param initialPage 初始展示的图片索引
 */
data class PreviewImageViewerState(
    val imageUrls: List<String>,
    val initialPage: Int,
)

/**
 * 预览页面 UI 状态。
 *
 * @param routeState 路由/翻页状态
 * @param currentDateLabel 当前月份标签
 * @param displayState 当前展示的网络状态
 * @param commentCount 评论区评论数
 * @param monthHeaderState 月份头部状态
 * @param imageViewerState 图片查看器状态，null 表示未打开
 */
data class PreviewUiState(
    val routeState: PreviewRouteUiState = PreviewRouteUiState(),
    val currentDateLabel: String = "",
    val displayState: PageState<HanimePreview> = PageState.Loading,
    val commentCount: Int = 0,
    val monthHeaderState: PreviewMonthHeaderState,
    val imageViewerState: PreviewImageViewerState? = null,
)

/**
 * 预览页面的用户交互事件。
 */
sealed interface PreviewEvent {
    /** 返回上一页 */
    data object OnBack : PreviewEvent

    /** 点击游览列表中的某个项 */
    data class OnSelectTourItem(val index: Int) : PreviewEvent

    /** 打开图片查看器 */
    data class OnOpenImage(val index: Int, val imageUrls: List<String>) : PreviewEvent

    /** 关闭图片查看器 */
    data object OnDismissImageViewer : PreviewEvent

    /** 打开视频详情 */
    data class OnOpenVideo(val videoCode: String?) : PreviewEvent

    /** 打开 Getchu 新番预告 */
    data object OnOpenGetchuPreview : PreviewEvent

    /** 打开评论页 */
    data class OnOpenComment(val label: String, val dateCode: String) : PreviewEvent

    /** 重试加载 */
    data object OnRetryLoad : PreviewEvent
}
