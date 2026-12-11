package com.yenaly.han1meviewer.ui.account.screen

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.settings.ExpressiveEntryCard
import com.yenaly.han1meviewer.ui.component.appbar.HanimeScaffold
import com.yenaly.han1meviewer.ui.component.appbar.rememberPinnedAppBarScrollBehavior
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyVerticalGrid
import com.yenaly.han1meviewer.ui.main.LocalNavigationSuiteBottomInset
import com.yenaly.han1meviewer.ui.navigation.LocalTabReselectTick
import com.yenaly.han1meviewer.ui.theme.SpacingMedium
import top.yukonga.miuix.kmp.basic.Badge
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** “我的”页面快捷入口卡片的统一高度。 */
private val ProfileEntryCardHeight = 168.dp

/** 快捷入口卡片的最小宽度，同时保证窄屏下至少两列。 */
private val ProfileEntryCardMinWidth = 160.dp

/**
 * “我的”一级页面，承载账号、签到、创作中心和设置等入口。
 *
 * 页面使用 M3 Expressive 风格：顶部为账号信息大卡片，下方为自适应快捷入口网格。
 */
@Composable
fun ProfileScreen(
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
    val displayName = username?.takeIf { it.isNotBlank() }
        ?: stringResource(if (isLoggedIn) R.string.not_logged_in else R.string.login)

    val entries = listOf(
        ProfileEntry(
            icon = Icons.Filled.ThumbUp,
            title = stringResource(R.string.has_mastur),
            subtitle = stringResource(R.string.profile_check_in_desc),
            onClick = onDailyCheckInClick,
        ),
        ProfileEntry(
            icon = Icons.Filled.VideoCall,
            title = stringResource(R.string.creator_center),
            subtitle = stringResource(R.string.profile_creator_center_desc),
            onClick = onCreatorCenterClick,
        ),
        ProfileEntry(
            icon = Icons.Filled.Settings,
            title = stringResource(R.string.settings),
            subtitle = stringResource(R.string.profile_settings_desc),
            onClick = onSettingsClick,
        ),
        ProfileEntry(
            icon = Icons.Filled.SwapHoriz,
            title = stringResource(R.string.switch_site),
            subtitle = currentSite,
            onClick = onSwitchSiteClick,
        ),
    )

    val scrollBehavior = rememberPinnedAppBarScrollBehavior()
    HanimeScaffold(
        title = stringResource(R.string.my_account),
        onBack = null,
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        scrollBehavior = scrollBehavior,
    ) { paddingValues ->
        val gridState = rememberLazyGridState()
        // 重复点已选中的底栏「我的」时滚回顶部；首次组合不触发。
        val reselectTick = LocalTabReselectTick.current
        var lastReselectTick by rememberSaveable { mutableStateOf(reselectTick) }
        LaunchedEffect(reselectTick) {
            if (reselectTick != lastReselectTick) {
                lastReselectTick = reselectTick
                gridState.animateScrollToItem(0)
            }
        }
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val horizontalPadding = SpacingMedium
            val itemSpacing = SpacingMedium
            val columns = maxOf(
                2,
                ((maxWidth - horizontalPadding * 2 + itemSpacing) /
                        (ProfileEntryCardMinWidth + itemSpacing)).toInt(),
            )
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                modifier = Modifier.fillMaxSize(),
                state = gridState,
                contentPadding = PaddingValues(
                    start = horizontalPadding,
                    end = horizontalPadding,
                    top = paddingValues.calculateTopPadding() + SpacingMedium,
                    bottom = paddingValues.calculateBottomPadding() + LocalNavigationSuiteBottomInset.current + SpacingMedium,
                ),
                horizontalArrangement = Arrangement.spacedBy(itemSpacing),
                verticalArrangement = Arrangement.spacedBy(itemSpacing),
            ) {
                item(
                    key = "profile_header",
                    span = { GridItemSpan(maxLineSpan) },
                ) {
                    ProfileHeaderCard(
                        isLoggedIn = isLoggedIn,
                        avatarUrl = avatarUrl,
                        displayName = displayName,
                        currentSite = currentSite,
                        onClick = onAccountClick,
                        onLongClick = onAvatarLongClick,
                    )
                }
                item(
                    key = "profile_section",
                    span = { GridItemSpan(maxLineSpan) },
                ) {
                    Text(
                        text = stringResource(R.string.quick_entries),
                        style = MiuixTheme.textStyles.headline2,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 12.dp, bottom = 2.dp),
                    )
                }
                items(
                    items = entries,
                    key = { it.title },
                    span = { GridItemSpan(1) },
                ) { entry ->
                    ExpressiveEntryCard(
                        icon = entry.icon,
                        title = entry.title,
                        subtitle = entry.subtitle,
                        // 统一预留两行副标题并固定卡片高度，避免四个快捷入口大小不一致。
                        subtitleMinLines = 2,
                        modifier = Modifier.height(ProfileEntryCardHeight),
                        onClick = entry.onClick,
                    )
                }
            }
        }
    }
}

private data class ProfileEntry(
    val icon: ImageVector,
    val title: String,
    val subtitle: String? = null,
    val onClick: () -> Unit,
)

@Composable
private fun ProfileHeaderCard(
    isLoggedIn: Boolean,
    avatarUrl: String?,
    displayName: String,
    currentSite: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val shape = RoundedCornerShape(CardDefaults.CornerRadius)
    // 已登录态在副标题区与读屏动作说明同步提示长按登出
    val logoutHint = stringResource(R.string.long_press_to_logout)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .combinedClickable(
                onClick = onClick,
                onLongClickLabel = logoutHint,
                onLongClick = onLongClick,
            ),
        shape = shape,
        color = MiuixTheme.colorScheme.primaryContainer,
        shadowElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = MiuixTheme.colorScheme.surface,
                modifier = Modifier.size(76.dp),
            ) {
                AsyncImage(
                    model = avatarUrl,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop,
                    placeholder = painterResource(R.drawable.bg_default_header),
                    fallback = painterResource(R.drawable.bg_default_header),
                    error = painterResource(R.drawable.bg_default_header),
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(R.string.account_profile),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                )
                Text(
                    text = displayName,
                    style = MiuixTheme.textStyles.title4,
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                SiteBadge(text = currentSite)
                if (isLoggedIn) {
                    Text(
                        text = logoutHint,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
private fun SiteBadge(text: String) {
    Badge(
        containerColor = MiuixTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.08f),
        contentColor = MiuixTheme.colorScheme.onPrimaryContainer,
    ) {
        Text(
            text = text,
            style = MiuixTheme.textStyles.footnote1,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
