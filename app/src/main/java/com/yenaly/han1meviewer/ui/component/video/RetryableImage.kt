package com.yenaly.han1meviewer.ui.component.video

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade

@Composable
fun RetryableImage(
    model: Any,
    modifier: Modifier = Modifier.Companion,
    contentDescription: String? = null,
    retryLimit: Int = 1,
    placeholder: Painter,
    error: Painter,
    contentScale: ContentScale? = ContentScale.Fit
) {
    val context = LocalContext.current
    var retryCount by remember(model) { mutableIntStateOf(0) }
    var currentModel by remember(model) { mutableStateOf(model) }
    val request = remember(context, currentModel) {
        ImageRequest.Builder(context)
            .data(currentModel)
            .crossfade(true)
            .listener(
                onError = { _, result ->
                    Log.e("CoilError", "Image load failed", result.throwable)
                }
            )
            .build()
    }

    AsyncImage(
        model = request,
        contentDescription = contentDescription,
        placeholder = placeholder,
        error = error,
        modifier = modifier,
        onError = {
            if (retryCount < retryLimit) {
                retryCount++
                currentModel = (model as? String)?.withRetryParam(retryCount) ?: model
            }
        },
        contentScale = contentScale ?: ContentScale.Fit
    )
}

/**
 * 给图片地址追加重试参数：已带 query 时用 & 续接，已带 fragment 时插到 fragment 之前。
 *
 * 站点封面地址经常自带 query（签名、尺寸参数），无条件拼 ? 会生成非法 URL，重试必然失败。
 */
internal fun String.withRetryParam(retry: Int): String {
    val hashIndex = indexOf('#')
    val url = if (hashIndex >= 0) substring(0, hashIndex) else this
    val fragment = if (hashIndex >= 0) substring(hashIndex) else ""
    val separator = when {
        '?' !in url -> "?"
        url.endsWith("?") || url.endsWith("&") -> ""
        else -> "&"
    }
    return url + separator + "retry=" + retry + fragment
}
