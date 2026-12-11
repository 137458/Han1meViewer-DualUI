// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.account

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.prefs.AppDataStore
import com.yenaly.han1meviewer.logic.prefs.Preferences
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.coui.component.CouiCard
import com.yenaly.han1meviewer.ui.coui.component.CouiDimens
import com.yenaly.han1meviewer.ui.coui.component.CouiGroupItemPosition
import com.yenaly.han1meviewer.ui.coui.component.CouiScaffold
import com.yenaly.han1meviewer.ui.coui.component.CouiSettingDivider
import com.yenaly.han1meviewer.ui.coui.component.CouiSettingGroup
import com.yenaly.han1meviewer.ui.coui.component.CouiSettingRow
import com.yenaly.han1meviewer.ui.coui.component.rememberCouiNavigator
import com.yenaly.han1meviewer.ui.main.LocalNavigationSuiteBottomInset
import com.yenaly.han1meviewer.ui.navigation.AccountRoute
import com.yenaly.han1meviewer.ui.navigation.CreatorCenterRoute
import com.yenaly.han1meviewer.ui.navigation.DailyCheckInRoute
import com.yenaly.han1meviewer.ui.navigation.ProfileRoute
import com.yenaly.han1meviewer.ui.navigation.settings.HomeSettingsRoute
import com.yenaly.han1meviewer.util.ext.findActivityOrNull

/**
 * 「我的」页的展示名映射：已登录但用户名为空时显示登录态占位文案。
 *
 * 抽成纯函数是为了脱离组合环境验证兜底分支（与 HyperOS [ProfileScreen] 的取值一致）。
 */
internal fun couiProfileDisplayName(
    username: String?,
    isLoggedIn: Boolean,
    loggedInPlaceholder: String,
    loggedOutPlaceholder: String,
): String = username?.takeIf { it.isNotBlank() }
    ?: if (isLoggedIn) loggedInPlaceholder else loggedOutPlaceholder

/**
 * 「我的」页 ColorOS 入口。
 *
 * 顶级 Tab 路由：底栏由 [MainActivity] 外壳提供，本页只画顶栏与内容。
 * 账号态与头像来自 [MainActivity] 持有的首页状态，站点名取当前基址，
 * 与 HyperOS 侧 [ProfileScreen] 的数据来源完全一致。
 */
@Composable
fun CouiProfileScreen(key: ProfileRoute) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivityOrNull<MainActivity>() }
    val navigator = rememberCouiNavigator()
    val isLoggedIn by AppDataStore.session.isLoggedIn.collectAsStateWithLifecycle()
    val homePageState = activity?.viewModel?.homePageFlow?.collectAsStateWithLifecycle()
    val avatarUrl = (homePageState?.value as? PageState.Success)?.info?.page?.avatarUrl
    val username = (homePageState?.value as? PageState.Success)?.info?.page?.username

    CouiProfileContent(
        isLoggedIn = isLoggedIn,
        avatarUrl = if (isLoggedIn) avatarUrl else null,
        username = if (isLoggedIn) username else null,
        currentSite = Preferences.baseUrl,
        onAccountClick = {
            if (isLoggedIn) navigator?.navigateSafely(AccountRoute) else activity?.gotoLoginActivity()
        },
        onAvatarLongClick = { activity?.requestLogout(closeCurrentPageOnConfirm = false) },
        onDailyCheckInClick = { navigator?.navigateSafely(DailyCheckInRoute) },
        onCreatorCenterClick = {
            if (isLoggedIn) {
                navigator?.navigateSafely(CreatorCenterRoute)
            } else {
                activity?.gotoLoginActivity()
            }
        },
        onSettingsClick = { navigator?.navigateSafely(HomeSettingsRoute) },
        onSwitchSiteClick = { activity?.requestSiteSwitch() },
    )
}

/**
 * 「我的」页无状态内容：账号卡片 + 快捷入口分组。
 *
 * @param isLoggedIn 是否已登录
 * @param avatarUrl 头像地址
 * @param username 用户名
 * @param currentSite 当前站点基址
 * @param onAccountClick 点击账号卡片
 * @param onAvatarLongClick 长按账号卡片（登出确认）
 * @param onDailyCheckInClick 每日打卡入口
 * @param onCreatorCenterClick 创作者中心入口
 * @param onSettingsClick 设置入口
 * @param onSwitchSiteClick 切换站点入口
 */
