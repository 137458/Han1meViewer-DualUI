# 第三方依赖与许可证合规台账

本文档记录 Han1meViewer 的第三方依赖归属、许可证边界与自动化合规门禁。依赖坐标与版本以 `gradle/libs.versions.toml` 与 `app/build.gradle.kts` 为准。

## 1. 许可证红线

| 许可证 | 允许的使用方式 | 强制落地要求 |
| :--- | :--- | :--- |
| Apache-2.0 | 二进制依赖、源码改编、再分发 | 保留 `LICENSE` 与 `NOTICE`；改编源码时保留上游版权头与 `SPDX-License-Identifier` 并登记改编文件 |
| MPL-2.0 | 仅二进制依赖调用 | 不得拷贝或修改上游源码；上游源码由该项目自身提供 |
| GPL-3.0（参考仓） | 仅参考行为规格 | 禁止把任何源码片段搬入本仓库，禁止声明派生关系 |
| GPL-3.0（随 AAR 分发） | 本地预编译原生库二进制分发 | `mpv-android-lite` 内置 FFmpeg 启用了 `--enable-gpl --enable-version3`（受 GPL-3.0 约束），须在 `NOTICE` 与本文档披露开关、构建脚本及对应源码获取路径 |
| GPL-2.0 with Classpath Exception | 工具链脱糖运行库分发 | `desugar_jdk_libs` 允许随应用静态/动态打包而不传染应用本身；若修改脱糖库自身源码则须遵循 GPL-2.0 |
| MIT / EPL-1.0 等 | 二进制或测试依赖 | 保留上游版权与许可声明 |

当前仓库未改编任何上游 Kotlin/Java 源码：`ui/` 下对 Miuix 与 COUI-Kit 的引用均为公开 API 调用，文件名、包名与版权头都属本项目。

## 2. 上游与参考仓边界

| 仓库 | 许可证 | 允许的操作 | 落地要求 |
| :--- | :--- | :--- | :--- |
| `misaka10032w/Han1meViewer` | Apache-2.0 | 基线代码演进与再分发 | 保留原 `LICENSE` 与 `NOTICE` 归属声明 |
| `compose-miuix-ui/miuix` | Apache-2.0 | 二进制依赖；允许改编源码 | 以 Maven 依赖引入；改编时须保留版权头并登记 `NOTICE`；当前未改编 |
| `ItosEO/COUI-Kit` | MPL-2.0 | 仅二进制依赖调用 | 仓库内不得出现其源码副本或 `com.itos` 包声明（R1 门禁） |
| `daisukikaffuchino/Han1meViewer`（kaffu） | GPL-3.0 | 仅行为规格参考 | 仓库内不得出现其包名或源码片段（R3 门禁） |
| `abdallahmehiz/mpv-android`（`v0.1.7`）+ `mpv`（`v0.42.0`）+ `FFmpeg`（`n7.1.1`） | MIT / GPL-2.0+ / GPL-3.0 | 本地裁剪编译后以 AAR 形式分发 | 裁剪开关与构建说明留在 `docs/mpv-trim/`，对应上游源码由上述公开仓提供 |

## 3. 关键依赖归属

应用内「关于」页通过 AboutLibraries 展示运行时完整依赖清单与许可证原文。下表登记影响履约动作、合规披露及质量门禁的关键运行时与测试依赖条目。

### 双皮肤组件库

| 组件 | 坐标 | 版本 | 许可证 | 是否需 `NOTICE` |
| :--- | :--- | :--- | :--- | :--- |
| Miuix（HyperOS 皮肤） | `top.yukonga.miuix.kmp:miuix-ui-android`、`miuix-nav-android`、`miuix-icons-android`、`miuix-preference-android`、`miuix-blur-android`、`miuix-material-android` | `0.9.5-rc02` | Apache-2.0 | 需要，已登记 |
| COUI-Kit（ColorOS 皮肤） | `com.github.itoseo.coui-kit:coui`、`coui-icons`（JitPack） | `0.0.1-alpha25` | MPL-2.0 | 需要，已登记 |

### 基础与运行时框架

