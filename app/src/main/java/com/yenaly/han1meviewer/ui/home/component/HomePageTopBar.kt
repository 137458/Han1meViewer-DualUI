package com.yenaly.han1meviewer.ui.home.component

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.feedback.GlobalToasts
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import com.yenaly.han1meviewer.ui.component.button.HanimeIconButton
import top.yukonga.miuix.kmp.basic.InputField
import top.yukonga.miuix.kmp.basic.SearchBar
import top.yukonga.miuix.kmp.basic.SearchClearButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.time.Duration.Companion.milliseconds

/**
 * 渲染首页顶部栏，包含抽屉入口、搜索入口和新番列表入口。
 *
 * 搜索使用 Miuix 官方 [SearchBar]：点击后就地展开输入，提交（IME 搜索/清除后的搜索图标）
 * 时带关键词进入搜索页；新番入口是搜索栏右侧的常驻按钮。
 *
 * @param onSearchClick 提交搜索时调用，参数为当前关键词（可能为空）。
 * @param onNavigateToPreview 点击新番按钮时调用。
 * @param modifier 应用于顶部栏根布局的修饰符。
 */
@Composable
fun HomePageTopBar(
    onSearchClick: (String) -> Unit,
    onNavigateToPreview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val placeholders = stringArrayResource(R.array.search_placeholders)
    val randomHint = remember(placeholders) { placeholders.random() }
    val scope = rememberCoroutineScope()
    var clickCount by remember { mutableIntStateOf(0) }
    val activity = LocalActivity.current
    val meow = stringResource(R.string.meow)
    val hiss = stringResource(R.string.hiss)
    val growl = stringResource(R.string.growl)
    val search = stringResource(R.string.search)
    val clear = stringResource(R.string.clear)
    val focusManager = LocalFocusManager.current
    var query by rememberSaveable { mutableStateOf("") }
    var expanded by rememberSaveable { mutableStateOf(false) }

    fun submitSearch() {
        expanded = false
        focusManager.clearFocus()
        onSearchClick(query.trim())
    }

    Surface(
        color = MiuixTheme.colorScheme.surface,
        modifier = modifier
            .fillMaxWidth()
            // 阴影必须排在裁剪之外：drawWithContent 里的 clipRect 会连内层画出的阴影外沿一起裁平，
            // 顺序反过来后裁剪只作用在顶栏内容上。
            .shadow(elevation = 2.dp)
            .drawWithContent {
                clipRect(
                    left = 0f,
                    top = 0f,
                    right = size.width,
                    bottom = size.height + 2.dp.toPx()
                ) {
                    this@drawWithContent.drawContent()
                }
            }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                // 首页不走 HanimeScaffold，顶栏自己画到状态栏下：外层 Surface 铺满状态栏区，
                // 内容在这里让出状态栏高度。
                .statusBarsPadding()
                .padding(horizontal = 4.dp, vertical = 4.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_baseline_h_chan_single_color),
                contentDescription = null,
                tint = MiuixTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(horizontal = 1.dp)
                    .size(50.dp)
                    .clickable {
                        clickCount++
                        when (clickCount) {
                            3 -> { GlobalToasts.show(message = "😺$meow", level = GlobalToasts.ToastLevel.INFO) }
                            6 -> { GlobalToasts.show(message = "😼$meow $meow", level = GlobalToasts.ToastLevel.SUCCESS) }
                            9 -> { GlobalToasts.show(message = "🙀$growl", level = GlobalToasts.ToastLevel.WARNING) }
                            12 -> {
                                GlobalToasts.show(message = "😾$hiss", level = GlobalToasts.ToastLevel.ERROR)
                                scope.launch {
                                    delay(1000.milliseconds)
                                    activity?.finish()
                                }
                            }
                        }
                    },
            )
            SearchBar(
                inputField = {
                    InputField(
                        query = query,
                        onQueryChange = { query = it },
                        onSearch = { submitSearch() },
                        expanded = expanded,
                        onExpandedChange = { expanded = it },
                        label = randomHint,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = search,
                                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        trailingIcon = if (query.isNotEmpty()) {
                            {
                                SearchClearButton(
                                    onClick = { query = "" },
                                    contentDescription = clear,
                                )
                            }
                        } else {
                            null
                        },
                    )
                },
                onExpandedChange = { expanded = it },
                modifier = Modifier.weight(1f),
                expanded = expanded,
                // 首页只把搜索栏作为入口：展开后的建议区留在搜索页，不在这里渲染。
                content = {},
            )
            // 新番入口必须常驻在搜索栏之外：SearchBar 的 outsideEndAction 只在 expanded
            // 为 true 时渲染，放进去会让默认折叠态完全没有入口。
            HanimeIconButton(onClick = onNavigateToPreview) {
                Icon(
                    painter = painterResource(R.drawable.ic_baseline_newspaper_24),
                    contentDescription = stringResource(R.string.hanime_list),
                    tint = MiuixTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Preview(showBackground = true, name = "首页顶栏")
@Composable
private fun HomePageTopBarPreview() {
    ComponentPreview {
        HomePageTopBar(
            onSearchClick = {},
            onNavigateToPreview = {}
        )
    }
}
