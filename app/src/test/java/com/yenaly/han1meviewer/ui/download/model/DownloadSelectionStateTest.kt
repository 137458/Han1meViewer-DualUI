package com.yenaly.han1meviewer.ui.download.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [DownloadSelectionState] 的多选状态机：常规增删与"条目被删空后必须退出多选"的边界。
 */
class DownloadSelectionStateTest {

    // 常规：分组里还有条目，只是被删掉一部分
    private val regularAvailable = setOf(1, 2, 3, 5)

    @Test
    fun `toggleMode enters selection and leaving clears selected ids`() {
        val entered = DownloadSelectionState().toggleMode()
        assertEquals(true, entered.multiSelectMode)

        val withSelection = entered.toggleVideo(7).toggleVideo(9)
        assertEquals(setOf(7, 9), withSelection.selectedVideoIds)

        val exited = withSelection.toggleMode()
        assertFalse(exited.multiSelectMode)
        assertEquals(emptySet<Int>(), exited.selectedVideoIds)
    }

    @Test
    fun `toggleVideo adds then removes the same id`() {
        val state = DownloadSelectionState(multiSelectMode = true)
        assertEquals(setOf(3), state.toggleVideo(3).selectedVideoIds)
        assertEquals(emptySet<Int>(), state.toggleVideo(3).toggleVideo(3).selectedVideoIds)
    }

    @Test
    fun `toggleVideo outside multi select mode keeps selection untouched`() {
        val state = DownloadSelectionState(multiSelectMode = false, selectedVideoIds = setOf(1))
        assertEquals(state, state.toggleVideo(2))
    }

    @Test
    fun `syncTo drops deleted ids and stays in multi select while items remain`() {
        val state = DownloadSelectionState(
            multiSelectMode = true,
            selectedVideoIds = setOf(1, 4, 5),
        )

        val synced = state.syncTo(regularAvailable)

        assertTrue(synced.multiSelectMode)
        // 4 已被删除，1 与 5 仍在
        assertEquals(setOf(1, 5), synced.selectedVideoIds)
    }

    @Test
    fun `syncTo exits multi select and clears selection once every item is deleted`() {
        val state = DownloadSelectionState(
            multiSelectMode = true,
            selectedVideoIds = setOf(1, 2),
        )

        val synced = state.syncTo(emptySet())

        assertFalse(synced.multiSelectMode)
        assertEquals(emptySet<Int>(), synced.selectedVideoIds)
        assertEquals(DownloadSelectionState(), synced)
    }

    @Test
    fun `syncTo keeps state unchanged when not in multi select mode`() {
        val state = DownloadSelectionState()

        assertEquals(state, state.syncTo(emptySet()))
        assertEquals(state, state.syncTo(regularAvailable))
    }
}
