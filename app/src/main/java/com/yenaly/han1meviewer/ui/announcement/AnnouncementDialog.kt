package com.yenaly.han1meviewer.ui.announcement

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.model.Announcement
import com.yenaly.han1meviewer.ui.component.dialog.ConfirmDialog
import com.yenaly.han1meviewer.ui.component.dialog.DialogAction
import com.yenaly.han1meviewer.ui.component.dialog.DialogBody
import com.yenaly.han1meviewer.ui.component.dialog.SkinDialogFrame
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.component.preview.fakeAnnouncements
import com.yenaly.han1meviewer.ui.home.saveImageToGallery
import com.yenaly.han1meviewer.ui.skin.HanimeImageOverlay
import com.yenaly.han1meviewer.ui.skin.currentSkinShapes
import com.yenaly.han1meviewer.ui.theme.HanimeTypeScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 公告详情弹窗。
 *
 * 弹窗窗口与底部按钮按皮肤分派（见 [SkinDialogFrame]）：标题走对话框标题，正文限高由
 * [DialogBody] 负责；正文内的图片点按全屏、长按保存。全屏图片查看器是独立的全屏窗口，
 * COUI 没有等价容器，仍用裸 [Dialog]。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AnnouncementDialog(
    announcementData: Announcement,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var fullScreenImageVisible by remember { mutableStateOf(false) }
    var saveImageConfirmVisible by remember { mutableStateOf(false) }
    // 须在父 composition 读，见 DialogBody
    val windowHeightPx = LocalWindowInfo.current.containerSize.height
    val saveImageHint = stringResource(R.string.long_press_to_save_image)

    // negativeText 在模型里没有配对的动作文案，也没有可执行的语义：
    // 它渲染出来的按钮与确认按钮完全同效（都只是关闭弹窗），等于给用户一个假动作（T-e-39）。
    // 因此这里不再下发该按钮，只保留确认动作。
    val actions = listOf(
        DialogAction(
            text = announcementData.positiveText?.takeIf { it.isNotBlank() }
                ?: stringResource(R.string.i_understand),
            onClick = onDismiss,
            primary = true,
        ),
    )

    // 窗口与按钮排布按皮肤交给所属库（HyperOS 走 Miuix WindowDialog，ColorOS 走 COUI Dialog），
    // 正文仍是同一份 Miuix 排版，见 SkinDialogFrame。
    SkinDialogFrame(
        visible = true,
        title = announcementData.title,
        onDismissRequest = onDismiss,
        actions = actions,
        windowHeightPx = windowHeightPx,
        content = {
            DialogBody(windowHeightPx) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (announcementData.timestamp > 0) {
                        Text(
                            text = announcementData.getFormattedDate(),
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            fontSize = HanimeTypeScale.BodySmall.fontSize,
                            lineHeight = HanimeTypeScale.BodySmall.lineHeight,
                            letterSpacing = HanimeTypeScale.BodySmall.letterSpacing,
                        )
                        Spacer(Modifier.height(12.dp))
                    }

                    Text(
                        text = announcementData.getFormatedContent(),
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        fontSize = HanimeTypeScale.BodyMedium.fontSize,
                        lineHeight = HanimeTypeScale.BodyMedium.lineHeight,
                        letterSpacing = HanimeTypeScale.BodyMedium.letterSpacing,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    if (!announcementData.imageUrl.isNullOrBlank()) {
                        Spacer(Modifier.height(16.dp))
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(announcementData.imageUrl)
                                .crossfade(true)
                                .build(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(currentSkinShapes().controlCorner))
                                .combinedClickable(
                                    onLongClickLabel = saveImageHint,
                                    onClick = { fullScreenImageVisible = true },
                                    onLongClick = { saveImageConfirmVisible = true },
                                ),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = saveImageHint,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            fontSize = HanimeTypeScale.LabelSmall.fontSize,
                            lineHeight = HanimeTypeScale.LabelSmall.lineHeight,
                            letterSpacing = HanimeTypeScale.LabelSmall.letterSpacing,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        },
    )

    if (fullScreenImageVisible && !announcementData.imageUrl.isNullOrBlank()) {
        Dialog(
            onDismissRequest = { fullScreenImageVisible = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = announcementData.imageUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .combinedClickable(
                            onLongClickLabel = saveImageHint,
                            onClick = { fullScreenImageVisible = false },
                            onLongClick = { saveImageConfirmVisible = true },
                        ),
                )
                Text(
                    text = saveImageHint,
                    color = HanimeImageOverlay.Content,
                    fontSize = HanimeTypeScale.LabelSmall.fontSize,
                    lineHeight = HanimeTypeScale.LabelSmall.lineHeight,
                    letterSpacing = HanimeTypeScale.LabelSmall.letterSpacing,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 20.dp)
                        .clip(RoundedCornerShape(currentSkinShapes().capsuleCorner))
                        .background(HanimeImageOverlay.CardScrim)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
        }
    }

    if (saveImageConfirmVisible && !announcementData.imageUrl.isNullOrBlank()) {
        val imageUrl = announcementData.imageUrl
        ConfirmDialog(
            visible = true,
            title = stringResource(R.string.save_image_confirm),
            message = "",
            confirmText = stringResource(R.string.sure),
            dismissText = stringResource(R.string.cancel),
            onConfirm = {
                saveImageConfirmVisible = false
                // 成功与失败提示由 saveImageToGallery 自己发，这里只负责切到 IO
                scope.launch {
                    withContext(Dispatchers.IO) { saveImageToGallery(context, imageUrl) }
                }
            },
            onDismiss = { saveImageConfirmVisible = false },
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun AnnouncementDialogPreview(){
    ComponentPreview {
        AnnouncementDialog(
            announcementData = fakeAnnouncements[1],
            onDismiss = { }
        )
    }
}
