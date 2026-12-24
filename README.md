<p align="center">
<picture>
<source media="(prefers-color-scheme: dark)" srcset="docs/screenshots/banner-dark.png">
<img src="docs/screenshots/banner.png" alt="c001apk">
</picture>
</p>

<p align="center">
<b>简洁、顺手、原生体验的第三方酷安客户端</b><br>
<sub>基于 Kotlin、Jetpack Compose 与 Miuix · 支持 Android 7.0+、宽屏分栏与五种界面语言</sub>
</p>

<p align="center">
<a href="https://github.com/KiritoXDone/c001apk/releases/latest"><img alt="Release" src="https://img.shields.io/github/v/release/KiritoXDone/c001apk?style=flat-square&color=607D8B&label=Release&logo=github&logoColor=white"></a>
<a href="https://github.com/KiritoXDone/c001apk/actions/workflows/beta-release.yml"><img alt="Build" src="https://img.shields.io/github/actions/workflow/status/KiritoXDone/c001apk/beta-release.yml?branch=main&style=flat-square&color=607D8B&label=Build&logo=githubactions&logoColor=white"></a>
<a href="#安装"><img alt="Android 7.0+" src="https://img.shields.io/badge/Android-7.0%2B-607D8B?style=flat-square&logo=android&logoColor=white"></a>
<a href="LICENSE"><img alt="License AGPL-3.0" src="https://img.shields.io/badge/License-AGPL--3.0-607D8B?style=flat-square"></a>
<a href="https://github.com/YuKongA/awesome-miuix"><img alt="Awesome Miuix" src="https://img.shields.io/badge/Awesome-Miuix-607D8B?style=flat-square&logo=awesomelists&logoColor=white"></a>
</p>

<p align="center">
<a href="https://github.com/KiritoXDone/c001apk/releases/latest">下载</a> ｜ <a href=".github/CHANGELOG.md">更新记录</a> ｜ <a href="https://github.com/KiritoXDone/c001apk/issues">问题反馈</a> ｜ <a href="docs/BUILDING.md">构建指南</a>
</p>

## 浏览与发现

整合动态、热门、话题、应用、数码与酷图频道，支持品牌与子分类筛选排序以及全局搜索；窄屏卡片展开衔接过渡，平板与折叠屏自动启用宽屏分栏阅读。

<p align="center">
<picture>
<source media="(prefers-color-scheme: dark)" srcset="docs/screenshots/browse-dark.png">
<img src="docs/screenshots/browse.png" alt="主页动态、热门榜单与数码产品库">
</picture>
</p>

## 阅读、AI 总结与看图

以原生 Compose 渲染 Markdown 正文、代码块、表格与投票，支持导出 Markdown 与离线 HTML；动态与图文详情自动呈现 AI 总结卡片（登录时优先调用酷安官方 AI 助手，未登录或关闭时回退至 `coolapk1s` 摘要）。

评论区支持酷安与牛牛表情及通知直达楼中楼定位；独立窗口全屏看图支持缩放转场、双指缩放、原图保存以及实况照片播放与导出。

<p align="center">
<picture>
<source media="(prefers-color-scheme: dark)" srcset="docs/screenshots/reading-dark.png">
<img src="docs/screenshots/reading.png" alt="图文详情与 AI 总结、评论区与酷图浏览">
</picture>
</p>

## 外观与自定义

深度适配 Miuix 与 OS4 设计语言，可自由组合明暗主题、纯黑背景、主题色、字体缩放以及顶栏与底栏样式（经典、悬浮、OS4 与可选液态玻璃底栏），在 Android 13 及以上支持栏背景模糊。

首页板块排序、轮播与快捷入口、默认搜索排序与 AI 总结均可按需配置，界面支持简体中文、繁體中文、English、日本語与 한국어 五种语言实时切换。

<p align="center">
<picture>
<source media="(prefers-color-scheme: dark)" srcset="docs/screenshots/customize-dark.png">
<img src="docs/screenshots/customize.png" alt="设置首页、外观定制与关注内容配置">
</picture>
</p>

## 账号、关注与内容过滤

支持多账号切换与游客模式，内置本地关注（支持用户、话题与设备分类筛选）、本地与云端收藏切换、浏览历史及常去入口；通知集中整合信息、点赞、关注与 @ 提及，私信与发帖回复自动保留草稿。

内容过滤支持关键词、用户与话题规则，提供例外项与临时查看，并可手动导入秋风远程规则；过滤功能默认关闭。

## 安装

