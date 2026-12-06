// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.coui

import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.ui.coui.component.CouiPageBranch
import com.yenaly.han1meviewer.ui.coui.component.couiPageBranchOf
import org.junit.Assert.assertEquals
import org.junit.Test

/** CouiPageStateHost 的展示分支映射：纯函数，覆盖全部 PageState 分支与缓存差异。 */
class CouiPageBranchMappingTest {

    @Test
    fun `success renders content`() {
        assertEquals(CouiPageBranch.Content, couiPageBranchOf(PageState.Success("home")))
        assertEquals(CouiPageBranch.Content, couiPageBranchOf(PageState.Success(listOf(1, 2, 3))))
    }

    @Test
    fun `success keeps content even when paging flags are set`() {
        val state = PageState.Success("page", isNextPageLoading = true, isRefreshing = true)
        assertEquals(CouiPageBranch.Content, couiPageBranchOf(state))
    }

    @Test
    fun `loading renders loading`() {
        assertEquals(CouiPageBranch.Loading, couiPageBranchOf(PageState.Loading))
    }

    @Test
    fun `empty renders empty`() {
        assertEquals(CouiPageBranch.Empty, couiPageBranchOf(PageState.Empty))
    }

    @Test
    fun `no more data renders empty`() {
        assertEquals(CouiPageBranch.Empty, couiPageBranchOf(PageState.NoMoreData))
    }

    @Test
    fun `error without cache renders error`() {
        val state = PageState.Error<Int>(IllegalStateException("boom"))
        assertEquals(CouiPageBranch.Error, couiPageBranchOf(state))
    }

    @Test
    fun `error with cache renders content with error bar`() {
        val state = PageState.Error(IllegalStateException("boom"), "cached")
        assertEquals(CouiPageBranch.ContentWithError, couiPageBranchOf(state))
        assertEquals(
            CouiPageBranch.ContentWithError,
            couiPageBranchOf(PageState.Error(RuntimeException("x"), listOf(1))),
        )
    }
}
