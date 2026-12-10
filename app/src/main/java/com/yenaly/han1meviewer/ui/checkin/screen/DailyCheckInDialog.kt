package com.yenaly.han1meviewer.ui.checkin.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.entity.CheckInRecordEntity
import com.yenaly.han1meviewer.logic.entity.WatchHistoryEntity
import com.yenaly.han1meviewer.ui.checkin.model.CHECK_IN_GOD_EGG_THRESHOLD
import com.yenaly.han1meviewer.ui.checkin.model.CHECK_IN_MAX_PER_DAY
import com.yenaly.han1meviewer.ui.checkin.model.CheckInEgg
import com.yenaly.han1meviewer.ui.checkin.model.checkInEggFor
import com.yenaly.han1meviewer.ui.component.button.HanimeIconButton
import com.yenaly.han1meviewer.util.time.formatLocalizedFullDate
import java.time.LocalDate
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 打卡弹窗。展示历史记录、添加新记录的表单。
 *
 *
 * @param date 打卡日期
 * @param onLoadRecords 加载该日期已有记录的回调
 * @param onLoadWatchHistory 加载最近观看历史的回调
 * @param onLoadSideDishCoverMap 加载配菜视频封面映射的回调
 * @param onGetCountByDate 查询该日期打卡次数的回调
 * @param onAddRecord 新增打卡记录的回调
 * @param onDeleteRecord 删除单条记录的回调
 * @param onNavigateToVideo 跳转到视频详情的回调
 * @param onEasterEgg 触发彩蛋文字的回调
 * @param onDismiss 关闭弹窗的回调
 */
@Composable
fun CheckInDialog(
    date: LocalDate,
    onLoadRecords: (LocalDate, (List<CheckInRecordEntity>) -> Unit) -> Unit,
    onLoadWatchHistory: (Int, (List<WatchHistoryEntity>) -> Unit) -> Unit,
    onLoadSideDishCoverMap: (List<CheckInRecordEntity>, (Map<String, String>) -> Unit) -> Unit,
    onGetCountByDate: (LocalDate, (Int) -> Unit) -> Unit,
    onAddRecord: (LocalDate, String, String, String, String) -> Unit,
    onDeleteRecord: (CheckInRecordEntity, () -> Unit) -> Unit,
    onNavigateToVideo: (String) -> Unit,
    onEasterEgg: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var existingRecords by remember { mutableStateOf<List<CheckInRecordEntity>>(emptyList()) }
    var watchHistory by remember { mutableStateOf<List<WatchHistoryEntity>>(emptyList()) }
    var coverUrlMap by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var todayCount by remember { mutableIntStateOf(0) }
    var loaded by remember { mutableStateOf(false) }

    LaunchedEffect(date) {
        onLoadRecords(date) { records ->
            existingRecords = records
            onLoadSideDishCoverMap(records) { coverUrlMap = it }
        }
        onLoadWatchHistory(10) { watchHistory = it }
        onGetCountByDate(date) { todayCount = it; loaded = true }
    }

    if (!loaded) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Card(
                modifier = Modifier.width(180.dp),
                cornerRadius = 20.dp,
                insideMargin = PaddingValues(0.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    InfiniteProgressIndicator(color = MiuixTheme.colorScheme.primary)
                    Text(
                        text = stringResource(R.string.loading),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
        }
        return
    }

    val canAddMore = todayCount < CHECK_IN_MAX_PER_DAY
    val context = LocalContext.current

    Dialog(
        onDismissRequest = onDismiss,
        // 独立窗口 + 自行避让 IME：部分 ROM 的弹窗窗口不随键盘 resize，
        // 只靠窗口收缩会让输入框与确认按钮被键盘盖住。
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        )
    ) {
        Card(
            modifier = Modifier
                .imePadding()
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.85f),
            cornerRadius = 20.dp,
            insideMargin = PaddingValues(0.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = formatLocalizedFullDate(context, date),
                            style = MiuixTheme.textStyles.title3,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    HanimeIconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.close),
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                if (existingRecords.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.dialog_existing_records),
                        style = MiuixTheme.textStyles.subtitle,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp),
                    )
                    existingRecords.forEachIndexed { index, record ->
                        ExistingRecordItem(
                            index = index + 1,
                            record = record,
                            coverUrlMap = coverUrlMap,
                            onNavigateToVideo = onNavigateToVideo,
                            onDelete = {
                                onDeleteRecord(record) {
                                    onLoadRecords(date) { records ->
                                        existingRecords = records
                                        onLoadSideDishCoverMap(records) { coverUrlMap = it }
                                    }
                                    onGetCountByDate(date) { todayCount = it }
                                }
                            }
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(
                            horizontal = 16.dp,
                            vertical = 8.dp
                        )
                    )
                }

                if (canAddMore) {
                    val eggSex = stringResource(R.string.egg_three)
                    val eggNine = stringResource(R.string.egg_four)
                    val eggGod =
                        stringResource(R.string.egg_god, CHECK_IN_GOD_EGG_THRESHOLD)
                    val eggRoundTemplate = stringResource(R.string.egg_round)
                    AddCheckInForm(
                        watchHistory = watchHistory,
                        onNavigateToVideo = onNavigateToVideo,
                        onAddRecord = { time, type, sideDishes, feeling ->
                            // 插入是异步的，插入后再查次数会与插入协程竞争；
                            // 这里用打开弹窗时已加载的次数推算本次的累计次数。
                            val totalCount = todayCount + 1
                            onAddRecord(date, time, type, sideDishes, feeling)
                            when (checkInEggFor(totalCount)) {
                                CheckInEgg.THREE -> onEasterEgg(eggSex)
                                CheckInEgg.FOUR -> onEasterEgg(eggNine)
                                CheckInEgg.GOD -> onEasterEgg(eggGod)
                                CheckInEgg.ROUND ->
                                    onEasterEgg(eggRoundTemplate.format(totalCount))
                                CheckInEgg.NONE -> Unit
                            }
                            onDismiss()
                        },
                        onDismiss = onDismiss,
                    )
                } else if (todayCount >= CHECK_IN_MAX_PER_DAY) {
                    Text(
                        text = stringResource(R.string.dialog_max_reached),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.error,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }
    }
}
