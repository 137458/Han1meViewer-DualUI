// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text

/**
 * 页面级排版包装，统一各批次使用的 [CouiTextKind]，避免同层页面字号漂移。
 *
 * 只透传 COUI 语义排版预设，不覆盖 [Text] 的默认对齐方式：
 * COUI 的 GroupTitle / GroupFooter 自带起始对齐，其余按预设居中。
 */
@Composable
fun CouiTextTitle(text: String, modifier: Modifier = Modifier) {
    Text(modifier = modifier, text = text, kind = CouiTextKind.HomeTitle)
}

@Composable
fun CouiTextSection(text: String, modifier: Modifier = Modifier) {
    Text(modifier = modifier, text = text, kind = CouiTextKind.GroupTitle)
}

@Composable
fun CouiTextBody(text: String, modifier: Modifier = Modifier) {
    Text(modifier = modifier, text = text, kind = CouiTextKind.ItemTitle)
}

@Composable
fun CouiTextCaption(text: String, modifier: Modifier = Modifier) {
    Text(modifier = modifier, text = text, kind = CouiTextKind.ItemSummary)
}
