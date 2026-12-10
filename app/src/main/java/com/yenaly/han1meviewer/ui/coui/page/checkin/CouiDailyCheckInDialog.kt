// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.checkin

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.entity.CheckInRecordEntity
import com.yenaly.han1meviewer.logic.entity.CheckInType
import com.yenaly.han1meviewer.logic.entity.WatchHistoryEntity
import com.yenaly.han1meviewer.ui.checkin.model.CHECK_IN_GOD_EGG_THRESHOLD
import com.yenaly.han1meviewer.ui.checkin.model.CheckInEgg
import com.yenaly.han1meviewer.ui.checkin.model.SideDishCodec
import com.yenaly.han1meviewer.ui.checkin.model.checkInEggFor
import com.yenaly.han1meviewer.ui.coui.component.CouiCard
import com.yenaly.han1meviewer.ui.coui.component.CouiDimens
import com.yenaly.han1meviewer.ui.coui.component.CouiLoadingState
import com.yenaly.han1meviewer.ui.coui.component.CouiScaffold
import com.yenaly.han1meviewer.ui.coui.component.CouiTag
import com.yenaly.han1meviewer.ui.coui.component.CouiTextField
import com.yenaly.han1meviewer.util.time.formatLocalizedFullDate
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * COUI 打卡录入弹窗：日期标题、已有记录列表与新增表单。
 *
 * 交互契约与 HyperOS 版一致，外观使用 COUI 卡片、标签与胶囊按钮；
 * COUI-Kit 未提供行内输入框，表单输入按库内 InputDialog 的样式自行拼装
 * （强调色光标 + 容器底色）。
 */
@Composable
fun CouiCheckInDialog(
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
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CouiCard(Modifier.width(180.dp)) {
                    CouiLoadingState(
                        modifier = Modifier.fillMaxWidth().height(120.dp),
                        message = stringResource(R.string.loading),
                    )
                }
            }
        }
        return
    }

    val context = LocalContext.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        // 独立窗口页面：CouiScaffold 的顶栏自带 windowInsetsPadding(systemBars ∪ displayCutout)，
        // 返回的 padding top 已含状态栏高度，正文再让出这段 padding 即可，
        // 页面无需也不应再写 statusBarsPadding（同一子树重复让出只会得到 0）。
        CouiScaffold(
            modifier = Modifier.fillMaxSize().imePadding(),
            title = formatLocalizedFullDate(context, date),
            onBack = onDismiss,
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = CouiDimens.Space16),
                verticalArrangement = Arrangement.spacedBy(CouiDimens.Space12),
            ) {
                if (existingRecords.isNotEmpty()) {
                    CouiText(
                        text = stringResource(R.string.dialog_existing_records),
                        kind = CouiTextKind.GroupTitle,
                        modifier = Modifier.padding(top = CouiDimens.Space8),
                    )
                    existingRecords.forEachIndexed { index, record ->
                        CouiExistingRecordItem(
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
                            },
                        )
                    }
                }

                if (todayCount < CheckInMaxPerDay) {
                    val eggSex = stringResource(R.string.egg_three)
                    val eggNine = stringResource(R.string.egg_four)
                    val eggGod =
                        stringResource(R.string.egg_god, CHECK_IN_GOD_EGG_THRESHOLD)
                    val eggRoundTemplate = stringResource(R.string.egg_round)
                    CouiAddCheckInForm(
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
                } else {
                    CouiText(
                        text = stringResource(R.string.dialog_max_reached),
                        kind = CouiTextKind.ItemSummary,
                        color = CouiTheme.colorScheme.accent,
                        modifier = Modifier.padding(vertical = CouiDimens.Space8),
                    )
                }

                Spacer(Modifier.height(CouiDimens.Space16))
            }
        }
    }
}

/** 每日最大打卡次数，与 HyperOS 页一致。 */
private const val CheckInMaxPerDay = 20

