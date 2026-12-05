package com.yenaly.han1meviewer.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.verify.assertFalse
import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.Assert.assertTrue as junitAssertTrue
import org.junit.Test
import java.io.File

/**
 * P0 架构与许可证红线守护测试（Konsist + 源码扫描）。
 */
class DesignSystemArchitectureTest {

    private fun resolveAppDir(): File {
        val candidates = listOf(
            File("app"),
            File("."),
        )
        return candidates.first { File(it, "src/main/java").isDirectory }
    }

    @Test
    fun `designsystem files must not import logic layer`() {
        val dsDir = File(resolveAppDir(), "src/main/java/com/yenaly/han1meviewer/designsystem")
        if (!dsDir.exists()) return

        val scope = Konsist.scopeFromDirectory(dsDir.path)
        scope.files.assertFalse { file ->
            file.imports.any { it.name.startsWith("com.yenaly.han1meviewer.logic.") }
        }
    }

    @Test
    fun `designsystem files must declare SPDX license header`() {
        val dsDir = File(resolveAppDir(), "src/main/java/com/yenaly/han1meviewer/designsystem")
        if (!dsDir.exists()) return

        val scope = Konsist.scopeFromDirectory(dsDir.path)
        scope.files.assertTrue { file ->
            file.text.lineSequence().take(10).any { it.contains("SPDX-License-Identifier:") }
        }
    }

    @Test
    fun `source and test trees must never contain forbidden third-party packages`() {
        val appDir = resolveAppDir()
        val forbiddenCouiPkg = "com." + "itos." + "coui"
        val forbiddenKaffuPkg = "io.github." + "daisukikaffuchino"

        val sourceRoots = listOf(
            File(appDir, "src/main/java"),
            File(appDir, "src/test/java"),
            File(appDir, "src/androidTest/java"),
        ).filter { it.isDirectory }

        val violations = mutableListOf<String>()
        sourceRoots.forEach { root ->
            root.walkTopDown()
                .filter { it.isFile && (it.extension == "kt" || it.extension == "java") }
                .forEach { file ->
                    val content = file.readText()
                    if (content.contains(forbiddenCouiPkg) || content.contains(forbiddenKaffuPkg)) {
                        violations += file.path
                    }
                }
        }

        junitAssertTrue(
            "Forbidden third-party package reference found in: $violations",
            violations.isEmpty(),
        )
    }
}
