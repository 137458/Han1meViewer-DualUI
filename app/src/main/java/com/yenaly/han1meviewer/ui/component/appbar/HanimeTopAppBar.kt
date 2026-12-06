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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.skin.LocalUiSkin
import com.yenaly.han1meviewer.ui.skin.UiSkin
import top.yukonga.miuix.kmp.basic.Icon as MiuixIcon
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.basic.TopAppBarDefaults as MiuixTopAppBarDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 应用顶栏，按皮肤走两套实现。
 *
 * - [UiSkin.HYPEROS]：Miuix 壳层。Miuix 的 TopAppBar/SmallTopAppBar 只接受 String 标题，
 *   无法承载 titleContent/subtitle 这两个 @Composable 插槽，因此这里用 Miuix 的基础件
 *   （Surface/Text/IconButton）配 Miuix 的顶栏度量常量自行组行。
 * - [UiSkin.COLOROS]：保留原 Material3 TopAppBar，配色由 CouiSkinTheme 提供。
 *
 * 两个插槽语义在两条分支上完全一致：titleContent 优先（需要交互的标题，如月份下拉），
 * 其次 title + subtitle 两行，最后单行 title。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HanimeTopAppBar(
    modifier: Modifier = Modifier,
    title: String = "",
    onBack: (() -> Unit)?,
    subtitle: (@Composable () -> Unit)? = null,
    titleContent: (@Composable () -> Unit)? = null,
    actions: @Composable () -> Unit = {},
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    HanimeAppBarSurface(modifier = modifier, scrollBehavior = scrollBehavior) {
        when (LocalUiSkin.current) {
            UiSkin.COLOROS -> ColorOsTopAppBar(
                title = title,
                onBack = onBack,
                subtitle = subtitle,
                titleContent = titleContent,
                actions = actions,
                scrollBehavior = scrollBehavior,
            )

            UiSkin.HYPEROS -> HyperOsTopAppBar(
                title = title,
                onBack = onBack,
                subtitle = subtitle,
                titleContent = titleContent,
                actions = actions,
                scrollBehavior = scrollBehavior,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ColorOsTopAppBar(
    title: String,
    onBack: (() -> Unit)?,
    subtitle: (@Composable () -> Unit)?,
    titleContent: (@Composable () -> Unit)?,
    actions: @Composable () -> Unit,
    scrollBehavior: TopAppBarScrollBehavior?,
) {
    TopAppBar(
        colors = hanimeTopAppBarColors(),
        title = { HanimeAppBarTitle(title, subtitle, titleContent) },
        navigationIcon = {
            if (onBack != null) {
                FilledIconButton(onClick = onBack) {
                    Icon(
                        painter = painterResource(R.drawable.ic_baseline_arrow_back_24),
                        contentDescription = stringResource(R.string.back),
                    )
                }
            }
        },
        actions = { actions() },
        scrollBehavior = scrollBehavior,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HyperOsTopAppBar(
    title: String,
    onBack: (() -> Unit)?,
    subtitle: (@Composable () -> Unit)?,
    titleContent: (@Composable () -> Unit)?,
    actions: @Composable () -> Unit,
    scrollBehavior: TopAppBarScrollBehavior?,
) {
    // 与 M3 TopAppBar 一致：顶栏自身也挂滚动连接，保证 contentOffset 有来源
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
            .heightIn(min = MiuixTopAppBarDefaults.CollapsedHeight)
            .padding(
                start = if (onBack != null) {
                    MiuixTopAppBarDefaults.NavigationIconPadding / 2
                } else {
                    MiuixTopAppBarDefaults.TitlePadding
                },
                end = MiuixTopAppBarDefaults.ActionIconPadding,
                top = 4.dp,
                bottom = 4.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            MiuixIconButton(onClick = onBack) {
                MiuixIcon(
                    painter = painterResource(R.drawable.ic_baseline_arrow_back_24),
                    contentDescription = stringResource(R.string.back),
                )
            }
            Spacer(modifier = Modifier.width(MiuixTopAppBarDefaults.TitleControlSpacing))
        }
        Box(modifier = Modifier.weight(1f)) {
            when {
                // 需要下拉菜单等交互的标题（如 Getchu 月份选择）走这里
                titleContent != null -> titleContent()
                subtitle != null -> Column {
                    MiuixTitleText(title)
                    subtitle()
                }

                else -> MiuixTitleText(title)
            }
        }
        actions()
    }
}

/** 两套分支共用的标题/副标题插槽结构，避免两条分支的语义漂移。 */
@Composable
private fun HanimeAppBarTitle(
    title: String,
    subtitle: (@Composable () -> Unit)?,
    titleContent: (@Composable () -> Unit)?,
) {
    when {
        titleContent != null -> titleContent()
        subtitle != null -> Column {
            Text(text = title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            subtitle()
        }

        else -> Text(text = title, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun MiuixTitleText(text: String) {
    MiuixText(
        text = text,
        style = MiuixTheme.textStyles.title3,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
