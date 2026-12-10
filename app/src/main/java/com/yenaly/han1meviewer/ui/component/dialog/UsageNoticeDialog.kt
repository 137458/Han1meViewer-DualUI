package com.yenaly.han1meviewer.ui.component.dialog

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.window.WindowDialog
import kotlin.time.Duration.Companion.milliseconds

/**
 * 使用须知对话框：正文 + 倒计时后的「接受」+「拒绝」。
 *
 * 基于 Miuix [WindowDialog]，对话框自负窗口，不依赖 Miuix Scaffold 宿主；
 * 切到后台（ON_PAUSE/ON_STOP）或重新回到前台（ON_RESUME）都会把倒计时重置为 20 秒。
 */
@Composable
fun UsageNoticeDialog(
    visible: Boolean,
    onAccepted: () -> Unit,
    onDeclined: () -> Unit,
) {
    if (!visible) return

    var remainingSeconds by remember { mutableIntStateOf(20) }
    var isResumed by remember { mutableStateOf(true) }
    var resetVersion by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    remainingSeconds = 20
                    isResumed = true
                    resetVersion++
                }

                Lifecycle.Event.ON_PAUSE,
                Lifecycle.Event.ON_STOP -> {
                    remainingSeconds = 20
                    isResumed = false
                    resetVersion++
                }

                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(visible, isResumed, resetVersion) {
        while (visible && isResumed && remainingSeconds > 0) {
            delay(1_000L.milliseconds)
            remainingSeconds--
        }
    }

    val show = rememberDismissProofShow()
    WindowDialog(
        show = show.value,
        title = stringResource(R.string.usage_notice_title),
        // 必须点按钮才能关闭：拒绝返回手势时先隐藏再显示，让库重置手势进度（T-00-P0）
        onDismissRequest = { show.value = false },
    ) {
        Text(
            text = stringResource(R.string.usage_notice_content),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp)
                .verticalScroll(rememberScrollState()),
            textAlign = TextAlign.Start,
        )
        DialogActions(
            listOf(
                DialogAction(text = stringResource(R.string.usage_notice_decline), onClick = onDeclined),
                DialogAction(
                    text = if (remainingSeconds == 0) {
                        stringResource(R.string.usage_notice_accept)
                    } else {
                        stringResource(R.string.usage_notice_accept_countdown, remainingSeconds)
                    },
                    onClick = onAccepted,
                    enabled = remainingSeconds == 0,
                    primary = true,
                ),
            ),
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun UsageNoticeDialogPreview(){
    ComponentPreview {
        UsageNoticeDialog(
            visible = true,
            onAccepted = { },
            onDeclined = { }
        )
    }
}
