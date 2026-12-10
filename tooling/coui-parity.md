# COUI / HyperOS 双渲染对照清单（P4H-1）

同一份 `UiState` 与同一份假数据下，同路由的 HyperOS 渲染与 COUI 渲染逐条成对归档，
用于回答"换皮肤后这一页到底变了什么"。

## 命名与生成方式

- COUI 基线：`app/src/test/snapshots/images/coui_screen_NN_<route_snake>.png`，
  NN 与 HyperOS 的 `screen_NN_*` 严格对位。
- HyperOS 基线（已存在，本轮未重拍）：
  `screen_01_home` / `screen_04_settings_appearance` 来自 `ScreenScreenshotTest`，
  `screen_20_route_*` ~ `screen_45_route_search` 来自 `RouteScreenshotTest`。
- COUI 侧由 `CouiParityScreenshotTest` 产出：
  `./gradlew :app:recordRoborazziDebug --tests '*CouiParityScreenshotTest*'`，
  校验用 `verifyRoborazziDebug`。

## 装配差异（截图与生产 Screen 的全部差异）

1. 根容器为 `SkinHarness(skin = UiSkin.COLOROS)`，与生产 AppThemeHost 同一套皮肤令牌；
2. 关掉 `LocalCouiContourGlowEnabled`：轮廓光走 AGSL `RuntimeShader`，Robolectric 的 Skia
   不支持（与 `PreviewScaffold` 关 Miuix squircle 同因），不关会在绘制阶段抛异常；
3. 只渲染各路由的 `CouiXxxContent`；Content 不自带 `CouiScaffold` 的，按生产
   `CouiXxxScreen` 的同一外壳（标题 + 返回 + 动作 + 消费 padding）在测试内补齐。
   顶栏动作使用公开基元 `CouiTopBarAction` / `CouiTopBarTextAction`
   （各 Screen 内的 `CouiTopBarIcon` / `CouiTextAction` 是文件私有，跨文件不可复用）。
4. **sdk 固定 31（HyperOS 基线是 sdk 34）**：COUI 顶栏在 API >= 33 会走
   `drawComposeGradientBackdrop` 的 `TintOutputShader`，其 AGSL 使用 `layout(color)` 限定符，
   而 Robolectric 4.18 的 SkSL 布局限定符表里没有 `color`，构造期即抛
   `'color' is not a valid layout qualifier`（与 `ScreenshotTestHelper.kt` 关 Miuix squircle 同源）。
   sdk 31 走主源码里真实存在的 `Build.VERSION.SDK_INT < 34` 降级分支
   （`CouiFlatBackButton` / `CouiFlatTopBarAction` / `CouiChipRowFlat` 等），这些是真机路径。
   **因此 COUI 与 HyperOS 两张基线不处在同一 API 级别**：字体度量、平台控件默认样式可能有
   1~2px 级微差，比对时不要把这类微差算成皮肤差异。

## 逐路由对照表（29 条路由，一条不少）

表内 27 行覆盖 27 条路由（DownloadRoute 占 2 行：常态 + 空态），另 2 条路由
（VideoRoute / AvatarCropRoute）在下面「不可出图清单」里逐条说明原因；
最后的 56 行是 COUI 单侧补充图（无 HyperOS 对位），不计入这 29 条。