/** 新增打卡表单：类型标签、配菜、最近观看与感想。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CouiAddCheckInForm(
    watchHistory: List<WatchHistoryEntity>,
    onNavigateToVideo: (String) -> Unit,
    onAddRecord: (String, String, String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedType by remember { mutableStateOf(CheckInType.MASTURBATION) }
    val sideDishes = remember { mutableStateListOf<String>() }
    var sideDishInput by remember { mutableStateOf("") }
    var feeling by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(CouiDimens.Space8)) {
        CouiText(text = stringResource(R.string.dialog_type_label), kind = CouiTextKind.GroupTitle)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(CouiDimens.Space8),
            verticalArrangement = Arrangement.spacedBy(CouiDimens.Space4),
        ) {
            CheckInType.entries.forEach { type ->
                CouiTag(
                    text = stringResource(type.displayNameRes),
                    selected = selectedType == type,
                    onClick = { selectedType = type },
                )
            }
        }

        CouiText(
            text = stringResource(R.string.dialog_sidedish_label),
            kind = CouiTextKind.GroupTitle,
            modifier = Modifier.padding(top = CouiDimens.Space4),
        )

        if (sideDishes.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(CouiDimens.Space6),
                verticalArrangement = Arrangement.spacedBy(CouiDimens.Space4),
            ) {
                sideDishes.forEach { dish ->
                    CouiTag(
                        text = SideDishCodec.titleOf(dish),
                        selected = true,
                        onClick = { sideDishes.remove(dish) },
                    )
                }
            }
        }

        if (sideDishes.size < 5) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CouiTextField(
                    value = sideDishInput,
                    onValueChange = { sideDishInput = it },
                    placeholder = stringResource(R.string.dialog_sidedish_hint),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(CouiDimens.Space8))
                CouiTextButton(
                    text = stringResource(R.string.add),
                    enabled = sideDishInput.trim().isNotEmpty() && sideDishes.size < 5,
                    onClick = {
                        val trimmed = sideDishInput.trim()
                        if (trimmed.isNotEmpty() && sideDishes.none { SideDishCodec.titleOf(it) == trimmed }) {
                            sideDishes.add(SideDishCodec.item(trimmed))
                            sideDishInput = ""
                        }
                    },
                )
            }
        }

        if (watchHistory.isNotEmpty() && sideDishes.size < 5) {
            CouiText(
                text = stringResource(R.string.dialog_recent_watched),
                kind = CouiTextKind.GroupTitle,
                modifier = Modifier.padding(top = CouiDimens.Space4),
            )
            watchHistory.forEach { watch ->
                CouiWatchHistoryItem(
                    watch = watch,
                    onNavigateToVideo = { onNavigateToVideo(watch.videoCode) },
                    onAdd = {
                        if (sideDishes.none { SideDishCodec.titleOf(it) == watch.title } && sideDishes.size < 5) {
                            sideDishes.add(SideDishCodec.item(watch.title, watch.videoCode))
                        }
                    },
                )
            }
        }

        CouiText(
            text = stringResource(R.string.dialog_feeling_label),
            kind = CouiTextKind.GroupTitle,
            modifier = Modifier.padding(top = CouiDimens.Space4),
        )
        CouiTextField(
            value = feeling,
            onValueChange = { feeling = it },
            placeholder = stringResource(R.string.dialog_feeling_hint),
            singleLine = false,
            modifier = Modifier.fillMaxWidth().height(88.dp),
        )

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = CouiDimens.Space4),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CouiTextButton(text = stringResource(R.string.dialog_cancel), onClick = onDismiss)
            Spacer(Modifier.width(CouiDimens.Space8))
            CouiTextButton(
                text = stringResource(R.string.dialog_confirm),
                primary = true,
                onClick = {
                    onAddRecord(
                        LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")),
                        selectedType.storeName,
                        SideDishCodec.encode(sideDishes),
                        feeling,
                    )
                },
            )
        }
    }
}

/** 已有打卡记录项：序号、类型、时间、配菜封面/自定义配菜与感想。 */
@Composable
private fun CouiExistingRecordItem(
    index: Int,
    record: CheckInRecordEntity,
    coverUrlMap: Map<String, String>,
    onNavigateToVideo: (String) -> Unit,
    onDelete: () -> Unit,
) {
    val scheme = CouiTheme.colorScheme
    val sideDishItems = remember(record.sideDishes) {
        SideDishCodec.decode(record.sideDishes).map { item ->
            SideDishCodec.titleOf(item) to SideDishCodec.videoCodeOf(item)
        }
    }
    val coverItems = sideDishItems.filter { (_, code) -> code.isNotBlank() && coverUrlMap[code] != null }
    val customItems = sideDishItems.filter { (_, code) -> code.isBlank() || coverUrlMap[code] == null }

    CouiCard(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(CouiDimens.Space24)
                        .clip(CouiShape(CouiDimens.Space6, 3f))
                        .background(scheme.accent),
                    contentAlignment = Alignment.Center,
                ) {
                    CouiText(
                        text = index.toString(),
                        kind = CouiTextKind.ItemSummary,
                        color = scheme.onAccent,
                    )
                }
                Spacer(Modifier.width(CouiDimens.Space8))
                CouiTag(
                    text = stringResource(CheckInType.fromDisplayName(record.type).displayNameRes),
                    selected = false,
                )
                if (record.time.isNotBlank()) {
                    Spacer(Modifier.width(CouiDimens.Space6))
                    CouiText(
                        text = record.time,
                        kind = CouiTextKind.ItemSummary,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
            CouiIconAction(
                contentDescription = stringResource(R.string.delete),
                tint = scheme.onSurfaceVariant.copy(alpha = 0.6f),
                onClick = onDelete,
            )
        }

        if (coverItems.isNotEmpty()) {
            Spacer(Modifier.height(CouiDimens.Space8))
            Row(
                horizontalArrangement = Arrangement.spacedBy(CouiDimens.Space8),
                modifier = Modifier.fillMaxWidth(),
            ) {
                coverItems.forEach { (title, code) ->
                    val coverInteraction = remember(code) { MutableInteractionSource() }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f).widthIn(max = 140.dp),
                    ) {
                        AsyncImage(
                            model = coverUrlMap.getValue(code),
                            contentDescription = title,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 90.dp)
                                .clip(CouiShape(CouiDimens.Space8, 3f))
                                .couiButtonFeedback(CouiTheme.isDark, coverInteraction)
                                .clickable(
                                    interactionSource = coverInteraction,
                                    indication = null,
                                    role = Role.Button,
                                ) { onNavigateToVideo(code) },
                            contentScale = ContentScale.Crop,
                        )
                        Spacer(Modifier.height(CouiDimens.Space2))
                        CouiText(
                            text = title,
                            kind = CouiTextKind.ItemSummary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        if (customItems.isNotEmpty()) {
            Spacer(Modifier.height(CouiDimens.Space4))
            Column(verticalArrangement = Arrangement.spacedBy(CouiDimens.Space2)) {
                customItems.forEach { (title, code) ->
                    val hasVideoCode = code.isNotBlank()
                    val customInteraction = remember(code) { MutableInteractionSource() }
                    CouiText(
                        text = title,
                        kind = CouiTextKind.ItemSummary,
                        color = if (hasVideoCode) scheme.accent else scheme.onSurfaceVariant,
                        modifier = if (hasVideoCode) {
                            Modifier
                                .couiButtonFeedback(CouiTheme.isDark, customInteraction)
                                .clickable(
                                    interactionSource = customInteraction,
                                    indication = null,
                                    role = Role.Button,
                                ) { onNavigateToVideo(code) }
                        } else {
                            Modifier
                        },
                    )
                }
            }
        }

        if (record.feeling.isNotBlank()) {
            Spacer(Modifier.height(CouiDimens.Space6))
            CouiText(
                text = record.feeling,
                kind = CouiTextKind.ItemSummary,
                color = scheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CouiShape(CouiDimens.Space8, 3f))
                    .background(scheme.container)
                    .padding(CouiDimens.Space8),
            )
        }
    }
}

/** 最近观看条目：封面可跳转详情，右侧「添加配菜」。 */
@Composable
private fun CouiWatchHistoryItem(
    watch: WatchHistoryEntity,
    onNavigateToVideo: () -> Unit,
    onAdd: () -> Unit,
) {
    CouiCard(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val watchInteraction = remember { MutableInteractionSource() }
            AsyncImage(
                model = watch.coverUrl,
                contentDescription = watch.title,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CouiShape(CouiDimens.Space6, 3f))
                    .couiButtonFeedback(CouiTheme.isDark, watchInteraction)
                    .clickable(
                        interactionSource = watchInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = onNavigateToVideo,
                    ),
                contentScale = ContentScale.Crop,
            )
            Spacer(Modifier.width(CouiDimens.Space8))
            CouiText(
                text = watch.title,
                kind = CouiTextKind.ItemSummary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            CouiTextButton(
                text = stringResource(R.string.dialog_add_sidedish),
                onClick = onAdd,
            )
        }
    }
}