| 依赖 | 坐标 | 版本（见 `libs.versions.toml`） | 许可证 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| Jetpack Compose | `androidx.compose:*`（BOM 统一版本） | `2026.08.00` | Apache-2.0 | UI 基础，不含 Material 3 |
| Navigation 3 | `androidx.navigation3:navigation3-runtime`、`navigation3-ui`、`androidx.lifecycle:lifecycle-viewmodel-navigation3`、`androidx.navigationevent:navigationevent-compose` | `1.2.1` / `2.11.0` / `1.2.0` | Apache-2.0 | 类型安全路由与预测性返回 |
| AndroidX Biometric | `androidx.biometric:biometric` | `1.1.0` | Apache-2.0 | 应用锁生物识别鉴权 |
| AndroidX SplashScreen | `androidx.core:core-splashscreen` | `1.2.0` | Apache-2.0 | 启动屏兼容支持 |
| AndroidX DataStore | `androidx.datastore:datastore`、`datastore-core-okio` | `1.1.7` | Apache-2.0 | 偏好设置与登录态序列化持久化 |
| AndroidX Window Core | `androidx.window:window-core` | `1.5.1` | Apache-2.0 | 窗口断点尺寸（替代 `material3-adaptive`） |
| Room | `androidx.room:room-runtime`、`room-ktx`、`room-compiler` | `2.8.4` | Apache-2.0 | 本地数据库与 KSP 编译 |
| WorkManager | `androidx.work:work-runtime`、`work-runtime-ktx` | `2.11.2` | Apache-2.0 | 后台下载与更新任务 |
| Media3 | `androidx.media3:media3-exoplayer`、`media3-exoplayer-hls` | `1.11.0` | Apache-2.0 | 在线播放内核 |
| Retrofit / OkHttp | `com.squareup.retrofit2:retrofit`、`com.squareup.okhttp3:okhttp`、`okhttp-dnsoverhttps` | `3.0.0` / `5.4.0` | Apache-2.0 | 网络层与 DoH 解析 |
| Coil | `io.coil-kt.coil3:coil-compose`、`coil-network-okhttp` | `3.5.0` | Apache-2.0 | 图片加载与内存配额控制 |
| Hilt | `com.google.dagger:hilt-android`、`androidx.hilt:*` | `2.60.1` / `1.4.0` | Apache-2.0 | 依赖注入 |
| Firebase | `com.google.firebase:*`（BOM 统一版本） | `34.17.0` | Apache-2.0 | Analytics、Crashlytics、Performance、Remote Config、Realtime Database |
| CrashX | `io.github.tutorialsandroid:crashx` | `7.0.1` | Apache-2.0 | 异常崩溃展示页（衍生自 CustomActivityOnCrash） |
| compose-avatar-cropper | `cn.mucute:compose-avatar-cropper` | `1.0.0` | Apache-2.0 | Compose 头像裁剪组件 |
| AboutLibraries | `com.mikepenz:aboutlibraries-core`、`aboutlibraries-compose-core` | `15.0.4` | Apache-2.0 | 应用内开源许可展示 |
| Jsoup | `org.jsoup:jsoup` | `1.23.1` | MIT | HTML 解析 |
| kotlinx | `org.jetbrains.kotlinx:kotlinx-*` | `1.11.0` / `0.8.0` | Apache-2.0 | 协程、序列化、日期时间 |

### 非宽松许可与特殊条款运行时依赖

| 依赖 | 形态与坐标 | 许可证 | 合规披露与源码说明 |
| :--- | :--- | :--- | :--- |
| COUI-Kit | Maven 依赖 `com.github.itoseo.coui-kit:coui` 与 `coui-icons`（`0.0.1-alpha25`，JitPack） | MPL-2.0 | 仅二进制调用，未修改、未拷贝源码；上游源码由 `ItosEO/COUI-Kit` 提供 |
| mpv-android-lite | 本地 AAR `app/libs/mpv-android-lite-0.1.7.aar` | FFmpeg 启用 `--enable-gpl --enable-version3`，受 **GPL-3.0** 约束；`mpv` 为 GPL-2.0+ / LGPL-2.1+；`mpv-android` 为 MIT；`mbedtls` 为 Apache-2.0 / GPL-2.0+ | `docs/mpv-trim/ffmpeg-trimmed.sh` 第 64 行显式开启 `--enable-{gpl,version3}`。完整裁剪脚本、组件开关与构建方法留档于 `docs/mpv-trim/ffmpeg-trimmed.sh` 与 `docs/mpv-trim/PLAN.md`；未修改的上游源码对应 `abdallahmehiz/mpv-android`（`v0.1.7`）、`mpv-player/mpv`（`v0.42.0`）与 FFmpeg（`n7.1.1`） |
| Core Library Desugaring | `com.android.tools:desugar_jdk_libs:2.1.5` | GPL-2.0-only WITH Classpath-exception-2.0 | 用于 Java 8+ 标准库 API 脱糖兼容；依据 Classpath Exception 条款不传染应用主体代码 |

### 测试与架构门禁依赖（不打包进 Release APK）