| 路由 | HyperOS 基线 | COUI 基线 | 差异项（仅纯视觉） | 缺口 |
| --- | --- | --- | --- | --- |
| HomeRoute | screen_01_home | coui_screen_01_route_home | 顶栏：HyperOS 由宿主外壳提供；COUI 页内自带紧凑 TopAppBar「首頁」+ 搜尋 / 重試 / 裏番列表 三个 40dp 图标动作。正文沿用 HyperOS `HomePageContent`（轮播、Hero 分栏、分类行、公告卡不变） | 正文未重写（B 路线），差异只在外壳 |
| SettingsCategoryRoute（Appearance） | screen_04_settings_appearance | coui_screen_04_route_settings_appearance | 顶栏：Miuix `HanimeScaffold` 大标题 → COUI 紧凑标题「外觀與互動」+ 返回；正文沿用 `HomeSettingsScreen`（Miuix Preference），设置项外观不变 | 正文未重写（B 路线），视觉增益只在顶栏 |
| ContentLibraryRoute | screen_20_route_content_library | coui_screen_20_route_content_library | 入口呈现：HyperOS 列表行（图标 + 标题 + 描述 + 分隔线）→ COUI 卡片网格（412dp 下 2 列；>=840dp 仍固定 2 列，列表-详情双栏不在本批范围），卡片 24dp 圆角、图标置于 14dp 圆角容器并 tint 强调色 | — |
| ProfileRoute | screen_21_route_profile | coui_screen_21_route_profile | 两端顶栏均无返回。账号区：Miuix `ProfileHeaderCard` → `CouiCard` 头像 + 使用者名 + 站点 横排卡；入口：`ExpressiveEntryCard` 网格 → `CouiCard` 行式列表（打卡 / 創作中心 / 設定 / 切換站點） | — |
| AccountRoute（未登录分支） | screen_22_route_account_logged_out | coui_screen_22_route_account_logged_out | 两端同为登录前画面：COUI 为「我的」+ 账号卡（默认头像 + 登入）+ 入口列表，按钮为 COUI 胶囊按钮 | HyperOS 侧无 AccountContent 基线，用同屏未登录 `ProfileScreen` 补位；COUI 真实账号页另归档 56 |
| WatchHistoryRoute | screen_23_route_watch_history | coui_screen_23_route_watch_history | 顶栏「觀看歷史」+ 返回；本地 / 在线切换：Miuix `TabRow` → COUI 胶囊分类栏 `CouiChipRow`；在线网格磁贴封面 3:4 → 16:9、卡片改 `CouiCard`；长按删除与清空确认由 Miuix 弹窗 → `CouiAlertDialog` | — |
| MyFavVideoRoute | screen_24_route_fav_video | coui_screen_24_route_fav_video | 顶栏「喜歡的影片」+ 返回；网格磁贴：`VideoCardItem`（非横排 3:4 封面，见 `ui/component/video/VideoCardItem.kt:72`）→ `CouiVideoCard`（16:9 封面，见 `ui/coui/page/library/CouiVideoCard.kt:78`）+ 24dp 圆角；分页脚改 `CouiLoadMoreFooter` | — |
| MyWatchLaterRoute | screen_25_route_watch_later | coui_screen_25_route_watch_later | 同收藏页，仅标题「稍後觀看」；同样 3:4 → 16:9 封面 | — |
| MyPlaylistRoute | screen_26_route_playlist | coui_screen_26_route_playlist | 顶栏「我的清單」+ 文字动作「新增」；清单磁贴 `CouiPlaylistTile` 封面 16:9（`CouiPlaylistPage.kt:297`），卡片 24dp 圆角 | 清单内视频弹层 `PlaylistBottomSheet` 与新建 `TextInputDialog` 仍是 HyperOS（B 路线），截图未展开 |
| SubscriptionRoute | screen_27_route_subscription | coui_screen_27_route_subscription | 两端顶栏均无返回；作者横排条目由 Miuix 卡片 → `CouiCard`；视频网格封面 3:4 → 16:9 | — |
| DailyCheckInRoute | screen_28_route_daily_checkin | coui_screen_28_route_daily_checkin | 顶栏「射了嗎」+ 返回 + 打卡报表 / 添加桌面小工具 两个图标动作；统计卡与日历容器改 `CouiCard`，今日与连续天数的强调块用 accent 色 | 报表弹窗、彩蛋、加杯动画未展开 |
| DownloadRoute | screen_29_route_download | coui_screen_29_route_download | 顶栏「下載」+ 返回 + 已下載 Tab 三个动作（搜尋 / 編輯 / 新建分組）；页面结构：HyperOS「下載中 + 已下載 同屏上下两段」→ COUI 胶囊分类栏两个 Tab；已下載为分组头 + COUI 列表行（左封面缩略图，右标题 + 进度） | 只拍「已下載」Tab；多选模式、新建分组/移动分组弹窗未展开 |
| DownloadRoute 空态 | screen_30_route_download_empty | coui_screen_30_route_download_empty | 同上外壳，动作换为 全部開始 / 全部暫停（无任务可操作，两个动作均为禁用态）；空态由 Miuix 空态 → `CouiEmptyState`（图标 + 主文案 + 次文案） | — |
| CreatorCenterRoute | screen_31_route_creator_center | coui_screen_31_route_creator_center | 顶栏「創作中心」+ 返回 + 說明图标；上傳 / 上傳中 Tab 栏与 最新 / 熱門 / 最舊 排序栏均由 Miuix `TabRow` 改为 `CouiChipRow`；三态用 `CouiPageStateHost`，列表使用统一 `LazyVerticalGrid`（含 `CouiLoadMoreFooter` / `PaginationPager` 分页状态）；已上传卡片沿用共享 `VideoCardItem`，上传中卡片沿用 `CreatorUploadingCard` | Help `CouiAlertDialog` 默认未展开；卡片本身沿用共享 `VideoCardItem` 与 `CreatorUploadingCard`（B 路线混合） |
| AboutAppRoute | screen_32_route_about_app | coui_screen_32_route_about_app | 仅外壳：Miuix 大标题 → COUI 紧凑标题「關於」+ 返回；正文仍是 HyperOS 关于页（版本号 / 开源许可 / 反馈入口） | 正文未重写（B 路线） |
| HomeSettingsRoute | screen_33_route_settings_home | coui_screen_33_route_settings_home | 设置首页：Miuix 列表行 → COUI 卡片列表（40dp 圆角图标容器 + 标题 + 描述 + 旋转 180° 的 Back 作箭头）；顶栏「設定」 | — |
| PlayerSettingsRoute | screen_34_route_player_settings | coui_screen_34_route_player_settings | 设置页：Miuix Preference 分组 → COUI Group / Item（开关在行末、滑块行 `CouiSettingSliderRow` 自绘 16dp / 10dp 内边距、二级入口带当前值文字）；顶栏「播放器設定」 | 内核 / 倍速 / 长按倍速三个单选弹窗未展开 |
| NetworkSettingsRoute | screen_35_route_network_settings | coui_screen_35_route_network_settings | 仅外壳：「網路設定」+ 返回；正文仍是 HyperOS 网络设置（域名、代理、DoH、内建 Hosts、自定义镜像五组表单与四个测试弹窗外观不变） | 正文未重写（B 路线） |
| DownloadSettingsRoute | screen_36_route_download_settings | coui_screen_36_route_download_settings | 仅外壳：「下載設定」+ 返回；正文仍是 HyperOS 下载设置 6 行 | 正文未重写（B 路线） |
| MpvPlayerSettingsRoute | screen_37_route_mpv_settings | coui_screen_37_route_mpv_settings | 设置页：Miuix Preference → COUI Group / Item；缓存与网络超时用 `CouiSettingSliderRow`；顶栏「MPV 播放核心設定」 | Profile / Hwdec / 自定义参数三个弹窗未展开 |
| HKeyframesRoute | screen_38_route_h_keyframes | coui_screen_38_route_h_keyframes | 顶栏「關鍵H幀管理」+ 返回 + 文字动作「導入分享的關鍵H幀」；关键帧条目改 `CouiCard`（标题 + 编号 + 时间点行）；删除 / 分享 / 编辑弹窗改 `CouiAlertDialog` | 导入弹层与编辑弹窗未展开 |
| SharedHKeyframesRoute | screen_39_route_shared_h_keyframes | coui_screen_39_route_shared_h_keyframes | 顶栏「共享關鍵H幀管理」+ 返回；系列头为 COUI GroupTitle 文本；条目改 `CouiCard`（标题 + 编号 + @作者 + 时间点） | — |
| HKeyframeSettingsRoute | screen_40_route_h_keyframe_settings | coui_screen_40_route_h_keyframe_settings | 设置页：Miuix Preference → COUI Group / Item；开关关闭时「管理 / 共享」分组整体隐藏；倒计时提醒用 `CouiSettingSliderRow`；顶栏「關鍵H幀設定」 | — |
| PreviewRoute | screen_41_route_preview | coui_screen_41_route_preview | 顶栏「2024/1 裏番新番列表」+ 返回 + 两个动作（Getchu 新番預告日历图标 / 評論图标带评论数角标）；头图、横向卡片分页、游览行沿用 HyperOS 叶组件 | 生产源码 `CouiPreviewScreen` 通过 `CommentViewModel.videoCommentStateFlow` 动态读取真实评论数；截图夹具 `capture_coui_41_route_preview` 中传入测试值 `12` |
| GetchuPreviewRoute | screen_42_route_getchu_preview | coui_screen_42_route_getchu_preview | 顶栏「Getchu 2024/1 新番預告」+ 返回；月份切换：HyperOS 顶栏下拉菜单 → COUI 胶囊分类栏（以当前月为中心前后 12 个月）；列表由 Miuix 卡片 → COUI 卡片（左封面右文案，按发售日 GroupTitle 分组） | 截图用全局 `SingletonImageLoader`（带灰图拦截器），非生产 `createGetchuImageLoader`，封面显示为占位灰 |
| GetchuPreviewDetailRoute | screen_43_route_getchu_detail | coui_screen_43_route_getchu_detail | 顶栏「Getchu 新番詳情」+ 返回；整页由 Miuix 纵向排版 → COUI 卡片流：封面卡（260dp）→ 信息卡 → 操作胶囊 → 文本段落卡 → 采样图横排 → 关联作品 | 图片查看器沿用 HyperOS `PreviewImageViewerDialog`（B 路线），未展开 |
| PreviewCommentRoute | screen_44_route_preview_comment | coui_screen_44_route_preview_comment | 顶栏「2024/1 新番評論區」+ 返回 + 上月 / 下月 两个箭头动作；评论卡片改 `CouiCard`；排序切换为 COUI 分类栏；输入栏沿用 HyperOS `CommentReplyBar`（B 路线） | — |
| SearchRoute | screen_45_route_search | coui_screen_45_route_search | 顶栏「搜尋」+ 返回 + 文字动作「進階」；HyperOS 搜索框位于顶栏内 → COUI 顶栏下独立搜索框；已生效条件由 HyperOS Chip 组 → `CouiChipRow` 胶囊；结果网格封面 3:4 → 16:9；已观看标记保留 | 高级搜索 `AdvancedSearchSheet` 仍是 HyperOS（B 路线），未展开 |
| AccountRoute（正文，补充图，编号 56） | 无 | coui_screen_56_route_account_content | 顶栏「我的」+ 返回；账号卡 → 资料分组（使用者名稱 / 電子郵件）→ 安全分组（密碼 / 頭像）→ 登出胶囊按钮 | HyperOS 无对应基线，不参与逐像素比对 |

