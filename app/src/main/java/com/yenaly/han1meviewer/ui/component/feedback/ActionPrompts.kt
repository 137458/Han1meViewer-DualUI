package com.yenaly.han1meviewer.ui.component.feedback

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.time.Duration.Companion.milliseconds
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 带且只带一个操作的底部提示（如"检测到剪贴板中的影片链接 → 进入"）。
 *
 * - 与 [GlobalToasts] 同一视觉家族（[ToastCard]），区别是卡片可触摸、带操作按钮；
 * - 单槽：新提示替换旧提示；点操作或超时即消失；
 * - 由非焦点 [Popup] 承载，卡片外区域的触摸穿透到底层界面。
 *
 * 只允许页面层调用；ViewModel 需要此类提示时应发 `UiEffect.ActionPrompt`，由页面收集后转交这里。
 */
object ActionPrompts {

    const val LONG_DURATION_MILLIS = 5_000L

    data class Prompt(
        val message: String,
        val actionLabel: String,
        val onAction: () -> Unit,
        val durationMillis: Long = LONG_DURATION_MILLIS,
    )

    private val _prompt = MutableStateFlow<Prompt?>(null)
    val prompt: StateFlow<Prompt?> = _prompt.asStateFlow()

    fun show(
        message: String,
        actionLabel: String,
        durationMillis: Long = LONG_DURATION_MILLIS,
        onAction: () -> Unit,
    ) {
        require(message.isNotBlank() && actionLabel.isNotBlank()) { "ActionPrompts 必须同时带文案与操作" }
        _prompt.value = Prompt(message, actionLabel, onAction, durationMillis)
    }

    fun dismiss() {
        _prompt.value = null
    }

    /** 取走当前提示并清空槽位，保证点击与超时竞态下操作最多触发一次。 */
    internal fun consume(): Prompt? {
        val current = _prompt.value
        _prompt.value = null
        return current
    }
}

@Composable
fun ActionPromptHost(
    modifier: Modifier = Modifier,
    bottomBarOccupiedHeight: Dp = 0.dp,
) {
    val prompt by ActionPrompts.prompt.collectAsStateWithLifecycle()
    val current = prompt ?: return

    // 底栏显隐跟底栏自身同一条默认弹簧（stiffness/阻尼都取库默认），提示条才跟着胶囊一起
    // 上浮/下沉，而不是在底栏滑动途中被胶囊扫过。
    val bottomBarHeight by animateDpAsState(
        targetValue = bottomBarOccupiedHeight,
        label = "actionPromptBottomBar",
    )

    // 贴在底栏胶囊上沿之上：导航栏留白 + 底栏当前占位高度（底栏收起时只剩导航栏留白）。
    val bottomOffsetPx = with(LocalDensity.current) {
        WindowInsets.navigationBars.getBottom(this) + bottomBarHeight.roundToPx()
    }

    Popup(
        alignment = Alignment.BottomCenter,
        offset = IntOffset(0, -bottomOffsetPx),
        onDismissRequest = { ActionPrompts.dismiss() },
        properties = PopupProperties(
            focusable = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
        ),
    ) {
        LaunchedEffect(current) {
            delay(current.durationMillis.milliseconds)
            ActionPrompts.dismiss()
        }
        ToastCard(level = GlobalToasts.ToastLevel.INFO, modifier = modifier) {
            Icon(imageVector = Icons.Default.Info, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = current.message,
                style = MiuixTheme.textStyles.body2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 280.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            // 透明底 + 继承卡片内容色：保持「文字型操作」观感，按压反馈走 Miuix 默认
            TextButton(
                text = current.actionLabel,
                onClick = {
                    if (ActionPrompts.consume() != null) current.onAction()
                },
                colors = ButtonDefaults.textButtonColors(
                    color = Color.Transparent,
                    textColor = LocalContentColor.current,
                ),
            )
        }
    }
}
