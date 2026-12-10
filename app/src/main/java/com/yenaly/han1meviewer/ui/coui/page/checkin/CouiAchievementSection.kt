// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.checkin

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.entity.CheckInType
import com.yenaly.han1meviewer.ui.checkin.model.EXTRA_ACHIEVEMENT_DISPLAY_COUNT
import com.yenaly.han1meviewer.ui.checkin.model.STATS_TYPE_DISPLAY_COUNT
import com.yenaly.han1meviewer.ui.checkin.model.buildExtraAchievementRules
import com.yenaly.han1meviewer.ui.checkin.model.buildMainAchievementRules
import com.yenaly.han1meviewer.ui.checkin.model.evaluateExtraAchievements
import com.yenaly.han1meviewer.ui.checkin.model.evaluateMainAchievements
import com.yenaly.han1meviewer.ui.checkin.viewmodel.MonthlyStats
import com.yenaly.han1meviewer.ui.coui.component.CouiCard
import com.yenaly.han1meviewer.ui.coui.component.CouiDimens
import com.yenaly.han1meviewer.ui.checkin.screen.typeEmoji
import java.time.LocalDate
import java.time.YearMonth

/**
 * COUI 成就展示区域。
 *
 * 判定规则与文案构建沿用 HyperOS 版的纯逻辑（主成就/附加成就规则表），
 * 只把卡片与排版换成 COUI：主成就强调卡、类型统计小卡与附加成就小卡。
 */
