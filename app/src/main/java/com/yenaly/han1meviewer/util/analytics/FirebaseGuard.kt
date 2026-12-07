// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.util.analytics

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp

/**
 * Firebase 安全门面：在未配置 google-services.json 或配置异常时安全降级。
 */
object FirebaseGuard {
    private const val TAG = "FirebaseGuard"

    /** 检查默认或指定 [context] 下的 FirebaseApp 是否已初始化。 */
    fun isAvailable(context: Context? = null): Boolean = try {
        if (context != null) {
            FirebaseApp.getApps(context).isNotEmpty()
        } else {
            FirebaseApp.getInstance()
            true
        }
    } catch (_: Throwable) {
        false
    }

    @PublishedApi
    internal fun logSkipped(reason: String, actionName: String, message: String?) {
        Log.w(TAG, "$reason，跳过 $actionName: $message")
    }

    /** 仅在 Firebase 可用时执行 [block]；不可用或配置无效时记录警告并返回 false。 */
    inline fun runIfAvailable(actionName: String, block: () -> Unit): Boolean {
        if (!isAvailable()) return false
        return try {
            block()
            true
        } catch (e: IllegalStateException) {
            logSkipped("Firebase 不可用", actionName, e.message)
            false
        } catch (e: IllegalArgumentException) {
            logSkipped("Firebase 配置无效", actionName, e.message)
            false
        }
    }
}