前往 [Releases](https://github.com/KiritoXDone/c001apk/releases/latest) 下载。项目源码完全开源，所有安装包均由 GitHub Actions 从源码公开构建并签名，随包附带 SHA-256 校验值、APK 校验报告与文件清单；应用内可通过 **设置 → 关于 → 应用更新** 检查最新正式版。

| 发布渠道 | 触发方式 | 系统与架构 | 安装包与说明 |
| --- | --- | --- | --- |
| **正式版（Release）** | 推送 `vMAJOR.MINOR.PATCH` 标签 | Android 7.0+，`arm64-v8a` | 应用内更新默认跟踪，附带 `.sha256`、`.apk.json` 与 `.manifest.json` |
| **预览版（Beta）** | `main` 分支推送[符合条件的提交](docs/BUILDING.md#发布-beta) | Android 7.0+，`arm64-v8a` | 标签为 `vX.Y.Z-beta.N`，与正式版共用构建、校验与签名流程 |

- 包名 `com.example.c001apk.compose`，同包名、同签名的版本可直接覆盖升级并保留数据；其他客户端的数据不会自动迁移。
- 栏背景模糊效果需要 **Android 13 及以上**，并在外观设置中开启。

## 从源码构建

需要 **Python 3.12 及以上**和 Android SDK（通过 `ANDROID_HOME` 或根目录 `local.properties` 的 `sdk.dir` 指定）。请克隆完整 Git 历史；脚本优先使用 `build/jdk/` 中的便携 JDK 21，也支持 `JAVA_HOME` 指定的 JDK 21，缺失时自动下载并校验。

```sh
git clone https://github.com/KiritoXDone/c001apk.git
cd c001apk
python scripts/prebuild.py
python scripts/build.py build-apk --build-type debug
```

调试安装包输出至 `build/apk/debug/`。更多说明见项目文档：[构建与发布](docs/BUILDING.md) · [Miuix 界面与导航](docs/MIUIX_NAVIGATION.md) · [功能移植记录](docs/TWILIGHT_PORT.md) · [账号收藏](docs/ACCOUNT_COLLECTIONS.md) · [第三方代码与素材](docs/THIRD_PARTY_PORTS.md) · [图标来源](docs/THIRD_PARTY_ICONS.md)。

## 贡献

- 欢迎提交 [Issue](https://github.com/KiritoXDone/c001apk/issues) 与 PR；报告问题前请先搜索已有记录，并附上应用版本、设备型号、Android 版本与复现步骤。
- **提交截图或日志前，请务必移除账号凭据、Cookie、设备标识等隐私信息**。
- **新增较大功能或调整架构前请先提交 Issue**，说明使用场景与拟定方案，确认方向后再实现；每个 PR 尽量聚焦单一问题。
- **使用 AI 辅助编写代码时，须充分理解改动并在真机或模拟器上完成验证**；移植上游代码时请注明来源与提交，保留原有版权与许可声明。
- 项目约定见 [AGENTS.md](AGENTS.md)，源码构建、测试与校验流程详见 [docs/BUILDING.md](docs/BUILDING.md)。

## 许可与致谢

- 本项目采用 [GNU AGPL v3](LICENSE) 许可证开源，在 [c001apk-compose](https://github.com/frisk1127/c001apk-compose) 的基础上继续开发，并移植了 [c001apk 秋风版](https://github.com/TG-Twilight/c001apk) 的部分功能。第三方代码、SDK、图标与素材遵循各自许可，详见[来源说明](docs/THIRD_PARTY_PORTS.md)与[随包许可证](app/src/main/assets/licenses)。本项目与酷安官方无隶属关系，酷安名称、商标及服务内容归相应权利人所有。
- 界面组件、导航、图标与视觉适配得益于 [compose-miuix-ui/miuix](https://github.com/compose-miuix-ui/miuix)、[boxproxy/com.boxproxy.box](https://github.com/boxproxy/com.boxproxy.box) 与 [YuKongA/Mishka](https://github.com/YuKongA/Mishka)。
- 协议兼容、数盟 ID 注册与客户端交互参考了 [People-11/shuzilm_id](https://github.com/People-11/shuzilm_id)、[daimiaopeng/coolapk-desktop](https://github.com/daimiaopeng/coolapk-desktop) 与 [XiaoMengXinX/MyGoolApk](https://github.com/XiaoMengXinX/MyGoolApk)。
- 感谢 [LINUX DO](https://linux.do/) 社区的交流与分享。

## Star History

<a href="https://www.star-history.com/#KiritoXDone/c001apk&Date">
<picture>
<source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/svg?repos=KiritoXDone/c001apk&type=Date&theme=dark&legend=bottom-right">
<img alt="Star History Chart" src="https://api.star-history.com/svg?repos=KiritoXDone/c001apk&type=Date&legend=bottom-right">
</picture>
</a>
