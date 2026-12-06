# 第三方依赖与许可证合规台账

本文档记录 Han1meViewer 的第三方依赖归属、许可证边界与自动化合规门禁。依赖坐标以 `gradle/libs.versions.toml` 与 `app/build.gradle.kts` 为准，本文档不重复抄录版本目录。

## 1. 许可证红线

| 许可证 | 允许的使用方式 | 强制落地要求 |
| :--- | :--- | :--- |
| Apache-2.0 | 二进制依赖、源码改编、再分发 | 保留 `LICENSE` 与 `NOTICE`；改编源码时保留上游版权头与 `SPDX-License-Identifier` 并登记改编文件 |
| MPL-2.0 | 仅二进制依赖调用 | 不得拷贝或修改上游源码；上游源码由该项目自身提供 |
| GPL-3.0 | 仅参考行为规格 | 禁止把任何源码片段搬入本仓库，禁止声明派生关系 |
| MIT 等宽松许可 | 二进制依赖 | 保留上游版权与许可声明 |

当前仓库未改编任何上游源码：`ui/` 下对 Miuix 与 COUI-Kit 的引用均为公开 API 调用，文件名、包名与版权头都属本项目。

## 2. 上游与参考仓边界

| 仓库 | 许可证 | 允许的操作 | 落地要求 |
| :--- | :--- | :--- | :--- |
| `misaka10032w/Han1meViewer` | Apache-2.0 | 基线代码演进与再分发 | 保留原 `LICENSE` 与 `NOTICE` 归属声明 |
| `compose-miuix-ui/miuix` | Apache-2.0 | 二进制依赖；允许改编源码 | 以 Maven 依赖引入；改编时须保留版权头并登记 `NOTICE`；当前未改编 |
| `ItosEO/COUI-Kit` | MPL-2.0 | 仅二进制依赖调用 | 仓库内不得出现其源码副本或 `com.itos` 包声明（R1 门禁） |
| `daisukikaffuchino/Han1meViewer`（kaffu） | GPL-3.0 | 仅行为规格参考 | 仓库内不得出现其包名或源码片段（R3 门禁） |

## 3. 运行时依赖归属

应用内「关于」页通过 AboutLibraries 展示完整依赖清单与许可证原文。下表只登记影响履约动作的关键条目。

### 双皮肤组件库

| 组件 | 坐标 | 版本 | 许可证 | 是否需 `NOTICE` |
| :--- | :--- | :--- | :--- | :--- |
| Miuix（HyperOS 皮肤） | `top.yukonga.miuix.kmp:miuix-ui-android`、`miuix-nav-android`、`miuix-icons-android`、`miuix-preference-android`、`miuix-blur-android`、`miuix-material-android` | `0.9.5-rc02` | Apache-2.0 | 需要，已登记 |
| COUI-Kit（ColorOS 皮肤） | `io.github.itoseo:coui` | `0.0.1-alpha20` | MPL-2.0 | 需要，已登记 |

### 基础与框架

| 依赖 | 坐标 | 许可证 | 说明 |
| :--- | :--- | :--- | :--- |
| Jetpack Compose | `androidx.compose:*`（BOM 统一版本） | Apache-2.0 | UI 基础，不含 Material 3 |
| Navigation 3 | `androidx.navigation3:*`、`androidx.lifecycle:lifecycle-viewmodel-navigation3`、`androidx.navigationevent:navigationevent-compose` | Apache-2.0 | 类型安全路由与预测性返回 |
| Room | `androidx.room:*` | Apache-2.0 | 本地数据库 |
| WorkManager | `androidx.work:*` | Apache-2.0 | 后台下载任务 |
| Media3 | `androidx.media3:media3-exoplayer`、`media3-exoplayer-hls` | Apache-2.0 | 在线播放内核 |
| Retrofit / OkHttp | `com.squareup.retrofit2:retrofit`、`com.squareup.okhttp3:okhttp`、`okhttp-dnsoverhttps` | Apache-2.0 | 网络层 |
| Coil | `io.coil-kt.coil3:coil-compose`、`coil-network-okhttp` | Apache-2.0 | 图片加载 |
| Hilt | `com.google.dagger:hilt-android`、`androidx.hilt:*` | Apache-2.0 | 依赖注入 |
| Firebase | `com.google.firebase:*`（BOM 统一版本） | Apache-2.0 | Analytics、Crashlytics、Performance、Remote Config、Realtime Database |
| AboutLibraries | `com.mikepenz:aboutlibraries-core`、`com.mikepenz:aboutlibraries-compose-core` | Apache-2.0 | 应用内开源许可展示 |
| Jsoup | `org.jsoup:jsoup` | MIT | HTML 解析 |
| kotlinx | `org.jetbrains.kotlinx:kotlinx-*` | Apache-2.0 | 协程、序列化、日期时间 |

### 非宽松许可的运行时二进制

| 依赖 | 形态 | 许可证 | 说明 |
| :--- | :--- | :--- | :--- |
| COUI-Kit | Maven 依赖 `io.github.itoseo:coui` | MPL-2.0 | 仅二进制调用，未修改、未拷贝源码 |
| mpv-android-lite | 本地 AAR `app/libs/mpv-android-lite-0.1.7.aar` | 以上游 mpv / FFmpeg 为准 | 本地精简构建，构建开关与来源流程见 `docs/mpv-trim/PLAN.md` |

## 4. 已退场与变更的依赖

| 依赖 | 变更 | 原因与落点 |
| :--- | :--- | :--- |
| `androidx.compose.material3` 全组 | 已移除 | 双皮肤改由 Miuix 与 COUI-Kit 承担；构建期统一 `exclude(group = "androidx.compose.material3")`，清除 Miuix 的 `material3-window-size-class` 遗留声明与 debug `ui-tooling` 的传递依赖 |
| `material3-adaptive` | 已移除 | 主壳、设置导航与内容库双栏改为自建布局，断点常量改用 `androidx.window:window-core` |
| AboutLibraries 展示变体 | `aboutlibraries-compose-m3` → `aboutlibraries-compose-core` | 避免许可展示页把 Material 3 拖回运行时 |

## 5. 自动化合规门禁

门禁随单元测试执行，文件为 `app/src/test/java/com/yenaly/han1meviewer/architecture/DesignSystemArchitectureTest.kt`，命令见第 6 节。

| 规则 | 约束对象 | 判定 |
| :--- | :--- | :--- |
| R1 | `src/main/java` 全树 | `com.itos.coui` 只允许出现在 `ui/coui/` 与 `ui/skin/` |
| R2 | `ui/coui/`、`ui/skin/` | 禁止引用 `androidx.compose.material3` |
| R3 | `src/main`、`src/test`、`src/androidTest` | 禁止出现 kaffu 包名 |
| R4 | `src/main/java` 全树 | 禁止引用 `androidx.compose.material3`，无允许清单 |
| R5 | `AppThemeSpec.kt`、`UiSkin.kt` | 禁止 import `androidx.compose.runtime`，保持无组合环境可测 |
| R7 | `ui/skin/` 下全部 `.kt` | 前 10 行须含 `SPDX-License-Identifier: Apache-2.0` |
| R8 | `ui/component/` | Material 3 符号零命中 |
| 既有守卫 | `designsystem/` 目录 | 目录存在时校验 SPDX 头与禁止 import `logic` 层；目录不存在时跳过 |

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
