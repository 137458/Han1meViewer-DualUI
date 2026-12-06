// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.util.file

/**
 * 外部存储下载目录 [FILE_NAME] 的落盘判定。
 *
 * 只负责"要不要建、哪些是垃圾副本、建完是不是被改名了"这三个判断，
 * 具体 SAF 读写仍留在 [SafFileManager]，这样判定边界可以在 JVM 单测里覆盖。
 */
object NoMediaPolicy {

    const val FILE_NAME = ".nomedia"
    const val MIME_TYPE = "application/octet-stream"

    /**
     * DocumentsProvider 对重名文件不报错而是自动改名，产生 ".nomedia (1)"、
     * " (2).nomedia"、".nomedia(3)" 这类副本。MediaScanner 只认完全同名的
     * ".nomedia"，这些副本起不到屏蔽作用，只会越积越多，因此判定为待删。
     */
    private val RENAMED_COPY = Regex("""^\s*\(\d+\)\.nomedia$|^\.nomedia\s*\(\d+\)$""")

    /**
     * @property shouldCreate 目录里没有完全同名的 [FILE_NAME] 时才创建（已存在不重写）
     * @property duplicateNames 应当删除的 provider 改名副本
     */
    data class Plan(val shouldCreate: Boolean, val duplicateNames: List<String>)

    fun plan(existingNames: List<String?>): Plan {
        val names = existingNames.filterNotNull()
        return Plan(
            shouldCreate = names.none { it == FILE_NAME },
            duplicateNames = names.filter { isRenamedCopy(it) }.distinct(),
        )
    }

    fun isRenamedCopy(name: String): Boolean = RENAMED_COPY.matches(name)

    /**
     * createFile 返回的文件名与请求名不一致，说明 provider 把新文件改了名，
     * 也就意味着目录里其实已经存在 [FILE_NAME]——只是它的列表接口把 "." 开头的
     * 文件隐藏了，因此这次创建出来的是多余副本，应删掉。
     */
    fun isProviderRenamed(createdName: String?): Boolean =
        createdName != null && createdName != FILE_NAME
}
