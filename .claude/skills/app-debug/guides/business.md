# 业务调用

业务指令通过 Hilt 入口直接调用应用的业务对象，绕过界面但保留真实状态流，用于验证业务结果与界面展示是否一致。

## 实际命令

```text
python .codex/skills/app-debug/scripts/run.py update.state
python .codex/skills/app-debug/scripts/run.py update.check
```

- `update.state` 返回当前的 `includeBeta` 偏好，以及 `checking`、`manual`、`hasUpdate`、`version`、`tag`、`page`、`message`。
- `update.check`：触发一次手动检查（`manual = true`），轮询直至 `checking` 变为 `false`，`--timeout-ms` 默认 25000、上限 60000；返回同上字段并附加 `completed`。

## 偏好设置

```text
python .codex/skills/app-debug/scripts/run.py prefs.get
python .codex/skills/app-debug/scripts/run.py prefs.set --key themeMode --value dark
python .codex/skills/app-debug/scripts/run.py prefs.set --key includeBeta --value true + update.check
```

`prefs.get` 返回当前界面偏好；`prefs.set` 写入一个键并返回写入后的完整状态。可写键：

| 键 | 取值 |
| --- | --- |
| `themeMode` | `system`、`dark`、`light` |
| `materialYou`、`pureBlack`、`floatingNavigationBar`、`blurBars`、`predictiveBack` | `true`、`false` |
| `fontScale`、`contentScale` | 数字，限制在界面允许的 `0.8`～`1.3` |
| `readingMode` | 整数 |
| `topBarStyle` | `classic`、`classic_contour`、`os4` |
| `bottomBarStyle` | `classic`、`floating`、`os4`、`liquid_glass` |
| `showHomeCarousel`、`showHomeChannels`、`showSquare`、`recordHistory`、`checkUpdate`、`pinCategoryTabsOnly` | `true`、`false` |
| `includeBeta` | `true` 同时检查正式版和 Beta 版，`false` 仅检查正式版。此设置适用于 c001apk 的自动和手动检查 |
| `useLargeFeedDetailImages` | `true` 使用大图布局，`false` 使用原布局 |
| `foldLongFeeds`、`autoLoadHomeFeed` | `true`、`false` |
| `topicSortType` | `""`、`REPLY`、`DATELINE`、`HOT` |
| `imageQuality` | `1`～`100` |
| `disableHdr` | `true`、`false` |
| `foldCoinReplies` | `true`、`false` |

`includeBeta` 通过 `AppUpdates.setIncludeBeta` 保存，其他偏好通过 `UserPreferencesRepository` 写入 DataStore。未知键或非法值返回错误。改过主题、字号等可见项后，用 `screenshot.take` 或 `control.list` 核对界面已按新值渲染，再按需要恢复原值。

`pinCategoryTabsOnly` 默认开启。首页、话题详情、数码详情、酷图详情、订阅号和通用专题页在有多个分类且正文可滚动时仅固定分类栏。话题与数码详情先将大标题收进顶栏，再上滑收起导航栏。重选已滚动的分类先回顶，在页首重选时仅刷新当前可刷新的分类。关闭开关、没有分类、只有一个分类或正文不足一屏时，标题栏常驻。

`liquid_glass` 对应“液态玻璃”底栏。Android 13 及以上开启 `blurBars` 时显示背景折射；关闭模糊或较旧系统保留胶囊、选中项和交互。核对主题、字号、未读角标和底栏排序后，恢复原偏好。

底栏布局验收依次切换 `floating`、`os4`、`liquid_glass`，核对胶囊居中并按项目数量收缩，不能默认铺满屏宽。OS4 和液态玻璃还应随标签测量宽度增长，在窄屏上受安全边距约束；液态玻璃的图标、两行标签、选中指示器和折射层应对齐。用 `fontScale` 的 `0.8`、`1.3` 及 `contentScale` 的 `1.3` 检查文字不挤压、角标不遮挡，并分别核对开启和关闭 `blurBars` 的显示、重复点击刷新与底栏排序，完成后恢复原偏好。

## Glass 单选与菜单

