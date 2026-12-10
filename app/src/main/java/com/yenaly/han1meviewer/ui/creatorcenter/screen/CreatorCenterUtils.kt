package com.yenaly.han1meviewer.ui.creatorcenter.screen

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.theme.hanimeSemanticColors
import top.yukonga.miuix.kmp.theme.MiuixTheme


/**
 * 根据服务器返回的审核状态转换为本地化信息和颜色。
 *
 * 服务器返回繁体中文状态值（"已上傳"/"排隊"/"待處理"/"轉檔"），
 * 通过包含匹配映射到对应的文本资源和颜色。
 *
 * @receiver 服务器原始审核状态文本
 * @return 包含本地化文本和颜色的状态信息
 */
@Composable
fun String.toReviewStatusInfo(): ReviewStatusInfo {
    // 状态色压在页面底色上，按明暗从语义色读取；浅色页面用深一档、深色页面提亮一档。
    val semanticColors = hanimeSemanticColors()
    return when {
        contains("已上傳") -> ReviewStatusInfo(
            text = stringResource(R.string.creator_status_uploaded),
            color = semanticColors.reviewUploaded
        )
        contains("排隊") -> ReviewStatusInfo(
            text = stringResource(R.string.creator_status_queued),
            color = semanticColors.reviewQueued
        )
        contains("待處理") -> ReviewStatusInfo(
            text = stringResource(R.string.creator_status_pending),
            color = semanticColors.reviewPending
        )
        contains("轉檔") -> ReviewStatusInfo(
            text = stringResource(R.string.creator_status_transcoding),
            color = semanticColors.reviewTranscoding
        )
        else -> ReviewStatusInfo(
            text = this,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
        )
    }
}

/**
 * 从 URL 中提取文件名。
 *
 * 提取规则：取最后一个 '/' 之后、第一个 '?' 之前的部分。
 *
 * @sample "https://example.com/path/file.mp4?token=123" -> "file.mp4"
 * @sample "https://example.com/path/file.mp4" -> "file.mp4"
 * @sample "file.mp4" -> "file.mp4"
 *
 * @receiver 文件URL
 * @return 提取的文件名，若 URL 为空则返回空字符串
 */
fun String.extractFileNameFromUrl(): String =
    substringAfterLast('/').substringBefore('?')

/**
 * 审核状态信息（本地化文本 + 颜色）
 */
data class ReviewStatusInfo(
    val text: String,
    val color: Color,
)