/** COUI 风格文字按钮：无底色普通态与强调色实心主按钮。 */
@Composable
private fun CouiTextButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    primary: Boolean = false,
) {
    val scheme = CouiTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val background = if (primary) scheme.accent else CouiTheme.colorScheme.container
    val contentColor = when {
        !enabled -> scheme.onSurfaceVariant.copy(alpha = 0.4f)
        primary -> scheme.onAccent
        else -> scheme.accent
    }
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = CouiDimens.MinTouchTarget, minHeight = CouiDimens.MinTouchTarget)
            .clip(CouiCapsuleShape)
            .background(background)
            .couiButtonFeedback(CouiTheme.isDark, interaction)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                enabled = enabled,
                onClick = onClick,
            )
            .padding(horizontal = CouiDimens.Space16, vertical = CouiDimens.Space8),
        contentAlignment = Alignment.Center,
    ) {
        CouiText(text = text, kind = CouiTextKind.ItemTitle, color = contentColor)
    }
}

/** COUI 风格图标按钮：透明底 + 胶囊按压反馈。 */
@Composable
private fun CouiIconAction(
    contentDescription: String,
    tint: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(CouiDimens.MinTouchTarget)
            .clip(CouiCapsuleShape)
            .couiButtonFeedback(CouiTheme.isDark, interaction)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = rememberVectorPainter(Icons.Filled.Close),
            contentDescription = contentDescription,
            modifier = Modifier.size(CouiDimens.Space18),
            colorFilter = ColorFilter.tint(tint),
        )
    }
}
