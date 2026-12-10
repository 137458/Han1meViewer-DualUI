package com.yenaly.han1meviewer.ui.home

import com.yenaly.han1meviewer.logic.model.HanimeInfo
import com.yenaly.han1meviewer.ui.home.model.HomeCategory
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 首页分类的隐藏与排序规则。
 */
class HomeCategorySettingsTest {

    private fun category(key: String) = HomeCategory(
        key = key,
        titleRes = 0,
        videos = persistentListOf(
            HanimeInfo(
                title = "title-$key",
                coverUrl = "cover-$key",
                videoCode = key,
                itemType = HanimeInfo.NORMAL,
            ),
        ),
    )

    @Test
    fun `hidden keys are dropped and the rest follow the user order`() {
        val result = applyHomeCategorySettings(
            categories = listOf(category("a"), category("b"), category("c")),
            hiddenKeys = setOf("a"),
            categoryOrder = listOf("c", "b", "a"),
        )

        assertEquals(listOf("c", "b"), result.map { it.key })
    }

    @Test
    fun `hiding every category keeps the first one in user order`() {
        val result = applyHomeCategorySettings(
            categories = listOf(category("a"), category("b")),
            hiddenKeys = setOf("a", "b"),
            categoryOrder = listOf("b", "a"),
        )

        assertEquals(listOf("b"), result.map { it.key })
    }

    @Test
    fun `a single category cannot be hidden`() {
        val result = applyHomeCategorySettings(
            categories = listOf(category("only")),
            hiddenKeys = setOf("only"),
            categoryOrder = listOf("only"),
        )

        assertEquals(listOf("only"), result.map { it.key })
    }

    @Test
    fun `missing input stays empty`() {
        assertTrue(applyHomeCategorySettings(emptyList(), setOf("a"), listOf("a")).isEmpty())
    }
}
