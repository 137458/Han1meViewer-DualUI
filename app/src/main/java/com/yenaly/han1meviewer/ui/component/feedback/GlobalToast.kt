package com.yenaly.han1meviewer.ui.component.feedback

import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.graphics.drawable.toDrawable
import com.yenaly.han1meviewer.ui.component.feedback.GlobalToasts.MAX_VISIBLE_COUNT
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.skin.currentSkinShapes
import com.yenaly.han1meviewer.ui.theme.HanimeSemanticColors
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 全局 Toast 单例，用于替换传统 Toast。
 *
 * 特性：
 * - 全局单例，从任意（含非 Compose）上下文调用；
 * - 连续发出时垂直堆叠（同一位置最多 [MAX_VISIBLE_COUNT] 条，超出丢弃最旧）；
 * - 相同 message + level 会去重，并重置其倒计时；
 * - 支持 [ToastDuration] 多种时长，也可传入自定义毫秒（0 = 常驻，仅可程序化 dismiss）；
 * - 支持 [ToastLevel] 多级强调色（每级不同的背景色），可传入自定义 icon 插槽；
 * - 支持上 / 中 / 下三种位置；
 * - 可从任意线程调用：状态写入由内部锁串行化，id 分配原子；
 * - 窗口不拦截触摸与焦点，不影响底层界面交互。
 */
object GlobalToasts {

    enum class ToastLevel {
        INFO, SUCCESS, WARNING, ERROR
    }

    enum class ToastDuration(val millis: Long) {
        SHORT(2_000L),
        NORMAL(3_500L),
        LONG(5_000L),
        EXTRA_LONG(8_000L),
        INDEFINITE(0L),
    }

    enum class ToastPosition {
        TOP, CENTER, BOTTOM
    }

    /**
     * 一条全局提示。
     *
     * [icon] 放在类体内、不参与数据类身份：Composable lambda 每次 show 都是新实例，
     * 一旦进入 equals，相同文案的重复 show 也会让 toasts 列表判定为「变了」，
     * 使全局宿主的 LaunchedEffect / remember 重启并重播入场动画。
     * 图标槽只决定渲染内容，不构成提示的身份。
     */
    data class Toast(
        val id: Long,
        val message: String,
        val level: ToastLevel = ToastLevel.INFO,
        val durationMillis: Long = ToastDuration.NORMAL.millis,
        val position: ToastPosition = ToastPosition.BOTTOM,
    ) {
        var icon: (@Composable () -> Unit)? = null
            internal set
    }

    private const val MAX_VISIBLE_COUNT = 3

    /**
     * 倒计时只负责「到点把 id 从状态流里移除」，不碰任何 UI 线程状态，
     * 因此不绑主线程调度器：后台线程（下载 Worker、网络拦截器）调 show 时定时器照常工作，
     * JVM 单测也不需要主线程 Looper。
     */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /**
     * show / dismiss 需要同时改状态流和 [dismissJobs]，单靠状态流的 update 无法覆盖
     * 「判去重命中 + 分配 id + 登记倒计时」这一整段，所以所有写者都排在这把锁上，
     * 并发调用下队列内容与 id 分配结果确定。
     */
    private val stateLock = Any()
    private val dismissJobs = ConcurrentHashMap<Long, Job>()
    private val nextId = AtomicLong(0L)

    private val _toasts = MutableStateFlow<List<Toast>>(emptyList())
    val toasts: StateFlow<List<Toast>> = _toasts.asStateFlow()

    fun show(
        message: String,
        level: ToastLevel = ToastLevel.INFO,
        durationMillis: Long = ToastDuration.NORMAL.millis,
        icon: (@Composable () -> Unit)? = null,
        position: ToastPosition = ToastPosition.BOTTOM,
    ) {
        if (message.isBlank()) return

        synchronized(stateLock) {
            val current = _toasts.value
            val existing = current.firstOrNull { it.message == message && it.level == level }
            if (existing != null) {
                // 去重命中：沿用首次创建的 id 与图标，只刷新时长与位置，并重置倒计时。
                val updated = existing.copy(durationMillis = durationMillis, position = position)
                updated.icon = existing.icon
                _toasts.value = current.map { if (it.id == existing.id) updated else it }
                scheduleDismiss(existing.id, durationMillis)
                return
            }

            val toast = Toast(
                id = nextId.incrementAndGet(),
                message = message,
                level = level,
                durationMillis = durationMillis,
                position = position,
            )
            toast.icon = icon

            val appended = current + toast
            _toasts.value = if (appended.size > MAX_VISIBLE_COUNT) {
                val overflow = appended.size - MAX_VISIBLE_COUNT
                appended.take(overflow).forEach { dropped ->
                    dismissJobs.remove(dropped.id)?.cancel()
                }
                appended.drop(overflow)
            } else {
                appended
            }
            scheduleDismiss(toast.id, durationMillis)
        }
    }