| 依赖 | 坐标 | 版本 | 许可证 | 用途 |
| :--- | :--- | :--- | :--- | :--- |
| Konsist | `com.lemonappdev:konsist` | `1.0.0-beta.1` | Apache-2.0 | Kotlin 架构规则与静态检查辅助 |
| Roborazzi | `io.github.takahirom.roborazzi:roborazzi`、`roborazzi-compose`、`roborazzi-junit-rule` | `1.79.0` | Apache-2.0 | JVM 视觉截图录屏与回归校验 |
| Robolectric | `org.robolectric:robolectric` | `4.18` | MIT | 本地 JVM Android 运行环境模拟 |
| JUnit / Compose Test | `junit:junit`、`androidx.test.ext:junit`、`androidx.compose.ui:ui-test-junit4`、`ui-test-manifest`、`kotlinx-coroutines-test` | `4.13.2` / `1.3.0` / BOM `2026.08.00` / `1.11.0` | EPL-1.0 / Apache-2.0 | 单元测试、协程测试与 UI 语义断言（`ui-test-junit4` 由 `compose-bom` 统一版本） |

## 4. 已退场与变更的依赖

| 依赖 | 变更 | 原因与落点 |
| :--- | :--- | :--- |
| `androidx.compose.material3` 与 `org.jetbrains.compose.material3` | 已移除 | 双皮肤改由 Miuix 与 COUI-Kit 承担；构建期通过 `configurations.configureEach` 同时排除 `androidx.compose.material3` 与 `org.jetbrains.compose.material3`，清除 Miuix 的 `material3-window-size-class` 遗留声明与 debug `ui-tooling` 的传递依赖 |
| `material3-adaptive` | 已移除 | 主壳、设置导航与内容库双栏改为自建布局，断点常量改用 `androidx.window:window-core` |
| AboutLibraries 展示变体 | `aboutlibraries-compose-m3` → `aboutlibraries-compose-core` | 避免许可展示页把 Material 3 拖回运行时 |
| 重复 `material` 与硬编码 `ui-test-junit4` | 已清理 | `app/build.gradle.kts` 移除重复声明的 `implementation(libs.material)`（保留在 `bundles.android.base` 中）；`libs.versions.toml` 移除 `ui-test-junit4` 硬编码版本，改由 `platform(libs.compose.compose.bom)` 对齐 |

## 5. 自动化合规门禁

门禁随单元测试执行，文件为 `app/src/test/java/com/yenaly/han1meviewer/architecture/DesignSystemArchitectureTest.kt`，命令见第 6 节。

| 规则 | 约束对象 | 判定 |
| :--- | :--- | :--- |
| R1 | `src/main/java` 全树 | `com.itos.coui` 只允许出现在 `ui/coui/` 与 `ui/skin/` |
| R2 | `ui/coui/`、`ui/skin/` | 禁止引用 `androidx.compose.material3` 与 `org.jetbrains.compose.material3` |
| R3 | `src/main`、`src/test`、`src/androidTest` | 禁止出现 kaffu 包名（剥离注释后全量扫描） |
| R4 | `src/main`、`src/test`、`src/androidTest` | 禁止引用 `androidx.compose.material3` 与 `org.jetbrains.compose.material3`（含 `import` 与全限定调用） |
| R5 | `AppThemeSpec.kt`、`UiSkin.kt` | 禁止引用 `androidx.compose.runtime`（含 `import` 与全限定调用），保持无组合环境可测 |
| R6 | `ui/coui/component/` 与全仓无状态 `*Content` / `Coui*Content` | 禁止访问 `hiltViewModel`、`DatabaseRepo`、`AppDataStore`、`Preferences.`（`MainActivityContent`、`VideoRouteContent`、`RenderVideoCommentContent` 三个显式宿主适配器除外） |
| R7 | `ui/skin/` 下全部 `.kt` | 前 10 行须含 `SPDX-License-Identifier: Apache-2.0` |
| R8 | `ui/component/` | Material 3 引用归零（含 `import` 与全限定调用，无允许清单） |

## 6. 自证命令

以下命令用于复核 MPL 与 GPL 红线，均在仓库根目录执行，期望输出为 `0`。

```powershell
# COUI-Kit：仓库内不应存在其源码副本或包声明
(git ls-files | Select-String -SimpleMatch 'com/itos/coui' | Measure-Object).Count
(Get-ChildItem app/src -Recurse -File -Include *.kt,*.java | Select-String -Pattern '^\s*package\s+com\.itos' | Measure-Object).Count

# kaffu（GPL-3.0）：仓库内不应出现其包名
(git ls-files | Select-String -SimpleMatch 'io.github.daisukikaffuchino' | Measure-Object).Count
(Get-ChildItem app/src/main -Recurse -File -Include *.kt,*.java | Select-String -SimpleMatch 'daisukikaffuchino' | Measure-Object).Count
```

门禁与架构守卫随单元测试执行：

```powershell
.\gradlew.bat :app:testDebugUnitTest
```
