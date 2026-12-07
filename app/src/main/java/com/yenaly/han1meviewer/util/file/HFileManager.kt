package com.yenaly.han1meviewer.util.file

import android.content.Context
import android.os.Environment
import com.yenaly.han1meviewer.constant.APP_NAME
import com.yenaly.han1meviewer.logic.prefs.Preferences
import java.io.File

object HFileManager {

    const val HANIME_DOWNLOAD_FOLDER = "hanime_download"
    const val DEF_VIDEO_TYPE = "mp4"
    const val DEF_VIDEO_COVER_TYPE = "png"
    val illegalCharsRegex = Regex("""["*/:<>?\\|\x00-\x1F\x7F]""")


    private val noMediaLock = Any()

    /**
     * 获取 App 的下载主目录，如写入失败则切换为私有目录，
     * 使用 [SafFileManager] 可自定义目录。
     * 目录创建后使用 [NoMediaPolicy] 写入 `.nomedia` 并清理历史改名副本。
     */
    fun getAppDownloadFolder(context: Context): File {
        val folder = if (Preferences.isUsePrivateStorage) {
            File(
                context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), APP_NAME
            )
        } else {
            File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                APP_NAME
            )
        }
        ensureNoMedia(folder)
        return folder
    }

    internal fun ensureNoMedia(folder: File) {
        synchronized(noMediaLock) {
            runCatching {
                if (!folder.exists() && !folder.mkdirs()) return
                if (!folder.isDirectory) return
                val existingNames = folder.list().orEmpty().toList()
                val plan = NoMediaPolicy.plan(existingNames)
                plan.duplicateNames.forEach { duplicateName ->
                    File(folder, duplicateName).takeIf { it.isFile }?.delete()
                }
                if (plan.shouldCreate) {
                    File(folder, NoMediaPolicy.FILE_NAME).createNewFile()
                }
            }
        }
    }


    /**
     * 获取某视频的下载目录
     */
    fun getDownloadVideoFolder(context: Context, videoCode: String): File {
        val folder = File(getAppDownloadFolder(context), "$HANIME_DOWNLOAD_FOLDER/$videoCode")
        return folder
    }

    /**
     * 获取视频文件
     */
    fun getDownloadVideoFile(
        context: Context,
        videoCode: String,
        title: String,
        quality: String,
        suffix: String = DEF_VIDEO_TYPE
    ): File {
        return File(
            getDownloadVideoFolder(context, videoCode),
            createVideoName(title, quality, suffix)
        )
    }

    /**
     * 获取视频封面文件
     */
    fun getDownloadVideoCoverFile(
        context: Context,
        videoCode: String,
        title: String,
        suffix: String = DEF_VIDEO_COVER_TYPE
    ): File {
        return File(
            getDownloadVideoFolder(context, videoCode),
            createVideoCoverName(title, suffix)
        )
    }

    /**
     * 替换非法文件名字符
     */
    private fun String.replaceAllIllegalChars(): String =
        illegalCharsRegex.replace(this, "_")

    fun createVideoName(title: String, quality: String, suffix: String): String =
        "${title.replaceAllIllegalChars()}_${quality}.$suffix"

    fun createVideoCoverName(title: String, suffix: String): String =
        "${title.replaceAllIllegalChars()}.$suffix"
}