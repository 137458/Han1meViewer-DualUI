package com.yenaly.han1meviewer.util.ui

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * 冷启动资源拷贝：首次写入后应可跳过，但文件被清理时必须补拷。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class AnimeShadersCopyTest {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private fun shaderDir(): File = File(context.filesDir, AnimeShaders.SHADERS_DIRECTORY)

    @Test
    fun copyShaderAssets_restoresMissingFile() {
        assertTrue(AnimeShaders.copyShaderAssets(context) > 0)

        val target = File(shaderDir(), AnimeShaders.mpvSuperResolutionArray.first())
        assertTrue(target.exists())
        assertTrue(target.delete())

        assertTrue(AnimeShaders.copyShaderAssets(context) > 0)
        assertTrue(target.exists())
    }

    @Test
    fun copyShaderAssets_skipsWhenInstallUnchangedAndFilesPresent() {
        assertTrue(AnimeShaders.copyShaderAssets(context) > 0)

        val target = File(shaderDir(), AnimeShaders.mpvSuperResolutionArray.first())
        target.writeText("sentinel")

        AnimeShaders.copyShaderAssets(context)

        assertEquals("sentinel", target.readText())
    }
}
