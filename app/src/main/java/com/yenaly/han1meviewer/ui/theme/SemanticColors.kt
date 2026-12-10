package com.yenaly.han1meviewer.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * 语义色令牌。
 *
 * 状态提示（Info / Success / Warning）在 Miuix 色板里没有对应角色，集中在这里定义，
 * 避免各组件散落同一组色值；ERROR 走 [top.yukonga.miuix.kmp.theme.MiuixTheme] 的 error 角色。
 *
 * 分两类角色，按「颜色压在谁身上」决定是否需要随明暗变化：
 * - 容器角色（info / success / warning / danger）始终与 [onSemantic] / [onDanger] 成对使用，
 *   对比度只取决于这一对自身，与所在页面明暗无关，因此明暗共用同一组值。
 * - 页面前景角色（[latencyFast] 等延迟、审核状态、[contributionLevels] 热力图）直接压在页面底色上，
 *   浅色页压深一档、深色页提亮一档，必须按明暗给两套。
 *
 * 所有取值与对比度见 ThemeContrastTest 的断言（WCAG AA 4.5:1）。
 */
@Immutable
data class SemanticColors(
    val info: Color,
    val success: Color,
    val warning: Color,
    val onSemantic: Color,
    val danger: Color,
    val onDanger: Color,
    val latencyFast: Color,
    val latencyMedium: Color,
    val latencySlow: Color,
    /** 延迟未知（超时 / 解析失败）：与「慢节点」必须可区分，故单列一档。 */
    val latencyTimeout: Color,
    val reviewUploaded: Color,
    val reviewQueued: Color,
    val reviewPending: Color,
    val reviewTranscoding: Color,
    val contributionLevels: List<Color>,
)

/** 按明暗取语义色；纯黑页面比深色页面更暗，只需深色一套即可满足对比度。 */
fun semanticColors(dark: Boolean): SemanticColors = if (dark) DarkSemanticColors else LightSemanticColors

private val LightSemanticColors = SemanticColors(
    info = Color(0xFF1565C0), // 5.75:1 / 白字
    success = Color(0xFF2E7D32), // 5.13:1 / 白字
    warning = Color(0xFFC65300), // 4.53:1 / 白字，黑字 4.64:1（提示卡取黑字）
    onSemantic = Color.White,
    danger = Color(0xFFC62828), // 5.62:1 / 白字
    onDanger = Color.White,
    // 页面前景：压在 #F7F7F7 / 纯白上的对比度见行末。
    latencyFast = Color(0xFF1B5E20), // 7.35:1
    latencyMedium = Color(0xFF8A6100), // 5.17:1
    latencySlow = Color(0xFFC62828), // 5.25:1
    // 超时用中性蓝灰而不是第四档「颜色档位」：语义是「没有测出结果」，与快/中/慢三档的
    // 绿/琥珀/红刻意不同族，色觉障碍下也不会与 latencySlow 混读。
    latencyTimeout = Color(0xFF37474F), // 9.01:1
    reviewUploaded = Color(0xFF2E7D32), // 4.79:1
    reviewQueued = Color(0xFF8A6100), // 5.17:1
    reviewPending = Color(0xFFB25000), // 4.85:1
    reviewTranscoding = Color(0xFF1565C0), // 5.36:1
    // GitHub 贡献图浅色色阶：0 次透明，1→4 级逐级变深。
    contributionLevels = listOf(
        Color.Transparent,
        Color(0xFF9BE9A8),
        Color(0xFF40C463),
        Color(0xFF30A14E),
        Color(0xFF216E39),
    ),
)

private val DarkSemanticColors = SemanticColors(
    // 容器角色明暗共用：对比度只取决于容器与自带文字这一对。
    info = LightSemanticColors.info,
    success = LightSemanticColors.success,
    warning = LightSemanticColors.warning,
    onSemantic = LightSemanticColors.onSemantic,
    danger = LightSemanticColors.danger,
    onDanger = LightSemanticColors.onDanger,
    // 页面前景：压在 #242424 / 纯黑上的对比度见行末，深色提亮一档。
    latencyFast = Color(0xFF81C784), // 7.71:1
    latencyMedium = Color(0xFFFFD54F), // 11.00:1
    latencySlow = Color(0xFFEF9A9A), // 7.21:1
    latencyTimeout = Color(0xFFB0BEC5), // 8.14:1
    reviewUploaded = Color(0xFF69F0AE), // 10.85:1
    reviewQueued = Color(0xFFFFD54F), // 11.00:1
    reviewPending = Color(0xFFFFB74D), // 8.97:1
    reviewTranscoding = Color(0xFF90CAF9), // 8.87:1
    // 深色热力图与浅色同理，只是色阶方向相反：逐级变亮。
    contributionLevels = listOf(
        Color.Transparent,
        Color(0xFF0E4429),
        Color(0xFF006D32),
        Color(0xFF26A641),
        Color(0xFF39D353),
    ),
)

/** 当前主题的语义色；由 [HanimeTheme] 按明暗下发。 */
val LocalSemanticColors = staticCompositionLocalOf { semanticColors(dark = false) }

/** 读取当前主题的语义色。 */
@Composable
fun hanimeSemanticColors(): SemanticColors = LocalSemanticColors.current

/**
 * 容器角色的兼容入口：与明暗无关，取值等于 [semanticColors] 的容器部分。
 *
 * 新代码请改用 [hanimeSemanticColors]；页面前景角色（延迟 / 审核 / 热力图）没有对应旧成员，
 * 必须从 [hanimeSemanticColors] 读取。
 */
object HanimeSemanticColors {
    val Info = LightSemanticColors.info
    val Success = LightSemanticColors.success
    val Warning = LightSemanticColors.warning
    val OnSemantic = LightSemanticColors.onSemantic

    val Danger = LightSemanticColors.danger
    val OnDanger = LightSemanticColors.onDanger
}
