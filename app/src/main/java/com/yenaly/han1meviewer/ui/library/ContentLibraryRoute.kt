package com.yenaly.han1meviewer.ui.library

import androidx.compose.runtime.Composable
import com.yenaly.han1meviewer.ui.download.DownloadRouteScreen
import com.yenaly.han1meviewer.ui.library.screen.ContentLibraryEntry
import com.yenaly.han1meviewer.ui.playlist.MyPlaylistRouteScreen

/**
 * 内容库详情面板的默认 Route 装配层。
 *
 * 将带 `hiltViewModel()` 的各子路由宿主集中于 Route 层，使无状态展示组件
 * `ContentLibraryContent` 与视图模型完全解耦，便于测试与外部插槽注入。
 */
@Composable
fun ContentLibraryDetailRoutePane(
    entry: ContentLibraryEntry,
    onBack: (() -> Unit)?,
    onNavigateToVideo: (String) -> Unit,
    onNavigateToLocalVideo: (String, String?) -> Unit,
) {
    when (entry) {
        ContentLibraryEntry.Favorite -> FavVideoRouteScreen(
            onBack = onBack,
            onNavigateToVideo = onNavigateToVideo,
        )

        ContentLibraryEntry.WatchLater -> WatchLaterRouteScreen(
            onBack = onBack,
            onNavigateToVideo = onNavigateToVideo,
        )

        ContentLibraryEntry.Playlist -> MyPlaylistRouteScreen(
            onBack = onBack,
            onNavigateToVideo = onNavigateToVideo,
        )

        ContentLibraryEntry.History -> WatchHistoryRouteScreen(
            onBack = onBack,
            onNavigateToVideo = onNavigateToVideo,
        )

        ContentLibraryEntry.Download -> DownloadRouteScreen(
            onBack = onBack,
            onNavigateToVideo = onNavigateToVideo,
            onNavigateToLocalVideo = onNavigateToLocalVideo,
        )
    }
}
