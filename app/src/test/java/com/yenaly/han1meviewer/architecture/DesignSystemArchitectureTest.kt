package com.yenaly.han1meviewer.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.verify.assertFalse
import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.Assert.assertTrue as junitAssertTrue
import org.junit.Test
import java.io.File

/**
 * 架构与许可证红线守护测试（Konsist + 源码扫描）。
 *
 * 规则来源：组件库重构总计划书 §3.4。
 * R1/R2/R5/R7 自 P1-02 起生效；R3 全仓保留；R4（全仓禁 Material 3）与 R8（组件层 M3 归零）
 * 自 P6-E1 起生效：Material 3 依赖已从构建中移除，这两条规则不再有允许清单。
 */
class DesignSystemArchitectureTest {

    private fun resolveAppDir(): File {
        val candidates = listOf(
            File("app"),
            File("."),
        )
        return candidates.first { File(it, "src/main/java").isDirectory }
    }

    private fun sourceRoots(): List<File> {
        val appDir = resolveAppDir()
        return listOf(
            File(appDir, "src/main/java"),
            File(appDir, "src/test/java"),
            File(appDir, "src/androidTest/java"),
        ).filter { it.isDirectory }
    }

    /** src/main/java 下的业务源码文件（相对 app 根目录，统一用 / 分隔）。 */
    private fun mainSourceFiles(): List<Pair<File, String>> {
        val appDir = resolveAppDir()
        val mainDir = File(appDir, "src/main/java")
        if (!mainDir.isDirectory) return emptyList()
        return mainDir.walkTopDown()
            .filter { it.isFile && (it.extension == "kt" || it.extension == "java") }
            .map { file ->
                file to file.relativeTo(appDir).invariantSeparatorsPath
            }
            .toList()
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

    /** R3：kaffu（GPL-3.0）全仓禁用，仅允许行为规格参考，禁拷源码。 */
    @Test
    fun `source and test trees must never reference kaffu package`() {
        val forbiddenKaffuPkg = "io.github." + "daisukikaffuchino"

        val violations = mutableListOf<String>()
        sourceRoots().forEach { root ->
            root.walkTopDown()
                .filter { it.isFile && (it.extension == "kt" || it.extension == "java") }
                .forEach { file ->
                    if (file.readText().contains(forbiddenKaffuPkg)) {
                        violations += file.path
                    }
                }
        }

        junitAssertTrue(
            "R3 violation: kaffu package referenced in $violations",
            violations.isEmpty(),
        )
    }

    /** R1：com.itos.coui 仅允许出现在 ui/coui/ 与 ui/skin/。 */
    @Test
    fun `coui package must stay inside ui slash coui and ui slash skin`() {
        val forbiddenCouiPkg = "com." + "itos." + "coui"
        val allowedPrefixes = listOf("src/main/java/com/yenaly/han1meviewer/ui/coui/", "src/main/java/com/yenaly/han1meviewer/ui/skin/")

        val violations = mainSourceFiles()
            .filter { (file, _) -> file.readText().contains(forbiddenCouiPkg) }
            .map { (_, relativePath) -> relativePath }
            .filter { relativePath -> allowedPrefixes.none { relativePath.startsWith(it) } }

        junitAssertTrue(
            "R1 violation: coui referenced outside ui/coui or ui/skin: $violations",
            violations.isEmpty(),
        )
    }

    /** R2：androidx.compose.material3 禁入 ui/coui/ 与 ui/skin/。 */
    @Test
    fun `material3 must not leak into coui or skin packages`() {
        val forbiddenMaterial3 = "androidx.compose." + "material3"
        val guardedPrefixes = listOf("src/main/java/com/yenaly/han1meviewer/ui/coui/", "src/main/java/com/yenaly/han1meviewer/ui/skin/")

        val violations = mainSourceFiles()
            .filter { (_, relativePath) -> guardedPrefixes.any { relativePath.startsWith(it) } }
            .filter { (file, _) -> file.readText().contains(forbiddenMaterial3) }
            .map { (_, relativePath) -> relativePath }

        junitAssertTrue(
            "R2 violation: material3 referenced in ui/coui or ui/skin: $violations",
            violations.isEmpty(),
        )
    }

    /** R5：AppThemeSpec.kt / UiSkin.kt 不得 import androidx.compose.runtime.*，保持无组合环境可测。 */
    @Test
    fun `theme spec and ui skin must not import compose runtime`() {
        val runtimeImport = "import androidx.compose." + "runtime."
        val guardedFileNames = setOf("AppThemeSpec.kt", "UiSkin.kt")

        val violations = mainSourceFiles()
            .filter { (file, _) -> file.name in guardedFileNames }
            .filter { (file, _) ->
                file.readLines().any { it.trimStart().startsWith(runtimeImport) }
            }
            .map { (_, relativePath) -> relativePath }

        junitAssertTrue(
            "R5 violation: compose runtime imported by theme spec / ui skin: $violations",
            violations.isEmpty(),
        )
    }

    /** R7：ui/skin/ 下每个 .kt 的前 10 行须含 SPDX-License-Identifier: Apache-2.0。 */
    @Test
    fun `ui skin files must declare Apache SPDX license header`() {
        val skinPrefix = "src/main/java/com/yenaly/han1meviewer/ui/skin/"
        val expected = "SPDX-License-Identifier: Apache-2.0"

        val violations = mainSourceFiles()
            .filter { (file, relativePath) -> relativePath.startsWith(skinPrefix) && file.extension == "kt" }
            .filter { (file, _) ->
                file.readLines().take(10).none { it.contains(expected) }
            }
            .map { (_, relativePath) -> relativePath }

        junitAssertTrue(
            "R7 violation: missing Apache SPDX header in ui/skin: $violations",
            violations.isEmpty(),
        )
    }
    /**
     * R4：全树禁 `androidx.compose.material3`（含 ui/component/、ui/<feature>/screen/、ui/theme/）。
     *
     * P6-E1 起依赖层已无 material3，规则随之收窄为全树：main 源码里任何一处引用都视为违规，
     * 不再保留允许清单。
     */
    @Test
    fun `material3 must not be referenced anywhere in main sources`() {
        val forbiddenMaterial3 = "androidx.compose." + "material3"

        val violations = mainSourceFiles()
            .filter { (file, _) -> file.readText().contains(forbiddenMaterial3) }
            .map { (_, relativePath) -> relativePath }

        junitAssertTrue(
            "R4 violation: material3 referenced in main sources: $violations",
            violations.isEmpty(),
        )
    }

    /**
     * R8：ui/component 内 Material 3 符号归零。
     *
     * P6-E1 前这里是一份带理由的允许清单（35 条），随 appbar / pull-to-refresh / 设置行 / 预览壳
     * 全部迁到 Miuix 后清零。规则保留为「零命中」断言，而不是删掉用例：新增 M3 import 会立刻失败。
     */
    @Test
    fun `material3 must be fully absent from ui component`() {
        val componentPrefix = "src/main/java/com/yenaly/han1meviewer/ui/component/"
        val material3Prefix = "import androidx.compose." + "material3."

        val present = mainSourceFiles()
            .filter { (_, relativePath) -> relativePath.startsWith(componentPrefix) }
            .flatMap { (file, relativePath) ->
                val shortPath = relativePath.removePrefix("src/main/java/com/yenaly/han1meviewer/")
                file.readLines()
                    .map { it.trim() }
                    .filter { it.startsWith(material3Prefix) }
                    .map { shortPath to it.removePrefix("import ") }
            }

        junitAssertTrue(
            "R8 violation: ui/component 仍有 M3 引用 $present",
            present.isEmpty(),
        )
    }
}
