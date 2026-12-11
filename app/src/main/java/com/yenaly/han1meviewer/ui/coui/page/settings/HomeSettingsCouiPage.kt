// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.itos.coui.icons.CouiIcons
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.component.layout.WindowWidthExpandedLowerBound
import com.yenaly.han1meviewer.ui.component.layout.rememberIsWidthAtLeast
import com.yenaly.han1meviewer.ui.coui.component.CouiCard
import com.yenaly.han1meviewer.ui.coui.component.CouiDimens
import com.yenaly.han1meviewer.ui.coui.component.CouiEmptyState
import com.yenaly.han1meviewer.ui.coui.component.CouiErrorState
import com.yenaly.han1meviewer.ui.coui.component.CouiMediaThumbShape
import com.yenaly.han1meviewer.ui.coui.component.CouiScaffold
import com.yenaly.han1meviewer.ui.coui.component.couiGoBack
import com.yenaly.han1meviewer.ui.coui.component.rememberCouiNavigator
import com.yenaly.han1meviewer.ui.main.LocalNavigationSuiteBottomInset
import com.yenaly.han1meviewer.ui.navigation.navigateSettingsCategoryDestination
import com.yenaly.han1meviewer.ui.navigation.navigateSettingsDestination
import com.yenaly.han1meviewer.ui.navigation.settings.AboutAppRoute
import com.yenaly.han1meviewer.ui.navigation.settings.HKeyframesRoute
import com.yenaly.han1meviewer.ui.navigation.settings.HomeSettingsRoute
import com.yenaly.han1meviewer.ui.navigation.settings.PlayerSettingsRoute
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsCategory
import com.yenaly.han1meviewer.ui.navigation.settings.SharedHKeyframesRoute
import com.yenaly.han1meviewer.ui.settings.SettingsCategoryRouteScreen
import com.yenaly.han1meviewer.util.ext.findActivityOrNull

/** 双栏设置左栏宽度：与 HyperOS SettingsNavHost 保持一致。 */
private val CouiSettingsListPaneWidth = 320.dp

/**
 * 设置首页（ColorOS 版）：一级分类卡片列表；宽屏（>= 840dp）展开为左右双栏。
 *
 * 走 A 路线：分类项只是「图标 + 标题 + 描述 + 箭头」，COUI 卡片即可完整表达，
 * 不必沿用 HyperOS 的 Material3 列表（那会把 M3 排版带进 ColorOS 页面）。
 */
@Composable
fun CouiHomeSettingsScreen(key: HomeSettingsRoute) {
    val navigator = rememberCouiNavigator()
    val useTwoPane = rememberIsWidthAtLeast(WindowWidthExpandedLowerBound)
    val activity = LocalContext.current.findActivityOrNull<MainActivity>()
    var selectedCategoryKey by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedCategory = selectedCategoryKey?.let { SettingsCategory.fromKey(it) }

    CouiScaffold(
        title = if (useTwoPane && selectedCategory != null) {
            stringResource(selectedCategory.titleRes)
        } else {
            stringResource(R.string.settings)
        },
        onBack = { navigator.couiGoBack() },
    ) { padding ->
        if (useTwoPane) {
            // 双栏是两栏并排的页面版式：右栏是 HyperOS 分类正文（自带滚动节点与整块布局），
            // 无法把 padding 折进正文，因此整块 Row 保留 padding；双栏下顶栏无正文采样对象属预期。
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                CouiHomeSettingsContent(
                    modifier = Modifier
                        .width(CouiSettingsListPaneWidth)
                        .fillMaxHeight(),
                    onOpenCategory = { category -> selectedCategoryKey = category.key },
                )
                Box(
                    modifier = Modifier
                        .width(CouiDimens.Space1)
                        .fillMaxHeight()
                        .background(CouiTheme.colorScheme.outlineVariant),
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    when {
                        selectedCategory == null -> CouiEmptyState(
                            hint = stringResource(R.string.settings_select_category_hint),
                            subHint = stringResource(R.string.settings_pane_subtitle),
                        )

                        selectedCategory == SettingsCategory.Keyframes -> CouiHKeyframeSettingsPane(
                            navigator = navigator,
                        )

                        activity == null -> CouiErrorState(
                            message = stringResource(R.string.settings_requires_host_activity),
                        )

                        else -> SettingsCategoryRouteScreen(
                            category = selectedCategory,
                            activity = activity,
                            onNavigateToPlayerSettings = {
                                navigator?.navigateSettingsDestination(PlayerSettingsRoute)
                            },
                            onNavigateToHKeyframes = {
                                navigator?.navigateSettingsDestination(HKeyframesRoute)
                            },
                            onNavigateToSharedHKeyframes = {
                                navigator?.navigateSettingsDestination(SharedHKeyframesRoute)
                            },
                            onNavigateToAboutPage = {
                                navigator?.navigateSettingsDestination(AboutAppRoute)
                            },
                        )
                    }
                }
            }
        } else {
            CouiHomeSettingsContent(
                // 单栏把页面壳的 padding 折进列表 contentPadding，正文才能滚到顶栏下方。
                contentPadding = PaddingValues(
                    start = CouiDimens.PageHorizontalMargin,
                    end = CouiDimens.PageHorizontalMargin,
                    top = padding.calculateTopPadding() + CouiPageDefaults.categoryTopSpacing,
                    bottom = padding.calculateBottomPadding() +
                        LocalNavigationSuiteBottomInset.current +
                        CouiDimens.PageBottomPadding,
                ),
                onOpenCategory = { category ->
                    // 与 MainNavHost:289 一致：分类切换走 navigateSettingsCategoryDestination，
                    // 复制 HyperOS 分支的导航语义（保留设置首页、替换其上分类页）。
                    navigator?.navigateSettingsCategoryDestination(category)
                },
            )
        }
    }
}

/** 无状态分类列表：只吃分类枚举与回调，供 P4H-1 截图与回归。 */
@Composable
fun CouiHomeSettingsContent(
    onOpenCategory: (SettingsCategory) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(
        start = CouiDimens.PageHorizontalMargin,
        end = CouiDimens.PageHorizontalMargin,
        top = CouiPageDefaults.categoryTopSpacing,
        bottom = CouiDimens.PageBottomPadding,
    ),
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(CouiDimens.Space12),
        enableItemAnimation = false,
    ) {
        items(SettingsCategory.entries, key = { it.key }) { category ->
            CouiCard(onClick = { onOpenCategory(category) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(CouiDimens.Space40)
                            .clip(CouiMediaThumbShape)
                            .background(CouiTheme.colorScheme.container),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(category.iconRes),
                            contentDescription = null,
                            modifier = Modifier.size(CouiDimens.Space24),
                            colorFilter = ColorFilter.tint(CouiTheme.colorScheme.accent),
                        )
                    }
                    Spacer(Modifier.width(CouiDimens.Space12))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = stringResource(category.titleRes), kind = CouiTextKind.ItemTitle)
                        Text(
                            text = stringResource(category.descriptionRes),
                            kind = CouiTextKind.ItemSummary,
                            color = CouiTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    // 分类项末端箭头：COUI 未提供箭头图标，复用主题图标的 Back 旋转 180°。
                    Image(
                        imageVector = CouiIcons.Filled.Next,
                        contentDescription = null,
                        modifier = Modifier.size(CouiDimens.Space20),
                        colorFilter = ColorFilter.tint(CouiTheme.colorScheme.onSurfaceVariant),
                    )
                }
            }
        }
    }
}
