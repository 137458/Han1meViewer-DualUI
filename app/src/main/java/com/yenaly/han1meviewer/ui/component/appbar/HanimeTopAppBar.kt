package com.yenaly.han1meviewer.ui.component.appbar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import top.yukonga.miuix.kmp.basic.Icon
import com.yenaly.han1meviewer.ui.component.button.HanimeIconButton
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBarDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 应用顶栏，双皮肤共用同一套 Miuix 实现。
 *
 * Miuix 的 TopAppBar/SmallTopAppBar 提供 String 类型的 title/subtitle 与 bottomContent 插槽，
 * 但没有可交互的 titleContent 插槽（下拉菜单这类标题无法表达），因此这里用 Miuix 的基础件
 * （Row/Text/IconButton）配 Miuix 的顶栏度量常量自行组行；两套皮肤只是色板不同，结构完全一致。
 *
 * 插槽语义：titleContent 优先（需要交互的标题，如月份下拉），其次 title + subtitle 两行，
 * 最后单行 title。
 */
@Composable
fun HanimeTopAppBar(
    modifier: Modifier = Modifier,
    title: String = "",
    onBack: (() -> Unit)?,
    subtitle: (@Composable () -> Unit)? = null,
    titleContent: (@Composable () -> Unit)? = null,
    actions: @Composable () -> Unit = {},
    scrollBehavior: ScrollBehavior? = null,
) {
    HanimeAppBarSurface(modifier = modifier, scrollBehavior = scrollBehavior) {
        // 顶栏自身也挂滚动连接，保证 contentOffset 有来源
        val scrollModifier = if (scrollBehavior != null) {
            Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
        } else {
            Modifier
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(scrollModifier)
                .windowInsetsPadding(WindowInsets.statusBars)
                // 不写死高度：两行标题（title + subtitle）比单行高，写死 52dp 会裁掉副标题
                .heightIn(min = TopAppBarDefaults.CollapsedHeight)
                .padding(
                    start = if (onBack != null) {
                        TopAppBarDefaults.NavigationIconPadding / 2
                    } else {
                        TopAppBarDefaults.TitlePadding
                    },
                    end = TopAppBarDefaults.ActionIconPadding,
                    top = 4.dp,
                    bottom = 4.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                HanimeIconButton(onClick = onBack) {
                    Icon(
                        painter = painterResource(R.drawable.ic_baseline_arrow_back_24),
                        contentDescription = stringResource(R.string.back),
                    )
                }
                Spacer(modifier = Modifier.width(TopAppBarDefaults.TitleControlSpacing))
            }
            Box(modifier = Modifier.weight(1f)) {
                when {
                    // 需要下拉菜单等交互的标题（如 Getchu 月份选择）走这里
                    titleContent != null -> titleContent()
                    subtitle != null -> Column {
                        HanimeAppBarTitleText(title)
                        subtitle()
                    }

                    else -> HanimeAppBarTitleText(title)
                }
            }
            actions()
        }
    }
}

@Composable
private fun HanimeAppBarTitleText(text: String) {
    Text(
        text = text,
        style = MiuixTheme.textStyles.title3,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
