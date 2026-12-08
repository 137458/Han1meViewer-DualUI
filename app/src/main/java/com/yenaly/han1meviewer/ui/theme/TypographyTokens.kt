package com.yenaly.han1meviewer.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp

/**
 * 排版令牌：沿用原 Material 3 Typography 的字号 / 行高 / 字距度量。
 *
 * Miuix 的 Text 不提供 LocalTextStyle，调用方需要逐项传入度量；这里按语义角色集中定义，
 * 避免各组件重复写同一组字面量，也便于后续统一调整行高与行数。令牌只包含排版度量，
 * 字重由调用方按语义决定。
 */
object HanimeTypeScale {
    /** M3 labelLarge：按钮与操作文字。 */
    val LabelLarge = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp)

    /** M3 bodyMedium：正文。 */
    val BodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.25.sp)

    /** M3 bodySmall：辅助说明。 */
    val BodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp)

    /** M3 labelMedium：小号标签。 */
    val LabelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.5.sp)

    /** M3 labelSmall：最小号标签。 */
    val LabelSmall = TextStyle(fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 0.5.sp)

    /** M3 titleMedium：区块标题。 */
    val TitleMedium = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.15.sp)
}
