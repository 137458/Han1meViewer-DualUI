package com.yenaly.han1meviewer.ui.search.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.entity.HanimeAdvancedSearchHistoryEntity
import top.yukonga.miuix.kmp.basic.Icon
import com.yenaly.han1meviewer.ui.component.button.HanimeIconButton
import com.yenaly.han1meviewer.ui.skin.currentSkinShapes
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun AdvancedSearchHistoryCard(
    history: HanimeAdvancedSearchHistoryEntity,
    onDelete: () -> Unit,
    onClick: () -> Unit,
) {
    val type = stringResource(R.string.type)
    val sortOption = stringResource(R.string.sort_option)
    val pairWidely = stringResource(R.string.pair_widely)
    val releaseDate = stringResource(R.string.release_date)
    val duration = stringResource(R.string.duration)
    val tag = stringResource(R.string.tag)
    val brand = stringResource(R.string.brand)
    // 分隔符随语言走（zh/ja 用「、」，en 用「 · 」），不再硬编码 " || "
    val separator = stringResource(R.string.search_condition_separator)
    val conditions = remember(history, separator) {
        buildList {
            history.genre?.takeIf { it.isNotBlank() }?.let { add("$type: $it") }
            history.sort?.takeIf { it.isNotBlank() }?.let { add("$sortOption: $it") }
            if (history.broad == true) add(pairWidely)
            history.date?.takeIf { it.isNotBlank() }?.let { add("$releaseDate: $it") }
            history.duration?.takeIf { it.isNotBlank() }?.let { add("$duration: $it") }
            if (!history.tags.isNullOrBlank()) add("$tag: ${history.tags}")
            if (!history.brands.isNullOrBlank()) add("$brand: ${history.brands}")
        }.joinToString(separator)
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        // 圆角走皮肤令牌，与同页 SearchAppBar / 高级搜索弹层同源（原硬编码 14.dp）。
        shape = RoundedCornerShape(currentSkinShapes().tightCorner),
        color = MiuixTheme.colorScheme.surfaceContainer,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                history.query?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        text = it,
                        style = MiuixTheme.textStyles.title2,
                        color = MiuixTheme.colorScheme.onSurface,
                    )
                }
                if (conditions.isNotBlank()) {
                    Text(
                        text = conditions,
                        style = MiuixTheme.textStyles.footnote1,
                        maxLines = 2,
                        // 长条件在第二行末尾显示省略号，而不是被硬截断
                        overflow = TextOverflow.Ellipsis,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
            HanimeIconButton(onClick = onDelete) {
                Icon(
                    painter = painterResource(R.drawable.ic_baseline_delete_24),
                    contentDescription = stringResource(R.string.delete),
                )
            }
        }
    }
}