## 不可出图清单

| 路由 | 原因 | 缺口性质 |
| --- | --- | --- |
| VideoRoute | `CouiVideoContent` 只是"底色 + 全屏容器"（`CouiVideoPage.kt:51-62`），正文（折叠头播放器、简介、相关影片）由宿主 `VideoRouteHostScreen` 注入；仓库里没有 COUI 侧的视频正文。HyperOS 基线 `screen_02_video_introduction` 拍的是 `VideoIntroductionScreen`，找不到可对位的 COUI 无状态入口，强行拍只会得到一张空底色图 | 真实缺口：COUI 视频页 = 宿主播放器 + 原有正文，视觉上不存在独立的 COUI 版视频页 |
| AvatarCropRoute | `CouiAvatarCropContent` 需要真实 `ImageBitmap` 与 `CropState`（裁剪手势状态机），HyperOS 侧同样没有基线（原 `RouteScreenshotTest` 也是用它族的未登录分支补位）；无对位基线则不产生双渲染价值 | 真实缺口：Activity 结果链路，两侧都无法在 Robolectric 下出等价画面 |

> **环境性不可出图（待 record 结果确认）**：若 sdk 31 下 `CouiScaffold` 顶栏仍触发
> AGSL `RuntimeShader` 而无法渲染，则本表 29 条路由全部转为该原因不可出图，
> 处理方式见"预估不稳定点与失败预案"第 1 条。**不允许用截图裁剪或自绘仿制品伪造基线。**

