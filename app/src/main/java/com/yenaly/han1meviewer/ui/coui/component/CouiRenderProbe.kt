// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.component

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import com.itos.coui.diagnostic.CouiRenderDiagnostics
import com.itos.coui.diagnostic.renderDiagnosticProbe

/** 渲染诊断输出到 logcat 时使用的 tag。 */
const val CouiRenderDiagnosticsTag = "CouiRenderDiagnostics"

/**
 * 渲染诊断探针的薄封装。
 *
 * 库侧 `Modifier.renderDiagnosticProbe(name)` 是普通的 Modifier 扩展（非 @Composable），
 * 只在 [CouiRenderDiagnostics] 打开时上报；但 `com.itos.coui` 只允许出现在 ui/coui 与 ui/skin
 * （架构约束 R1），外壳（ui/main）不能直接引用，因此由这里转出一层。
 *
 * [enabled] 为 false 时原样返回，不往组合树里挂任何节点——release 构建连节点都不建。
 */
fun Modifier.couiRenderProbe(name: String, enabled: Boolean): Modifier =
    if (enabled) renderDiagnosticProbe(name) else this

/**
 * debug 构建下打开 COUI 渲染诊断，把库侧事件按行打到 logcat。
 *
 * 只有打开后 [CouiRenderDiagnostics] 才会记录探针与采样源，因此在没有调这里的地方挂
 * [couiRenderProbe] 不会有额外开销。离开组合时复位，避免把统计带到下一次进入。
 */
@Composable
fun CouiRenderDiagnosticsInDebug(
    enabled: Boolean,
    tag: String = CouiRenderDiagnosticsTag,
) {
    DisposableEffect(enabled) {
        if (!enabled) {
            return@DisposableEffect onDispose { }
        }
        CouiRenderDiagnostics.enable { line -> Log.d(tag, line) }
        onDispose { CouiRenderDiagnostics.reset() }
    }
}
