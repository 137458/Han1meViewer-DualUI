// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.download

import com.yenaly.han1meviewer.util.file.HFileManager
import com.yenaly.han1meviewer.util.file.NoMediaPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 验证 [HFileManager.ensureNoMedia] 在下载目录创建后通过 [NoMediaPolicy] 写入 `.nomedia`
 * 并清理改名副本。
 */
class HFileManagerNoMediaTest {

    @Test
    fun `ensureNoMedia 在新建目录写入 nomedia 并清理历史改名副本`() {
        val tempRoot = createTempDirCompat("hfile_nomedia_test")
        val targetFolder = File(tempRoot, "Han1meViewer")
        try {
            assertFalse(targetFolder.exists())
            HFileManager.ensureNoMedia(targetFolder)

            assertTrue("下载目录应被创建", targetFolder.isDirectory)
            assertTrue("下载目录必须写入 .nomedia", File(targetFolder, NoMediaPolicy.FILE_NAME).isFile)

            // 模拟历史残留改名副本，再次检查应被清理且保留正式 .nomedia
            val dup1 = File(targetFolder, ".nomedia (1)").apply { createNewFile() }
            val dup2 = File(targetFolder, " (2).nomedia").apply { createNewFile() }
            assertTrue(dup1.exists() && dup2.exists())

            HFileManager.ensureNoMedia(targetFolder)

            assertFalse(dup1.exists())
            assertFalse(dup2.exists())
            assertTrue(File(targetFolder, NoMediaPolicy.FILE_NAME).isFile)
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    private fun createTempDirCompat(prefix: String): File {
        val dir = File.createTempFile(prefix, "")
        dir.delete()
        dir.mkdirs()
        return dir
    }
}
