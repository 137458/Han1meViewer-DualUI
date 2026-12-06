// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.skin

/**
 * 双主题皮肤：HYPEROS 由 Miuix 渲染，COLOROS 由 COUI-Kit 渲染。
 *
 * [key] 是 AppSettings.uiSkin 持久化的小写字符串，[storageIndex] 是稳定序号，
 * 两者都不会随枚举顺序变化而改变。
 */
enum class UiSkin(val storageIndex: Int, val key: String) {
    HYPEROS(0, "hyperos"),
    COLOROS(1, "coloros");

    companion object {
        fun fromKey(key: String?): UiSkin = UiSkin.entries.firstOrNull { it.key == key } ?: HYPEROS

        fun fromStorageIndex(index: Int?): UiSkin =
            UiSkin.entries.firstOrNull { it.storageIndex == index } ?: HYPEROS
    }
}