@Composable
fun CouiAchievementSection(
    modifier: Modifier = Modifier,
    checkedDays: Int,
    monthlyTotal: Int,
    bestStreak: Int,
    stats: MonthlyStats,
    todayCount: Int = 0,
    yearMonth: YearMonth = YearMonth.now(),
    onNavigateToVideo: (String) -> Unit = {},
) {
    val scheme = CouiTheme.colorScheme
    val today = LocalDate.now()
    val isSinglesDay =
        today.monthValue == 11 && today.dayOfMonth == 11 && yearMonth.monthValue == 11 && todayCount == 0

    AnimatedVisibility(
        visible = checkedDays > 0 || isSinglesDay,
        enter = fadeIn() + slideInVertically(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(CouiDimens.Space8)) {
            if (isSinglesDay) {
                CouiCard(Modifier.fillMaxWidth()) {
                    CouiText(
                        text = stringResource(R.string.egg_singles),
                        kind = CouiTextKind.ItemTitle,
                        color = scheme.accent,
                        modifier = Modifier.padding(CouiDimens.Space4),
                    )
                }
            }

            CouiCard(Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val formattedTitles = mapOf(
                        "legend" to stringResource(R.string.legend_title),
                        "champion" to stringResource(R.string.champion_title),
                        "nice" to stringResource(R.string.nice_title),
                        "onFire" to stringResource(R.string.on_fire_title),
                        "great" to stringResource(R.string.great_title),
                        "weekStreak" to stringResource(R.string.week_streak_title),
                        "streak" to stringResource(R.string.streak_title),
                    )

                    val formattedSubs = mapOf(
                        "god" to stringResource(R.string.egg_god, monthlyTotal),
                        "top" to stringResource(R.string.achievement_desc_top, monthlyTotal),
                        "nice" to stringResource(R.string.egg_nice, monthlyTotal),
                        "days" to stringResource(R.string.achievement_desc_days, checkedDays),
                        "streak" to stringResource(R.string.achievement_desc_streak, bestStreak),
                    )

                    val mainRules = buildMainAchievementRules(
                        checkedDays = checkedDays,
                        monthlyTotal = monthlyTotal,
                        bestStreak = bestStreak,
                        formattedTitles = formattedTitles,
                        formattedSubs = formattedSubs,
                    )

                    val mainAchievements = evaluateMainAchievements(
                        rules = mainRules,
                        checkedDays = checkedDays,
                        monthlyTotal = monthlyTotal,
                        bestStreak = bestStreak,
                        defaultTitle = stringResource(R.string.keep_going_title),
                        defaultSubtitle = stringResource(R.string.achievement_desc_keep),
                    )

                    mainAchievements.forEachIndexed { index, achievement ->
                        if (index > 0) {
                            Spacer(Modifier.height(CouiDimens.Space8))
                        }
                        CouiEmoji(text = achievement.emoji, size = 36)
                        Spacer(Modifier.height(CouiDimens.Space4))
                        CouiText(
                            text = achievement.title,
                            kind = CouiTextKind.ItemTitle,
                            color = scheme.onSurface,
                        )
                        CouiText(
                            text = achievement.subtitle,
                            kind = CouiTextKind.ItemSummary,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (stats.typeCounts.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(CouiDimens.Space8),
                ) {
                    stats.typeCounts.entries
                        .sortedByDescending { it.value }
                        .take(STATS_TYPE_DISPLAY_COUNT)
                        .forEach { (type, count) ->
                            CouiAchievementMiniCard(
                                emoji = typeEmoji(type),
                                value = count.toString(),
                                label = stringResource(
                                    CheckInType.fromDisplayName(type).displayNameRes
                                ),
                                modifier = Modifier.weight(1f),
                            )
                        }
                }
            }

            val formattedLabels = mapOf(
                "dishVariety" to stringResource(R.string.ach_dish_variety),
                "topDish" to stringResource(R.string.ach_top_dish),
                "multiType" to stringResource(R.string.ach_multi_type),
                "nightOwl" to stringResource(R.string.ach_night_owl),
                "morning" to stringResource(R.string.ach_morning),
                "scholar" to stringResource(R.string.ach_scholar),
                "sixTimes" to stringResource(R.string.sex_times),
            )
            val formattedValues = mapOf(
                "uniqueDishes" to stringResource(R.string.ach_value_kinds, stats.uniqueDishes),
                "topDish" to stringResource(R.string.ach_value_times, stats.topDishCount),
                "maxDailyTypes" to stringResource(R.string.ach_value_kinds, stats.maxDailyTypes),
                "nightOwl" to stringResource(R.string.ach_value_hour_range, "22~02"),
                "morning" to stringResource(R.string.ach_value_hour_range, "05~10"),
            )
            val extraRules = buildExtraAchievementRules(
                stats = stats,
                formattedLabels = formattedLabels,
                formattedValues = formattedValues,
            )
            val extraAchievements = evaluateExtraAchievements(
                rules = extraRules,
                stats = stats,
                maxCount = EXTRA_ACHIEVEMENT_DISPLAY_COUNT,
            )
            if (extraAchievements.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(CouiDimens.Space8),
                ) {
                    extraAchievements.forEach { ach ->
                        CouiAchievementMiniCard(
                            emoji = ach.emoji,
                            value = ach.title,
                            label = ach.subtitle,
                            onClick = if (ach.videoCode.isNotEmpty()) {
                                { onNavigateToVideo(ach.videoCode) }
                            } else {
                                null
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

/**
 * COUI 小成就卡片：emoji + 数值 + 说明，可点击时整卡作为按钮。
 *
 * @param emoji 成就图标 emoji
 * @param value 成就数值
 * @param label 成就描述
 * @param modifier 修饰符
 * @param onClick 点击回调，为空时不可点
 */
@Composable
fun CouiAchievementMiniCard(
    modifier: Modifier = Modifier,
    emoji: String,
    value: String,
    label: String,
    onClick: (() -> Unit)? = null,
) {
    CouiCard(modifier = modifier, onClick = onClick) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CouiEmoji(text = emoji, size = 22)
            CouiText(text = value, kind = CouiTextKind.ItemTitle, maxLines = 1)
            CouiText(
                text = label,
                kind = CouiTextKind.ItemSummary,
                color = CouiTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * 大号 emoji 文本。
 *
 * COUI [CouiText] 只接受语义排版预设、不支持字号参数，成就 emoji 需要独立字号，
 * 因此直接用 [BasicText] 并沿用当前主题的内容色。
 */
@Composable
private fun CouiEmoji(text: String, size: Int) {
    val color = CouiTheme.colorScheme.onSurface
    BasicText(
        text = text,
        style = TextStyle(fontSize = size.sp, color = color),
    )
}
