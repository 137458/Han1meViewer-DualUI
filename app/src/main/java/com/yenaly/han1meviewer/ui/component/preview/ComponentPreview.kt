package com.yenaly.han1meviewer.ui.component.preview

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

/**
 * 组件预览包装器。
 *
 * 提供带主题和背景的预览容器，自动添加 16dp 内边距。
 *
 * 同时提供 Miuix 主题与 Material 3 主题，嵌套顺序与生产环境的
 * `AppThemeHost`（MiuixTheme → 皮肤壳 → MaterialTheme）一致：
 * Miuix 组件（Card / IconButton 等）能读到真实的 Miuix 色板与 LocalContentColor，
 * 既有 Material 3 预览也不受影响。
 *
 * @param content 要预览的组件内容
 */
@Composable
fun ComponentPreview(content: @Composable () -> Unit) {
    // 明暗固定为亮色：`MaterialTheme()` 不传 colorScheme 时就是固定亮色，
    // 若这里跟随系统（默认 ColorSchemeMode.System），在深色设备上会出现
    // Miuix 卡片深底 + Material 文字深色的错配，也会让截图基线随宿主环境漂移。
    val controller = remember { ThemeController(colorSchemeMode = ColorSchemeMode.Light) }
    MiuixTheme(controller = controller) {
        MaterialTheme {
            Surface(color = MaterialTheme.colorScheme.background) {
                Box(modifier = Modifier.padding(16.dp)) {
                    content()
                }
            }
        }
    }
}
