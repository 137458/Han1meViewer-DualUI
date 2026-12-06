// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.account

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 头像裁剪 → 账号页的结果通道。
 *
 * HyperOS 侧用 MainNavHost 里的 `pendingAvatarCropResult` 传递裁剪产物；COUI 两个页面
 * 由本注册表直接调起，拿不到那份宿主状态，因此用同一语义的单值通道代替：
 * 裁剪页发布绝对路径，账号页消费后立即清空并上传。
 */
internal object CouiAvatarCropBridge {

    private val _pendingResult = MutableStateFlow<String?>(null)

    /** 待消费的裁剪产物绝对路径；null 表示没有待处理结果。 */
    val pendingResult: StateFlow<String?> = _pendingResult.asStateFlow()

    /** 裁剪完成后发布产物路径。 */
    fun publish(absolutePath: String) {
        _pendingResult.value = absolutePath
    }

    /** 账号页取走结果后清空，避免重复上传。 */
    fun consume() {
        _pendingResult.value = null
    }
}
