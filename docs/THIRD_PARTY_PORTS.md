# 功能移植与协议来源

本工程保留根目录 AGPL-3.0 LICENSE 和原作者声明。Kotlin 功能移植参考 TG-Twilight/c001apk，冻结提交与逐项对应关系见 [TWILIGHT_PORT.md](TWILIGHT_PORT.md)。账号存储、本地关注、设备标识、会话和验证等移植文件沿用 AGPL-3.0。

2026-10-28 增量参考 TG-Twilight `0b6a58b`（1.5.0）的身份写入保护、过滤与分页、发布按钮开关、阅读侧栏和话题关注响应语义。以原生 DataStore、Compose 和 Miuix 导航重新实现，不引入 Flutter 界面、液态玻璃或上游内置用户名单。

可选远程过滤导入使用 [TG-Twilight 的 filters 分支](https://github.com/TG-Twilight/c001apk/blob/filters/rules.json)。`TwilightRuleSet` 和 `TwilightFilterEngine` 根据上游 `content_filter_rule.dart`、`content_filter_engine.dart` 的 schema v1 校验及字面量匹配语义移植，沿用 AGPL-3.0。版本 2 样例仅放在 JVM 测试资源中，不作为应用内置名单；实际名单由用户主动下载后在本机生效。

Token V3 算法、协议查找表、公开分享页 JSON 与网易验证码配置，参考 TG-Twilight 的对应实现，原始协议兼容来源为 [daimiaopeng/coolapk-desktop](https://github.com/daimiaopeng/coolapk-desktop/tree/3ef2ad4da6d171e118d2b29b0f18d7ffa6da9086) 的 `auth.rs`、`auth_blob.b64`、`client.rs`、`neteaseCaptcha.ts`。MIT 完整版权和许可随应用收录在 [coolapk-desktop-MIT.txt](../app/src/main/assets/licenses/coolapk-desktop-MIT.txt)。查找表用于协议兼容，其第三方权利不由该 MIT 许可担保；酷安名称、商标及服务内容归相应权利人。

签名测试向量沿用参考工程的合成设备与固定时间数据，不包含真实账号或设备标识。人机验证由用户在网易官方 Web SDK 中完成，不分发验证码 SDK 源码。

32 张 `niuniu_emotion_*.png` 沿用 TG-Twilight 所收录的酷安官方 16.6.4 表情素材，名称映射用于显示兼容。2026-10-28 按 [issue #19](https://github.com/KiritoXDone/c001apk/issues/19) 核对最新上游，32 张 Git blob 哈希均一致；回复及私信面板提供独立“牛牛”分类，分页由共享目录生成。版权归酷安及相应权利人，根 AGPL-3.0 不改变这些素材的权利。

## 数盟注册协议

纯 Kotlin 注册实现参考 [People-11/shuzilm_id](https://github.com/People-11/shuzilm_id/tree/03118bc4dd2fbf4807f971c839391742c181da9b) 公开说明的协议行为及精简字段集，有效执行路径与其 `sample/DuClient.kt` 保持一致，仅对接工程配置，外围负责后台调用与身份写入保护；省略未调用的分析辅助函数。未引入该仓库的原生样本。当前模块、采集范围和验证方式见 [数盟注册说明](DIGITAL_UNION.md)。

## Markdown

CommonMark 0.30.0 与 GFM 表格、删除线、任务列表扩展遵循 BSD 3-Clause；完整许可证打包于 `app/src/main/assets/licenses/CommonMark-BSD-3-Clause.txt`。解析行为参考 TG-Twilight 98526cc，使用原生 Compose 渲染，不使用 WebView 执行正文。

## Miuix

应用从 Maven Central 引入 [compose-miuix-ui/miuix v0.9.5-rc08](https://github.com/compose-miuix-ui/miuix/releases/tag/v0.9.5-rc08) 发布的 UI、偏好设置、符号图标、导航、模糊和玻璃组件。Gradle 版本统一固定在 `gradle/libs.versions.toml`。完整 Apache-2.0 许可随应用收录于 [Miuix-Apache-2.0.txt](../app/src/main/assets/licenses/Miuix-Apache-2.0.txt)。

登录密码框使用 Compose 原生 `BasicSecureTextField`；`LoginPasswordField.kt` 的边框、浮动标签布局与动画适配同一固定版本 `TextField.kt` 的装饰部分，沿用 Apache-2.0。普通输入框使用 Miuix 的 `TextFieldState` 重载，输入限制通过 `InputTransformation` 处理。

应用侧保留带标题内容和自定义 inset 的紧凑顶栏、搜索选区及访问 ID 焦点保护、可滚动的 OS4 标签轨道和底栏回退颜色。默认风格下启用的搜索清除动作使用 `SearchClearButton`，Solar 风格或禁用时使用 `IconButton`。单选设置使用原生 `GlassDropdownPreference`；Glass 菜单在根 Scaffold 上使用原生弹层、材质、图标变形与级联菜单，独立 Dialog 中的菜单保留窗口宿主。顶栏菜单按钮保持高亮至弹层退出结束。卡片、列表和对话框的菜单按钮只在点按时提供反馈，卡片和列表的玻璃弹层按按钮位置展开，按钮本身保持原位。菜单行通过 `MiuixIndication` 提供按压反馈。

顶部三点菜单的锚点接线对照同版本 example 的 `MainPage.kt`：按钮使用 `glassPopupAnchor`，图标使用 `glassPopupAnchorContent`，弹层复用同一个 `rememberGlassPopupAnchor`。动态详情、应用、话题、用户资料、聊天与网页页的触发按钮和菜单分别位于同一 `MiuixMenuBox` 内；OS4 展开和关闭期间保留玻璃按钮，定位与变形交给原生 `GlassTransformPopup`，不把外侧间距计入按钮锚点。搜索页沿用已有级联菜单锚点。

默认风格的应用动作与设置图标使用该版本的 `MiuixIcons.Symbol`。`MiuixIconVectors` 按当前风格提供缓存的 `ImageVector`。更多菜单使用 `More` 三点，收藏、私信和阅读分栏分别使用书签、信封和分栏图标。评论数、回复操作及评论筛选使用 `Messages` 气泡，私信使用 `Email`。AI 摘要使用 `AiSummary`，官方 AI 助手使用 `Ai`。

默认风格使用符号默认字重。“我的”页入口使用单色图标，常去使用 `MapAlbum`。点赞操作未选中时使用原生线性 `Like`，选中时使用原生填充 `LikeFill` 并以主题色突出。主导航「我的」使用 `ContactsCircleFill`，选中状态通过颜色与原生指示器表达。设置前置图标统一使用线性符号、28 dp 尺寸、8 dp 尾部留白与 `onBackground` 前景色，禁用时跟随 `disabledOnSecondaryVariant`。

传统图片占位 Drawable 使用 `res/drawable/miuix_refresh.xml`，路径与变换直接转换自 Miuix rc02 的 `Glass.Regular.Refresh`，保留上游版权与 Apache-2.0 声明。排序手柄与投票勾号分别使用原生 `Menu` 和 `Ok`，交互和选择语义仍由所在控件提供。

浏览历史入口与记录浏览历史开关使用原生线性 `Clock`。搜索历史、最近提及和云端历史记录占位使用填充的 `ClockFill`。

回复工具栏的 `outline_image_24.xml` 和正文图片占位的 `ic_photo.xml` 均转换自 Miuix rc02 的 `Glass.Regular.ImageFill`，保留原有资源名和上游版权声明。

## Solar 图标

在“设置 → 外观 → 图标风格”中选择“默认”或“Solar”。[Solar Icons](https://www.figma.com/community/file/1166831539721848736) 由 480 Design 创作，采用 [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) 许可。[来源与改动说明](../app/src/main/assets/licenses/SolarIcons-CC-BY-4.0.txt) 随应用分发。

图形取自 [Iconify 的 Solar 数据](https://github.com/iconify/icon-sets/blob/master/json/solar.json)，使用 24 × 24 视口，以默认图标为基准校准轮廓、居中和描边。仅底栏选中项使用 Bold Duotone，其余使用 Line Duotone，已点赞状态通过主题色突出。游客模式使用帽子与眼镜，账号管理使用带齿轮的人像。矢量随包提供，使用现有组件的尺寸和主题色。

## BoxProxy 界面适配

分段标签轨道的尺寸、选中项居中与玻璃材质组合、顶栏渐进模糊和紧凑顶栏按钮的外层阴影参考并改编自 [BoxProxy 的固定提交 `bf0b1d5`](https://github.com/boxproxy/com.boxproxy.box/tree/bf0b1d502b52d5f6065cb1e37db94a081f810b4c)，后续溢出滚动与点击交接、边界手势隔离及弹窗边缘渐隐分别参考并改编自固定提交 `e44e1f8`（`TabRowScroll.kt`、`MiuixSegmentedTabRow.kt`）与 `e7e0b7d`（`MiuixDialogScrollFade.kt`），弹层退出期交互与无障碍屏蔽参考 `6eca965`（`MiuixPopupHost.kt`）。这些适配遵循 GPL-3.0；上游完整许可证随应用收录于 [BoxProxy-GPL-3.0.txt](../app/src/main/assets/licenses/BoxProxy-GPL-3.0.txt)。Miuix 的版本与许可见上一节。

Glass 单选设置的原生入口、根页面采样与菜单锚点和退出挂载参考并改编自 BoxProxy 固定提交 `52b93e68896d42c7a880e8bdbd30bae80fd12388`，对应上游 `MiuixGlassDropdowns.kt`、`MiuixGlassHost.kt`、`MiuixMenuBox.kt` 与 `MiuixPopupHost.kt`。宿主管理部分沿用 GPL-3.0，原生组件、材质及转场由本项目固定版本的 Miuix 提供；应用另行保留独立窗口菜单、WebView 背景录制边界和原有长按操作。

可选液态玻璃底栏及其折射、光照、拖拽辅助实现改编自 [BoxProxy 固定提交 `c283e77d`](https://github.com/boxproxy/com.boxproxy.box/tree/c283e77d19fe11dabe6b242e2fe8be25aa61c473)，位于本工程 `ui/component/liquid/`。上游注明原始来源为 Miuix 示例 `IosLiquidGlassNavigationBar`（Apache-2.0）；保留其来源声明，BoxProxy 适配部分沿用 GPL-3.0，完整许可复用上述 BoxProxy 与 Miuix 许可文件。应用另行适配导航项、角标、动态宽度和窄屏字号布局。

## 本版本更新渠道

应用版本采用语义版本；可用 Gradle `-PappVersion=x.y.z` 设置版本，`-PupdateRepository=KiritoXDone/仓库名` 配置构建产物的发布源。应用内不提供自定义来源，也不读取旧来源配置。默认更新源为 `KiritoXDone/c001apk`，不请求 TG-Twilight 或 Compose 基线的 APK。自动检查默认开启，每进程冷启动仅检查一次；自动检查开关和手动检查入口统一位于“设置 → 关于 → 应用更新”。

仅使用 GitHub Latest 正式 Release、语义版本比较和设备 ABI 选择；更新说明通过同一安全 Markdown 渲染。浏览器负责下载，不自动安装、不向 GitHub 携带酷安认证信息。接口依据 [GitHub Releases REST API](https://docs.github.com/en/rest/releases/releases#get-the-latest-release)。
