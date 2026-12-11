package com.yenaly.han1meviewer.ui.settings.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.entity.HKeyframeEntity
import com.yenaly.han1meviewer.logic.entity.HKeyframeHeader
import com.yenaly.han1meviewer.logic.entity.HKeyframeType
import com.yenaly.han1meviewer.ui.component.content.EmptyContent
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyColumn
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.navigation.settings.LocalSettingsContentPadding
import com.yenaly.han1meviewer.ui.navigation.settings.rememberSettingsListContentPadding
import com.yenaly.han1meviewer.ui.player.PlayerUtils
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun SharedHKeyframesScreen(
    items: List<HKeyframeType>,
    onOpenVideo: (String) -> Unit,
) {
    if (items.isEmpty()) {
        // 与列表页一致：空态居中，不贴左上角（T-e-33）
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(LocalSettingsContentPadding.current),
            contentAlignment = Alignment.Center,
        ) {
            EmptyContent(hint = stringResource(R.string.here_is_empty))
        }
        return
    }

    // key 只取业务标识（分组名 / 视频码），列表增删后未变更项仍是同一个 key，
    // 不会因下标位移被整体重建；同名的重复项才追加出现序号，避免 LazyColumn key 冲撞。
    val keys = remember(items) { items.toStableKeys() }
    LazyColumn(
        contentPadding = rememberSettingsListContentPadding(
            extraHorizontal = 12.dp,
            extraTop = 12.dp,
            extraBottom = 12.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        itemsIndexed(
            items = items,
            key = { index, _ -> keys[index] },
        ) { _, item ->
            when (item) {
                is HKeyframeHeader -> SharedHeader(item)
                is HKeyframeEntity -> SharedEntityCard(
                    item,
                    onOpenVideo = { onOpenVideo(item.videoCode) })
            }
        }
    }
}

@Composable
private fun SharedHeader(header: HKeyframeHeader) {
    Text(
        text = header.title,
        style = MiuixTheme.textStyles.title3,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
private fun SharedEntityCard(
    entity: HKeyframeEntity,
    onOpenVideo: () -> Unit,
) {
    Card(
        insideMargin = PaddingValues(16.dp),
        onClick = onOpenVideo,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = entity.title,
                style = MiuixTheme.textStyles.body1,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.settings_audit_video_code_label, entity.videoCode),
                color = MiuixTheme.colorScheme.primary,
            )
            Text(
                text = "@${entity.author}",
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            entity.keyframes.forEach { keyframe ->
                HorizontalDivider()
                Text(
                    text = PlayerUtils.stringForTime(keyframe.position),
                    style = MiuixTheme.textStyles.body1,
                    fontWeight = FontWeight.SemiBold,
                )
                keyframe.prompt?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        text = "➥ $it",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
        }
    }
}

/**
 * 列表项的稳定 key：分组头用分组名，关键帧用视频码；只有同名重复项才追加出现序号，
 * 保证既不复用下标（增删会整体重建），也不会出现重复 key 崩溃。
 */
private fun List<HKeyframeType>.toStableKeys(): List<String> {
    val occurrences = HashMap<String, Int>()
    return map { item ->
        val base = when (item) {
            is HKeyframeHeader -> "header:${item.title}"
            is HKeyframeEntity -> "entity:${item.videoCode}"
            else -> "other:${item.itemType}"
        }
        val seen = occurrences.getOrDefault(base, 0)
        occurrences[base] = seen + 1
        if (seen == 0) base else "$base#$seen"
    }
}

@Preview(showBackground = true)
@Composable
private fun SharedHKeyframesScreenPreview() {
    ComponentPreview {
        SharedHKeyframesScreen(
            items = listOf(
                HKeyframeHeader("示例系列", emptyList()),
                HKeyframeEntity(
                    videoCode = "123456",
                    title = "图书室の彼女",
                    keyframes = mutableListOf(
                        HKeyframeEntity.Keyframe(12_000, "进入正题"),
                        HKeyframeEntity.Keyframe(36_000, "高能部分"),
                    ),
                    author = "tester",
                ),
            ),
            onOpenVideo = {},
        )
    }
}