@Composable
fun CouiProfileContent(
    isLoggedIn: Boolean,
    avatarUrl: String?,
    username: String?,
    currentSite: String,
    onAccountClick: () -> Unit,
    onAvatarLongClick: () -> Unit,
    onDailyCheckInClick: () -> Unit,
    onCreatorCenterClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onSwitchSiteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val displayName = couiProfileDisplayName(
        username = username,
        isLoggedIn = isLoggedIn,
        loggedInPlaceholder = stringResource(R.string.not_logged_in),
        loggedOutPlaceholder = stringResource(R.string.login),
    )
    val scheme = CouiTheme.colorScheme

    CouiScaffold(title = stringResource(R.string.my_account)) { padding ->
        // 页面壳的 padding 折进滚动节点内侧（放在 verticalScroll 之后）：正文因此能滚到顶栏
        // 下方被顶栏模糊采样；外层不叠加 horizontal margin，由顶部卡片和 Group 各自的
        // CouiPageDefaults.horizontalMargin（16dp）对齐。
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    top = padding.calculateTopPadding() + CouiDimens.Space8,
                    bottom = padding.calculateBottomPadding() +
                        LocalNavigationSuiteBottomInset.current +
                        CouiDimens.PageBottomPadding,
                ),
            verticalArrangement = Arrangement.spacedBy(CouiDimens.Space16),
        ) {
            val accountCardInteraction = remember { MutableInteractionSource() }
            val logoutHint = stringResource(R.string.long_press_to_logout)
            CouiCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CouiDimens.PageHorizontalMargin)
                    .couiButtonFeedback(CouiTheme.isDark, accountCardInteraction)
                    .combinedClickable(
                        interactionSource = accountCardInteraction,
                        indication = null,
                        onClick = onAccountClick,
                        onLongClickLabel = logoutHint,
                        onLongClick = onAvatarLongClick,
                    ),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(
                        model = avatarUrl,
                        contentDescription = null,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop,
                        placeholder = painterResource(R.drawable.bg_default_header),
                        fallback = painterResource(R.drawable.bg_default_header),
                        error = painterResource(R.drawable.bg_default_header),
                    )
                    Spacer(Modifier.width(CouiDimens.Space16))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(CouiDimens.Space4),
                    ) {
                        Text(
                            text = stringResource(R.string.account_profile),
                            kind = CouiTextKind.ItemSummary,
                            color = scheme.onSurfaceVariant,
                        )
                        Text(
                            text = displayName,
                            kind = CouiTextKind.ItemTitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = currentSite,
                            kind = CouiTextKind.ItemSummary,
                            color = scheme.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (isLoggedIn) {
                            Text(
                                text = logoutHint,
                                kind = CouiTextKind.GroupFooter,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            CouiSettingGroup(title = stringResource(R.string.quick_entries)) {
                CouiSettingRow(
                    title = stringResource(R.string.has_mastur),
                    summary = stringResource(R.string.profile_check_in_desc),
                    groupPosition = CouiGroupItemPosition.First,
                    onClick = onDailyCheckInClick,
                )
                CouiSettingDivider()
                CouiSettingRow(
                    title = stringResource(R.string.creator_center),
                    summary = stringResource(R.string.profile_creator_center_desc),
                    groupPosition = CouiGroupItemPosition.Middle,
                    onClick = onCreatorCenterClick,
                )
                CouiSettingDivider()
                CouiSettingRow(
                    title = stringResource(R.string.settings),
                    summary = stringResource(R.string.profile_settings_desc),
                    groupPosition = CouiGroupItemPosition.Middle,
                    onClick = onSettingsClick,
                )
                CouiSettingDivider()
                CouiSettingRow(
                    title = stringResource(R.string.switch_site),
                    summary = currentSite,
                    groupPosition = CouiGroupItemPosition.Last,
                    onClick = onSwitchSiteClick,
                )
            }
        }
    }
}