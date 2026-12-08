package com.yenaly.han1meviewer.ui.player.video

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.ui.skin.currentSkinShapes
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.SliderDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 播放器进度条。
 *
 * Miuix 的 [Slider] 没有可编程的 SliderState，拖动期间用本地值冻结外部进度更新。
 * 已缓冲进度以 Slider 轨道下的一层半透明色带表现。
 *
 * @param value 当前进度（0..1）
 * @param buffered 已缓冲进度（0..1）
 * @param onValueChange 拖动中回调（0..1）
 * @param onValueChangeFinished 拖动结束回调（配合 onValueChange 最终值使用）
 */
@Composable
fun PlayerSlider(
    value: Float,
    buffered: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    var draggingValue by remember { mutableStateOf<Float?>(null) }
    val displayValue = draggingValue ?: value.coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(22.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        // 已缓冲段：Slider 轨道之下的色带
        Box(
            modifier = Modifier
                .fillMaxWidth(buffered.coerceIn(0f, 1f))
                .height(4.dp)
                .clip(RoundedCornerShape(currentSkinShapes().capsuleCorner))
                .background(Color.White.copy(alpha = 0.32f))
        )
        Slider(
            value = displayValue,
            onValueChange = {
                draggingValue = it.coerceIn(0f, 1f)
                onValueChange(it)
            },
            onValueChangeFinished = {
                draggingValue = null
                onValueChangeFinished?.invoke()
            },
            modifier = Modifier.fillMaxWidth(),
            height = 22.dp,
            colors = SliderDefaults.sliderColors(
                foregroundColor = MiuixTheme.colorScheme.primary,
                backgroundColor = Color.White.copy(alpha = 0.14f),
                thumbColor = Color.White,
            ),
        )
    }
}
