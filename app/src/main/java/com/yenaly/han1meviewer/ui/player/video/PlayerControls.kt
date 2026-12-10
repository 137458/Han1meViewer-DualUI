package com.yenaly.han1meviewer.ui.player.video

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Battery0Bar
import androidx.compose.material.icons.outlined.Battery2Bar
import androidx.compose.material.icons.outlined.Battery3Bar
import androidx.compose.material.icons.outlined.Battery4Bar
import androidx.compose.material.icons.outlined.Battery5Bar
import androidx.compose.material.icons.outlined.BatteryFull
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import kotlinx.coroutines.delay
import java.util.Date
import kotlin.time.Duration.Companion.milliseconds
import top.yukonga.miuix.kmp.basic.Icon
import com.yenaly.han1meviewer.ui.component.button.HanimeIconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 玻璃拟态背景容器（顶栏/底栏共享视觉）。
 */
@Composable
internal fun FrostedGlassBar(
    modifier: Modifier = Modifier,
    rounded: Int = 20,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(rounded.dp))
            .background(Color.Black.copy(alpha = 0.30f))
            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(rounded.dp)),
    ) {
        content()
    }
}

/**
 * 顶栏小胶囊按钮（🥵关键帧 / 倍速 / Anime4K）。
 *
 * @param onClick 点击回调，携带按钮的 [androidx.compose.ui.layout.LayoutCoordinates]
 * （供气泡弹窗定位锚点）
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CompactChip(
    text: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (androidx.compose.ui.layout.LayoutCoordinates) -> Unit = {},
    onLongClick: () -> Unit = {},
) {
    var chipCoords by remember {
        mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null)
    }
    Box(
        modifier = modifier
            // 胶囊本体只有文字 + 上下 5dp（约 28dp 高），全屏横握时点不中；
            // 触达区抬到 44dp，顶栏行高 56dp 内仍装得下
            .defaultMinSize(minHeight = 44.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (selected) {
                    MiuixTheme.colorScheme.primary.copy(alpha = 0.35f)
                } else {
                    Color.White.copy(alpha = 0.08f)
                }
            )
            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(10.dp))
            .onGloballyPositioned { chipCoords = it }
            .combinedClickable(onClick = { chipCoords?.let(onClick) }, onLongClick = onLongClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = Color.White.copy(alpha = 0.88f),
            style = MiuixTheme.textStyles.footnote1,
        )
    }
}

/**
 * 电量与系统时间的快照（全屏顶栏的指示器数据源）。
 *
 * 广播注册与 30 秒刷新只在 [rememberBatteryTimeInfo] 里维护一次：HyperOS 顶栏用
 * [BatteryTimeChip] 渲染，ColorOS 顶栏用同一份快照自绘，两套皮肤不各自注册广播。
 */
@Immutable
data class BatteryTimeInfo(
    /** 电量百分比；读取失败时为 -1。 */
    val batteryPct: Int,
    /** 已按系统时间格式化的当前时间。 */
    val timeText: String,
)

/**
 * 读取电量与时间快照。
 *
 * 电量经 [Context.ACTION_BATTERY_CHANGED] 广播刷新，时间每 30 秒刷新。
 */
@Composable
internal fun rememberBatteryTimeInfo(): BatteryTimeInfo {
    val context = LocalContext.current
    var batteryPct by remember { mutableIntStateOf(-1) }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action == Intent.ACTION_BATTERY_CHANGED) {
                    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                    if (level >= 0 && scale > 0) {
                        batteryPct = level * 100 / scale
                    }
                }
            }
        }
        // 初始读取一次
        val sticky = context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        if (sticky != null) {
            val level = sticky.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = sticky.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            if (level >= 0 && scale > 0) batteryPct = level * 100 / scale
        }
        onDispose { context.unregisterReceiver(receiver) }
    }

    var timeText by remember(context) { mutableStateOf(formatCurrentTime(context)) }
    LaunchedEffect(Unit) {
        while (true) {
            timeText = formatCurrentTime(context)
            delay(30_000.milliseconds)
        }
    }

    return BatteryTimeInfo(batteryPct = batteryPct, timeText = timeText)
}

/**
 * 电量 + 系统时间指示（HyperOS 全屏顶栏用）。
 */
@Composable
internal fun BatteryTimeChip(modifier: Modifier = Modifier) {
    val info = rememberBatteryTimeInfo()
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = batteryIcon(info.batteryPct),
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.72f),
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = info.timeText,
            color = Color.White.copy(alpha = 0.72f),
            style = MiuixTheme.textStyles.footnote2,
        )
    }
}

/**
 * 当前时间文本。
 *
 * 用系统时间格式（12 小时制区域显示 AM/PM），不再写死 24 小时制：
 * [android.text.format.DateFormat.getTimeFormat] 每次调用都会重读系统的
 * "24 小时制" 设置，因此 30 秒刷新一次就能跟上用户改设置。
 */
private fun formatCurrentTime(context: Context): String =
    android.text.format.DateFormat.getTimeFormat(context).format(Date())

private fun batteryIcon(pct: Int): ImageVector = when {
    pct >= 90 -> Icons.Outlined.BatteryFull
    pct >= 70 -> Icons.Outlined.Battery5Bar
    pct >= 50 -> Icons.Outlined.Battery4Bar
    pct >= 30 -> Icons.Outlined.Battery3Bar
    pct >= 15 -> Icons.Outlined.Battery2Bar
    else -> Icons.Outlined.Battery0Bar
}