    fun dismiss(id: Long) {
        synchronized(stateLock) {
            dismissJobs.remove(id)?.cancel()
            _toasts.update { list -> list.filterNot { it.id == id } }
        }
    }

    fun dismissAll() {
        synchronized(stateLock) {
            dismissJobs.values.forEach { it.cancel() }
            dismissJobs.clear()
            _toasts.value = emptyList()
        }
    }

    /** 只在持有 [stateLock] 时调用：登记倒计时前先取消同一 id 的旧定时器。 */
    private fun scheduleDismiss(id: Long, durationMillis: Long) {
        dismissJobs.remove(id)?.cancel()
        if (durationMillis <= 0L) return
        dismissJobs[id] = scope.launch {
            delay(durationMillis.milliseconds)
            dismiss(id)
        }
    }
}

/**
 * 决定宿主首帧里哪些 toast 仍要播入场动画。
 *
 * [GlobalToasts.toasts] 是进程单例：旋转屏幕、切分屏或宿主被重新组合时列表还在，
 * 若一律从隐藏态入场，用户会看到同一批提示再弹一次。
 * 首次组合快照内的 id 直接以可见态出现，之后新 show 的 id 才走进场动画。
 */
internal class ToastEnterPolicy(initialToasts: List<GlobalToasts.Toast>) {

    private val restoredIds: Set<Long> = initialToasts.mapTo(HashSet()) { it.id }

    fun shouldAnimateEnter(id: Long): Boolean = id !in restoredIds
}

@Composable
fun GlobalToastHost(modifier: Modifier = Modifier) {
    val toasts by GlobalToasts.toasts.collectAsState()

    // 首次组合快照：重建后仍在显示的 toast 不再播入场动画。
    val enterPolicy = remember { ToastEnterPolicy(toasts) }
    // 退出动画期间条目还要留在树上，所以宿主维护一份渲染列表；它只是 toasts 的滞后副本。
    val rendered = remember {
        mutableStateListOf<GlobalToasts.Toast>().apply { addAll(toasts) }
    }
    LaunchedEffect(toasts) {
        toasts.forEach { toast ->
            val index = rendered.indexOfFirst { it.id == toast.id }
            when {
                index < 0 -> rendered.add(toast)
                rendered[index] != toast -> rendered[index] = toast
            }
        }
    }

    if (rendered.isEmpty()) return

    val activeIds = remember(toasts) { toasts.mapTo(mutableSetOf()) { it.id } }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnClickOutside = false,
            dismissOnBackPress = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = true,
        ),
    ) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        // 窗口属性只随窗口实例设置一次：SideEffect 会在每次成功重组后重跑，
        // Toast 列表变化（增删条目）会连带重复 setLayout/addFlags 触发 relayout。
        LaunchedEffect(window) {
            window?.apply {
                setLayout(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT,
                )
                addFlags(
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                )
                clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                setDimAmount(0f)
                setBackgroundDrawable(android.graphics.Color.TRANSPARENT.toDrawable())
            }
        }

        Box(modifier = modifier.fillMaxSize()) {
            ToastColumn(
                toasts = rendered.filter { it.position == GlobalToasts.ToastPosition.TOP },
                activeIds = activeIds,
                enterPolicy = enterPolicy,
                onExitFinished = { id -> rendered.removeAll { it.id == id } },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = 60.dp),
            )
            ToastColumn(
                toasts = rendered.filter { it.position == GlobalToasts.ToastPosition.CENTER },
                activeIds = activeIds,
                enterPolicy = enterPolicy,
                onExitFinished = { id -> rendered.removeAll { it.id == id } },
                modifier = Modifier.align(Alignment.Center),
            )
            ToastColumn(
                toasts = rendered.filter { it.position == GlobalToasts.ToastPosition.BOTTOM },
                activeIds = activeIds,
                enterPolicy = enterPolicy,
                onExitFinished = { id -> rendered.removeAll { it.id == id } },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(bottom = 60.dp),
            )
        }
    }
}

