// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.video

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import com.itos.coui.effect.couiToolbarFeedback
import com.itos.coui.icons.CouiIcons
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.itos.coui.topappbar.CouiTopAppBarDefaults
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.coui.component.CouiDimens

/**
 * 折叠栏高度：取自库的紧凑顶栏高度（[CouiTopAppBarDefaults.height]），
 * 折叠后与其它 COUI 页面顶栏同高，切换页面时标题基线不跳动。
 */
internal val CouiVideoCollapsedBarHeight = CouiTopAppBarDefaults.height

/**
 * 播放页折叠栏：折叠头部收起到顶后占位的 COUI 顶栏（返回 + 标题）。
 *
 * 只在 [com.yenaly.han1meviewer.ui.video.screen.VideoCollapsingHeader] 的折叠栏槽位里
 * 使用，高度由宿主按折叠比例驱动，这里不自带高度动画。展开态（播放器占满头部）下
 * 高度为 0，播放器自带的顶栏仍是唯一顶栏，两者不会同时出现。
 */
@Composable
fun CouiVideoCollapsedBar(
    title: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = CouiTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(CouiVideoCollapsedBarHeight)
            .background(scheme.background)
            .padding(horizontal = CouiDimens.Space8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(CouiDimens.MinTouchTarget)
                .clip(CouiCapsuleShape)
                .couiToolbarFeedback(CouiTheme.isDark, interaction, enabled = true)
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Button,
                    onClick = onBack,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                imageVector = CouiIcons.Filled.Back,
                contentDescription = stringResource(R.string.back),
                modifier = Modifier.size(CouiDimens.Space24),
                colorFilter = ColorFilter.tint(scheme.onSurface),
            )
        }
        CouiText(
            text = title.orEmpty(),
            kind = CouiTextKind.TopBar,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(start = CouiDimens.Space4, end = CouiDimens.Space8),
        )
    }
}
