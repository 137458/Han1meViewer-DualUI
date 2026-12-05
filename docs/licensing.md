# 第三方借鉴与许可证合规台账

本文档记录 `Han1meViewer` 自建设计系统（`designsystem/`）在演进过程中对外部开源项目的借鉴边界、许可合规约束与具体落点台账。

## 1. 上游与参考仓许可证边界

| 仓库 | 许可证 | 允许的操作 | 强制落地要求 |
|---|---|---|---|
| `misaka10032w/Han1meViewer` | Apache-2.0 | 基线代码正常演进与再分发 | 保留原 `LICENSE` 与 `NOTICE` 归属声明 |
| `compose-miuix-ui/miuix` (v0.9.4) | Apache-2.0 | **允许改编源码** | 每个改编文件头部必须保留 `// Copyright 2025, compose-miuix-ui contributors` 与 `// SPDX-License-Identifier: Apache-2.0`；并在仓库根目录 `NOTICE` 增补文件清单 |
| `ItosEO/COUI-Kit` | MPL-2.0 | **禁止直接复制 `.kt` 文件**；仅允许按接口形状与设计思路自行重写 | 代码全部独立重写，禁止出现 `com.itos.coui` 包名或整文件复制（已接入自动化测试拦截） |
| `daisukikaffuchino/Han1meViewer` (`kaffu`) | GPL-3.0 | **禁止把任何 `.kt` 内容搬入本项目** | 测试或工程设施仅参考业务语义规格后基于本项目真实源码独立编写（已接入自动化测试拦截 `io.github.daisukikaffuchino`） |

## 2. 自动化合规门禁

`app/src/test/java/com/yenaly/han1meviewer/architecture/DesignSystemArchitectureTest.kt` 在每次单测执行时强制检查：

1. `designsystem/` 下所有 `.kt` 文件头部必须声明 `SPDX-License-Identifier:`。
2. `designsystem/` 下所有 `.kt` 文件禁止 `import com.yenaly.han1meviewer.logic.*`。
3. 全仓库源码与测试代码中禁止残留 `com.itos.coui` 或 `io.github.daisukikaffuchino` 包引用。

## 3. 已登记借鉴映射台账（P0 预设，P1–P4 持续更新）

| # | 能力 | 来源仓库与参考路径 | 手法 | 本项目落点 | 声明要求 |
|---|---|---|---|---|---|
| 1 | 色彩语义角色与原地更新 | `miuix`: `miuix-ui/.../theme/Colors.kt` | 改编源码 (Apache-2.0) | `designsystem/token/HanimeColors.kt`（P1） | 保留 miuix 版权头与 SPDX + 登记 `NOTICE` |
| 2 | HCT 动态取色与主题控制器 | `miuix`: `miuix-ui/.../theme/{ThemeController.kt,MonetMapping.kt}` | 改编源码 (Apache-2.0) | `designsystem/theme/HanimeThemeController.kt`（P1） | 保留 miuix 版权头与 SPDX + 登记 `NOTICE` |
| 3 | 超椭圆形状模型与降级策略 | `miuix`: `miuix-squircle/.../{SquirclePath.kt,SquircleBackground.kt}`；`COUI-Kit`: `shape/CouiShape.kt`（仅形状签名参照） | miuix 改编 + COUI 接口形状重写 | `designsystem/token/HanimeShapes.kt` + `util/HanimeSquircle.kt`（P1） | miuix 部分保留版权头；形状数据类独立重写 |
| 4 | 每组件样式对象模式（Style + Defaults） | `COUI-Kit`: `menu/CouiMenuStyle.kt` | 按接口形状独立重写（禁止复制代码） | `designsystem/style/Hanime*Style.kt`（P3） | 项目自研 Apache-2.0 SPDX 头 |
| 5 | 宿主 Material3 双向桥接层 | `COUI-Kit`: `coui-material3/CouiMaterial3Style.kt` | 按设计思路独立重写（禁止复制代码） | `designsystem/theme/Material3Bridge.kt`（P2） | 项目自研 Apache-2.0 SPDX 头 |
| 6 | 按压缩放动效与 48dp 最小可点尺寸 | `COUI-Kit`: `motion/CouiSpring.kt`, `theme/Coui.kt` | 按物理参数与布局思路独立重写（禁止复制代码） | `designsystem/util/HanimePressFeedback.kt` 等（P1/P3） | 项目自研 Apache-2.0 SPDX 头 |
