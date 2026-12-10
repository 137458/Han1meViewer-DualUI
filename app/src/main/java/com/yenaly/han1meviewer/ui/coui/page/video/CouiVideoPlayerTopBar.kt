// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.video

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.effect.couiToolbarFeedback
import com.itos.coui.icons.CouiIcons
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.coui.component.CouiDimens
import com.yenaly.han1meviewer.ui.player.video.PlayerTopBarModel
import com.yenaly.han1meviewer.ui.player.video.rememberBatteryTimeInfo

/**
 * 播放器顶栏内容色：顶栏压在视频画面上，前景恒为白色，
 * 与 HyperOS 版播放器一致（两套皮肤在图片 / 视频上的文字语言相同）。
 */
private val PlayerBarContent = Color.White

/** 顶栏胶囊底：黑 30%，与 HyperOS 磨砂底同值，视频明暗变化下按钮仍可见。 */
private val PlayerBarScrim = Color.Black.copy(alpha = 0.30f)

/** 动作胶囊底色。 */
private val PlayerChipScrim = Color.White.copy(alpha = 0.08f)

/** 全屏顶栏内容行最小高度：沿用播放器顶栏原有 56dp 行高。 */
private val FullscreenBarMinHeight = 56.dp

/** 全屏顶栏胶囊内上下留白：沿用原有 6dp。 */
private val FullscreenBarVerticalPadding = 6.dp

/** 展开态顶栏行最小高度：沿用原有 52dp。 */
private val CompactBarMinHeight = 52.dp

/** 动作胶囊的最小触达高度：全屏横握时纯文字胶囊点不中，沿用原 44dp 抬升。 */
private val ChipMinTouchHeight = 44.dp

/**
 * 播放器顶栏（ColorOS）。
 *
 * 只接管外观：返回 / 回首页 / 关键帧 / 倍速 / Anime4K 的回调与气泡锚点全部来自
 * [PlayerTopBarModel]，播放、手势、全屏与分栏逻辑仍在播放器与宿主内部，这里不持有播放状态。
 *
 * 展开态（折叠头的播放器小窗）与全屏共用一条顶栏，内容随 [PlayerTopBarModel.isFullscreen] 切换：
 * - 展开态：返回 + 回首页，无标题（与 HyperOS 版一致，标题在折叠栏里）；
 * - 全屏：返回 + 标题 + 动作胶囊 + 电量时间。
 *
 * 与 HyperOS 版的差别只在载体：胶囊形状走 [CouiCapsuleShape]、按压反馈走
 * [couiToolbarFeedback] / [couiButtonFeedback]、文字走 COUI 文本预设。
 */
@Composable
fun CouiVideoPlayerTopBar(
    model: PlayerTopBarModel,
    modifier: Modifier = Modifier,
) {
    if (model.isFullscreen) {
        CouiFullscreenPlayerTopBar(model = model, modifier = modifier)
    } else {
        CouiCompactPlayerTopBar(model = model, modifier = modifier)
    }
}

/** 展开态顶栏：返回 + 回首页，直接压在视频画面上，不叠容器。 */
@Composable
private fun CouiCompactPlayerTopBar(
    model: PlayerTopBarModel,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = CompactBarMinHeight)
            .padding(horizontal = CouiDimens.Space4, vertical = CouiDimens.Space4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CouiTopBarIconButton(
            icon = CouiIcons.Filled.Back,
            contentDescription = stringResource(R.string.back),
            onClick = model.onBack,
        )
        Spacer(modifier = Modifier.width(CouiDimens.Space2))
        // COUI 图标集没有 Home：沿用 Material 的首页图标，只换载体与按压反馈（图标集收敛见 T-00-C7）。
        CouiTopBarIconButton(
            icon = Icons.Outlined.Home,
            contentDescription = stringResource(R.string.home_page),
            onClick = model.onGoHome,
        )
    }
}

