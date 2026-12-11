// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.video

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.ui.coui.component.CouiChipRow
import com.yenaly.han1meviewer.ui.coui.component.CouiDimens
import com.yenaly.han1meviewer.ui.video.screen.VideoTabItem

/**
 * 播放页标签行（ColorOS）：COUI 胶囊分类栏。
 *
 * 标签文本与 HyperOS 版一致——角标以「标题 数量」并入文本，不用叠角标遮挡标题尾部。
 * 只接管外观，选中与切换仍走宿主的同一个 pager。
 */
@Composable
fun CouiVideoTabRow(
    tabs: List<VideoTabItem>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    CouiChipRow(
        items = tabs.map { item ->
            val title = stringResource(item.titleRes)
            if (item.badgeCount > 0) "$title ${item.badgeCount}" else title
        },
        selectedIndex = selectedIndex,
        onSelect = onSelected,
        modifier = modifier.padding(horizontal = CouiDimens.PageHorizontalMargin),
    )
}
