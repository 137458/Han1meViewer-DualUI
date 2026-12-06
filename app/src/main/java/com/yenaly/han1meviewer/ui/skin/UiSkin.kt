// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.skin

/**
 * 双主题皮肤：HYPEROS 由 Miuix 渲染，COLOROS 由 COUI-Kit 渲染。
 *
 * [key] 是 AppSettings.uiSkin 持久化的小写字符串，不随枚举顺序变化。
 */
enum class UiSkin(val key: String) {
    HYPEROS("hyperos"),
    COLOROS("coloros");

    companion object {
        fun fromKey(key: String?): UiSkin = UiSkin.entries.firstOrNull { it.key == key } ?: HYPEROS
    }
}
