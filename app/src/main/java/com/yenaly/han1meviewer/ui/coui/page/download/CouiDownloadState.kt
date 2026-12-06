// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.download

import com.yenaly.han1meviewer.logic.entity.download.VideoWithCategories
import com.yenaly.han1meviewer.logic.model.DownloadItemNode
import com.yenaly.han1meviewer.logic.model.DownloadedNode
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.ui.download.model.DownloadSort
import com.yenaly.han1meviewer.ui.download.model.downloadSortComparator
import com.yenaly.han1meviewer.ui.download.screen.toFlatNodeList
import com.yenaly.han1meviewer.ui.download.screen.toNodeList
import com.yenaly.han1meviewer.util.text.toSimplified

/**
 * 下载页的三态判定：数据库首帧未到时是加载态，当前 Tab 无内容是空态，其余为成功。
 *
 * 错误态只在 [error] 非空时产生；[com.yenaly.han1meviewer.ui.download.viewmodel.DownloadViewModel]
 * 目前把数据库异常就地吞掉，运行期不会走到该分支，但 [com.yenaly.han1meviewer.ui.coui.component.CouiPageStateHost]
 * 的结构性覆盖保留，页面与截图测试可直接喂 Error 验证错误态。
 */
internal fun couiDownloadPageState(
    itemsReady: Boolean,
    currentPageEmpty: Boolean,
    error: Throwable? = null,
): PageState<Unit> = when {
    error != null -> PageState.Error(error)
    !itemsReady -> PageState.Loading
    currentPageEmpty -> PageState.Empty
    else -> PageState.Success(Unit)
}

/**
 * 已下载列表的过滤、排序与分组展开，等价于 HyperOS 下载页 Screen 层的内联逻辑。
 *
 * - 搜索词非空时按标题（简体归一）或影片编号过滤，并退化为平铺列表（不显示分组头）；
 * - 其余情况按分组聚合，展开状态以 [expandedOverrides] 为准，缺省取"是否默认折叠"。
 *
 * @param items 已下载视频
 * @param groupNames 分组 ID → 展示名
 * @param collapseDownloadedGroup 默认是否折叠分组
 * @param expandedOverrides 用户手动切换过的展开状态
 * @param query 搜索词
 * @param sort 排序方式
 */
internal fun couiDownloadNodes(
    items: List<VideoWithCategories>,
    groupNames: Map<Int, String>,
    collapseDownloadedGroup: Boolean,
    expandedOverrides: Map<Int, Boolean>,
    query: String,
    sort: DownloadSort,
): List<DownloadedNode> {
    val filtered = if (query.isBlank()) {
        items
    } else {
        val normalizedQuery = query.toSimplified()
        items.filter {
            it.video.title.toSimplified().contains(normalizedQuery, ignoreCase = true) ||
                it.video.videoCode.contains(query, ignoreCase = true)
        }
    }
    if (filtered.isEmpty()) return emptyList()
    val sorted = filtered.sortedWith(downloadSortComparator(sort))
    if (query.isNotBlank()) {
        return sorted.map { DownloadItemNode(it, it.video.groupId) }
    }
    return sorted.toNodeList(groupNames, collapseDownloadedGroup)
        .map { header -> header.copy(isExpanded = expandedOverrides[header.groupId] ?: header.isExpanded) }
        .toFlatNodeList()
}