## B 路线清单（正文或核心业务组件沿用 HyperOS，使用 COUI 外壳）

| 路由 | 沿用的 HyperOS 组件 |
| --- | --- |
| HomeRoute | `HomePageContent`（轮播、Hero 分栏、分类行、公告卡） |
| VideoRoute | `VideoRouteHostScreen` 全文（折叠头、播放器、简介、评论与相关影片全部沿用宿主，`CouiVideoContent` 仅提供底色与全屏容器） |
| PreviewRoute | `PreviewInfoCard` / `PreviewTourRow` / `PreviewImageViewerDialog` 等叶组件与弹层 |
| PreviewCommentRoute | `CommentReplyBar`（输入栏）与 `ChildCommentScreen`（子评论弹窗） |
| GetchuPreviewDetailRoute | `PreviewImageViewerDialog`（图片查看器） |
| MyPlaylistRoute | `PlaylistBottomSheet` / `TextInputDialog` |
| SearchRoute | `AdvancedSearchSheet`（高级搜索） |
| DailyCheckInRoute | `CalendarGrid` / `AchievementSection` / `CheckInDialog` / `ContributionReportDialog` |
| DownloadRoute | `DownloadingScreen` / `DownloadedScreen` / `MoveGroupDialog`（及进度 `WindowDialog` / 导入失败 `ConfirmDialog`） |
| CreatorCenterRoute | `CreatorUploadingCard`（上传中卡片；已上传卡片沿用共享 `VideoCardItem`） |
| AboutAppRoute | `AboutAppScreen` 全文 |
| SettingsCategoryRoute | `HomeSettingsScreen` 全文（注：`SettingsCategory.Keyframes` 路由至 `CouiHKeyframeSettingsScreen`） |
| NetworkSettingsRoute | `NetworkSettingsScreen` 全文 |
| DownloadSettingsRoute | `DownloadSettingsScreen` 全文 |

