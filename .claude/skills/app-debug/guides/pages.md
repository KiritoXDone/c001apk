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
| `content-filters` | 内容屏蔽 |
| `twilight-rules` | 暮色规则 |
| `device-import` | 数盟设备导入 |
| `login` | 登录 |

`page.current` 返回当前栈顶页面的 `destination`、`canGoBack`；常见页面为 `main`、`settings`、`about`、`search`、`feed`，其他页面返回目标类型名。
`page.back` 先调用导航控制器出栈；栈内已无页面时回退到 Activity 的返回分发。

## 就绪条件与返回值

- `page.open` 返回 `ok`、`action`、`destination`；导航在语义树变化前即返回，因此默认 `--wait settled`。
- `page.back` 返回 `ok`、`action`、`popped`；`popped: false` 表示已到根页面，由系统返回处理。
- `settled` 以语义节点坐标连续两次采样一致为准，上限 5 s；页面数据加载不影响该判定，需要数据就绪时继续用 `control.list` 核对目标文本或 `--wait frame` 观察骨架屏。

以「目标页面标题出现」作为验收依据，例如设置页核对 `设置` 标题与各分组的文案。观察转场时按 [动画](animations.md) 设置倍率，用 `--wait frame` 后立即 [截图](screenshots.md)。

验证本地关注时，游客在话题或设备详情的顶部简介区点「本地关注」。登录后先在本地关注页开启悄悄关注，再从详情页的更多菜单添加。打开 `local-follows` 检查分组、详情跳转和移除操作，回到关注页检查该来源的动态是否显示。

验证简介区时，打开话题和设备详情，检查标题栏与分类标签之间的 `topic_description_card`。简介和统计直接显示在页面背景上。向上滚动确认简介区逐步收起，分类标签移到标题栏下。返回列表顶部后下拉确认简介区重新展开，再切换分类检查列表与排序。

## 结构说明

主 Activity 持有单个 `navigator` 字段（手机布局）；宽屏分栏由 `detailNavigator` 承担详情，本通道只操作主导航。需要验证详情栏时，用控件点击进入 feed，不使用 `page.open`。