- 在外观页打开顶栏、底栏和深色模式，核对当前值与箭头位于设置项右侧，Popup 从值区域展开；选择、点外侧关闭、系统返回及连续重开后，选中标记和保存值应一致。
- 普通卡片菜单使用 Glass；顶栏动作菜单在 `topBarStyle=os4` 时使用 Glass，在经典样式下使用普通列表。分别核对 `blurBars=true/false` 的材质与不透明配色，以及 `pureBlack`、长标签和大字号。
- 打开搜索筛选的类型与排序子菜单，选择后核对实际筛选值；取消返回应先关闭子菜单。关闭动画结束后，三点按钮应恢复原图标且可以再次打开。
- 菜单退出期间不能重复触发旧条目动作；弹层关闭后应恢复页面侧滑返回。更新和数字联盟 Dialog 内的菜单仍需单独核对窗口层级、选项点击与关闭回调。
- WebView 页面使用不透明菜单配色，核对页面和返回行为，避免将网页硬件合成内容录制进 Glass 背景。

用 `control.click` 走真实点击路径，用 `prefs.get` 核对单选保存值；根 Glass 弹层可用 `screenshot.take` 查看，独立窗口使用 `screenshot.display`。验收后恢复原偏好。

## Miuix 图标

- 动态详情、应用、话题和用户页右上角使用三点 `Glass.More`；打开和关闭菜单后核对按钮恢复三点，不能显示展开箭头。
- 主导航的关注使用心形、我的使用人物；切换全部底栏样式和宽屏导航，检查角标在切页和回到首页后持续显示，直到通知数刷新或被业务明确清除。
- 核对首页、回复列表和投票卡片的点赞线框拇指与填充选中状态、我的页面的我的赞与地图合集、消息页的线框关注心形和信封私信；同一操作跨页面保持一致。读屏应读出点赞或取消点赞、查看回复及相应数量。
- 外观、内容、隐私、存储和设备使用各自语义图标；首页配置的标签、轮播、频道和话题，以及内容屏蔽的动态、评论和用户卡片应可区分。
- 设置前置图标为 28 dp、前景色 `onBackground`，尾部额外留白 8 dp；普通项、开关、单选和导航排序项保持相同对齐。切换亮暗主题，并用禁用的模糊开关或保存中的排序项核对 `disabledOnSecondaryVariant`，不能继续显示正常颜色或说明文字灰色。
- 宽屏下切换阅读侧栏，核对分栏始终使用填充图形、显示时主题色，以及显示和隐藏的可访问名称；AI 摘要与官方助手使用 Miuix 原生 AI 图标。
- 核对排序手柄的原生三横线与拖动、上下移动操作；投票多选的勾号和图片失败占位的重试图标也应使用 Miuix，保持原有选择状态与点击行为。

图标来自应用固定版本的 `MiuixIcons.Glass`；原生搜索清除按钮保持自己的图标。检查亮暗主题、大字号及经典和 OS4 顶栏，不以源码引用检查代替设备上的显示验收。

## 实现与边界

调试入口 `AppDebugEntryPoint` 是 Debug 变体独有的 Hilt `@EntryPoint`，通过 `EntryPointAccessors.fromApplication` 获取 `AppUpdates` 单例。Release 构建不包含该入口与对应 Provider。

业务指令只调用已有公开方法（`check`、`state`），不改写状态、不伪造返回值。检查结果来自真实的 GitHub Release 接口，网络失败时 `message` 为应用给出的实际文案，`hasUpdate` 为 `false`。

## 返回值与状态

- `hasUpdate: true` 表示发现符合当前检查设置且高于已安装版本的发布。Beta 版的 `version` 包含完整的 Beta 序号，`page` 指向对应发布页。
- `message` 非空表示手动检查得到的提示（已是最新、网络失败、格式不支持），与对话框文案一致。
- `completed: false` 表示超时仍未结束，此时 `checking` 为 `true`，需要继续查询或延长超时。

验收以「业务状态」和「界面表现」对照：先 `update.state` 记录状态，再 `page.open --destination settings` 或观察更新对话框，核对 `version` 与界面文案一致。跳过某个版本后重启应用，`coldStart` 不应再弹出该版本对话框。
