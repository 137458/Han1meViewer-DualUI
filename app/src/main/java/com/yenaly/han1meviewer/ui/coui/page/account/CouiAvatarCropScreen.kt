// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.account

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import cn.mucute.compose.avatar.cropper.AvatarCropper
import cn.mucute.compose.avatar.cropper.CropShape
import cn.mucute.compose.avatar.cropper.CropState
import cn.mucute.compose.avatar.cropper.rememberCropState
import com.itos.coui.theme.CouiTheme
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.coui.component.CouiDimens
import com.yenaly.han1meviewer.ui.coui.component.CouiLoadingState
import com.yenaly.han1meviewer.ui.coui.component.CouiScaffold
import com.yenaly.han1meviewer.ui.coui.component.CouiTag
import com.yenaly.han1meviewer.ui.coui.component.couiGoBack
import com.yenaly.han1meviewer.ui.coui.component.rememberCouiNavigator
import com.yenaly.han1meviewer.ui.navigation.AvatarCropRoute
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 头像裁剪页 ColorOS 入口。
 *
 * 裁剪交互本身依赖第三方 [AvatarCropper] 的手势状态，外壳与按钮走 COUI，
 * 产物经 [CouiAvatarCropBridge] 交回账号页上传。
 */
@Composable
fun CouiAvatarCropScreen(key: AvatarCropRoute) {
    val context = LocalContext.current
    val navigator = rememberCouiNavigator()
    val cropState = rememberCropState()
    val scope = rememberCoroutineScope()

    var bitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var processing by remember { mutableStateOf(false) }

    val onCancel: () -> Unit = { navigator.couiGoBack() }

    LaunchedEffect(key.sourceUri) {
        val decoded = withContext(Dispatchers.IO) {
            couiDecodeImageBitmap(context, key.sourceUri)
        }
        if (decoded == null) onCancel() else bitmap = decoded
    }

    val onConfirm: () -> Unit = {
        val source = bitmap
        if (!processing && source != null) {
            processing = true
            scope.launch {
                val cropped = cropState.crop(source)
                val file = if (cropped != null) {
                    withContext(Dispatchers.IO) { couiSaveAvatarFile(context, cropped) }
                } else {
                    null
                }
                if (file != null) {
                    CouiAvatarCropBridge.publish(file.absolutePath)
                    onCancel()
                } else {
                    processing = false
                }
            }
        }
    }

    CouiScaffold(
        title = stringResource(R.string.crop_avatar),
        onBack = onCancel,
    ) { padding ->
        // 裁剪页没有滚动节点：画布与按钮整体在安全区内居中，整块让出 padding 即正确版式；
        // 顶栏因此拿不到正文采样对象，属预期。
        CouiAvatarCropContent(
            modifier = Modifier.padding(padding),
            bitmap = bitmap,
            cropState = cropState,
            processing = processing,
            onCancel = onCancel,
            onConfirm = onConfirm,
        )
    }
}

/**
 * 头像裁剪页无状态内容：裁剪画布 + 取消/确定。
 *
 * @param bitmap 待裁剪位图，null 表示仍在解码
 * @param cropState 裁剪手势状态（由框架层持有）
 * @param processing 是否正在导出裁剪结果
 * @param onCancel 取消并返回
 * @param onConfirm 导出并回传结果
 */
@Composable
fun CouiAvatarCropContent(
    bitmap: ImageBitmap?,
    cropState: CropState,
    processing: Boolean,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap == null) {
            CouiLoadingState()
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    AvatarCropper(
                        imageBitmap = bitmap,
                        state = cropState,
                        shape = CropShape.Square,
                        modifier = Modifier.fillMaxSize(),
                        backgroundColor = CouiTheme.colorScheme.background,
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(CouiDimens.Space16),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    CouiTag(
                        text = stringResource(R.string.cancel),
                        selected = false,
                        onClick = if (processing) null else onCancel,
                    )
                    CouiTag(
                        text = stringResource(R.string.confirm),
                        selected = true,
                        onClick = if (processing) null else onConfirm,
                    )
                }
            }
        }
    }
}

/** 按系统版本解码图片：[ImageDecoder] 优先，低版本回落到 [MediaStore]。 */
private fun couiDecodeImageBitmap(context: Context, sourceUri: String): ImageBitmap? = try {
    val uri = sourceUri.toUri()
    val decoded = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        ImageDecoder.decodeBitmap(source)
    } else {
        @Suppress("DEPRECATION")
        MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
    }
    decoded.copy(Bitmap.Config.ARGB_8888, true).asImageBitmap()
} catch (e: Exception) {
    e.printStackTrace()
    null
}

/** 把裁剪结果写到缓存目录，返回可上传的 JPEG 文件。 */
private fun couiSaveAvatarFile(context: Context, imageBitmap: ImageBitmap): File? = try {
    val bitmap = imageBitmap.asAndroidBitmap()
    val avatarFile = File(context.cacheDir, "coui_avatar_${System.currentTimeMillis()}.jpg")
    FileOutputStream(avatarFile).use { out ->
        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
        out.flush()
    }
    avatarFile
} catch (e: Exception) {
    e.printStackTrace()
    null
}
