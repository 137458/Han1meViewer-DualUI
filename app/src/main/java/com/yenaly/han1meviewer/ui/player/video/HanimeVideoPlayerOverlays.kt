package com.yenaly.han1meviewer.ui.player.video

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.animation.WalkingCatAnimation
import com.yenaly.han1meviewer.ui.component.button.HanimeIconButton
import com.yenaly.han1meviewer.ui.player.PlayerState
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 播放器中部区域：加载指示 / 播放暂停按钮 / 重试卡片。
 */
@Composable
internal fun PlayerCenterArea(
    state: PlayerState,
    controlsShown: Boolean,
    onPlayClick: () -> Unit,
    onPauseClick: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // COMPLETED 的「重播」提示在 16:9 小窗（约 200–250dp 高）里必然落进
    // 92dp 底栏的范围：底栏可见时把中部整体上抬一个底栏高度，
    // 播放键与提示一起浮在底栏之上；底栏隐藏时仍按居中摆放。
    val replayInset = if (state == PlayerState.COMPLETED && controlsShown) {
        PlayerBottomBarHeight
    } else {
        0.dp
    }
    Box(
        modifier = modifier.padding(bottom = replayInset),
        contentAlignment = Alignment.Center,
    ) {
        when (state) {
            // 加载中
            PlayerState.PREPARING, PlayerState.BUFFERING -> {
                WalkingCatAnimation(modifier = Modifier.size(80.dp))
            }

            // 出错重试
            PlayerState.ERROR -> {
                RetryCard(onRetry = onRetry)
            }

            // 暂停/完成/未开始：大播放键
            PlayerState.PAUSED,
            PlayerState.COMPLETED,
            PlayerState.IDLE -> {
                // 「重播」提示与播放键同一个 Column：贴在播放器底边会被
                // 底栏（PlayerBottomBarHeight）的磨砂底与滑块压住，小窗下尤其明显。
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    HanimeIconButton(
                        onClick = onPlayClick,
                        modifier = Modifier.size(84.dp),
                        backgroundColor = MiuixTheme.colorScheme.primary.copy(alpha = 0.92f),
                        cornerRadius = 42.dp,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PlayArrow,
                            contentDescription = stringResource(R.string.play),
                            tint = MiuixTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(48.dp),
                        )
                    }
                    if (state == PlayerState.COMPLETED) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.player_replay),
                            color = Color.White.copy(alpha = 0.8f),
                            style = MiuixTheme.textStyles.footnote1,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            // 播放中：控件可见时显示小暂停键
            PlayerState.PLAYING -> {
                if (controlsShown) {
                    HanimeIconButton(onClick = onPauseClick) {
                        Icon(
                            imageVector = Icons.Outlined.Pause,
                            contentDescription = stringResource(R.string.pause),
                            tint = Color.White,
                            modifier = Modifier.size(56.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * 加载失败重试卡片。
 */
@Composable
private fun RetryCard(onRetry: () -> Unit) {
    Card(
        cornerRadius = 28.dp,
        insideMargin = PaddingValues(0.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.player_video_load_failed),
                style = MiuixTheme.textStyles.title4,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(
                    color = MiuixTheme.colorScheme.secondaryContainer,
                    contentColor = MiuixTheme.colorScheme.onSecondaryContainer,
                ),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = null,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.player_click_retry))
            }
        }
    }
}
