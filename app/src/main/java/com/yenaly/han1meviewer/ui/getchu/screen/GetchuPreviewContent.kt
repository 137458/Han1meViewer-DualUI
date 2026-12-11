package com.yenaly.han1meviewer.ui.getchu.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import com.yenaly.han1meviewer.logic.getchu.GetchuPreview
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyColumn
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.component.preview.fakeGetchuPreview
import com.yenaly.han1meviewer.ui.theme.SpacingMedium
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun GetchuPreviewContent(
    preview: GetchuPreview,
    onOpenDetail: (String) -> Unit,
    imageLoader: ImageLoader,
    contentPadding: PaddingValues = PaddingValues(),
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.surface),
        contentPadding = PaddingValues(
            start = SpacingMedium,
            end = SpacingMedium,
            top = contentPadding.calculateTopPadding() + SpacingMedium,
            bottom = contentPadding.calculateBottomPadding() + SpacingMedium,
        ),
        verticalArrangement = Arrangement.spacedBy(SpacingMedium),
    ) {
        preview.groups.forEach { group ->
            item(key = "date-${group.releaseDate}") {
                Text(
                    text = group.releaseDate,
                    style = MiuixTheme.textStyles.title2,
                    fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.onSurface
                )
            }
            items(group.items, key = { it.id }) { item ->
                GetchuPreviewItemCard(
                    item = item,
                    onClick = { onOpenDetail(item.id) },
                    imageLoader = imageLoader
                )
            }
        }
    }
}

@Preview
@Composable
private fun GetchuPreviewContentPreview() {
    ComponentPreview {
        val context = LocalContext.current
        GetchuPreviewContent(
            preview = fakeGetchuPreview,
            onOpenDetail = {},
            imageLoader = ImageLoader(context).newBuilder().build()
        )
    }
}
