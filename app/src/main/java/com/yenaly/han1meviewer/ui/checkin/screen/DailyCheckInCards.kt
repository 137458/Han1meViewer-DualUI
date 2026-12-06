package com.yenaly.han1meviewer.ui.checkin.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yenaly.han1meviewer.R
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.VerticalDivider
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 今日打卡卡片。
 *
 * @param today 今天的日期
 * @param count 今日已打卡次数
 * @param maxCount 每日最大打卡数
 * @param onCheckIn 打卡按钮回调
 * @param onClear 清除按钮回调
 * @param modifier 修饰符
 */
@Composable
fun TodayCheckInCard(
    modifier: Modifier = Modifier,
    today: LocalDate,
    count: Int,
    maxCount: Int = 20,
    onCheckIn: () -> Unit,
    onClear: () -> Unit,
) {
    val isMaxed = count >= maxCount
    Card(
        modifier = modifier.fillMaxWidth(),
        insideMargin = PaddingValues(0.dp),
        colors = CardDefaults.defaultColors(
            color = if (count > 0) MiuixTheme.colorScheme.primaryContainer
            else MiuixTheme.colorScheme.surfaceContainerHigh,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.DateRange,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(40.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = today.format(DateTimeFormatter.ofPattern("MM月dd日 EEEE")),
                    style = MiuixTheme.textStyles.headline2,
                    color = MiuixTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = if (count > 0) "${stringResource(R.string.today_checked)} $count/$maxCount ${
                        stringResource(
                            R.string.times
                        )
                    }"
                    else stringResource(R.string.not_checked_yet),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Button(
                    onClick = onCheckIn,
                    enabled = !isMaxed,
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (count > 0) stringResource(R.string.view_checkin) else stringResource(R.string.checkin),
                        style = MiuixTheme.textStyles.button,
                    )
                }
                if (count > 0) {
                    TextButton(
                        text = stringResource(R.string.clear_checkin),
                        onClick = onClear,
                        colors = ButtonDefaults.textButtonColors(
                            color = Color.Transparent,
                            textColor = MiuixTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.6f),
                        ),
                        textStyle = MiuixTheme.textStyles.footnote2,
                    )
                }
            }
        }
    }
}

/**
 * 月度统计卡片。
 *
 * @param checkedDays 已打卡天数
 * @param monthlyTotal 累计打卡次数
 * @param bestStreak 最佳连续天数
 * @param modifier 修饰符
 */
@Composable
fun StatsCard(
    checkedDays: Int,
    monthlyTotal: Int,
    bestStreak: Int,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        insideMargin = PaddingValues(0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatItem(
                icon = Icons.Filled.Star,
                label = stringResource(R.string.this_month_checkin),
                value = stringResource(R.string.days, checkedDays)
            )
            VerticalDivider(
                modifier = Modifier.height(48.dp),
                thickness = 1.dp,
            )
            StatItem(
                icon = Icons.Filled.Favorite,
                label = stringResource(R.string.has_cum_days),
                value = stringResource(R.string.counts, monthlyTotal)
            )
            VerticalDivider(
                modifier = Modifier.height(48.dp),
                thickness = 1.dp,
            )
            StatItem(
                icon = Icons.Filled.Favorite,
                label = stringResource(R.string.best_streak),
                value = "${bestStreak}${stringResource(R.string.day_unit)}"
            )
        }
    }
}

/**
 * 统计项组件，在 [StatsCard] 和报表中复用。
 *
 * @param icon 图标
 * @param label 标签文字
 * @param value 统计值
 */
@Composable
fun RowScope.StatItem(
    icon: ImageVector,
    label: String,
    value: String,
) {
    Column(
        modifier = Modifier.weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MiuixTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MiuixTheme.textStyles.headline2,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Preview
@Composable
private fun PreviewTodayCheckInCard() {
    TodayCheckInCard(
        today = LocalDate.now(),
        count = 3,
        onCheckIn = {},
        onClear = {},
    )
}

@Preview
@Composable
private fun PreviewStatsCard() {
    StatsCard(
        checkedDays = 15,
        monthlyTotal = 42,
        bestStreak = 7,
    )
}
