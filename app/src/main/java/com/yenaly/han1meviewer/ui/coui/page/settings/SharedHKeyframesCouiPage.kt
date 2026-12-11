// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.entity.HKeyframeEntity
import com.yenaly.han1meviewer.logic.entity.HKeyframeHeader
import com.yenaly.han1meviewer.logic.entity.HKeyframeType
import com.yenaly.han1meviewer.ui.coui.component.CouiCard
import com.yenaly.han1meviewer.ui.coui.component.CouiDimens
import com.yenaly.han1meviewer.ui.coui.component.CouiEmptyState
import com.yenaly.han1meviewer.ui.coui.component.CouiScaffold
import com.yenaly.han1meviewer.ui.coui.component.CouiSettingDivider
import com.yenaly.han1meviewer.ui.coui.component.couiGoBack
import com.yenaly.han1meviewer.ui.coui.component.rememberCouiNavigator
import com.yenaly.han1meviewer.ui.main.LocalNavigationSuiteBottomInset
import com.yenaly.han1meviewer.ui.navigation.VideoRoute
import com.yenaly.han1meviewer.ui.navigation.settings.SharedHKeyframesRoute
import com.yenaly.han1meviewer.ui.player.PlayerUtils
import com.yenaly.han1meviewer.ui.settings.viewmodel.SettingsViewModel

/**
 * 共享关键帧列表（ColorOS 版）。
 *
 * 走 A 路线：列表只有「系列头 + 关键帧卡片」两种条目，COUI 卡片可完整表达；
 * 数据仍是同一个 [SettingsViewModel]，与 HyperOS 版共用同一 NavBackStackEntry。
 */
@Composable
fun CouiSharedHKeyframesScreen(key: SharedHKeyframesRoute) {
    val navigator = rememberCouiNavigator()
    val viewModel: SettingsViewModel = hiltViewModel()
    val items by viewModel.loadAllSharedHKeyframes()
        .collectAsStateWithLifecycle(initialValue = emptyList())

    CouiScaffold(
        title = stringResource(R.string.shared_h_keyframe_manage),
        onBack = { navigator.couiGoBack() },
    ) { padding ->
        CouiSharedHKeyframesContent(
            items = items,
            onOpenVideo = { code -> navigator?.navigateSafely(VideoRoute(code)) },
            // 正文不再套整块 padding：列表内容须滚到顶栏下方，顶栏的渐进模糊才有采样对象。
            contentPadding = PaddingValues(
                start = CouiDimens.PageHorizontalMargin,
                end = CouiDimens.PageHorizontalMargin,
                top = padding.calculateTopPadding() + CouiDimens.PageHorizontalMargin,
                bottom = padding.calculateBottomPadding() +
                    LocalNavigationSuiteBottomInset.current +
                    CouiDimens.PageBottomPadding,
            ),
        )
    }
}

/** 无状态共享关键帧内容：只吃不可变列表 + 回调。 */
@Composable
fun CouiSharedHKeyframesContent(
    items: List<HKeyframeType>,
    onOpenVideo: (String) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(CouiDimens.Space16),
) {
    if (items.isEmpty()) {
        // 空态没有滚动节点，直接把列表的 contentPadding 当内边距用，保持与有内容时同样的留白。
        CouiEmptyState(
            modifier = modifier.padding(contentPadding),
            hint = stringResource(R.string.here_is_empty),
        )
        return
    }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(CouiDimens.Space12),
        enableItemAnimation = false,
    ) {
        items(
            items = items,
            key = { item ->
                when (item) {
                    is HKeyframeHeader -> "header:${item.title}"
                    is HKeyframeEntity -> "entity:${item.videoCode}"
                    else -> item.hashCode()
                }
            },
        ) { item ->
            when (item) {
                is HKeyframeHeader -> Text(
                    modifier = Modifier.padding(start = CouiDimens.Space4, top = CouiDimens.Space4),
                    text = item.title,
                    kind = CouiTextKind.ItemTitle,
                )

                is HKeyframeEntity -> CouiCard(onClick = { onOpenVideo(item.videoCode) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(CouiDimens.Space8)) {
                        Text(text = item.title, kind = CouiTextKind.ItemTitle)
                        Text(
                            text = stringResource(R.string.h_keyframe_title_prefix) + item.videoCode,
                            kind = CouiTextKind.ItemSummary,
                            color = CouiTheme.colorScheme.accent,
                        )
                        Text(
                            text = "@${item.author}",
                            kind = CouiTextKind.ItemSummary,
                            color = CouiTheme.colorScheme.onSurfaceVariant,
                        )
                        item.keyframes.forEach { keyframe ->
                            CouiSettingDivider()
                            Text(
                                text = PlayerUtils.stringForTime(keyframe.position),
                                kind = CouiTextKind.ItemTitle,
                            )
                            keyframe.prompt?.takeIf { it.isNotBlank() }?.let { prompt ->
                                Text(
                                    text = "➥ $prompt",
                                    kind = CouiTextKind.ItemSummary,
                                    color = CouiTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