## 稳定化措施

- **异步图片**：沿用 `ScreenshotTestHelper` 的"连拍两拍逐字节相同才落盘"采样（6 轮上限，
  每轮 20 次主线程排空 + 逐帧推进 + 真实等待 15ms，最后再推 300ms 跨过淡入终态）；
  Coil 走 `Dispatchers.Unconfined` + 内存拦截器返回纯色 320x180 图，不触网。
- **时钟**：`addDate` / `watchDate` / `releaseDate` / `HomePage.timestamp` 全部写死
  （已下载列表额外 +index 递增，保证排序稳定）；Getchu 月份固定 `202401`，
  打卡页固定 `2024-01` 与「今日 = 2024-01-15」。
- **随机文案**：`rememberRandomLoadingHint()` 只在 Loading 态显示，本批全部为 Success 态。
- **动画**：本批不拍 Loading / 反射刷新态，页面里没有无限循环动画，不存在"永不收敛"用例；
  下拉刷新容器 `HanimePullToRefreshBox` 处于空闲态。
- **弹窗**：所有 dialog 默认 `visible = false`，不参与画面。

## 预估不稳定点与失败预案（Lead 跑 record/verify 时留意）

1. **首轮首要风险：COUI 顶栏在 Robolectric 下是否可渲染。** 已按 sdk 31 + 关闭轮廓光规避
   RuntimeShader，但 COUI-Kit 从未在 Robolectric 下渲染过，本轮是第一次。
   若 record 在这 29 个用例上抛
   `IllegalArgumentException: 'color' is not a valid layout qualifier`（或其它 RuntimeShader 异常）：
   - **不要伪造**：不要改用截图裁剪、不要把顶栏替换成自绘的仿制品来"凑"一张图；
   - 注意本类 **29 个用例全部经过 `CouiScaffold`**（11 个由 Content 自带：01/20/21/22/23/24/25/26/27/41/45；
     18 个由测试内 `CouiPageShell` 补：04/28~40/42/43/44/56）。也就是说顶栏一旦不可渲染，
   **整批 COUI 基线都出不了**，没有"去掉外壳就能出图"的合法子集（Content 自带的外壳在
   `ui/coui/**` 主源码里，本卡禁止改动）；
   - 正确做法：把 29 个用例整批标 `@Ignore("Robolectric Skia 不支持 COUI RuntimeShader 顶栏")`，
     把 29 条路由逐条登记到本文件"不可出图清单"的 RuntimeShader 分组，并在报告里给出
     真机验收建议（`./gradlew :app:installDebug` 后在 ColorOS 皮肤下人工走查这 29 页，
     按本表逐行核对差异项）。
