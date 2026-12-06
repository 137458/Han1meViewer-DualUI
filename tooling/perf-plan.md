# 列表滚动性能：静态审查与真机采集预案

> 卡片：P3H-2（计划书 §5「P3H 深化」）
> 写作用域：本文件 tooling/perf-plan.md（新建，唯一产出）
> 阶段状态：静态审查完成；真机帧数据未采集（按卡面要求，真机采集统一推迟到 P6H-2，本阶段不接设备）
> 下游：P6H-2（真机综合回归，写 tooling/perf-baseline.csv）

计划书依据（组件库重构总计划书.md）：

- 第 389 行：P3H-2 目标「列表滚动性能静态审查 + 采集预案」，验收「每簇 ≥ 1 屏有审查结论（item key 稳定性、重组热点、图片解码上限）；采集命令与判定阈值成文（dumpsys gfxinfo 取 p50/p90/掉帧、阈值 20%）；把待采清单交给 P6H-2」；禁止「不引入 Macrobenchmark 新依赖；不写 metrics-history.csv；不假装已有帧数据」。
- 第 271 行：tooling/perf-baseline.csv 归 P6H-2，P3H-2 只产出本文件。
- 第 449 行：P6H-2 验收原文「按 P3H-2 预案采集每簇 ≥1 屏 p50/p90/掉帧、相对 P0 无劣化 > 20%」。
- 第 478 行：P3/P3H 门禁组合 = 编译 + 单测 + 截图 + metrics.ps1。

---

## 1. 一句话结论

列表侧的问题不在「item key 不稳」，也不在「滚动中读 State 导致整列表重组」，主要集中在三处横切开销：

1. 入场上浮 + 淡入动画默认全开：41 个文件使用共享包装器 AnimatedLazy，只有 3 处显式关掉动画，其余每次 item 进入视口都要建 2 个动画对象 + 1 个协程 + 1 层额外 Box。这是全项目列表开销的第一来源。
2. 图片请求在组合期重建且没有显式解码尺寸：RetryableImage 每次组合都新建 ImageRequest（无 remember），全项目无一处 .size()，解码尺寸完全依赖布局约束。
3. 非惰性列表混在惰性容器里：订阅页作者区、视频简介页相关影片区把全部元素一次性组合并发起全部头像/封面请求。

key 稳定性整体良好：ui 下 57 处惰性容器调用点（LazyColumn 35 + LazyRow 8 + LazyVerticalGrid 14，含包装器内部对 foundation 容器的 3 处引用）、86 处 items/item 调用中，仅 4 处真正缺稳定 key（见 §4.1）。

滚动期读 State 的问题不存在：6 处滚动位置持久化全部写进普通 Map 或普通字段，唯一写 StateFlow 的是 MyPlaylistBottomSheet（每像素一次发射 + 新 Map，但无收集者，故不重组只产生分配）。

---
## 2. 审查方法与覆盖范围

### 2.1 方法

