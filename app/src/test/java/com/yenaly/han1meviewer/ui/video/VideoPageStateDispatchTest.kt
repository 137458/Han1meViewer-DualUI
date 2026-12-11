// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.video

import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.ui.video.screen.dispatchVideoPageState
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * T-d-30：验证 PageState.Empty 正常触发空态提示分支，不再被 PageState.NoMoreData 一并吞没。
 */
class VideoPageStateDispatchTest {

    @Test
    fun `empty state invokes onEmpty callback instead of being swallowed`() {
        val events = mutableListOf<String>()

        dispatchVideoPageState<String>(
            state = PageState.Empty,
            onError = { events += "error" },
            onSuccess = { events += "success" },
            onEmpty = { events += "empty" },
        )

        assertEquals(listOf("empty"), events)
    }

    @Test
    fun `loading and noMoreData are ignored while error and success dispatch accurately`() {
        val events = mutableListOf<String>()

        listOf(
            PageState.Loading,
            PageState.NoMoreData,
            PageState.Error(IllegalStateException("boom")),
            PageState.Success("ok"),
            PageState.Empty,
        ).forEach { state ->
            dispatchVideoPageState(
                state = state,
                onError = { events += "error:${it.throwable.message}" },
                onSuccess = { events += "success:${it.info}" },
                onEmpty = { events += "empty" },
            )
        }

        assertEquals(listOf("error:boom", "success:ok", "empty"), events)
    }
}
