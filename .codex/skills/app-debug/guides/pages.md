# 页面导航

页面导航直接调用应用的 `AppNavigator`（`Miuix NavController` 封装），走与界面按钮相同的入栈/出栈路径，保留转场、预测返回与状态恢复。

## 页面与命令

```text
python .codex/skills/app-debug/scripts/run.py page.open --destination settings --wait settled
python .codex/skills/app-debug/scripts/run.py page.current
python .codex/skills/app-debug/scripts/run.py page.back --wait settled
```

`--destination` 取值与对应页面：

| 取值 | 页面 |
| --- | --- |
| `main` | 首页（回到根） |
| `settings` | 设置 |
| `about` | 关于 |
| `license` | 开源许可证 |
| `accounts` | 账号管理 |
| `local-follows` | 本地关注 |
| `tab-editor` | 首页板块编辑 |
| `navigation-order` | 导航顺序 |
| `params` | 接口参数 |
| `mcp-server` | MCP 服务 |
| `content-filters` | 内容屏蔽 |
| `twilight-rules` | 暮色规则 |
| `device-import` | 数盟设备导入 |
| `login` | 登录 |

`page.current` 返回当前栈顶页面的 `destination`、`canGoBack`；常见页面为 `main`、`settings`、`about`、`search`、`feed`，其他页面返回目标类型名。
`page.back` 先调用导航控制器出栈；栈内已无页面时回退到 Activity 的返回分发。

在已编辑的动态或图文详情点「已编辑」，也可从更多菜单选择「编辑历史」。用 `page.current` 确认当前页为 `feed-history`，选择旧版后应为 `feed-version`。核对历史正文、图片和外链，再返回列表。点击当前版本应回到原帖，保留原有阅读位置。这两个页面通过帖子入口打开，`page.open` 不接受帖子编号。

## 就绪条件与返回值

- `page.open` 返回 `ok`、`action`、`destination`；导航在语义树变化前即返回，因此默认 `--wait settled`。
- `page.back` 返回 `ok`、`action`、`popped`；`popped: false` 表示已到根页面，由系统返回处理。
- `settled` 以语义节点坐标连续两次采样一致为准，上限 5 s；页面数据加载不影响该判定，需要数据就绪时继续用 `control.list` 核对目标文本或 `--wait frame` 观察骨架屏。

以「目标页面标题出现」作为验收依据，例如设置页核对 `设置` 标题与各分组的文案。观察转场时按 [动画](animations.md) 设置倍率，用 `--wait frame` 后立即 [截图](screenshots.md)。

验证本地关注时，在游客模式打开「关注」，确认标题固定为「关注」。登录后先在管理页开启悄悄关注，再从「关注」右上角的分类选单选中「悄悄关注」。用 `control.list` 检查「全部 / 用户 / 话题 / 设备」四个筛选项，确认首次进入默认选中「全部」。在外观设置中切换顶栏样式，检查筛选标签跟随该样式变化。

验证最近更新时，在登录态用 `follow_category_selector` 选中「全部关注」。有更新时点 `follow_recent_updates`，在底部名单 `follow_recent_updates_list` 检查昵称、头像、用户跳转和返回。名单末尾的「查看全部」打开服务端列表。切换到「用户关注」或「话题关注」，核对固定标题、选中标记和动态列表。

登录并开启悄悄关注后，在其他用户主页、话题详情或设备详情打开「更多操作」，点「悄悄关注」。再次打开菜单，检查项目显示为「已悄悄关注」，点击可取消。游客在用户主页点「本地关注」，在话题或设备详情则从顶部简介区点击该按钮。

添加本地关注的用户、话题和设备后，逐项切换筛选，按订阅来源核对动态。切换到尚未订阅的分类时应显示对应空态。加载中快速切换筛选，等待请求结束，确认列表与重试提示仍属于当前分类。返回「全部」检查时间排序和跨来源去重。若加载失败，点「重试」检查当前分类能继续加载。

从「设置 → 关注与内容 → 本地 / 悄悄关注」进入管理页，检查本机保存说明、分组、详情跳转和移除操作。返回「关注」页后核对当前筛选的列表随订阅变化更新。

验证简介区时，打开话题和设备详情，检查标题栏与分类标签之间的 `topic_description_card`。大标题与图标同排，简介和统计直接显示在页面背景上。向上滚动确认简介区逐步收起，标题渐显到顶栏，分类标签移到顶栏下。返回列表顶部后下拉，确认大标题回到简介区，再切换分类检查列表与排序。

## 结构说明

主 Activity 持有单个 `navigator` 字段（手机布局）；宽屏分栏由 `detailNavigator` 承担详情，本通道只操作主导航。需要验证详情栏时，用控件点击进入 feed，不使用 `page.open`。