2. `CouiChipRow` 选中指示器的位移动画：sdk 31 走 flat 分支，若首帧与终态之间被采样会出现
   1~2px 抖动；双拍采样应能收敛，仍抖就把该用例 `changeThreshold` 放到 0.02。
3. `RememberPullToRefresh` / `HanimePullToRefreshBox` 空闲态不产生持续重绘，无需处理。
4. `CouiLoadingState` 使用 `rememberInfiniteTransition`，逐字节比对永远收敛不了；
   本批全部取 Success / Empty 静态态，没有 Loading 用例（后续若要补，必须用
   `captureScreenSettled` 那种单拍 + 阈值方案，而不是双拍）。

## 已知缺口（候选 D-ID）

- D-1 `VideoRoute` 无 COUI 状态截图（见"不可出图清单"）。
- D-2 `AvatarCropRoute` 无截图（两侧均无基线）。
- D-3 `AccountRoute` 与 HyperOS 的对位项是"同屏未登录分支"，不是同一组件；真实
  `CouiAccountContent` 只有 COUI 单侧归档（56）。
- D-4 顶栏动作是测试内用公开基元复刻 `Screen` 内的私有 helper，几何与语义一致但未逐像素
  证明；位置以最终基线为准。
- D-5 测试外壳是测试内复刻 `CouiXxxScreen` 的装配，不经过 `UiEffectHost`、首帧自动请求与
  导航回调；这些不影响静态画面，但不等价于"跑了一遍页面"。
- D-6 COUI 组件在 Robolectric 下的渲染兼容性是本轮首次验证，结论以 Lead 的 record 结果为准。
- D-7 `PreviewRoute` 顶栏评论角标在生产源码（`CouiPreviewScreen`）中已动态读取 `CommentViewModel.videoCommentStateFlow` 的真实评论数，`12` 仅存在于 `CouiParityScreenshotTest.capture_coui_41_route_preview` 测试夹具中。
- D-8 Getchu 两页截图使用全局 `SingletonImageLoader`，封面为占位灰而非真实封面。

## 2026-12-10 批次三收敛记录（与上表互补）

本批把若干 B 路线混合点改为 COUI 真实实现，上表对应行的「差异」描述已部分过期，以本节为准：

- **首页（HomeRoute）**：ColorOS 顶栏在 API 34+ 用 `TopAppBarSearch` 就地展开搜索；API 31–33 仍为图标动作跳搜索页（库能力门槛）。正文仍是共享 `HomePageContent`（B 路线）。
- **设置分类（Appearance / Playback / Privacy / Data / About）**：正文已改 COUI `Group` / `Item` 行，开关、跳转、滑块与 HyperOS 逐行对位；Network 与 Download 两类正文仍为 HyperOS 混合（未授权改造）。
- **视频页（VideoRoute）**：折叠顶栏、标签行、评论区与子评论面板已 COUI 化；展开态播放器顶栏、下载弹层与下载设置弹层仍为 HyperOS（`ui/player` 无皮肤钩子）。因此 D-1「VideoRoute 无 COUI 状态截图」的缺口缩小但仍存在。
- **共享弹窗**：确认、信息、三按钮、使用须知、更新、单选与全局确认弹窗按皮肤分派；公告、高级搜索、清单面板、下载导入、图片查看器、下载设置六个宿主仍为 Miuix（宿主文件未纳入本批写作用域）。
- **宽屏侧轨**：ColorOS 用自写 `CouiNavigationRail`（COUI 0.0.1-alpha25 无侧轨组件，折叠 80dp / 展开 240dp 与 Miuix 同宽）。

### 例外登记（契约）

