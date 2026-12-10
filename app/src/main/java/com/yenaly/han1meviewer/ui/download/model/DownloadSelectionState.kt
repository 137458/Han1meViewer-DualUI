package com.yenaly.han1meviewer.ui.download.model

/**
 * 已下载列表的多选状态。
 *
 * 模式与选中集合放在同一个值里，是为了让"退出多选"与"清空选中"只有一处写点：
 * 条目被删空后若只丢数据不丢模式，顶栏动作在多选态下整体隐藏、批量操作条又跟着空列表一起
 * 不渲染，页面就再没有任何退出入口。
 */
data class DownloadSelectionState(
    val multiSelectMode: Boolean = false,
    val selectedVideoIds: Set<Int> = emptySet(),
) {
    /** 进入/退出多选；退出时一并清空选中。 */
    fun toggleMode(): DownloadSelectionState =
        if (multiSelectMode) DownloadSelectionState() else copy(multiSelectMode = true)

    /** 切换单个视频的选中；非多选态下的点击是播放/详情，不改选中集合。 */
    fun toggleVideo(videoId: Int): DownloadSelectionState {
        if (!multiSelectMode) return this
        val selected = if (videoId in selectedVideoIds) {
            selectedVideoIds - videoId
        } else {
            selectedVideoIds + videoId
        }
        return copy(selectedVideoIds = selected)
    }

    /**
     * 列表条目变化后对齐选中集合：[availableVideoIds] 里已不存在的选中项剔除；
     * 条目被删空时退出多选并清空选中——此时顶栏动作与批量操作条都不渲染，留着模式就没有退出入口。
     */
    fun syncTo(availableVideoIds: Set<Int>): DownloadSelectionState {
        if (!multiSelectMode) return this
        if (availableVideoIds.isEmpty()) return DownloadSelectionState()
        val stillAvailable = selectedVideoIds.filterTo(LinkedHashSet()) { it in availableVideoIds }
        return if (stillAvailable.size == selectedVideoIds.size) {
            this
        } else {
            copy(selectedVideoIds = stillAvailable)
        }
    }
}
