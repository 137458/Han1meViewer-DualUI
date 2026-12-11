package com.yenaly.han1meviewer.ui.component.appbar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.content.EmptyContent
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import top.yukonga.miuix.kmp.basic.Icon
import com.yenaly.han1meviewer.ui.component.button.HanimeIconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 页面壳层，双皮肤共用同一套 Miuix 实现。
 *
 * 两套皮肤只是色板不同（ColorOS 由 CouiSkinTheme 从同一份 Colors 派生），壳层结构一致：
 * 顶栏见 [HanimeTopAppBar]，背景取 Miuix 的 surface。
 *
 * 系统栏契约（外层 MainActivityScaffold 不施加 innerPadding、不消费窗口 inset）：
 * 顶栏背景自绘到状态栏下、顶栏内容在状态栏下留白均由 [HanimeTopAppBar] 完成，因此
 * content 收到的 [PaddingValues].top 已含状态栏与顶栏高度；底部导航栏留白同理由本
 * Scaffold 的 contentWindowInsets 计入 [PaddingValues].bottom。调用方只需把这个
 * PaddingValues 折进内容根或滚动节点的 contentPadding，不要再手写系统栏 padding。
 */
@Composable
fun HanimeScaffold(
    modifier: Modifier = Modifier,
    title: String = "",
    onBack: (() -> Unit)?,
    subtitle: (@Composable () -> Unit)? = null,
    titleContent: (@Composable () -> Unit)? = null,
    actions: @Composable () -> Unit = {},
    scrollBehavior: ScrollBehavior? = null,
    // Settings 根页这类不需要顶栏的页面置为 false：顶栏槽为空时 Miuix Scaffold 把
    // contentWindowInsets.top 直接作为 content 的 innerPadding.top，也就是只剩状态栏高度
    showTopBar: Boolean = true,
    floatingActionButton: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val surfaceColor = MiuixTheme.colorScheme.surface
    val topBarBackdrop = if (showTopBar && isLiveBlurShaderSupported()) {
        rememberLayerBackdrop(backgroundColor = surfaceColor)
    } else {
        null
    }
    Scaffold(
        modifier = modifier,
        topBar = {
            if (showTopBar) {
                HanimeTopAppBar(
                    title = title,
                    onBack = onBack,
                    subtitle = subtitle,
                    titleContent = titleContent,
                    actions = actions,
                    scrollBehavior = scrollBehavior,
                    backdrop = topBarBackdrop,
                )
            }
        },
        floatingActionButton = floatingActionButton,
        containerColor = surfaceColor,
        content = { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (topBarBackdrop != null) {
                            Modifier.layerBackdrop(topBarBackdrop)
                        } else {
                            Modifier
                        }
                    )
                    .background(surfaceColor),
            ) {
                content(innerPadding)
            }
        },
    )
}

@Preview
@Composable
private fun HanimeScaffoldPreview() {
    ComponentPreview {
        HanimeScaffold(
            title = "组件标题",
            subtitle = {
                Text(
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onBackgroundVariant,
                    text = "副标题"
                )
            },
            onBack = {},
            actions = {
                HanimeIconButton(onClick = { }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_baseline_play_arrow_24),
                        contentDescription = stringResource(R.string.start_all),
                    )
                }
                HanimeIconButton(onClick = { }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_baseline_pause_24),
                        contentDescription = stringResource(R.string.pause_all),
                    )
                }
            }
        ) {
            EmptyContent("空空的")
        }
    }
}
