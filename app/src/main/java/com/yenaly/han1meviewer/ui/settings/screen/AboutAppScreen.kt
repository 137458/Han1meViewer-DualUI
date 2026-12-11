package com.yenaly.han1meviewer.ui.settings.screen

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.BuildConfig
import com.yenaly.han1meviewer.constant.HA1_GITHUB_FORUM_URL
import com.yenaly.han1meviewer.constant.HA1_GITHUB_ISSUE_URL
import com.yenaly.han1meviewer.constant.HA1_GITHUB_URL
import com.yenaly.han1meviewer.logic.prefs.Preferences
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.feedback.GlobalToasts
import com.yenaly.han1meviewer.ui.component.settings.SettingInfoItem
import com.yenaly.han1meviewer.ui.component.settings.SettingNavigationItem
import com.yenaly.han1meviewer.ui.component.settings.SettingsGroupTitle
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyColumn
import com.yenaly.han1meviewer.ui.navigation.settings.rememberSettingsListContentPadding
import com.yenaly.han1meviewer.ui.theme.SpacingMedium
import com.yenaly.han1meviewer.util.ext.browse
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.time.Duration.Companion.milliseconds

private const val EASTER_EGG_TAP_COUNT = 7

/**
 * 设置 -> 关于 -> 关于 页面。
 *
 * 展示版本、构建、运行环境和项目入口。
 * 连续点击顶部应用信息卡片 7 次会触发暂时占位的彩蛋 Toast。
 */
@Composable
fun AboutAppScreen() {
    val context = LocalContext.current
    var easterEggTapCount by remember { mutableIntStateOf(0) }
    val easterEggToast = stringResource(R.string.about_easter_egg_toast)
    // 构建类型是 BuildConfig 里的英文标识，需要映射成本地化文案（T-e-34）
    val buildTypeDisplay = when (BuildConfig.BUILD_TYPE) {
        "debug" -> stringResource(R.string.settings_audit_build_type_debug)
        "release" -> stringResource(R.string.settings_audit_build_type_release)
        else -> BuildConfig.BUILD_TYPE
    }

    LaunchedEffect(easterEggTapCount) {
        if (easterEggTapCount in 1 until EASTER_EGG_TAP_COUNT) {
            delay(2_000.milliseconds)
            easterEggTapCount = 0
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = rememberSettingsListContentPadding(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item {
            AboutHeaderCard(
                modifier = Modifier.padding(horizontal = SpacingMedium),
                onClick = {
                    easterEggTapCount++
                    if (easterEggTapCount >= EASTER_EGG_TAP_COUNT) {
                        easterEggTapCount = 0
                        GlobalToasts.show(
                            easterEggToast,
                            level = GlobalToasts.ToastLevel.INFO,
                        )
                    }
                },
            )
        }

        item { SettingsGroupTitle(stringResource(R.string.about_app_info)) }
        item {
            SettingInfoItem(
                title = stringResource(R.string.about_build_type),
                valueText = buildTypeDisplay,
                iconRes = R.drawable.baseline_custom_24,
            )
        }
        if (BuildConfig.COMMIT_SHA.isNotBlank()) {
            item {
                SettingInfoItem(
                    title = stringResource(R.string.about_build_commit),
                    valueText = BuildConfig.COMMIT_SHA.take(7),
                    iconRes = R.drawable.baseline_git_merge_24,
                )
            }
        }
        item {
            SettingInfoItem(
                title = stringResource(R.string.about_package_name),
                valueText = context.packageName,
                iconRes = R.drawable.ic_baseline_info_24,
            )
        }
        item {
            SettingInfoItem(
                title = stringResource(R.string.about_current_site),
                valueText = Preferences.baseUrl,
                iconRes = R.drawable.baseline_domain_24,
            )
        }
        item {
            SettingInfoItem(
                title = stringResource(R.string.about_android_version),
                valueText = "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                iconRes = R.drawable.baseline_android_24,
            )
        }
        item {
            SettingInfoItem(
                title = stringResource(R.string.about_device_model),
                valueText = listOf(Build.MANUFACTURER, Build.MODEL)
                    .filter { it.isNotBlank() }
                    .joinToString(" "),
                iconRes = R.drawable.baseline_mobile_data_24,
            )
        }

        item { SettingsGroupTitle(stringResource(R.string.about_project_support)) }
        item {
            SettingNavigationItem(
                title = stringResource(R.string.about_github_repo),
                summary = stringResource(R.string.about_github_repo_summary),
                iconRes = R.drawable.ic_baseline_info_24,
                onClick = { context.browse(HA1_GITHUB_URL) },
            )
        }
        item {
            SettingNavigationItem(
                title = stringResource(R.string.submit_bug),
                summary = stringResource(R.string.submit_bug_summary),
                iconRes = R.drawable.baseline_bug_report_24,
                onClick = { context.browse(HA1_GITHUB_ISSUE_URL) },
            )
        }
        item {
            SettingNavigationItem(
                title = stringResource(R.string.forum),
                summary = stringResource(R.string.forum_summary),
                iconRes = R.drawable.baseline_forum_24,
                onClick = { context.browse(HA1_GITHUB_FORUM_URL) },
            )
        }

        item(key = "about_disclaimer_title") {
            SettingsGroupTitle(stringResource(R.string.about_disclaimer_title))
        }

        item(key = "about_disclaimer_group") {
            DisclaimerGroup(modifier = Modifier.padding(horizontal = SpacingMedium)) {
                DisclaimerRow(
                    icon = Icons.Rounded.Info,
                    title = stringResource(R.string.about_disclaimer_origin_title),
                    text = stringResource(R.string.about_disclaimer_origin),
                )
                HorizontalDivider(
                    modifier = Modifier.padding(start = 56.dp, end = 20.dp),
                    color = MiuixTheme.colorScheme.dividerLine.copy(alpha = 0.5f),
                )
                DisclaimerRow(
                    icon = Icons.Rounded.Lock,
                    title = stringResource(R.string.about_disclaimer_data_title),
                    text = stringResource(R.string.about_disclaimer_data),
                )
            }
        }

        item(key = "about_disclaimer_region") {
            HighlightDisclaimerCard(
                title = stringResource(R.string.about_disclaimer_region_title),
                text = stringResource(R.string.about_disclaimer_region),
                modifier = Modifier.padding(horizontal = SpacingMedium, vertical = SpacingMedium),
            )
        }

        item(key = "about_support_original") {
            AboutSupportNote(stringResource(R.string.about_support_original))
        }

        item(key = "about_last_updated") {
            Text(
                text = stringResource(
                    R.string.about_last_updated,
                    stringResource(R.string.about_last_updated_date),
                ),
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.7f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 28.dp, end = 28.dp, top = SpacingMedium),
            )
        }

        item(key = "about_thanks") {
            AboutThanks(stringResource(R.string.about_thanks))
        }
    }
}

@Composable
private fun AboutHeaderCard(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(CardDefaults.CornerRadius)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = MiuixTheme.colorScheme.primaryContainer,
        shadowElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_new),
                contentDescription = null,
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape),
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.hanime_app_name),
                    style = MiuixTheme.textStyles.title3,
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    text = stringResource(R.string.about_app_subtitle),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                )
                Text(
                    text = stringResource(
                        R.string.settings_audit_version_full,
                        BuildConfig.VERSION_NAME,
                        BuildConfig.VERSION_CODE,
                    ),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                )
            }
        }
    }
}
