package com.yenaly.han1meviewer.ui.component.dialog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalWindowInfo
import com.yenaly.han1meviewer.ui.component.dialog.GlobalDialogs.dismiss
import com.yenaly.han1meviewer.ui.component.dialog.GlobalDialogs.show
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.window.WindowDialog

/**
 * 全局弹窗宿主，用于非 Compose 上下文（RecyclerView 适配器、播放器 View、挂起函数等）
 * 触发 Compose 主题弹窗，避免回退到 themes.xml 的传统配色。
 *
 * 弹窗以队列形式串行展示：多次 [show] 会按顺序逐个弹出，互不覆盖。
 */
object GlobalDialogs {

    sealed interface Request {
        val title: String
    }

    data class ConfirmRequest(
        override val title: String,
        val message: String? = null,
        val confirmText: String,
        val dismissText: String? = null,
        val onConfirm: () -> Unit,
        val onCancel: () -> Unit = {},
        val onDismissRequest: () -> Unit = {},
    ) : Request

    data class InputRequest(
        override val title: String,
        val fields: List<TextInputField>,
        val confirmText: String,
        val dismissText: String,
        val onConfirm: (List<String>) -> Unit,
        val onDismiss: () -> Unit = {},
    ) : Request

    data class QueuedRequest(
        val id: Long,
        val request: Request,
    )

    private val nextId = AtomicLong(0L)
    private val _queue = MutableStateFlow<List<QueuedRequest>>(emptyList())
    val queue: StateFlow<List<QueuedRequest>> = _queue.asStateFlow()

    /**
     * 入队一个弹窗，返回其唯一 id，可用 [dismiss] 按 id 移除。
     */
    fun show(request: Request): Long {
        val id = nextId.incrementAndGet()
        _queue.update { it + QueuedRequest(id, request) }
        return id
    }

    fun dismiss(id: Long) {
        _queue.update { queue -> queue.filterNot { it.id == id } }
    }
}

@Composable
fun GlobalDialogHost() {
    val queue by GlobalDialogs.queue.collectAsState()
    // 串行展示：只渲染队首，关闭（出队）后才轮到下一个
    val head = queue.firstOrNull() ?: return
    val windowHeightPx = LocalWindowInfo.current.containerSize.height
    when (val req = head.request) {
        is GlobalDialogs.ConfirmRequest -> {
            WindowDialog(
                show = true,
                title = req.title,
                onDismissRequest = {
                    dismiss(head.id)
                    req.onDismissRequest()
                },
            ) {
                req.message?.let { message ->
                    DialogBody(windowHeightPx = windowHeightPx) {
                        Text(message)
                    }
                }
                DialogActions(
                    buildList {
                        req.dismissText?.let { dismissText ->
                            add(
                                DialogAction(
                                    text = dismissText,
                                    onClick = {
                                        dismiss(head.id)
                                        req.onCancel()
                                    },
                                ),
                            )
                        }
                        add(
                            DialogAction(
                                text = req.confirmText,
                                onClick = {
                                    dismiss(head.id)
                                    req.onConfirm()
                                },
                                primary = true,
                            ),
                        )
                    },
                )
            }
        }

        is GlobalDialogs.InputRequest -> {
            TextInputDialog(
                visible = true,
                title = req.title,
                fields = req.fields,
                confirmText = req.confirmText,
                dismissText = req.dismissText,
                onConfirm = { values ->
                    dismiss(head.id)
                    req.onConfirm(values)
                },
                onDismiss = {
                    dismiss(head.id)
                    req.onDismiss()
                },
            )
        }
    }
}
