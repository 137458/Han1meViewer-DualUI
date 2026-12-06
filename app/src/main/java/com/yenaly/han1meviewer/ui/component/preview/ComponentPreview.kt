package com.yenaly.han1meviewer.ui.component.preview

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

/**
 * 组件预览包装器。
 *
 * 提供带主题和背景的预览容器，自动添加 16dp 内边距。
 *
 * 只提供 Miuix 主题，嵌套顺序与生产环境的 `AppThemeHost`（MiuixTheme → 皮肤壳）一致：
 * 预览里的组件读到的是真实的 Miuix 色板、文字样式与 LocalContentColor。
 *
 * @param content 要预览的组件内容
 */
@Composable
fun ComponentPreview(content: @Composable () -> Unit) {
    // 明暗固定为亮色：若跟随系统（默认 ColorSchemeMode.System），
    // 在深色设备上会出现深底 + 深字的错配，也会让截图基线随宿主环境漂移。
    val controller = remember { ThemeController(colorSchemeMode = ColorSchemeMode.Light) }
    MiuixTheme(controller = controller) {
        Surface(
            color = MiuixTheme.colorScheme.background,
            contentColor = MiuixTheme.colorScheme.onBackground,
        ) {
            Box(modifier = Modifier.padding(16.dp)) {
                content()
            }
        }
    }
}