- 全量扫描 app/src/main/java/com/yenaly/han1meviewer/ui 下 242 个 .kt 文件。
- 惰性容器定位结果：LazyColumn 35 处、LazyRow 8 处、LazyVerticalGrid 14 处、LazyHorizontalGrid 0 处。
- key 审计口径：对每个 items( / item( / itemsIndexed( 调用检查其后 8 行内是否出现 key =，忽略 fun 定义行。实跑结果：有 key 64 处，无 key 22 处（其中 18 处是单 item 的 span 页脚/表头/占位，无实际影响）。
- 重组热点判定标准：① 组合期读取 Snapshot State（pagerState.currentPage、scrollState.value 等）；② remember 缺失导致每次组合重算；③ 惰性容器内出现非惰性 forEach/repeat；④ 组合期创建动画/画刷/请求对象。
- 图片判定标准：是否有显式 .size() 或布局约束上限；是否共用同一 ImageLoader；是否 crossfade(true)。

### 2.2 实跑命令与真实输出

M3 指标门禁（P3/P3H 门禁命令；本次只读运行，未加 -WriteBaseline/-AppendCsv/-ExportM3Symbols，未改任何 CSV）：

```powershell
.\tooling\metrics.ps1 -Phase P3H
```

真实输出（2026-12-06 15:08:03，逐字）：

```text
Han1meViewer DesignSystem Metrics (P3H @ 2026-12-06 15:08:03)
================================================================
1. designsystem_packages (token/style/primitive/pattern) : 0 / 4 ()
2. screen_m3_distinct_symbols                            : 20
3. screen_material_theme_refs                            : 9
4. screen_bare_alert_dialog                              : 0 (BasicAlertDialog: 0)
5. foundation_lazy_column_files                          : 4 (excluding AnimatedLazy.kt: 3)
6. setting_row_migrated_screens                          : 0 (legacy ui.component.settings refs: 10)
7. component_m3_distinct_symbols                         : 20
8. ui_hardcoded_dp_count                                 : 1349
9. expressive_api_files                                  : 1
10. unit_test_count                                      : 173
```

与列表滚动直接相关的两行：

- 第 5 行 foundation_lazy_column_files = 4（排除包装器后 3）：仍有文件直连 foundation 的 LazyColumn/LazyVerticalGrid 而绕过 AnimatedLazy，清单见 §4.1 例外项。计划书指标 7 的终态是 0。
- 第 2/3 行 screen_m3_distinct_symbols = 20、screen_material_theme_refs = 9：脚本口径的「屏幕层」是 ui/ 去掉 component/ 与 theme/，因此照样统计 ui/navigation/settings/ 与 ui/main/；P3 准出报告里「/screen/ 目录 M3 import 0 命中」只覆盖 screen 目录本身。见 §8 缺口 G-3（不属本卡写作用域，交 P3H-3）。

key 审计脚本真实输出（节选，完整 22 行见后续 4 处缺陷 + 18 处无影响的单 item）：

```text
### 无 key 的 items/item 调用（22）
checkin/screen/DailyCheckInCalendar.kt:86 | items(firstDayOfWeek - 1) {
checkin/screen/DailyCheckInCalendar.kt:90 | items(daysInMonth) { day ->
checkin/screen/DailyCheckInReport.kt:493 | items(firstDayOfWeek - 1) {
checkin/screen/DailyCheckInReport.kt:496 | items(daysInMonth) { day ->
library/screen/VideoGridContent.kt:71 | item(span = { GridItemSpan(maxLineSpan) }) {
playlist/screen/MyPlaylistBottomSheet.kt:360 | itemsIndexed(playlist) { index, item ->
playlist/screen/PlaylistContent.kt:64 | items(paged.items.playlists) { playlist ->
search/screen/SearchScreen.kt:645 | item(span = { GridItemSpan(maxLineSpan) }) {
settings/screen/SharedHKeyframesScreen.kt:39 | items(items) { item ->
video/screen/VideoIntroductionScreen.kt:927 | items(myList.myListInfo.indices.toList()) { index ->
，
### 有 key 的数量: 64
```

> 真机帧数据：未采集。本文件不含任何实测 p50/p90/掉帧数值，全部帧指标留给 P6H-2 按 §6、§7 采集。

---
## 3. 审查覆盖清单

路径前缀统一省略为 `ui/`（真实根目录 app/src/main/java/com/yenaly/han1meviewer/）。

| 簇 | 屏 | 文件（证据所在） | 是否已出结论 |
|---|---|---|---|
| C1 首页 | 首页 | ui/home/screen/HomePageContent.kt、ui/home/component/CategoryRow.kt、ui/home/component/HeroQueue.kt | 是 |
| C2 内容库（双栏） | 内容库、观看历史、收藏/稍后看 | ui/library/screen/ContentLibraryScreen.kt、ui/library/screen/VideoGridContent.kt、ui/library/screen/WatchHistoryScreen.kt | 是 |
| C3 搜索 | 搜索、高级搜索、滚轮选择器 | ui/search/screen/SearchScreen.kt、ui/search/screen/AdvancedSearchSheet.kt、ui/search/screen/WheelLikeColumn.kt | 是 |
| C4 视频简介 + 评论 | 视频简介、评论、子评论 | ui/video/screen/VideoIntroductionScreen.kt、ui/video/screen/VideoTabScreens.kt、ui/comment/screen/CommentScreen.kt、ui/comment/screen/ChildCommentScreen.kt | 是 |
| C5 订阅 + 播放列表 | 订阅、我的播放列表、播放列表弹层 | ui/subscription/screen/SubscriptionContent.kt、ui/playlist/screen/PlaylistContent.kt、ui/playlist/screen/MyPlaylistBottomSheet.kt | 是 |
| C6 下载 + 账户 + 签到 + 创作中心 | 下载中、已下载、我的账户、签到、创作中心 | ui/download/screen/DownloadingScreen.kt、ui/download/screen/DownloadedScreen.kt、ui/account/screen/ProfileScreen.kt、ui/checkin/screen/DailyCheckInContent.kt、ui/checkin/screen/DailyCheckInCalendar.kt、ui/checkin/screen/DailyCheckInReport.kt、ui/creatorcenter/screen/CreatorCenterContent.kt | 是 |
| C7 设置 + 预览 + getchu | 设置各页、H 关键帧、预览、getchu 列表/详情 | ui/navigation/settings/SettingsNavHost.kt、ui/settings/screen/HKeyframesScreen.kt、ui/settings/screen/SharedHKeyframesScreen.kt、ui/preview/screen/PreviewContent.kt、ui/preview/screen/PreviewInfoCard.kt、ui/getchu/screen/GetchuPreviewContent.kt、ui/getchu/screen/GetchuPreviewComponents.kt | 是 |

覆盖度：7 簇全部有结论。ui 下 57 处惰性容器调用点已全部归位：41 个文件走共享包装器 AnimatedLazy（§4.2），5 个文件直连 foundation 容器（§4.1 例外项），其余为包装器内部对 foundation 容器的 3 处引用与播放器/对话框内的短列表。

---
## 4. 横切问题（跨屏）

### 4.1 key 稳定性与惰性容器接入

结论：key 整体稳定，缺陷集中在 4 处；另有 4 个文件绕过共享包装器。

**缺陷（缺稳定 key）**

| # | 位置 | 现状代码 | 后果 |
|---|---|---|---|
| K-1 | ui/playlist/screen/MyPlaylistBottomSheet.kt:360 | `itemsIndexed(playlist) { index, item ->`（无 key），且 :367 用 index 定位删除目标 `PlaylistSheetDialog.DeleteItemConfirm(itemId, item.title, index)` | 列表增删后 index 语义与组合位置同时漂移：删一项会让其后全部 item 重组，且删除确认弹窗持有的 index 可能指向已位移的元素 |
| K-2 | ui/playlist/screen/PlaylistContent.kt:64 | `items(paged.items.playlists) { playlist ->`（无 key） | 分页追加/刷新时按位置复用组合，reorder 后状态错位 |
| K-3 | ui/settings/screen/SharedHKeyframesScreen.kt:39 | `items(items) { item ->`（items 为 `List<HKeyframeType>`，含 Header 与 Entity 两种子类型） | 头部与实体混排时无稳定身份，编辑/删除后整段重组 |
| K-4 | ui/video/screen/VideoIntroductionScreen.kt:927 | `items(myList.myListInfo.indices.toList()) { index ->` | index 作 key 且每次组合新分配一个 Int 列表；勾选状态用 `selectedStates[index]` 索引对齐 |

低风险但需登记（固定格子，格子数与位置恒定）：ui/checkin/screen/DailyCheckInCalendar.kt:86/90、ui/checkin/screen/DailyCheckInReport.kt:493/496 都是 `items(n)` 的 index key。

脆弱 key 一处：ui/search/screen/WheelLikeColumn.kt:56 `items(values, key = { label(it) })` —— 用显示文本当 key，标签重复会抛 key 冲突异常。

稳定 key 的正例（可作为 P6H-2 采集时的对照基线）：

- ui/search/screen/SearchScreen.kt:634 `key = { it.videoCode }`
- ui/library/screen/WatchHistoryScreen.kt:351 `key = { it.id }`、:583 `key = { it.videoCode }`
- ui/download/screen/DownloadedScreen.kt:128-132 组合 key：`header-${it.groupId}` / `item-${it.parentKey}-${it.data.video.id}`
- ui/download/screen/DownloadingScreen.kt:71 `key = { it.id }`
- ui/settings/screen/HKeyframesScreen.kt:157 `key = { it.videoCode }`
- ui/navigation/settings/SettingsNavHost.kt:210-212 `key = { it.key }`
- ui/getchu/screen/GetchuPreviewContent.kt:35 `key = "date-${group.releaseDate}"`、:43 `key = { it.id }`
- ui/library/screen/ContentLibraryScreen.kt:227 `key = { it.name }`（数据源是 enum entries，天然稳定）

**容器接入例外（绕过 AnimatedLazy，metrics 第 5 行对应项）**

| 文件 | 行 | 说明 |
|---|---|---|
| ui/checkin/screen/DailyCheckInCalendar.kt | 18、60 | 直接 import foundation 的 LazyVerticalGrid |
| ui/checkin/screen/DailyCheckInReport.kt | 19、486 | 同上 |
| ui/player/video/PlayerSideSheets.kt | 24 | 直接 import foundation LazyColumn（播放器侧边抽屉） |
| ui/navigation/settings/SettingsNavHost.kt | 9、201 | 直接 import foundation LazyColumn（设置分类列表） |
| ui/settings/screen/HomeCategoryLayoutDialog.kt | 46 | 以 `LazyColumn as ComposeLazyColumn` 别名直连 |

影响方向：这 5 处「没有入场动画开销」，从滚动帧时长角度反而更轻；但它们是 key 纪律的缺口区（K 系列与 plan 指标 7 的终态 0 都落在这里），P3H-3 清理 M3 残留时应一并对齐。

---
### 4.2 AnimatedLazy 默认入场动画（本审查第一大开销）

证据（ui/component/list/lazy/AnimatedLazy.kt）：

- 三个包装器定义在 :41（LazyColumn）、:73（LazyRow）、:105（LazyVerticalGrid），默认参数 `enableItemAnimation = true` 分别在 :49、:81、:114。
- 关掉动画时 :371-374 直接 early-return `content()`，不建任何额外节点；这条路是零成本替代。
- 开着时每个 item 多两层 Box：:337-339（LazyItemScope 内的 Box）与 :394-402（graphicsLayer Box）。
- 每个可见 item 建 `var visible by remember { mutableStateOf(false) }`（:375）+ `LaunchedEffect(Unit)`（:376-383）+ 两个 `animateFloatAsState`（:384-393，alpha 100ms、scale 180ms），并叠加 stagger 延时 `clampedIndex * 12ms`（:377-381）。

调用面：ui 下 41 个文件 import 该包装器；显式关闭的只有 3 处 —— ui/comment/screen/CommentScreen.kt:298、ui/comment/screen/ChildCommentScreen.kt:223、ui/video/screen/VideoIntroductionScreen.kt:390。也就是说首页、内容库双栏、搜索、订阅、播放列表、观看历史、下载、设置全族、getchu、预览都在付这份开销。

已写在源码里的自查结论（可直接引用）：ui/comment/screen/CommentScreen.kt:293-295 注释原文「播放页禁用 item 入场动画：折叠联动会持续扩展视口，新进入的评论全部以淡入动画进场会造成闪烁；每项动画协程在快速滚动时也会掉帧。」

为什么它是最贵的一项：惰性容器滚动时 item 不断「进入 → 销毁 → 再进入」，`visible` 状态随组合销毁重建，于是每次滑回都是 alpha 0→1 + scale 0.95→1 重播；同时每 item 常驻 1 个协程 + 2 个动画对象 + 额外 1 层 RenderNode。快速滑动时表现为「闪灰/闪烁」，这与源码注释描述的评论页现象同源。

本卡不改代码。候选改进（留给 P5/P6 或后续性能卡决策）：

1. 把 `enableItemAnimation` 的默认值改为 false，只在真正需要入口动画的少数列表（首页 banner 区、内容库一级入口）显式开 true —— 一处改动覆盖 38 个调用点。
2. 或保留默认 true，但给滚动中的列表传 false（需要一个「是否正在快速滚动」的判据，属行为改动，需产品确认）。
3. 若保留动画：把 `scale` 去掉（只留 alpha），可减半动画对象数。

### 4.3 图片请求与解码尺寸

证据（ui/component/video/RetryableImage.kt，全项目封面唯一入口）：

- :33-40 在组合期直接构造 `ImageRequest.Builder(context).data(currentModel).crossfade(true).listener(...).build()`，没有 `remember`；每次重组都新建请求对象与新的 listener 实例。
- :29-30 `var retryCount by remember { mutableIntStateOf(0) }`、`var currentModel by remember { mutableStateOf(model) }` 都没有 key，model 变化（换视频、翻页复用 item）时 currentModel 不会重置，旧的 `?retry=N` 会残留在新 URL 上。
- :45-50 失败重试靠改 URL：`currentModel = "$model?retry=$retryCount"`，最多 retryLimit（默认 1）次。
- 全项目无任何 `.size()` / Size 显式声明。解码尺寸完全由布局约束推导；封面在 ui/component/video/VideoCardItem.kt:92 `.aspectRatio(imageAspectRatio)`（16:9 或 3:4，:72 计算）+ :97 `fillMaxSize()`，因此每个格子的解码尺寸等于格子像素尺寸 —— 这一点是「有上限」的，不会出现按原图解码的情况。
- `crossfade(true)` 对每个 item 都开，滚动时新进视口的图片会走淡入，与 4.2 的入场动画叠加。

未能离线确认的一点（必须留给 P6H-2）：Coil 3.5.0 的 `ImageRequest.equals` 是否把 `listener` 纳入比较。若纳入，则每次重组都判定请求「变了」并重启加载；若不纳入，则只是多分配一个对象。本机 gradle/maven 缓存内找不到 coil-core 制品，无法离线反查，禁止凭记忆下结论。

全局缓存配置（已核实）：app/HanimeApplication.kt:80-101 统一 ImageLoader，:77 常量 `IMAGE_MEMORY_CACHE_BYTES = 32L * 1024 * 1024`，:74-75 注释给出理由「Coil3 默认会使用堆的 20%，在 256 MB 堆的设备上约 51 MB；再叠加播放器缓冲后很容易触发 OOM」；:107-108 `onTrimMemory >= TRIM_MEMORY_UI_HIDDEN` 时清内存缓存。未配置 DiskCache。

### 4.4 滚动位置持久化（结论：没有 State 灾难，只有分配）

| 屏 | 写入口 | 载体 | 每像素写 | 是否触发重组 |
|---|---|---|---|---|
| 视频简介 | ui/video/screen/VideoIntroductionScreen.kt:380-386 → ui/video/screen/VideoTabScreens.kt:139-141 | ui/video/viewmodel/VideoViewModel.kt:161-174 写 videoIntroUiStateMap（:92 普通 mutableMapOf） | 是（无 distinctUntilChanged） | 否 |
| 评论 | ui/comment/screen/CommentScreen.kt:165-171 | ui/comment/viewmodel/CommentViewModel.kt:134-144 写 commentUiStateMap（:52 普通 map） | 是（无 distinctUntilChanged） | 否 |
| 搜索 | ui/search/screen/SearchScreen.kt:235-242 | ui/search/viewmodel/SearchViewModel.kt:89-98 写 state: MutableMap<String, Any?> | 是（有 distinctUntilChanged） | 否 |
| 观看历史 | ui/library/screen/WatchHistoryScreen.kt:444-461 | 本地 `var sortBarVisible by rememberSaveable` | 是 | 否（同值赋值不触发） |
| 创作中心 | ui/creatorcenter/screen/CreatorCenterContent.kt:130-147 | 同上 | 是 | 否 |
| 播放列表弹层 | ui/playlist/screen/MyPlaylistBottomSheet.kt:139-144 | ui/playlist/viewmodel/MyPlayListViewModel.kt:134-148 写 MutableStateFlow `_playlistSheetScrollStates.update { ... }` | 是（无 distinctUntilChanged） | 否（UI 只调 getPlaylistSheetScrollState :150-152 普通读，无收集者） |

关键判断：这些载体都不是 `Snapshot State`，所以滚动过程中不会因为写入而重组列表；「滚动中读 State 导致整列表重组」在本项目不成立。唯一持续成本是播放列表弹层每像素一次 StateFlow 发射 + 新 Map + 新 data class（GC 压力，不是重组）。

读写分离正确的两处，可作为规范样例：

- ui/comment/screen/CommentScreen.kt:446-463 `rememberCommentFabVisibility` 用 `derivedStateOf` 包住 `firstVisibleItemIndex` / `firstVisibleItemScrollOffset` / `lastScrolledBackward` / `lastScrolledForward`，只有 FAB 会随滚动重组。
- ui/subscription/screen/SubscriptionContent.kt:197-201 用 `derivedStateOf` 包 `scrollState.value` / `scrollState.maxValue`。

风险提示（前置条件必须写清）：视频简介与评论两条链路的「安全」依赖「写入普通 Map 而不是 State」。一旦 P5/P6 把 `videoIntroUiStateMap` 或 `commentUiStateMap` 改成 `MutableStateFlow`/`mutableStateOf` 且有人在组合期读，立刻退化成每帧全列表重组。

---
### 4.5 非惰性列表（隐藏在惰性容器里的全量组合）

| 位置 | 现状 | 后果 |
|---|---|---|
| ui/subscription/screen/SubscriptionContent.kt:188-250（ArtistListSection） | 外层是 LazyVerticalGrid 的**单个 span item**（:110），内部用 `repeat(artistColumnCount)`（:242）× `repeat(artistRows)`（:247）铺满全部作者，横滑容器是 `horizontalScroll`（:239）而非 LazyRow | 订阅 100 位作者 = 一次组合 100 个作者格 + 同时发起 100 个头像请求；且全部留在内存里 |
| ui/subscription/screen/SubscriptionContent.kt:110-130 | 上述整块又被 `AnimatedContent(targetState = artists, fadeIn 300ms / fadeOut 200ms)`（:111-116）包住 | 作者列表一旦变化（首屏到达、切换账号），新旧两份会同时组合 300ms |
| ui/video/screen/VideoIntroductionScreen.kt:1605-1639（RelatedVideosSection） | `FlowRow` + `videos.forEach`（:1621-1635），非惰性 | 相关影片一次全量组合 + 全部封面请求同时发起；该区块还被独立成「相关影片标签页」复用（ui/video/screen/VideoTabScreens.kt:156-162） |
| ui/home/component/HeroQueue.kt:76 | LazyColumn 用于 3 屏高度的轮播队列 | 影响小，登记备查 |

注：订阅页的作者区数据 `subscriptions` 只在第一页返回，所以「加载更多」不会反复重放 AnimatedContent（logic/model/MySubscriptions.kt:6-17 里 MySubscriptions / SubscriptionItem 都是 data class，targetState 比较是结构相等）。真正的成本在首屏一次性铺满。

### 4.6 组合期轻量计算（单项小、乘上 item 数就显著）

| 位置 | 每 item 每次组合做的事 |
|---|---|
| ui/component/video/VideoCardItem.kt:70、:71 | `dimensionResource(R.dimen.video_view_and_time_and_duration)`、`dimensionResource(R.dimen.view_view_and_time_icon_size)` 各取一次资源并转 sp |
| ui/component/video/VideoCardItem.kt:132-137 | `Brush.verticalGradient(colors = listOf(Color.Transparent, surfaceVariant))` 每次新建画刷与颜色列表 |
| ui/component/video/VideoCardItem.kt:150 | `DisplayTextLocalizer.localizeViews(it)`；实现见 util/text/DisplayTextLocalizer.kt:9-16，预编译 Regex 但每次仍 `text.trim()` + `matchEntire` + 组串，英文分支还要走 :92-96 的 `BigDecimal` |
| ui/component/video/VideoCardItem.kt:98-99、:143、:159 | `painterResource` 3 次（Compose 内部有缓存，成本低，登记备查） |
| ui/home/component/CategoryRow.kt:84 | `val uniqueVideos = videos.distinctBy { it.videoCode }` 无 remember，每次组合分配 LinkedHashSet + List |
| ui/checkin/screen/DailyCheckInCalendar.kt:94-96 | 每个日期格一个 `updateTransition` + `animateColor`，31 格 = 31 个过渡对象常驻 |

### 4.7 双 ImageLoader（图片内存的两份账）

- 全局：app/HanimeApplication.kt:80-101，32 MB 内存缓存上限，未配磁盘缓存。
- getchu 另建一份：ui/getchu/screen/GetchuPreviewUtils.kt:51-74 `createGetchuImageLoader` 自建 OkHttpClient（独立 DNS/代理/Referer 头）与 ImageLoader；在 ui/getchu/screen/GetchuPreviewScreen.kt:62-64、ui/getchu/screen/GetchuPreviewDetailScreen.kt:40-42 用 `remember` 持有，生命周期与屏幕绑定。
- 结论：getchu 列表/详情页存活期间，两份内存缓存并存；getchu 那份未设 `maxSizeBytes`。P6H-2 做内存压力时要在 getchu 页额外看一次 `dumpsys meminfo`。
- 免检项：ui/getchu/screen/GetchuPreviewComponents.kt:161/175、ui/getchu/screen/GetchuPreviewContent.kt:62、ui/getchu/screen/GetchuPreviewDetailContent.kt:301 里的 `ImageLoader(context).newBuilder().build()` 只出现在 `@Preview` 中，不进运行时。

---
## 5. 逐簇审查结论

每簇给出：item key 稳定性 / 重组热点 / 图片解码上限 / 证据 / 判定（轻 / 中 / 重，指静态推断的滚动开销，非实测）。

### C1 首页

| 项 | 结论 |
|---|---|
| item key | 稳定。ui/home/screen/HomePageContent.kt:91 `key = "banner"`、:143 `key = "announcement"`、:156 `key = "category_${category.titleRes}"`；横向条目 ui/home/component/CategoryRow.kt:91 `key = { it.videoCode }` 稳定 |
| 重组热点 | ① ui/home/screen/HomePageContent.kt:131 `HeroQueue(currentIndex = heroPagerState.currentPage)` 在组合期读 State，自动轮播每 5s 翻页一次就重组该 item（仅平板 Constrained 分支）；② ui/home/component/CategoryRow.kt:84 `distinctBy` 无 remember，父级每次重组都重算；③ 默认开入场动画（§4.2） |
| 图片解码 | 走统一 RetryableImage，尺寸由 ui/component/video/VideoCardItem.kt:92 的 aspectRatio + :97 fillMaxSize 约束到格子尺寸；无原图解码风险 |
| remember | 到位：:64 announcements、:67 categories(依赖 data.page)、:70 heroItems |
| 判定 | 中。主要成本是入场动画 + CategoryRow 重算；轮播每 5s 的重组频率远低于滚动帧率 |

### C2 内容库（双栏自绘）

| 项 | 结论 |
|---|---|
| item key | 稳定。一级入口网格 ui/library/screen/ContentLibraryScreen.kt:218 的 :227 `key = { it.name }`（数据源是 enum entries）；视频网格 ui/library/screen/VideoGridContent.kt:62 `key = { it.videoCode }`；:71 页脚单 item 无 key（无影响） |
| 双栏结构 | 断点 840dp（ContentLibraryScreen.kt:47/:73）；双栏 Row :89 两 pane 各 weight(1)；详情 pane 用 LocalVideoGridAvailableWidth 传真实可用宽度（:252-254），列数计算见 ui/component/video/VideoGridMetrics.kt:79-105 |
| 重组热点 | ① 窄屏切 pane 用 AnimatedContent（:105-107，fadeIn 220ms / fadeOut 160ms），切换期两份同时组合；② 默认开入场动画；③ 列数计算依赖 LocalWindowInfo（窗口尺寸变化才触发，滚动期不重算） |
| 图片解码 | 同 C1；双栏窄 pane 会因为列数减少而放大单卡尺寸，解码位图随之变大 —— 属预期行为，但 P6H-2 采集平板双栏时要在同一次采样里注明 pane 宽度 |
| 判定 | 中。双栏本身不产生额外滚动开销；风险点是窗口/pane 变化引发的整屏重排，不是逐帧成本 |

### C3 搜索

| 项 | 结论 |
|---|---|
| item key | 稳定。ui/search/screen/SearchScreen.kt:634 `key = { it.videoCode }`；:645 页脚单 item 无 key（无影响）；滚轮选择器 ui/search/screen/WheelLikeColumn.kt:56 用显示文本作 key（脆弱，见 §4.1） |
| 重组热点 | ① 列数在 :613-619 随 `useNormalGrid`（首个 item 的 itemType）切换，混合结果集时列数可能突变；② 两个 snapshotFlow（:235-242 持久化、:269-291 折叠筛选条）都带 distinctUntilChanged，且写入的是 ui/search/viewmodel/SearchViewModel.kt:89-98 的普通 Map，不触发重组；③ 默认开入场动画 |
| 图片解码 | 卡片尺寸由 GridCells.Fixed(columns) 决定，解码受格子约束 |
| 判定 | 轻到中。搜索页真正的风险在「首屏结果一次性到达 + 全部封面并发」，属网络/解码并发，不是滚动帧问题；P6H-2 采样时应先等首屏稳定再滚 |

### C4 视频简介 + 评论

| 项 | 结论 |
|---|---|
| item key | 稳定。ui/video/screen/VideoIntroductionScreen.kt:388 主列表 item key 全是字面量（:401-472 的 artist/title/meta/intro/actions/tags/playlist/related）；:1589 播放列表 `key = { it.videoCode }`；评论 ui/comment/screen/CommentScreen.kt:318 与 ui/comment/screen/ChildCommentScreen.kt:228 都是 `key = { it.stableKey }` |
| 动画开关 | 三处优秀的自律：VideoIntroductionScreen.kt:390、CommentScreen.kt:298、ChildCommentScreen.kt:223 都 `enableItemAnimation = false`（原因见 CommentScreen.kt:293-295 注释） |
| 重组热点 | ① 简介页滚动回写每像素一次（:380-386，无 distinctUntilChanged）→ 写普通 Map，不重组（§4.4）；② 相关影片区非惰性（:1605-1639，见 §4.5）；③ 「加入收藏」弹窗 :927 用 index 作 key（K-4） |
| 图片解码 | 简介页封面/头像走 RetryableImage，尺寸受布局约束；播放列表 LazyRow 每项宽高由调用方给定 |
| 判定 | 中。滚动链路本身干净（无动画、无 State 读），成本集中在相关影片区的一次性全量组合 |

---
### C5 订阅 + 播放列表

| 项 | 结论 |
|---|---|
| item key | 视频网格稳定（ui/subscription/screen/SubscriptionContent.kt:142-145 `key = { it.videoCode }`，另有 :147 `Modifier.animateItem()`，有 key 才成立）；播放列表两处缺 key（K-1 MyPlaylistBottomSheet.kt:360、K-2 PlaylistContent.kt:64） |
| 重组热点 | ① 作者区是非惰性全量组合（SubscriptionContent.kt:242/247，见 §4.5），且被 AnimatedContent（:110-116，300ms/200ms）包住；② 播放列表弹层滚动每像素写 StateFlow（§4.4）；③ 默认开入场动画 |
| 图片解码 | 作者头像与视频封面都走 RetryableImage；作者区数量直接等于并发头像请求数 |
| 判定 | 重（本卡判定最重的一簇）。理由：作者数量线性放大一次性组合与图片并发，比逐帧成本更容易在低配机触发卡顿/掉帧；建议 P6H-2 用「订阅数 ≥ 60」的账号采样 |

### C6 下载 + 账户 + 签到 + 创作中心

| 项 | 结论 |
|---|---|
| item key | 稳定。ui/download/screen/DownloadingScreen.kt:71 `key = { it.id }`；ui/download/screen/DownloadedScreen.kt:128-132 组合 key；ui/account/screen/ProfileScreen.kt:128-131 `key = "profile_header"`，其余为字面量；ui/creatorcenter/screen/CreatorCenterContent.kt:193 `items(key = key)`；签到两处 index key（固定格子，低风险） |
| 重组热点 | ① 签到：ui/checkin/screen/DailyCheckInContent.kt:83-90 是 Column + verticalScroll，内部 :135-152 HorizontalPager 固定 height(380.dp)、beyondViewportPageCount = 1、key = { page }，页内 CalendarGrid 又是 LazyVerticalGrid（DailyCheckInCalendar.kt:60，:62 userScrollEnabled = false）—— 双层滚动容器 + 每个日期格一个 updateTransition（:94-96）；ui/checkin/screen/DailyCheckInReport.kt:486-491 同样结构，靠显式 `height(((firstDayOfWeek - 1 + daysInMonth + 6) / 7 * 52).dp)` 规避无限高度约束；② 观看历史/创作中心的方向判定 snapshotFlow mark 都带 distinctUntilChanged，只写本地 rememberSaveable；③ 默认开入场动画 |
| 图片解码 | 下载卡片封面走 RetryableImage；账户头像与创作中心卡片同上 |
| 判定 | 签到簇为中（动画对象多，但格子数固定 31、不随数据增长）；下载/账户/创作中心为轻到中 |

### C7 设置 + 预览 + getchu

| 项 | 结论 |
|---|---|
| item key | 设置页整体稳定（ui/settings/screen/HKeyframesScreen.kt:157 `key = { it.videoCode }`、ui/navigation/settings/SettingsNavHost.kt:210-212 `key = { it.key }`）；缺陷是 K-3（ui/settings/screen/SharedHKeyframesScreen.kt:39）；预览 ui/preview/screen/PreviewInfoCard.kt:150 用 `"$index-${previewInfo.videoCode}"`（位置型 key，列表固定则安全）；getchu ui/getchu/screen/GetchuPreviewContent.kt:35/:43 稳定 |
| 重组热点 | ① 预览页 ui/preview/screen/PreviewContent.kt:154-175 的月份切换 AnimatedContent（slideIn 420ms / fadeIn 320ms delay 70ms / slideOut 260ms / fadeOut 190ms）是**整块长动画**，切换期间双份组合；② getchu 相关行 ui/getchu/screen/GetchuPreviewComponents.kt:140 是 LazyRow（:141 key = { it.id }），本身干净；③ 设置全族默认开入场动画（设置项数量大，卯页时逐项淡入） |
| 图片解码 | 预览缩略图 ui/preview/screen/PreviewInfoCard.kt:158-165 固定 width(140.dp) / height(88.dp) + Crop，解码受限于 140x88；预览大图走 ui/preview/screen/PreviewImageViewer.kt:63/70/96/117/126 复用的 imageLoader 全尺寸解码（属预期，但 P6H-2 要单独看预览大图的 meminfo） |
| 双缓存 | getchu 使用独立 ImageLoader（§4.7） |
| 判定 | 设置族为轻（行数多但无图片）；预览为中（长动画 + 大图解码）；getchu 为轻到中 |

---
## 6. 采集预案（dumpsys gfxinfo）

> 本节是给 P6H-2 直接照做的操作规程。所有数值字段均来自 Android 自带的 `dumpsys gfxinfo` 汇总输出，不引入 Macrobenchmark 或新依赖。

### 6.1 前置条件

1. 设备：真机，Android 8.0 以上（`framestats` 需要 API 24+）。记录机型、SoC、屏幕刷新率、系统版本。
2. 安装包：按计划书 §6 P6/P6H 门禁，用 `assembleRelease` 出的 Release 包。
3. 屏幕亮度固定（建议手动 50%，关闭自动亮度）、关闭省电模式与电池限制，充电状态统一（插电或满电，同一轮内保持一致）。
4. 网络：同一 Wi-Fi，且首屏数据已完整加载（列表滚动采样期间不要有新的网络请求插入）。
5. 每次采样前清空应用进程的帧统计（见 6.3 的 reset 步骤），并在同一轮内保持应用前台。
6. 若某 ROM 上 `dumpsys gfxinfo` 不返回 Profile data（部分厂商 ROM 对非 debuggable 包限制），按下列顺序处理：先确认包名正确 → 换用 `adb shell dumpsys gfxinfo <pkg> framestats` → 仍为空则改用 debug 包采集，**并在 perf-baseline.csv 的 note 列写明本次为 debug 包，不得与 Release 数值混为一谈**。

### 6.2 包名解析（避免写死）

```powershell
$pkg = ((adb shell pm list packages) -split "`n" | Select-String "han1me").ToString().Split(":")[1].Trim()
$pkg
```

本仓库 Kotlin 包名为 com.yenaly.han1meviewer，`adb shell pm list packages` 的实测结果以解析值为准。

### 6.3 单屏采样流程（模板）

```powershell
# 0) 打开目标屏并等待首屏数据稳定（图片解码完成、无加载骨架）
# 1) 清空帧统计
adb shell dumpsys gfxinfo $pkg reset
# 2) 固定手势滚动：向上 5 次 + 向下 5 次，每次 300ms
1..5 | ForEach-Object { adb shell input swipe 540 1500 540 500 300; Start-Sleep -Milliseconds 400 }
1..5 | ForEach-Object { adb shell input swipe 540 500 540 1500 300; Start-Sleep -Milliseconds 400 }
# 3) 立刻读数（应用保持前台，不要切后台）
adb shell dumpsys gfxinfo $pkg | Select-String -Pattern "Total frames rendered|Janky frames|50th percentile|90th percentile|95th percentile|99th percentile"
```

要点：

- 手势坐标按设备分辨率换算，同一轮内所有屏使用同一组坐标与同一 duration（300ms），否则不可比。
- `Start-Sleep -Milliseconds 400` 是为了让惯性滚动结束、避免把惯性帧算进采样；这一步不改变 gfxinfo 口径，只是控制采样区间。
- 每屏重复 3 次（reset → 滚动 → 读数），取 3 次的中位数入表；3 次若离散超过 30%，加测 2 次并在 note 记录离散情况。

### 6.4 输出字段与指标定义

`dumpsys gfxinfo` 汇总段（Android 7+）包含：

| 字段 | 含义 | 本预案用途 |
|---|---|---|
| `Total frames rendered` | 采样区间内渲染帧数 | 样本量下限校验：应 ≥ 300 帧，不足则该次采样作废（手势太慢或区间太短） |
| `Janky frames: N (P%)` | 掉帧数与掉帧率（超过帧预算的帧） | 「掉帧」指标直接用这个 P%，不自行计算 |
| `50th percentile` / `90th percentile` | 帧耗时百分位 | 「p50 / p90」指标直接取这两行 |
| `95th` / `99th percentile` | 尾部百分位 | 只记录，不作为门禁判据 |
| `Number Missed Vsync` / `Number Slow UI thread` / `Number Slow bitmap uploads` / `Number Slow issue draw commands` | 归因计数 | 出界时用于定位方向：bitmap uploads 高 → 图片解码/上传；draw commands 高 → 组合/绘制过重 |

补充：

- 需要逐帧核对时执行 `adb shell dumpsys gfxinfo $pkg framestats`，CSV 里每帧的 `Flags`/`FrameCompleted` 可自行算 p50/p90，用来验证汇总行；本预案的门禁值仍以汇总行为准。
- 刷新率高于 60Hz 的设备，帧预算不是 16.67ms。判据只用「百分位相对劣化 ≤ 20%」，绝对参考线（6.5）在 90/120Hz 设备上按 `1000/刷新率` 换算后再比较，并在 note 记录 refresh_hz。

---
### 6.5 判定阈值

**硬门禁（计划书第 449 行原文口径，不可放宽）**：

对每一簇的采样屏，分别比较 p50、p90、掉帧率三项；任一项满足下列条件即判该屏**劣化**：

```text
delta = (本轮中位数 - 基线值) / 基线值
delta > 20%  -> 劣化，P6H-2 该簇不通过
```

- 基线优先取 P0 阶段的同屏同机数据。
- 若 P0 帧基线不存在（很可能，因为 P0 阶段未接设备采帧），则采用**双轮自比**：P6H-2 现场对同一 Release 包、同一设备连采两轮，第一轮作为基线写入 `perf-baseline.csv` 并标注 `baseline_origin=self_round1`，第二轮与第一轮比；同时所有绝对值照常入表。此兜底方案需人类确认（见 §8 D-1）。
- 三项中掉帧率的分母为 0（采样窗口内 0 帧）时该次采样作废，重采。

**绝对参考线（本预案提出，非计划书原文，需 P6H-2 确认后启用）**：

| 指标 | 60Hz 参考线 | 说明 |
|---|---|---|
| p50 | ≤ 16.7 ms | 中位帧不超帧预算 |
| p90 | ≤ 33.4 ms | 十帧内不出现两帧以上超 2 倍预算 |
| 掉帧率 | ≤ 5% | 参照 Android Vitals 的一般性经验值 |

参考线只用于「设备换了、基线不可比」时兜底报警，不替代 20% 相对门禁。

### 6.6 记录格式（`tooling/perf-baseline.csv`，由 P6H-2 写）

本卡不写该文件，仅约定列（供 P6H-2 建表）：

```text
timestamp,phase,device,refresh_hz,cluster,screen,action,p50_ms,p90_ms,janky_pct,frames,repeat,baseline_origin,note
```

- `repeat`：1/2/3，用于存三次原始值；入表时另存 `median` 行或直接在 note 写 `median_of=3`。
- `baseline_origin`：`P0` 或 `self_round1`。
- `note`：必须写清「Release/debug」「订阅数/列表长度」「是否平板双栏」「是否首屏已稳定」等影响可比性的条件。

---
## 7. 交给 P6H-2 的待采清单

共 14 屏，覆盖 7 簇，每簇 ≥ 1 屏。手势统一按 §6.3。判定阈值统一按 §6.5。

| # | 簇 | 屏 / 路由（MainNavHost 的 screen<>） | 前置数据条件 | 采集重点 | 静态预判 |
|---|---|---|---|---|---|
| 1 | C1 | 首页 `HomeRoute` | 首屏含 banner + 至少 2 个分类行，每行 ≥ 10 张卡 | 纵向滚动到最底再回顶 | 中（入场动画 + CategoryRow 重算） |
| 2 | C2 | 内容库 `ContentLibraryRoute`（手机单栏） | 默认入口，进视频列表页 | 入口网格 + 视频网格各滚一遍 | 中 |
| 3 | C2 | 内容库 `ContentLibraryRoute`（平板/横屏双栏） | 屏宽 ≥ 840dp，记 pane 宽度入 note | 右侧视频网格纵向滚动 | 中（pane 变窄 → 单卡变大 → 位图更大） |
| 4 | C2 | 观看历史 `WatchHistoryRoute` | 历史 ≥ 50 条 | 纵向滚动，观察顶部方向条切换 | 轻到中 |
| 5 | C3 | 搜索结果 `SearchRoute` | 输入常用关键词，结果 ≥ 60 条且已加载完 | 首屏稳定后纵向滚动 | 轻到中 |
| 6 | C4 | 视频简介 `VideoRoute`（简介 tab） | 含简介、标签、播放列表、相关影片四段 | 纵向滚动到底再回顶 | 中（相关影片非惰性） |
| 7 | C4 | 播放页评论区 `PreviewCommentRoute` | 评论 ≥ 50 条 | 纵向滚动（该页已关入场动画） | 轻（对照组） |
| 8 | C5 | 订阅 `SubscriptionRoute` | **作者数 ≥ 60**，视频 ≥ 40 | 先记录首屏到达耗时，再滚视频网格 | 重（作者区全量组合 + 头像并发） |
| 9 | C5 | 我的播放列表 `MyPlaylistRoute` | 列表 ≥ 30 项 | 网格滚动 + 打开单项弹层滚一遍 | 中（K-2 无 key；弹层每像素写 StateFlow） |
| 10 | C6 | 下载 `DownloadRoute`（下载中 + 已下载） | 下载中 ≥ 1 个任务，已下载 ≥ 40 项 | 两个 tab 各滚一遍 | 轻到中 |
| 11 | C6 | 我的账户 `AccountRoute` | 已登录 | 网格滚动 | 轻 |
| 12 | C6 | 签到 `DailyCheckInRoute` | 当月有部分打卡记录（触发格子动画） | 日历区左右翻月 + 纵向滚动 | 中（31 格动画对象 + 双层滚动容器） |
| 13 | C6 | 创作中心 `CreatorCenterRoute` | 任一有数据的 tab | 网格滚动 + 切 tab | 轻到中 |
| 14 | C7 | 设置分类 `SettingsCategoryRoute` 或 `HomeSettingsRoute` | 默认设置 | 列表滚动 | 轻（行多图少，但入场动画逐项） |
| 15 | C7 | 预览 `PreviewRoute` | 含 ≥ 6 张预览图 | 月份切换动画 + 图集横滑 | 中（长动画 + 大图解码） |
| 16 | C7 | getchu `GetchuPreviewRoute` | 当日有数据 | 纵向滚动 + 打开详情 `GetchuPreviewDetailRoute` 滚一遍 | 轻到中（独立 ImageLoader） |

附带必采项（非帧指标，同批做，仍归 P6H-2）：

| # | 项 | 方法 | 判据 |
|---|---|---|---|
| A1 | 20 次皮肤热切换 | 计划书第 449 行要求；每轮切换后 `adb shell dumpsys meminfo $pkg` | 无残色/泄漏，内存无单调增长 |
| A2 | 连续播放 30 分钟 + 翻页 100 次 | 播放页 + 简介页交替操作 | 不崩、不 OOM |
| A3 | getchu 页内存对照 | 进出 getchu 列表/详情各 5 次后读 `dumpsys meminfo` | 与 A1 同口径，确认双 ImageLoader 未导致常驻增长（§4.7） |

> 待采清单移交方式：本文件即交付物，P6H-2 直接按 §6 规程 + 本表执行，并把自己采集到的每屏 p50/p90/掉帧写入 `tooling/perf-baseline.csv`（该文件仅 P6H-2 可写，见计划书第 271 行）。

---
## 8. 风险与缺口

### 8.1 缺口（G）

| ID | 缺口 | 影响 | 归属 |
|---|---|---|---|
| G-1 | **无任何真机帧数据**（本卡按计划书要求不接设备） | 本文件的「轻/中/重」全部是静态推断，不是实测结论；p50/p90/掉帧三列为空 | P6H-2 |
| G-2 | Coil 3.5.0 `ImageRequest.equals` 是否把 `listener` 纳入比较，离线无法反查（本机 gradle/maven 缓存无 coil-core 制品） | 决定 §4.3 的「每组合重建请求」是「多分配一个对象」还是「重启加载」 | P6H-2 用 Coil logger 看同屏请求次数即可判定 |
| G-3 | `metrics.ps1` 第 2/3 行为 20 / 9（screen_m3_distinct_symbols / screen_material_theme_refs），非本卡写作用域 | P3 准出报告的「/screen/ 目录 M3 import 0 命中」只覆盖 screen 目录；脚本口径还含 ui/navigation/settings、ui/main、ui/component/appbar 等 | P3H-3 |
| G-4 | `metrics.ps1` 第 5 行 `foundation_lazy_column_files = 4`（排除包装器 3），计划书指标 7 的终态是 0 | 5 个文件绕过共享包装器（§4.1 例外项），key 与动画纪律不一致 | P3H-3 |
| G-5 | P0 阶段是否有同屏帧基线未知（很可能没有，因为 P0 未接设备采帧） | 直接决定「相对 P0 劣化 > 20%」这条硬门禁能否算出 | 见 D-1 |
| G-6 | `dumpsys gfxinfo` 在部分厂商 ROM 上对非 debuggable 包可能不返回 Profile data | 采样失败风险；§6.1 第 6 条给三级兜底 | P6H-2 现场判定 |
| G-7 | gfxinfo 的统计维度是「应用进程」，无法区分页面与弹层 | 播放列表弹层、下载确认弹窗等与宿主页面共用一个计数器 | 采样时 note 标注弹层状态 |
| G-8 | 平板双栏与窗口尺寸变化的滚动表现未验证（本卡只静态分析 840dp 断点与 AnimatedContent 切换） | 双栏右侧 pane 的实际滚动帧率未知 | P6H-2 第 3 行采样 + P3H-3 双栏截图回归 |

### 8.2 需人类决策点（D）

| ID | 决策点 | 选项 | 建议 |
|---|---|---|---|
| D-1 | P0 帧基线不存在时如何执行 20% 门禁 | ① `self_round1` 双轮自比（本文案默认）② 现在补采 P0（需设备，属环境级停止） | 选 ①；把「P0 基线缺失」写进 P6H-2 的准出说明，不掩盖 |
| D-2 | 是否把 `AnimatedLazy` 的 `enableItemAnimation` 默认值改为 false | ① 改默认值（38 个调用点受益，但首页等内容区入场动画消失）② 保持现状，仅在采集后按数据决定 | 先采集再决定；改 GUI 行为需产品确认 |
| D-3 | §6.5 的绝对参考线（p50 ≤ 16.7ms / p90 ≤ 33.4ms / 掉帧 ≤ 5%）是否作为附加门禁 | 启用作辅助报警 / 不启用只留相对 20% | 建议启用作报警，不作阻断 |
| D-4 | 订阅页作者区是否改为 LazyRow（现在是 `repeat` 全量铺开） | ① 改（收益最大，行为/布局改动）② 不改，仅记录 | 建议在 C5 采样数据出来后决定 |
| D-5 | getchu 独立 ImageLoader 是否并入全局 ImageLoader | ① 并入（省一份缓存，但要保留 getchu 的 DNS/Referer 特化）② 保持独立 | 建议保持独立，改在 P6H-2 观察到实际内存增长再说 |

### 8.3 已知前提（改一处就会退化）

1. 视频简介与评论的「滚动不重组」依赖 `videoIntroUiStateMap`（ui/video/viewmodel/VideoViewModel.kt:92）与 `commentUiStateMap`（ui/comment/viewmodel/CommentViewModel.kt:52）是普通 Map，不是 State；后续任何把它们改成 State/StateFlow 并在组合期读的改动都会立刻退化为每帧重组。
2. 图片解码尺寸依赖布局约束（`aspectRatio` + `fillMaxSize`）；任何把封面改成 wrapContent 尺寸的改法都会让 Coil 按原图解码。
3. 列数计算依赖 `LocalWindowInfo` / `LocalVideoGridAvailableWidth`（ui/component/video/VideoGridMetrics.kt:79-105）；双栏 pane 宽度若不再经 `LocalVideoGridAvailableWidth` 传递，列数会按整窗宽计算，导致窄 pane 里挤进过多列、单卡变小。

---

## 9. 本阶段未做与禁止项符合性

| 计划书禁止项 | 本卡执行情况 |
|---|---|
| 不引入 Macrobenchmark 新依赖 | 未引入任何依赖；未改 gradle/libs.versions.toml、未改 app/build.gradle.kts |
| 不写 `tooling/metrics-history.csv` | 未写；`metrics.ps1` 仅以 `-Phase P3H` 只读运行，未加 `-AppendCsv` |
| 不假装已有帧数据 | 本文件不含任何实测帧数值；§5 全部标注为静态推断，§6.2 明确写「未采集」 |
| 不读改 app/src/main 之外的构建脚本 | 未打开也未修改任何 Gradle 脚本；仅运行计划书 §6 指定的 `tooling/metrics.ps1`（只读模式）并读取其输出 |
| 只写 `tooling/perf-plan.md` | 是。本卡新建且只改这一个文件 |
| 不执行 git 命令 | 未执行任何 git 命令 |
| 不 import com.itos.coui.* / 不改冻结文件清单 | 未修改任何源码文件（本卡是文档卡） |

---
## 10. 附录：证据索引（file:line）

路径前缀省略 app/src/main/java/com/yenaly/han1meviewer/。

**共享包装器**

- ui/component/list/lazy/AnimatedLazy.kt:41/:73/:105（三个包装器定义）、:49/:81/:114（默认 enableItemAnimation = true）、:145（item key 透传）、:188（items 的 index 到 key 转换）、:337-339、:363-403、:371-374、:375、:376-383、:377-381、:384-393、:394-402
- ui/component/list/lazy/LazyGridLoadMore.kt:28-42（LoadMoreEffect，snapshotFlow + distinctUntilChanged，无热点）
- ui/component/list/HanimePullToRefreshBox.kt:36、:44-56（indicator 在 graphicsLayer lambda 内读 distanceFraction，组合期不读 State）
- ui/component/list/PageContent.kt、ui/component/list/LoadMoreFooter.kt（无热点）

**图片链路**

- ui/component/video/RetryableImage.kt:28-52、:29-30、:33-40、:45-50
- ui/component/video/VideoCardItem.kt:61、:70、:71、:72、:92、:97、:98-99、:132-137、:143、:150、:159
- ui/component/video/VideoGridMetrics.kt:32-44、:46-67、:79-105
- util/text/DisplayTextLocalizer.kt:9-16、:92-96
- app/HanimeApplication.kt:74-77、:80-101、:93-97、:107-108
- ui/getchu/screen/GetchuPreviewUtils.kt:45-49、:51-74；ui/getchu/screen/GetchuPreviewScreen.kt:62-64；ui/getchu/screen/GetchuPreviewDetailScreen.kt:40-42
- ui/preview/screen/PreviewInfoCard.kt:147-168、:150、:158-165；ui/preview/screen/PreviewImageViewer.kt:63、:70、:96、:117、:126

**滚动位置持久化**

- ui/video/screen/VideoIntroductionScreen.kt:301-304、:380-386；ui/video/screen/VideoTabScreens.kt:79、:89-90、:139-141；ui/video/viewmodel/VideoViewModel.kt:63-66、:92、:149-174
- ui/comment/screen/CommentScreen.kt:165-171、:446-463；ui/comment/viewmodel/CommentViewModel.kt:46-52、:130-149
- ui/search/screen/SearchScreen.kt:134-135、:235-242、:269-291；ui/search/viewmodel/SearchViewModel.kt:89-98
- ui/library/screen/WatchHistoryScreen.kt:444-461；ui/creatorcenter/screen/CreatorCenterContent.kt:130-147
- ui/playlist/screen/MyPlaylistBottomSheet.kt:119-127、:139-144；ui/playlist/viewmodel/MyPlayListViewModel.kt:134-152
- ui/subscription/screen/SubscriptionContent.kt:197-201

**各簇容器与 key**

- 首页：ui/home/screen/HomePageContent.kt:64、:67、:70、:90、:91、:131、:143、:156；ui/home/component/CategoryRow.kt:84、:86、:91；ui/home/component/HeroQueue.kt:76
- 内容库：ui/library/screen/ContentLibraryScreen.kt:47、:73、:89、:105-107、:218、:227、:252-254；ui/library/screen/VideoGridContent.kt:54、:62、:71；ui/library/screen/WatchHistoryScreen.kt:344、:351、:561、:572、:583、:591
- 搜索：ui/search/screen/SearchScreen.kt:613-619、:623、:634、:645；ui/search/screen/WheelLikeColumn.kt:49、:56
- 视频简介与评论：ui/video/screen/VideoIntroductionScreen.kt:388、:390、:401-472、:923、:927、:1048、:1548-1601、:1556、:1568-1570、:1584、:1589、:1605-1639、:1621-1635；ui/comment/screen/CommentScreen.kt:293-295、:296、:298、:303-316、:318；ui/comment/screen/ChildCommentScreen.kt:222、:223、:228
- 订阅与播放列表：ui/subscription/screen/SubscriptionContent.kt:90、:91-94、:110-116、:132、:142-159、:147、:188-250、:239、:242、:247；ui/playlist/screen/PlaylistContent.kt:56、:64、:78；ui/playlist/screen/MyPlaylistBottomSheet.kt:353、:360、:367、:374、:385；logic/model/MySubscriptions.kt:6-17
- 下载/账户/签到/创作中心：ui/download/screen/DownloadingScreen.kt:66、:71；ui/download/screen/DownloadedScreen.kt:122、:128-132；ui/account/screen/ProfileScreen.kt:116、:128-131；ui/checkin/screen/DailyCheckInContent.kt:83-90、:135-152；ui/checkin/screen/DailyCheckInCalendar.kt:18、:60、:62、:65、:86、:90、:94-96；ui/checkin/screen/DailyCheckInReport.kt:19、:148、:486-491、:493、:496；ui/creatorcenter/screen/CreatorCenterContent.kt:182-183、:193
- 设置/预览/getchu：ui/navigation/settings/SettingsNavHost.kt:9、:201-212；ui/settings/screen/HKeyframesScreen.kt:152-157；ui/settings/screen/SharedHKeyframesScreen.kt:35-39；ui/settings/screen/HomeCategoryLayoutDialog.kt:46；ui/preview/screen/PreviewContent.kt:147、:154-175；ui/getchu/screen/GetchuPreviewContent.kt:27、:35、:43、:62；ui/getchu/screen/GetchuPreviewComponents.kt:140、:141、:161、:175

**基础设施**

- logic/prefs/Preferences.kt:11-16、:119、:122（同步快照门面，非 Snapshot State）
- logic/prefs/AppDataStore.kt:158-205、:163（DataStoreHolder 的 MutableStateFlow）
- tooling/metrics.ps1:1-6（param）、:8、:10-11、:48、:144-160（只读输出）、:167-176（-AppendCsv 才写 CSV）
- 组件库重构总计划书.md:271、:389、:449、:457-469、:478

---

文档版本：P3H-2 首版。静态审查口径 = 上述文件内容；帧指标待 P6H-2 补齐。