/**
 * 播放器顶栏的渲染模型。
 *
 * 顶栏需要展示的状态与需要回调的动作投影成一份只读值，皮肤实现（HyperOS 的
 * [PlayerTopBar] / ColorOS 的 COUI 顶栏）只读它渲染外观，不持有播放器状态；
 * 播放、手势、全屏与分栏逻辑仍留在播放器与页面宿主内部。
 */
data class PlayerTopBarModel(
    val isFullscreen: Boolean,
    val title: String,
    val showHKeyframeButton: Boolean,
    val showSuperResolution: Boolean,
    val speedLabel: String,
    val superResLabel: String,
    val onBack: () -> Unit,
    val onGoHome: () -> Unit,
    val onSpeedClick: (androidx.compose.ui.layout.LayoutCoordinates) -> Unit,
    val onKeyframeClick: () -> Unit,
    val onKeyframeLongClick: () -> Unit,
    val onSuperResolutionClick: (androidx.compose.ui.layout.LayoutCoordinates) -> Unit,
)

/**
 * 播放器顶栏（HyperOS）。
 *
 * 全屏：返回 + 标题 +（🥵 / 倍速 / Anime4K）胶囊 + 电量时间；
 * 普通窗口：返回 + 回到首页（标题不展示，对齐旧版行为）。
 *
 * 倍速/超分点击回调携带按钮锚点坐标，供气泡弹窗定位。
 */
@Composable
internal fun PlayerTopBar(
    model: PlayerTopBarModel,
    modifier: Modifier = Modifier,
) {
    if (model.isFullscreen) {
        FrostedGlassBar(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HanimeIconButton(onClick = model.onBack, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringResource(R.string.back),
                        tint = Color.White,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = model.title,
                    color = Color.White.copy(alpha = 0.95f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MiuixTheme.textStyles.title4,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(10.dp))
                if (model.showHKeyframeButton) {
                    CompactChip(
                        text = "🥵",
                        onClick = { model.onKeyframeClick() },
                        onLongClick = model.onKeyframeLongClick,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                CompactChip(text = model.speedLabel, onClick = model.onSpeedClick)
                Spacer(modifier = Modifier.width(6.dp))
                if (model.showSuperResolution) {
                    CompactChip(text = model.superResLabel, onClick = model.onSuperResolutionClick)
                    Spacer(modifier = Modifier.width(10.dp))
                }
                BatteryTimeChip()
            }
        }
    } else {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HanimeIconButton(onClick = model.onBack, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = Color.White,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(modifier = Modifier.width(2.dp))
            HanimeIconButton(onClick = model.onGoHome, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.Outlined.Home,
                    contentDescription = stringResource(R.string.home_page),
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

/**
 * 播放器底栏总高度：上下外内边距 10 + 6、滑块 16、按钮行 48。
 * 「重播」提示、「从头开始」按钮与迷你进度条要让出这段高度，
 * 避免被磨砂底栏盖住。
 */
internal val PlayerBottomBarHeight = 96.dp

/**
 * 播放器底栏。
 *
 * 时间（当前/总时长）+ 进度条（含缓冲）+ 循环 + 清晰度 + 全屏切换。
 * 清晰度点击回调携带按钮锚点坐标，供气泡弹窗定位。
 */
@Composable
internal fun PlayerBottomBar(
    currentTime: String,
    totalTime: String,
    progress: Float,
    buffered: Float,
    isLooping: Boolean,
    qualityLabel: String,
    isFullscreen: Boolean,
    onProgressChange: (Float) -> Unit,
    onProgressChangeFinished: () -> Unit,
    onToggleLooping: () -> Unit,
    onQualityClick: (androidx.compose.ui.layout.LayoutCoordinates) -> Unit,
    onToggleFullscreen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FrostedGlassBar(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        rounded = 18,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            PlayerSlider(
                value = progress,
                buffered = buffered,
                onValueChange = onProgressChange,
                onValueChangeFinished = onProgressChangeFinished,
                modifier = Modifier.height(16.dp),
            )
            // 行高 36 → 48：底栏图标按钮原先被压在 36dp 行里，触达区不足无障碍下限
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "$currentTime / $totalTime",
                    color = Color.White.copy(alpha = 0.88f),
                    style = MiuixTheme.textStyles.footnote1,
                )
                Spacer(modifier = Modifier.weight(1f))
                HanimeIconButton(
                    onClick = onToggleLooping,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Repeat,
                        contentDescription = stringResource(R.string.loop_play),
                        tint = if (isLooping) {
                            MiuixTheme.colorScheme.primary
                        } else {
                            Color.White
                        },
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(modifier = Modifier.width(2.dp))
                val qualityCoords = remember {
                    mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null)
                }
                Text(
                    text = qualityLabel,
                    color = Color.White.copy(alpha = 0.72f),
                    style = MiuixTheme.textStyles.footnote1,
                    modifier = Modifier
                        // 清晰度是底栏里唯一的文字按钮，原点击区只有文字高 +
                        // padding 约 22dp；抬到 48dp 与图标按钮一致，横握不误触
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .onGloballyPositioned { qualityCoords.value = it }
                        .clickable { qualityCoords.value?.let(onQualityClick) }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                )
                Spacer(modifier = Modifier.width(2.dp))
                HanimeIconButton(
                    onClick = onToggleFullscreen,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = if (isFullscreen) {
                            Icons.Outlined.FullscreenExit
                        } else {
                            Icons.Outlined.Fullscreen
                        },
                        contentDescription = stringResource(
                            if (isFullscreen) R.string.exit_fullscreen else R.string.enter_fullscreen
                        ),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}
