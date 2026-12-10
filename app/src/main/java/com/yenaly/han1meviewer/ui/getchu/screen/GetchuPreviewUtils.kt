package com.yenaly.han1meviewer.ui.getchu.screen

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import coil3.ImageLoader
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.ImageRequest
import com.yenaly.han1meviewer.constant.DESKTOP_USER_AGENT
import com.yenaly.han1meviewer.logic.network.HDns
import com.yenaly.han1meviewer.logic.network.HProxySelector
import okhttp3.OkHttpClient
import java.time.LocalDate
import java.util.concurrent.TimeUnit

internal fun currentGetchuDateCode(): String {
    val now = LocalDate.now()
    return "%04d%02d".format(now.year, now.monthValue)
}

internal fun shiftGetchuMonthCode(code: String, delta: Int): String {
    var year = code.substring(0, 4).toInt()
    var month = code.substring(4, 6).toInt() + delta
    while (month < 1) {
        month += 12
        year -= 1
    }
    while (month > 12) {
        month -= 12
        year += 1
    }
    return "%04d%02d".format(year, month)
}

internal fun getchuDateLabel(code: String): String {
    return "${code.substring(0, 4)}/${code.substring(4, 6).toInt()}"
}

internal fun getchuMonthOptions(centerCode: String): List<String> {
    return (-12..12).map { delta -> shiftGetchuMonthCode(centerCode, delta) }
}

@Composable
internal fun getchuImageRequest(url: String?): ImageRequest {
    val context = LocalContext.current
    return ImageRequest.Builder(context)
        .data(url)
        .build()
}

/**
 * Getchu 专用 ImageLoader 的进程级单例。
 *
 * 它自带一份 OkHttpClient（独立 DNS / 代理 / Referer 拦截器）与 8MB 内存缓存；
 * 按页创建会让每次进出 Getchu 都多一份连接池与缓存，且页面没有释放时机。
 * 页面只作为消费者引用它，不负责 shutdown——缓存在进程存活期间复用。
 */
@Volatile
private var getchuImageLoaderInstance: ImageLoader? = null

private val GetchuImageLoaderLock = Any()

internal fun getchuImageLoader(context: Context): ImageLoader {
    getchuImageLoaderInstance?.let { return it }
    return synchronized(GetchuImageLoaderLock) {
        getchuImageLoaderInstance ?: createGetchuImageLoader(context.applicationContext).also {
            getchuImageLoaderInstance = it
        }
    }
}

@Composable
internal fun rememberGetchuImageLoader(): ImageLoader {
    val context = LocalContext.current
    return remember(context) { getchuImageLoader(context) }
}

private fun createGetchuImageLoader(context: Context): ImageLoader {
    val imageClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .dns(HDns())
        .proxySelector(HProxySelector())
        .addInterceptor { chain ->
            val request = chain.request()
            val url = request.url
            val builder = request.newBuilder()
            if (url.host == "www.getchu.com" && url.encodedPath.startsWith("/brandnew/")) {
                builder
                    .header("User-Agent", DESKTOP_USER_AGENT)
                    .header("Referer", "https://www.getchu.com/")
                    .header("Cookie", "getchu_adalt_flag=getchu.com; gc=gc")
            }
            chain.proceed(builder.build())
        }
        .build()
    return ImageLoader.Builder(context)
        // getchu 需要独立的 Referer/DNS，无法复用全局 ImageLoader；
        // 这里显式限制内存缓存，否则会再按堆比例开一份缓存，与全局那份叠加。
        .memoryCache {
            MemoryCache.Builder()
                .maxSizeBytes(GETCHU_IMAGE_MEMORY_CACHE_BYTES)
                .build()
        }
        .components {
            add(OkHttpNetworkFetcherFactory(callFactory = { imageClient }))
        }
        .build()
}

private const val GETCHU_IMAGE_MEMORY_CACHE_BYTES = 8L * 1024 * 1024
