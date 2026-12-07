package com.yenaly.han1meviewer.ui.component.preview

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.ui.skin.CouiSkinTheme
import com.yenaly.han1meviewer.ui.skin.LocalUiSkin
import com.yenaly.han1meviewer.ui.skin.UiSkin
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

/**
 * 组件预览包装器。
 *
 * 提供带主题和背景的预览容器，自动添加 16dp 内边距。嵌套顺序与生产环境的
 * `AppThemeHost` 一致（MiuixTheme → 皮肤壳），预览里的 Miuix 组件能读到真实色板。
 *
 * @param darkTheme 是否预览深色模式，默认亮色以稳定截图基线
 * @param uiSkin 预览目标皮肤，默认 HyperOS；设为 ColorOS 时同步挂载 [CouiSkinTheme]
 * @param content 要预览的组件内容
 */
@Composable
fun ComponentPreview(
    darkTheme: Boolean = false,
    uiSkin: UiSkin = UiSkin.HYPEROS,
    content: @Composable () -> Unit,
) {
    val mode = if (darkTheme) ColorSchemeMode.Dark else ColorSchemeMode.Light
    val controller = remember(mode) { ThemeController(colorSchemeMode = mode) }
    MiuixTheme(controller = controller) {
        val body: @Composable () -> Unit = {
            CompositionLocalProvider(LocalUiSkin provides uiSkin) {
                Surface(color = MiuixTheme.colorScheme.background) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        content()
                    }
                }
            }
        }
        if (uiSkin == UiSkin.COLOROS) {
            CouiSkinTheme(colors = MiuixTheme.colorScheme, isDark = darkTheme, content = body)
        } else {
            body()
        }
    }
}