@Composable
private fun ToastColumn(
    toasts: List<GlobalToasts.Toast>,
    activeIds: Set<Long>,
    enterPolicy: ToastEnterPolicy,
    onExitFinished: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        toasts.forEach { toast ->
            key(toast.id) {
                AnimatedToastItem(
                    toast = toast,
                    isActive = toast.id in activeIds,
                    animateEnter = enterPolicy.shouldAnimateEnter(toast.id),
                    onExitFinished = { onExitFinished(toast.id) },
                )
            }
        }
    }
}

@Composable
private fun AnimatedToastItem(
    toast: GlobalToasts.Toast,
    isActive: Boolean,
    animateEnter: Boolean,
    onExitFinished: () -> Unit,
) {
    // 首帧快照内的 toast 初始即可见（旋转/重建后不重播入场动画）；
    // 组合期间新出现的 toast 从隐藏态开始，由 targetState 播入场。
    val visibleState = remember {
        MutableTransitionState(if (animateEnter) !isActive else isActive)
    }
    LaunchedEffect(isActive) {
        visibleState.targetState = isActive
    }
    LaunchedEffect(visibleState.isIdle, visibleState.currentState) {
        if (!isActive && visibleState.isIdle && !visibleState.currentState) {
            onExitFinished()
        }
    }

    val fromTop = toast.position == GlobalToasts.ToastPosition.TOP
    val fromBottom = toast.position == GlobalToasts.ToastPosition.BOTTOM

    AnimatedVisibility(
        visibleState = visibleState,
        enter = when {
            fromTop -> fadeIn() + slideInVertically(initialOffsetY = { -it })
            fromBottom -> fadeIn() + slideInVertically(initialOffsetY = { it })
            else -> fadeIn() + scaleIn(initialScale = 0.9f)
        },
        exit = when {
            fromTop -> fadeOut() + slideOutVertically(targetOffsetY = { -it })
            fromBottom -> fadeOut() + slideOutVertically(targetOffsetY = { it })
            else -> fadeOut() + scaleOut(targetScale = 0.9f)
        },
    ) {
        ToastItem(toast)
    }
}

@Composable
private fun ToastItem(toast: GlobalToasts.Toast) {
    // 提示窗口是 FLAG_NOT_FOCUSABLE 的独立 Dialog，读屏无法把焦点落到卡片上：
    // 用 liveRegion 让 TalkBack 在内容出现时主动播报；mergeDescendants 让卡片节点带上消息文本，
    // 图标 contentDescription 为 null，不会抢占播报内容。
    ToastCard(
        level = toast.level,
        modifier = Modifier.semantics(mergeDescendants = true) {
            liveRegion = if (toast.level.isUrgentAnnouncement) LiveRegionMode.Assertive else LiveRegionMode.Polite
        },
    ) {
        val customIcon = toast.icon
        if (customIcon != null) {
            customIcon()
        } else {
            Icon(imageVector = toast.level.defaultIcon, contentDescription = null)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = toast.message,
            color = LocalContentColor.current,
            style = MiuixTheme.textStyles.body2,
            // 既有最长提示约 100 字，280dp 宽度下会折成 6~7 行；不再按 2 行截断关键信息，
            // 卡片宽度仍由 widthIn 约束，高度交给文案自身。
            modifier = Modifier.widthIn(max = 280.dp),
        )
    }
}

/**
 * Toast 与 [ActionPrompts] 共用的胶囊卡片视觉；[content] 排布在一行内。
 */