- EX-ICON-01：ColorOS 顶栏「新番预告」保留 `Icons.Filled.CalendarMonth`——`CouiIcons` 无日历族 glyph，`coui-icons` 资源亦无对应项，待上游补充后替换。
- EX-ICON-02：ColorOS 顶栏「评论」（带计数徽标）保留项目矢量 `R.drawable.ic_baseline_comment_24`——同上无 comment / chat glyph；两枚均属 Material 血统，槽位内风格一致。
- EX-RAIL-01：COUI 无侧向导航组件，宽屏侧轨为自写薄轨，仅复用库内已核实的令牌与反馈 API；不含库内展开/收起按钮，展开态只由窗口宽度决定。
- EX-ACT-01：`LoginActivity` / `CloudflareActivity` / `ManualInputCookiesActivity` 为独立 Activity，整屏外壳由各自 Screen 内的 `HanimeScaffold` 承担，暂未 COUI 化；套壳不影响登录 WebView、Cookie 写入与 Cloudflare 探测。

## 2026-12-11 批次三收尾记录（补充上节）

- **视频页（VideoRoute）**：展开态播放器顶栏在全屏与展开两态均已 COUI 化（`ui/coui/page/video/CouiVideoPlayerTopBar.kt`），下载画质与下载确认弹层亦已 COUI 化（`CouiVideoDownloadDialogs.kt`）；下载表单状态抽为 `DownloadConfirmForm`，两套皮肤共享业务逻辑。因此 D-1 的缺口只剩「真机截图未出」。
- **网络与下载设置**：ColorOS 正文已补齐（`CouiNetworkSettingsBody` / `CouiDownloadSettingsBody`），8 个设置分类在 ColorOS 下全部走 COUI 行式排版。
- **材质契约**：页面根的 `CouiWindowBackdrop` 统一建立窗口采样源，弹层侧用 `rememberCouiWindowBackdrop()` + `rememberCouiDialogMaterial()`；库材质门槛 33，应用侧浮动组件降级阈值统一为 `CouiMaterialTier.FLOATING_MIN_SDK = 34`。

### 例外登记（续）

- EX-ICON-03：`CouiIcons` 无 Home 字形，ColorOS 全屏播放器顶栏的「回首页」沿用 Material `Icons.Outlined.Home`；电量指示改用 `CouiIcons.Filled.Battery`，不再按电量分级取字形。
- EX-SEG-01：库 `SegmentedControl` 为 `@RequiresApi(34)` 且换上后是等宽分段的视觉改版（涉及 7 处），本批保留 `CouiChipRow`，待设计确认后统一。
- EX-BLUR-01：`miuix-blur` 的 minSdk 为 33，与应用 minSdk 31 冲突，HyperOS 皮肤暂不引入模糊，需决策是否提升 minSdk。
- EX-DLG-01：COUI `Dialog` 要求至少一个动作行，`LoadingDialog` 无标题/无按钮/无确定进度，故「带按钮的加载弹窗」与「确定进度加载弹窗」在 ColorOS 下退化为单行文案的加载弹窗（`CouiLoadingDialog`）。
## 2026-12-11 验证状态与残余风险

验证：`:app:compileDebugKotlin`（0 error / 0 warning）、`:app:testDebugUnitTest`（549 单测全绿）、`:app:assembleDebug`（APK 可打包）。仍**未做真机验证**。

改为 COUI 后需要真机确认的点：

1. `CouiScaffold` 的窗口采样让整窗离屏，WebView（登录、Cloudflare 校验）在该层内的显示与滚动未验证；异常则退回 `HanimeScaffold` 并登记例外。
2. `BottomSheet` 的材质默认为「有采样源即开」，`Dialog`/`SingleChoiceDialog` 需显式传 `material`；新增弹层时容易漏掉后者。
3. API 33–34 档位：浮动组件（顶栏/底栏/分类栏）在 34 以下走实心降级，交互语义一致但视觉不同；`edgeStroke` 轮廓高光需要运行时着色（33+）。
4. `LoadingDialog` 无法表达标题、按钮与确定进度，ColorOS 的导入进度只剩单行文案。

列表键的硬约束：站点会返回重复的预览图地址与同名作者，惰性列表键必须走 `ui/component/list/lazy/OccurrenceKeys.kt` 的 `occurrenceKeys`（重复时补 `#n`）。历史上直接用业务标识作键曾在 `RouteScreenshotTest` 与 `CouiParityScreenshotTest` 触发 `Key ... was already used` 崩溃。