/** 全屏顶栏：胶囊容器内 返回 + 标题 + 动作胶囊 + 电量时间。 */
@Composable
private fun CouiFullscreenPlayerTopBar(
    model: PlayerTopBarModel,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = CouiDimens.Space16, vertical = CouiDimens.Space8),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CouiCapsuleShape)
                .background(PlayerBarScrim)
                .heightIn(min = FullscreenBarMinHeight)
                .padding(
                    horizontal = CouiDimens.Space10,
                    vertical = FullscreenBarVerticalPadding,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CouiTopBarIconButton(
                icon = CouiIcons.Filled.Back,
                contentDescription = stringResource(R.string.back),
                onClick = model.onBack,
            )
            Spacer(modifier = Modifier.width(CouiDimens.Space10))
            CouiText(
                text = model.title,
                kind = CouiTextKind.TopBar,
                color = PlayerBarContent.copy(alpha = 0.95f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(CouiDimens.Space10))
            if (model.showHKeyframeButton) {
                CouiPlayerChip(
                    text = "🥵",
                    onClick = { model.onKeyframeClick() },
                    onLongClick = model.onKeyframeLongClick,
                )
                Spacer(modifier = Modifier.width(CouiDimens.Space6))
            }
            CouiPlayerChip(
                text = model.speedLabel,
                onClick = model.onSpeedClick,
            )
            Spacer(modifier = Modifier.width(CouiDimens.Space6))
            if (model.showSuperResolution) {
                CouiPlayerChip(
                    text = model.superResLabel,
                    onClick = model.onSuperResolutionClick,
                )
                Spacer(modifier = Modifier.width(CouiDimens.Space10))
            }
            CouiBatteryTimeIndicator()
        }
    }
}

/** 顶栏图标按钮：48dp 触达 + COUI 工具栏反馈。 */
@Composable
private fun CouiTopBarIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(CouiDimens.MinTouchTarget)
            .clip(CouiCapsuleShape)
            .couiToolbarFeedback(CouiTheme.isDark, interaction, enabled = true)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(CouiDimens.Space24),
            colorFilter = ColorFilter.tint(PlayerBarContent),
        )
    }
}

/**
 * 顶栏动作胶囊（关键帧 / 倍速 / Anime4K）。
 *
 * 点击回调携带胶囊自身坐标，供气泡弹窗定位锚点；外观取自 COUI 胶囊与按钮按压反馈，
 * 触达高度沿用原有 44dp（全屏行高内仍装得下）。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CouiPlayerChip(
    text: String,
    onClick: (LayoutCoordinates) -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: () -> Unit = {},
) {
    var chipCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = ChipMinTouchHeight)
            .clip(CouiCapsuleShape)
            .background(PlayerChipScrim)
            .couiButtonFeedback(CouiTheme.isDark, interaction)
            .onGloballyPositioned { chipCoords = it }
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = { chipCoords?.let(onClick) },
                onLongClick = onLongClick,
            )
            .padding(horizontal = CouiDimens.Space10, vertical = CouiDimens.Space4),
        contentAlignment = Alignment.Center,
    ) {
        CouiText(
            text = text,
            kind = CouiTextKind.ItemValue,
            color = PlayerBarContent.copy(alpha = 0.88f),
        )
    }
}

/** 电量 + 系统时间指示（全屏顶栏用）：COUI 电池字形与文本预设。 */
@Composable
private fun CouiBatteryTimeIndicator() {
    val info = rememberBatteryTimeInfo()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CouiDimens.Space4),
    ) {
        Image(
            imageVector = CouiIcons.Filled.Battery,
            contentDescription = null,
            modifier = Modifier.size(CouiDimens.Space20),
            colorFilter = ColorFilter.tint(PlayerBarContent.copy(alpha = 0.72f)),
        )
        CouiText(
            text = info.timeText,
            kind = CouiTextKind.ItemValue,
            color = PlayerBarContent.copy(alpha = 0.72f),
            maxLines = 1,
        )
    }
}