package com.yenaly.han1meviewer.architecture

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 架构与许可证红线守护测试（源码扫描）。
 *
 * 规则来源：组件库重构总计划书 §3.4。
 * - R1/R2/R5/R7：COUI 隔离、皮肤纯数据约束与 SPDX 许可证头。
 * - R3：全仓禁用 kaffu（GPL-3.0）包引用。
 * - R4/R8：Material 3 依赖已从构建移除，全仓 main/test/androidTest 与 ui/component 均保持零命中。
 * - R6：无状态 UI 组件与 *Content 层禁止直接访问 hiltViewModel、DatabaseRepo、AppDataStore 与 Preferences。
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

    /**
     * 剥离 Kotlin/Java 注释，并按需将字符串/字符字面量内容替换为空格，
     * 保持返回字符串长度与原源码一致，避免注释误报或字符串内括号干扰作用域提取。
     */
    private fun sanitizeSource(source: String, maskStringLiterals: Boolean): String {
        val out = StringBuilder(source.length)
        val n = source.length
        var i = 0
        var blockCommentDepth = 0
        var inLineComment = false
        var inTripleQuote = false
        var inString = false
        var inChar = false

        fun appendSpaceOrNewline(ch: Char) {
            out.append(if (ch == '\n' || ch == '\r') ch else ' ')
        }

        while (i < n) {
            val c = source[i]
            val next = if (i + 1 < n) source[i + 1] else '\u0000'

            when {
                inLineComment -> {
                    out.append(if (c == '\n' || c == '\r') c else ' ')
                    if (c == '\n') inLineComment = false
                    i++
                }

                blockCommentDepth > 0 -> {
                    if (c == '/' && next == '*') {
                        blockCommentDepth++
                        out.append("  ")
                        i += 2
                    } else if (c == '*' && next == '/') {
                        blockCommentDepth--
                        out.append("  ")
                        i += 2
                    } else {
                        appendSpaceOrNewline(c)
                        i++
                    }
                }

                inTripleQuote -> {
                    if (c == '"' && i + 2 < n && source[i + 1] == '"' && source[i + 2] == '"') {
                        out.append("\"\"\"")
                        inTripleQuote = false
                        i += 3
                    } else if (maskStringLiterals) {
                        appendSpaceOrNewline(c)
                        i++
                    } else {
                        out.append(c)
                        i++
                    }
                }

                inString -> {
                    if (c == '\\' && i + 1 < n) {
                        if (maskStringLiterals) {
                            out.append("  ")
                        } else {
                            out.append(c).append(next)
                        }
                        i += 2
                    } else if (c == '"') {
                        out.append('"')
                        inString = false
                        i++
                    } else {
                        if (maskStringLiterals) appendSpaceOrNewline(c) else out.append(c)
                        i++
                    }
                }

                inChar -> {
                    if (c == '\\' && i + 1 < n) {
                        if (maskStringLiterals) out.append("  ") else out.append(c).append(next)
                        i += 2
                    } else if (c == '\'') {
                        out.append('\'')
                        inChar = false
                        i++
                    } else {
                        if (maskStringLiterals) appendSpaceOrNewline(c) else out.append(c)
                        i++
                    }
                }

                c == '/' && next == '/' -> {
                    inLineComment = true
                    out.append("  ")
                    i += 2
                }

                c == '/' && next == '*' -> {
                    blockCommentDepth = 1
                    out.append("  ")
                    i += 2
                }

                c == '"' && i + 2 < n && source[i + 1] == '"' && source[i + 2] == '"' -> {
                    inTripleQuote = true
                    out.append("\"\"\"")
                    i += 3
                }

                c == '"' -> {
                    inString = true
                    out.append('"')
                    i++
                }

                c == '\'' -> {
                    inChar = true
                    out.append('\'')
                    i++
                }

                else -> {
                    out.append(c)
                    i++
                }
            }
        }
        return out.toString()
    }

    private data class ContentFunctionSlice(
        val name: String,
        val body: String,
    )

    /** 提取源码中所有以 Content 结尾的函数体（已剥离注释，保留代码用于静态检查）。 */
    private fun extractContentFunctions(source: String): List<ContentFunctionSlice> {
        val masked = sanitizeSource(source, maskStringLiterals = true)
        val commentFree = sanitizeSource(source, maskStringLiterals = false)
        val regex = Regex("""\bfun\s+(?:<[^>]+>\s+)?([A-Za-z0-9_]*Content)\s*\(""")
        val result = mutableListOf<ContentFunctionSlice>()

        for (match in regex.findAll(masked)) {
            val fnName = match.groupValues[1]
            var idx = match.range.last
            var parenDepth = 0
            while (idx < masked.length) {
                when (masked[idx]) {
                    '(' -> parenDepth++
                    ')' -> {
                        parenDepth--
                        if (parenDepth == 0) break
                    }
                }
                idx++
            }
            if (parenDepth != 0) continue

            // 跳过可选返回类型 / where 子句，定位函数体起始 '{'
            var bodyStart = idx + 1
            while (bodyStart < masked.length && masked[bodyStart] != '{') {
                if (masked[bodyStart] == '=') {
                    // 表达式体函数：截取至行尾（当前仓库 *Content 均为代码块体，作兜底）
                    val lineEnd = masked.indexOf('\n', bodyStart).let { if (it == -1) masked.length else it }
                    result += ContentFunctionSlice(fnName, commentFree.substring(bodyStart, lineEnd))
                    bodyStart = -1
                    break
                }
                bodyStart++
            }
            if (bodyStart < 0 || bodyStart >= masked.length) continue

            var braceDepth = 0
            var bodyEnd = bodyStart
            while (bodyEnd < masked.length) {
                when (masked[bodyEnd]) {
                    '{' -> braceDepth++
                    '}' -> {
                        braceDepth--
                        if (braceDepth == 0) break
                    }
                }
                bodyEnd++
            }
            if (braceDepth == 0) {
                result += ContentFunctionSlice(fnName, commentFree.substring(bodyStart, bodyEnd + 1))
            }
        }
        return result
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
                    val code = sanitizeSource(file.readText(), maskStringLiterals = false)
                    if (code.contains(forbiddenKaffuPkg)) {
                        violations += file.path
                    }
                }
        }

        assertTrue(
            "R3 violation: kaffu package referenced in $violations",
            violations.isEmpty(),
        )
    }

    /** R1：com.itos.coui 仅允许出现在 ui/coui/ 与 ui/skin/。 */
    @Test
    fun `coui package must stay inside ui slash coui and ui slash skin`() {
        val forbiddenCouiPkg = "com." + "itos." + "coui"
        val allowedPrefixes = listOf(
            "src/main/java/com/yenaly/han1meviewer/ui/coui/",
            "src/main/java/com/yenaly/han1meviewer/ui/skin/",
        )

        val violations = mainSourceFiles()
            .filter { (file, _) ->
                sanitizeSource(file.readText(), maskStringLiterals = false).contains(forbiddenCouiPkg)
            }
            .map { (_, relativePath) -> relativePath }
            .filter { relativePath -> allowedPrefixes.none { relativePath.startsWith(it) } }

        assertTrue(
            "R1 violation: coui referenced outside ui/coui or ui/skin: $violations",
            violations.isEmpty(),
        )
    }

    /** R2：Material 3 包引用禁入 ui/coui/ 与 ui/skin/。 */
    @Test
    fun `material3 must not leak into coui or skin packages`() {
        val forbiddenPackages = listOf(
            "androidx.compose." + "material3",
            "org.jetbrains.compose." + "material3",
        )
        val guardedPrefixes = listOf(
            "src/main/java/com/yenaly/han1meviewer/ui/coui/",
            "src/main/java/com/yenaly/han1meviewer/ui/skin/",
        )

        val violations = mainSourceFiles()
            .filter { (_, relativePath) -> guardedPrefixes.any { relativePath.startsWith(it) } }
            .filter { (file, _) ->
                val code = sanitizeSource(file.readText(), maskStringLiterals = false)
                forbiddenPackages.any { code.contains(it) }
            }
            .map { (_, relativePath) -> relativePath }

        assertTrue(
            "R2 violation: material3 referenced in ui/coui or ui/skin: $violations",
            violations.isEmpty(),
        )
    }

    /** R5：AppThemeSpec.kt / UiSkin.kt 不得引用 Compose Runtime 包（含 import 与全限定调用），保持无组合环境可测。 */
    @Test
    fun `theme spec and ui skin must not reference compose runtime`() {
        val forbiddenRuntimePkg = "androidx.compose." + "runtime"
        val guardedFileNames = setOf("AppThemeSpec.kt", "UiSkin.kt")

        val violations = mainSourceFiles()
            .filter { (file, _) -> file.name in guardedFileNames }
            .filter { (file, _) ->
                sanitizeSource(file.readText(), maskStringLiterals = false).contains(forbiddenRuntimePkg)
            }
            .map { (_, relativePath) -> relativePath }

        assertTrue(
            "R5 violation: compose runtime referenced by theme spec / ui skin: $violations",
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

        assertTrue(
            "R7 violation: missing Apache SPDX header in ui/skin: $violations",
            violations.isEmpty(),
        )
    }

    /**
     * R4：全仓源码与测试（main + test + androidTest）均禁用 Material 3 包引用。
     *
     * P6-E1 起依赖层已无 Material 3，规则覆盖 sourceRoots() 全部源集（包含全限定调用）。
     */
    @Test
    fun `material3 must not be referenced anywhere in source and test trees`() {
        val forbiddenPackages = listOf(
            "androidx.compose." + "material3",
            "org.jetbrains.compose." + "material3",
        )

        val violations = mutableListOf<String>()
        sourceRoots().forEach { root ->
            root.walkTopDown()
                .filter { it.isFile && (it.extension == "kt" || it.extension == "java") }
                .forEach { file ->
                    val code = sanitizeSource(file.readText(), maskStringLiterals = false)
                    if (forbiddenPackages.any { code.contains(it) }) {
                        violations += file.path
                    }
                }
        }

        assertTrue(
            "R4 violation: material3 referenced in source/test trees: $violations",
            violations.isEmpty(),
        )
    }

    /**
     * R8：ui/component/ 内 Material 3 引用归零（含 import 与全限定调用）。
     */
    @Test
    fun `material3 must be fully absent from ui component`() {
        val componentPrefix = "src/main/java/com/yenaly/han1meviewer/ui/component/"
        val forbiddenPackages = listOf(
            "androidx.compose." + "material3",
            "org.jetbrains.compose." + "material3",
        )

        val present = mainSourceFiles()
            .filter { (_, relativePath) -> relativePath.startsWith(componentPrefix) }
            .filter { (file, _) ->
                val code = sanitizeSource(file.readText(), maskStringLiterals = false)
                forbiddenPackages.any { code.contains(it) }
            }
            .map { (_, relativePath) -> relativePath.removePrefix("src/main/java/com/yenaly/han1meviewer/") }

        assertTrue(
            "R8 violation: ui/component 仍有 Material 3 引用 $present",
            present.isEmpty(),
        )
    }

    /**
     * R9：Material 3 XML 主题、调色板与 Material Components 依赖必须从资源与构建脚本中退场。
     *
     * Compose Material 3 已由 R4/R8 锁死；本规则补上 XML 侧：
     * - 主题父级不得再继承 Theme.Material3.*；
     * - 资源中不得残留 md_theme_* 调色板；
     * - 依赖坐标不得再出现 com.google.android.material。
     */
    @Test
    fun `material3 theme palette and material components must be absent from resources and build files`() {
        val appDir = resolveAppDir()
        val resourceForbidden = listOf(
            "Theme.Material3",
            "md_theme_",
        )
        val catalogForbidden = listOf("com." + "google.android.material")
        val violations = mutableListOf<String>()

        val resDir = File(appDir, "src/main/res")
        if (resDir.isDirectory) {
            resDir.walkTopDown()
                .filter { it.isFile && it.extension == "xml" }
                .forEach { file ->
                    if (resourceForbidden.any { file.readText().contains(it) }) {
                        violations += file.relativeTo(appDir).invariantSeparatorsPath
                    }
                }
        }

        val catalog = File(appDir, "../gradle/libs.versions.toml").normalize()
        if (catalog.isFile && catalogForbidden.any { catalog.readText().contains(it) }) {
            violations += catalog.name
        }

        val buildScript = File(appDir, "build.gradle.kts")
        if (buildScript.isFile && buildScript.readText().contains("libs.material")) {
            violations += buildScript.name
        }

        assertTrue(
            "R9 violation: Material3 主题/调色板/Material Components 依赖仍在 $violations",
            violations.isEmpty(),
        )
    }

    /**
     * R6：无状态层架构守卫。
     *
     * 演进边界说明：
     * 总计划书 §3.4 R6 原先按 *Screen 界定无状态边界；在双皮肤重构演进过程中，
     * 导航入口与 ViewModel/Prefs 装配收敛到 *Route / *Screen / Coui*Screen，
     * 真正的无状态渲染层已演进为 ui/coui/component/ 与各 *Content / Coui*Content 组件。
     * 仅以下明确接收 Activity/ViewModel 的宿主级函数名以 Content 结尾，列入宿主边界豁免：
     * - MainActivityContent（MainActivity 根导航与主题装配宿主）
     * - VideoRouteContent（视频详情页双端 Tab 宿主）
     * - RenderVideoCommentContent（VideoTabScreens 中装配 CommentViewModel 的 Tab 适配器）
     * 其余所有 *Content 函数及 ui/coui/component/ 均严禁访问 hiltViewModel、DatabaseRepo、
     * AppDataStore 或 Preferences。
     */
    @Test
    fun `stateless coui components and Content composables must not access state or persistence`() {
        val couiComponentPrefix = "src/main/java/com/yenaly/han1meviewer/ui/coui/component/"
        val uiPrefix = "src/main/java/com/yenaly/han1meviewer/ui/"
        val hiltPattern = Regex("""\bhiltViewModel\b""")
        val dataAccessPatterns = listOf(
            "DatabaseRepo" to Regex("""\bDatabaseRepo\b"""),
            "AppDataStore" to Regex("""\bAppDataStore\b"""),
            "Preferences." to Regex("""\bPreferences\."""),
        )
        val hostContentAllowlist = setOf(
            "MainActivityContent",
            "VideoRouteContent",
            "RenderVideoCommentContent",
        )

        val violations = mutableListOf<String>()

        mainSourceFiles()
            .filter { (file, relativePath) ->
                relativePath.startsWith(couiComponentPrefix) && file.extension == "kt"
            }
            .forEach { (file, relativePath) ->
                val code = sanitizeSource(file.readText(), maskStringLiterals = false)
                val shortPath = relativePath.removePrefix(uiPrefix)
                if (hiltPattern.containsMatchIn(code)) {
                    violations += "$shortPath -> hiltViewModel"
                }
                dataAccessPatterns.forEach { (label, pattern) ->
                    if (pattern.containsMatchIn(code)) {
                        violations += "$shortPath -> $label"
                    }
                }
            }

        mainSourceFiles()
            .filter { (file, relativePath) ->
                relativePath.startsWith(uiPrefix) && file.extension == "kt"
            }
            .forEach { (file, relativePath) ->
                val shortPath = relativePath.removePrefix(uiPrefix)
                extractContentFunctions(file.readText()).forEach { fn ->
                    if (hiltPattern.containsMatchIn(fn.body)) {
                        violations += "$shortPath::${fn.name} -> hiltViewModel"
                    }
                    if (fn.name !in hostContentAllowlist) {
                        dataAccessPatterns.forEach { (label, pattern) ->
                            if (pattern.containsMatchIn(fn.body)) {
                                violations += "$shortPath::${fn.name} -> $label"
                            }
                        }
                    }
                }
            }

        assertTrue(
            "R6 violation: 无状态组件或 *Content 访问了 ViewModel/持久化层: $violations",
            violations.isEmpty(),
        )
    }
}
