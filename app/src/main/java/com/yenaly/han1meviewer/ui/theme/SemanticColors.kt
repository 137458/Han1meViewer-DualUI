package com.yenaly.han1meviewer.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * 语义色令牌。
 *
 * 状态提示（Info / Success / Warning）在 Miuix 色板里没有对应角色，集中在这里定义，
 * 避免各组件散落同一组色值；ERROR 走 [top.yukonga.miuix.kmp.theme.MiuixTheme] 的 error 角色。
 * 危险操作用于覆盖在图片等不确定底色上的按钮，与主题 error 角色分开维护。
 */
object HanimeSemanticColors {
    val Info = Color(0xFF1565C0)
    val Success = Color(0xFF2E7D32)
    val Warning = Color(0xFFEF6C00)
    val OnSemantic = Color.White

    val Danger = Color.Red
    val OnDanger = Color.White
}
