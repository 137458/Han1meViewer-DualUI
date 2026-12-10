package com.yenaly.han1meviewer.ui.announcement

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.model.Announcement
import com.yenaly.han1meviewer.ui.component.dialog.DialogAction
import com.yenaly.han1meviewer.ui.component.dialog.DialogBody
import com.yenaly.han1meviewer.ui.component.dialog.SkinDialogFrame
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.component.preview.fakeAnnouncements
import com.yenaly.han1meviewer.ui.skin.currentSkinShapes
import com.yenaly.han1meviewer.ui.theme.HanimeTypeScale
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 显示完整公告列表弹窗。
 *
 * 窗口与底部按钮按皮肤分派（见 [SkinDialogFrame]），对话框自负窗口，不依赖 Scaffold 宿主。
 *
 * @param announcements 可供选择的公告列表。
 * @param onDismiss 关闭弹窗时调用。
 */
@Composable
fun AnnouncementListDialog(
    announcements: List<Announcement>,
    onDismiss: () -> Unit
) {
    var selectedAnnouncement by remember { mutableStateOf<Announcement?>(null) }

    // 须在父 composition 读，见 DialogBody
    val windowHeightPx = LocalWindowInfo.current.containerSize.height

    SkinDialogFrame(
        visible = true,
        title = stringResource(R.string.announcement_list),
        onDismissRequest = onDismiss,
        actions = listOf(DialogAction(text = stringResource(R.string.close), onClick = onDismiss)),
        windowHeightPx = windowHeightPx,
        content = {
            // 正文的限高与滚动由 DialogBody 负责，这里不能再套 verticalScroll。
            DialogBody(windowHeightPx) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    announcements.forEach { item ->
                        Surface(
                            color = MiuixTheme.colorScheme.surface,
                            shape = RoundedCornerShape(currentSkinShapes().smallCorner),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedAnnouncement = item },
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                            ) {
                                Text(
                                    text = item.title,
                                    color = MiuixTheme.colorScheme.onSurface,
                                    fontSize = HanimeTypeScale.LabelLarge.fontSize,
                                    lineHeight = HanimeTypeScale.LabelLarge.lineHeight,
                                    letterSpacing = HanimeTypeScale.LabelLarge.letterSpacing,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
            }
        },
    )

    selectedAnnouncement?.let { announcement ->
        AnnouncementDialog(
            announcementData = announcement,
            onDismiss = { selectedAnnouncement = null }
        )
    }
}

@Preview(showBackground = true, name = "公告列表弹窗", showSystemUi = true)
@Composable
private fun AnnouncementListDialogPreview() {
    ComponentPreview {
        AnnouncementListDialog(
            announcements = fakeAnnouncements,
            onDismiss = {}
        )
    }
}