@Composable
internal fun ToastCard(
    level: GlobalToasts.ToastLevel,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val (containerColor, foregroundColor) = toastColors(level)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(currentSkinShapes().capsuleCorner),
        // 容器不透明：半透明会与页面底色混合，文字对比度随所在页面漂移。
        color = containerColor,
        contentColor = foregroundColor,
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

private val GlobalToasts.ToastLevel.defaultIcon: ImageVector
    get() = when (this) {
        GlobalToasts.ToastLevel.INFO -> Icons.Default.Info
        GlobalToasts.ToastLevel.SUCCESS -> Icons.Default.Check
        GlobalToasts.ToastLevel.WARNING -> Icons.Default.Warning
        GlobalToasts.ToastLevel.ERROR -> Icons.Default.Error
    }

/** 警告与错误打断当前播报（Assertive），其余排队播报（Polite）。 */
private val GlobalToasts.ToastLevel.isUrgentAnnouncement: Boolean
    get() = this == GlobalToasts.ToastLevel.WARNING || this == GlobalToasts.ToastLevel.ERROR

/**
 * 提示卡配色：容器色不透明，前景按对比度在白/黑之间选。
 *
 * 容器不再叠 0.8 alpha —— 半透明会与页面底色混合，同一个提示在不同页面上的对比度不同，
 * 浅色页面上警告曾低到 2.53:1、Info 3.97:1、Success 3.60:1。
 * 前景不直接取语义色自带的 onSemantic / onError：警告橙 #EF6C00 配白字只有 3.08:1，
 * 库 error 角色配白字 3.90:1（浅）/ 4.18:1（深），都低于 WCAG AA 4.5:1；
 * 改用黑字后分别为 6.82:1、5.39:1、5.03:1，Info 与 Success 仍取白字（5.75:1 / 5.13:1）。
 */
@Composable
internal fun toastColors(level: GlobalToasts.ToastLevel): Pair<Color, Color> {
    val container = when (level) {
        GlobalToasts.ToastLevel.INFO -> HanimeSemanticColors.Info
        GlobalToasts.ToastLevel.SUCCESS -> HanimeSemanticColors.Success
        GlobalToasts.ToastLevel.WARNING -> HanimeSemanticColors.Warning
        GlobalToasts.ToastLevel.ERROR -> MiuixTheme.colorScheme.error
    }
    return container to ToastContrast.inkFor(container)
}

/**
 * 提示卡前景选择：按 WCAG 2.1 相对亮度在白/黑之间取对比度更高的一侧。
 *
 * 语义色或主题色后续调整时这里不用跟着改：白/黑二选一在最差的中灰容器上仍有 4.61:1，
 * 任何容器色下都能保证正文级 AA 4.5:1。
 */
internal object ToastContrast {

    fun relativeLuminance(color: Color): Double {
        fun channel(value: Float): Double {
            val c = value.toDouble()
            return if (c <= 0.03928) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * channel(color.red) +
            0.7152 * channel(color.green) +
            0.0722 * channel(color.blue)
    }

    fun ratio(foreground: Color, background: Color): Double {
        val fg = relativeLuminance(foreground)
        val bg = relativeLuminance(background)
        return (maxOf(fg, bg) + 0.05) / (minOf(fg, bg) + 0.05)
    }

    fun inkFor(container: Color): Color =
        if (ratio(Color.White, container) >= ratio(Color.Black, container)) Color.White else Color.Black
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun GlobalToastHostPreview() {
    ComponentPreview {
        LaunchedEffect(Unit) {
            GlobalToasts.dismissAll()
            GlobalToasts.show(
                message = "顶部信息提示",
                level = GlobalToasts.ToastLevel.INFO,
                durationMillis = GlobalToasts.ToastDuration.INDEFINITE.millis,
                position = GlobalToasts.ToastPosition.TOP,
            )
            GlobalToasts.show(
                message = "居中的警告",
                level = GlobalToasts.ToastLevel.WARNING,
                durationMillis = GlobalToasts.ToastDuration.INDEFINITE.millis,
                position = GlobalToasts.ToastPosition.CENTER,
            )
            GlobalToasts.show(
                message = "保存成功",
                level = GlobalToasts.ToastLevel.SUCCESS,
                durationMillis = GlobalToasts.ToastDuration.INDEFINITE.millis,
                position = GlobalToasts.ToastPosition.BOTTOM,
            )
            GlobalToasts.show(
                message = "操作失败，请重试",
                level = GlobalToasts.ToastLevel.ERROR,
                durationMillis = GlobalToasts.ToastDuration.INDEFINITE.millis,
                position = GlobalToasts.ToastPosition.BOTTOM,
            )
        }
        GlobalToastHost()
    }
}
