// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.component

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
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
import com.itos.coui.layout.Scaffold
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.rememberCouiTextStyle
import com.itos.coui.theme.CouiTheme
import com.itos.coui.theme.LocalCouiContentColor
import com.itos.coui.theme.LocalCouiTextStyle
import com.itos.coui.topappbar.TopAppBar
import com.itos.coui.icons.CouiIcons
import com.itos.coui.topappbar.TopAppBarButton
import com.yenaly.han1meviewer.R

/**
 * ColorOS 页面基座：COUI [Scaffold] + 紧凑 [TopAppBar]。
 *
 * [Scaffold] 只为顶栏、底栏和浮动操作提供 backdrop；正文里需要 backdrop 的组件
 * （分类栏、玻璃卡片等）必须自己按需提供，本组件不替正文建立 backdrop。
 * [content] 必须自己施加返回的 [PaddingValues]，否则会与顶栏/底栏重叠；壳不代页面施加 padding，
 * 但会统一登记这段 padding 的 inset 消费（[consumeWindowInsets]），正文里后续的 inset 消费者
 * （嵌套 Scaffold、navigationBarsPadding 等）不会就同一段系统栏再叠加一次。放进 Dialog 等
 * 独立窗口的页面没有外层主 Scaffold 的消费链，这里就是它们唯一的消费点。
 *
 * 整页同时是 COUI 弹窗 / 面板的窗口采样源：根节点包在 [CouiWindowBackdrop] 里，API 33 起
 * 向子树提供 `LocalCouiMenuBackdrop`，页内弹层据此拿到模糊材质；31–32 不建立采样源，
 * 弹层退回纯色表面。因此页面内的弹层不要再自己包一层采样源。
 *
 * [backContentDescription] 是返回按钮报读给 TalkBack 的标签，默认取本地化 [R.string.back]；
 * 页面若处于搜索、多选等语境可传入更具体的描述（如「退出搜索」）。
 *
 * [title] 只提供标题文本，默认按 COUI 顶栏标题排版渲染（见 [CouiTopBarTitle]）；
 * [subtitle] 在标题下方追加一行说明；[titleContent] 直接接管整个标题槽，
 * 供需要就地展开搜索等可交互标题的页面使用，非 null 时忽略 [title] 与 [subtitle]。
 */
@Composable
fun CouiScaffold(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    backContentDescription: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    floatingActionButton: (@Composable BoxScope.() -> Unit)? = null,
    subtitle: String? = null,
    titleContent: (@Composable () -> Unit)? = null,
    content: @Composable (PaddingValues) -> Unit,
) {
    val resolvedBackDescription = backContentDescription ?: stringResource(R.string.back)
    CouiWindowBackdrop { backdropModifier ->
        Scaffold(
            modifier = modifier.then(backdropModifier),
            topBar = {
                TopAppBar(
                    title = {
                        when {
                            titleContent != null -> titleContent()
                            subtitle != null -> Column(
                                verticalArrangement = Arrangement.Center,
                            ) {
                                CouiTopBarTitle(title)
                                CouiTopBarSubtitle(
                                    text = subtitle,
                                    modifier = Modifier.padding(top = CouiDimens.Space2),
                                )
                            }
                            else -> CouiTopBarTitle(title)
                        }
                    },
                    // 无返回回调时不占导航槽位，标题由顶栏自行贴起始侧排布。
                    navigationIcon = {
                        if (onBack != null) {
                            CouiTopBarBackButton(
                                onBack = onBack,
                                contentDescription = resolvedBackDescription,
                            )
                        }
                    },
                    actions = actions,
                )
            },
            bottomBar = bottomBar,
            floatingActionButton = floatingActionButton,
            content = { padding ->
                Box(Modifier.consumeWindowInsets(padding)) {
                    content(padding)
                }
            },
        )
    }
}

/**
 * COUI 顶栏标题文本。
 *
 * 样式取自 [LocalCouiTextStyle]：库的 [TopAppBar] 在 title 槽内以
 * `CouiTopAppBarDefaults.titleTextStyle()` 提供该 local（HomeTitle 字体族、TopBar 字号、
 * 系统字重补偿）。自行写字号或字重会绕过字体族与「粗体文字」无障碍设置，故不传 style。
 */
@Composable
fun CouiTopBarTitle(text: String, modifier: Modifier = Modifier) {
    BasicText(
        text = text,
        modifier = modifier,
        style = LocalCouiTextStyle.current,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * 顶栏副标题：单行说明文字。
 *
 * 字号/字体走 [CouiTextKind.ItemSummary] 预设；颜色取次要文字色，低于标题层级。
 */
@Composable
private fun CouiTopBarSubtitle(text: String, modifier: Modifier = Modifier) {
    BasicText(
        text = text,
        modifier = modifier,
        style = rememberCouiTextStyle(CouiTextKind.ItemSummary)
            .copy(color = CouiTheme.colorScheme.onSurfaceVariant),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * 顶栏返回按钮。[TopAppBarButton] 是 API 34 起的浮动材质组件（RuntimeShader），
 * 低于该版本改用同尺寸的平板按钮，保留同一位置与反馈。
 */
@Composable
private fun CouiTopBarBackButton(onBack: () -> Unit, contentDescription: String) {
    if (Build.VERSION.SDK_INT >= CouiMaterialTier.FLOATING_MIN_SDK) {
        CouiFloatingBackButton(onBack, contentDescription)
    } else {
        CouiFlatBackButton(onBack, contentDescription)
    }
}

@RequiresApi(34)
@Composable
private fun CouiFloatingBackButton(onBack: () -> Unit, contentDescription: String) {
    TopAppBarButton(onClick = onBack) {
        CouiBackIcon(contentDescription)
    }
}

@Composable
private fun CouiFlatBackButton(onBack: () -> Unit, contentDescription: String) {
    val interaction = remember { MutableInteractionSource() }
    val dark = CouiTheme.isDark
    Box(
        Modifier
            // 顶栏按钮同样按 48dp 最小触达区排布，触达范围是整块胶囊而非仅图标。
            .size(CouiDimens.MinTouchTarget)
            .clip(CouiCapsuleShape)
            .couiToolbarFeedback(dark, interaction, enabled = true)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onBack),
        contentAlignment = Alignment.Center,
    ) {
        CouiBackIcon(contentDescription)
    }
}

/** 顶栏按钮内容槽：颜色由顶栏提供的 [LocalCouiContentColor] 决定。 */
@Composable
private fun CouiBackIcon(contentDescription: String) {
    Image(
        imageVector = CouiIcons.Filled.Back,
        // 空串对 TalkBack 等同无标签，统一降级为 null 交给父节点报读。
        contentDescription = contentDescription.takeIf { it.isNotBlank() },
        modifier = Modifier.size(CouiDimens.Space24),
        colorFilter = ColorFilter.tint(LocalCouiContentColor.current),
    )
}
