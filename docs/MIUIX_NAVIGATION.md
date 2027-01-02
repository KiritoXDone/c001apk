# Miuix navigation

应用使用上游发布的 `miuix-nav` 处理页面导航、条目状态及 ViewModel 所有权、页面转场和预测返回。`AppNavHost` 使用库提供的 `NavDisplay` 与设备圆角半径；常规页面采用 `NavTransitions.MiuixDefault`，底栏搜索通过公开的 `NavTransition` 适配视觉变换。两者共用原生导航进度和默认收敛物理，不另建页面手势识别、动画时钟或转场曲线。

## Routes and state

- `AppDestination` contains typed, serializable page arguments. URLs, query text, nullable values, and update items are passed directly rather than encoded into route strings.
- Destination screens must not URL-decode these arguments again. Post text and search terms retain literal `%`, `+`, and `%20`; WebView and carousel URLs retain their encoded components. External-link query decoding happens once in `CoolapkLink`. Cookie usernames use the separate cookie codec, with malformed values preserved for display; Markdown fragments reject invalid escapes without crashing.
- Post and article long presses open `CopyTextScreen`; their Markdown and raw-text renderers do not also register inline text selection. Selection belongs to the copy page and requires a new gesture there. Standalone content such as release notes opts into inline selection explicitly.
- `AppNavEntry` adds a unique visit ID used as the native content key. Returning to an entry restores its state; revisiting the same destination later creates a distinct entry. Repeated taps on the current destination do not add duplicate entries.
- `AppNavigator` wraps Miuix's controller and persisted back stack. Popping keeps the root. Account changes replace the root identity and clear the detail stack so old account screens cannot be restored.
- `AppNavigationActions` retains the existing Coolapk link parsing and external-browser behavior.

Android 13 及以上在窄屏点击整张动态卡片时，通过 `navTransitionSource` 绑定本次访问，使用原生 `NavTransitions.expansion` 将卡片展开为详情；返回和预测返回共用原生几何、圆角及收敛进度。Android 12 及以下使用原生横滑转场，避开展开时的路径裁剪，保留正文预览。普通条目与展开条目分别注册，保留底栏搜索已有转场。访问 ID 在返回完整结束后轮换，旧的 `destination` / `id` 保存格式保持可读，新增的展开标记可随导航栈恢复；重建后缺少来源时由原生转场回退。

动态展开保留完整卡片的原生来源范围，不按顶、底栏裁切。原生库没有公开来源提升时的栏位交接接口，因此仅在栏位绘制层做适配：Scaffold 将实际顶、底栏记录为 Compose 图形层，展开期间由导航宿主在卡片上方绘制，并按来源条目的原生深度逐渐淡出；返回与取消手势沿同一进度反向恢复。交接期间原位置不重复绘制，避免半透明材质叠加；实际卡片导航成功才启用，普通路由接管后停用。嵌套页面共用所属访问的栏位集合，条目销毁时解除注册并释放图形层。正文布局、背景采样与卡片几何不变，不增加截图、延时、独立动画时钟或转场曲线。

卡片点击仍执行原有导航回调，预先准备的访问条目只在同一来源、同一目标的同步导航中使用。列表正文预览按访问 ID 与账号版本保存在导航宿主的临时内存中，不写入路由或持久化；接口成功后释放缓存，出栈和账号重置也会清理。预览只参与首次加载，正文补全时不额外归零滚动，之后刷新沿用原有占位。预览只补充作者、正文和媒体展示，不把详情状态改为成功，也不提前启用点赞、投票及评论操作。评论数入口、外链和宽屏侧栏保留原有导航及定位行为。

帖子详情以当前详情区域的可用宽度和字号判断能否容纳两列。宽度足够时左列显示正文、右列显示评论，两列独立滚动。窄屏或阅读侧栏占用空间后宽度不足时，正文和评论共用一个列表。评论入口、通知定位和排序操作均以当前布局中的评论标题为起点。

登录后，普通动态和图文详情默认在顶栏显示回复按钮，可在“设置 → 外观 → 动态回复按钮”中改为“右下角悬浮”。两处共用回复当前动态的操作，同时只显示一处。悬浮按钮跟随底栏样式，滚动时保持可见。列表末尾为按钮留出空间，双列时只调整评论列。问答和投票沿用各自的操作入口。

## Main sections and tabs

主页、关注和我的属于同级主页面，不进入返回栈。点击底栏或侧栏仍使用 Miuix 的 `springAnimateToPage`。`MainSectionPager` 直接按底栏与侧栏的自定义排序（`mainNavigationOrder`）排列三个主页面，允许在相邻主页面之间左右滑动切换。底栏排序调整后按页面 ID 重建分页器位置，保持当前选中页面不跳动。

首页分类和内容中的横向列表优先处理滚动，分类切换完成后才更新主页面的边界横滑条件：主页停在第一个已启用的分类时，允许向起始方向滑到前一个主页面；停在最后一个已启用的分类时，允许向末尾方向滑到后一个主页面；分类列表只有一项时两侧均可直接切换。单次滑动跨到首页边界时不会继续溢出到相邻主页面。完成切换后按页面 ID 更新选中项和阅读分栏。取消切换不改变选择，滑动也不会触发重选刷新。各主页面继续按身份保存状态。

主页面之间沿用 Compose 原生 Pager 的嵌套滚动和吸附，吸附动画使用 Miuix 的 `PagerNavigationSpringSpec`。主页面慢拖超过页宽的 20% 即可切换，快滑由 Pager 按松手速度判定。分类滑到边界后仍会消耗横向速度，因此仅当主页面已随手指移动时，在 `onPreFling` 中把横向速度交给主页面的同一个 `flingBehavior`。分类内部的翻页阈值和列表的纵向滚动保持不变。

Top tabs use the same Miuix pager helper and read selection directly from the pager's target page. Taps and swipes update selection without waiting for the pager to settle. The OS4 track scrolls when the labels overflow and otherwise supports dragging the selection indicator. Loading states, list expansion, dialogs, and image viewers retain their component-specific behavior; they are not forced into the page back stack.

首页、话题详情、数码详情、酷图详情、订阅号和通用专题页共用“滚动时仅固定分类栏”开关，默认开启。仅当页面有多个分类且当前正文可滚动时，`CategoryTabScaffold` 才允许标题栏随正文移出，分类栏停在状态栏和屏幕开孔下方。关闭开关、没有分类或只有一个分类时，标题栏常驻。通用专题页的单个分类仍可点击回顶和刷新。

话题和数码详情先由原生折叠工具栏收起简介，大标题在导航栏内渐显为小标题，继续上滑才移出导航栏。标题栏常驻时仍可折叠简介，排序行留在列表中。酷图详情、订阅号和带分类的通用专题页共用 `CategoryFeedPager`，刷新请求只发给当前分类。

列表回到开头后，下拉依次展开标题栏和简介，剩余距离交给下拉刷新。吸顶时重选当前分类先回顶并展开页头，已在顶部时按页面原有能力刷新。切换分类保留各列表的位置。标题、简介区域与分类栏共用整块顶栏材质，只采样正文。普通顶栏沿用背景模糊，OS4 沿用渐进模糊，关闭模糊或设备不支持时使用主题实色。

首页话题、数码的左侧分类栏使用连续背景和统一的最小 48 dp 行高，并关闭侧栏越界拉伸。列表使用内部内容留白避让固定栏位，滚动条目可经过栏位后方参与背景采样。仅当前页右侧正文驱动标题栏位移，侧栏独立滚动。点击分类仅在需要时通过原生可见区域请求完整显示该行，保留稳定条目锚点和数码各分类的右侧保存状态。

The bottom bar and large-screen rail share a persistent display order. Selection, refresh triggers,
account-switch navigation and unread badges use stable page IDs rather than display positions. Sorting
does not change the Home launch/back destination. The main pager and its saved state use page identity.
默认图标风格下，主页、关注和我的分别使用 `HomeFill`、`FavoritesFill` 和 `ContactsCircleFill`，由颜色和指示器突出当前页面。Solar 风格仅为底栏当前页使用双色填充图标，按页面 ID 匹配选中项。其他底栏图标与宽屏侧栏均使用双色线框图标。

底栏未读数由 Activity 的 `MainViewModel` 持有，切换主页面和打开、返回详情不清零；账号切换、退出登录及接口返回的实际通知数决定更新。个人页清除某类角标或成功刷新通知数后，通过导航回调同步剩余未读总数，底栏与宽屏侧栏一起更新；通知页包含信息、提及动态、提及评论、点赞和关注五个标签，通知卡角标汇总这些分类。打开通知页不会提前清空分类未读，返回个人页后以刷新结果为准。私信保留独立入口和角标。OS4 底栏参照固定版本 example 保存 `GlassNavigationItem` 列表和角标回调，数字变化通过最新状态读取，避免普通重组重建图标与角标宿主。

关注页复用标准顶栏，标题固定为“关注”。登录后默认显示“全部关注”，并记住手动选择的分类。通过右上角的分类选单（`follow_category_selector`）切换关注分类。选单使用当前顶栏样式的原生按钮锚点，退出动画结束后应用所选分类。“全部关注”有最近更新时显示单行头像预览，点击打开原生底部名单，选择条目后按服务端链接导航。

关注页、关注名单的用户标签、粉丝名单和本地关注管理页通过 `relationship_search` 进入 `RelationshipSearch`，保留原页面的分类和滚动位置。访客与悄悄关注使用本机名单，其他入口沿用所查看用户的关注或粉丝名单。关键词只在本机匹配昵称、UID 和当前账号的备注，不写入全站搜索历史。网络名单分批读取，离开页面或清空输入时停止请求。自己的关注名单和搜索结果可直接编辑备注。长按名单中的用户也能设置备注，保留原有的点击跳转和关注操作。

窄屏的 OS4 与液态玻璃底栏在导航胶囊外提供独立搜索按钮，复用现有搜索路由，不增加主页面或改变导航排序与选中状态。OS4 使用原生 `trailingAction` 和 `GlassIconButton`；液态玻璃通过外层横排组合 `LiquidGlassIconButton`，按钮与导航面板共用折射、模糊、边缘光照和背景透明度，并共享一份重力光照状态。按钮使用原生点击与按压交互，不参与导航选中或拖拽切页；不支持运行时着色器时沿用实色回退。组合宽度包含按钮和间距，导航内容按剩余宽度布局。按钮使用 `bottom_navigation_search` 标签。首页在底部搜索入口显示时隐藏顶栏搜索图标，加载状态遵循同一规则。首页在经典、悬浮和宽屏侧栏布局中保留顶栏搜索。关注页的顶栏搜索独立于底栏的全站搜索。

液态玻璃按钮直径等于导航胶囊的外高，最小为 64 dp，包含 56 dp 内容与上下各 4 dp 内边距。标签换行或字体放大时，两者采用同一份高度计算；先为圆形按钮和间距预留宽度，再核对剩余导航宽度下的两行标签高度，不通过跨帧测量回写改变尺寸。

底栏搜索使用同一个 `AppDestination.Search`，通过默认关闭的 `isFromBottomBar` 区分入口。`AppNavTransition` 将原生深度映射为同步的竖向位移与淡入淡出：主页内容向上移动 106 dp，Android 12 及以上附带最多 16 dp 的过渡模糊；搜索内容从下方 106 dp 进入。底栏胶囊和独立按钮作为一组向下退出，位移使用包含安全区的实际高度，最终缩放为 85%。所有逐帧值都在图形层读取。原生注册按 `AppNavEntry` 类型共享，因此适配器只保存主页与底栏搜索的视觉边界，搜索出栈后延续该边界供退出使用；其他路由或新主页访问接管时清除。

搜索页顶栏仅保留返回按钮与同排的搜索框，不显示独立的“搜索”标题和“取消”按钮；输入提示及清空操作留在输入框内。搜索框沿用正文文字样式，避免继承顶栏标题字号。首次自动聚焦在条目开始可见、生命周期达到 `STARTED` 时触发，聚焦后主动请求显示输入法，不再等待整段转场结束，也不使用固定延时。已被覆盖或正在退出的条目不发起首次聚焦；从结果页返回不再次自动弹出输入法。查询仍由原访问 ID 保存，退出过程不提前清空内容。搜索结果的进入与返回、其他入口的搜索沿用原有横向转场。页面内侧滑、系统预测返回、关闭预测返回的设置和搜索页内部返回处理保持原有优先级。

Home tab positions remain in Room and are preserved when the editor or Home ViewModel is recreated.
When the enabled home tabs change, the tab strip and pager layout are recreated together with the pager state. Selection is restored by tab identity, not by the old page index.

## Detail pane

The adaptive feed pane has its own Miuix stack with an empty root. Its host stays composed at zero width when hidden, and is not placed, to retain state without intercepting touches. `NavigationPaneScope` caps a hidden pane's lifecycle at CREATED and disables its child back dispatcher. Closing the detail waits for the native exit before hiding the pane. Mid-screen pane boundaries use zero screen-corner radius and clip the transition to the pane.

## Back behavior

Settings → Appearance includes a persistent predictive-back switch, enabled by default for existing
preferences. Turning it off disables in-content dismissal and uses a completion-only navigation-event
handler at the start of each entry, before its page content, plus a host-level completion-only fallback
that activates only while an exit transition temporarily disables all entry dispatchers. The page stays
still until system back commits; cancellation does not pop. Inner page handlers and window/IME dismissal
keep their existing priority. `MiuixBottomSheet` also installs a completion-only back handler when this
switch is off so sheets such as product specs stay still during cancelled gestures. No hidden APIs or
system settings are changed; system back-to-home and cross-activity animations remain owned by Android.

Native in-content right swipes are enabled on ordinary routes when this switch is on, with the library's child-first gesture arbitration. The IME disables in-content dismissal while editing. WebView retains its internal-history BackHandler and disables in-content page dismissal; system back continues to reach the page handler before the navigator. Dialogs continue using their existing Miuix window back handling.

搜索页不额外拦截返回来折叠输入状态或清空查询。输入法可见时先由系统收起；关闭后下一次返回直接交给原生导航出栈，不再多消耗一次返回。顶栏返回按钮直接出栈，关闭输入法不会清空搜索词。

“更多评论”使用 `MiuixNavigationSheet` 的原生子导航栈，弹层为 `NavTransitions.Modal` 路由，拖拽关闭使用 `NavSwipeDirection.TopToBottom`，不再创建 `WindowBottomSheet`。回复数据仍由所属详情页的 ViewModel 持有，原生退出动画完成后才清理回复状态。

从楼中楼点击头像、昵称或正文链接进入用户主页时，详情页保留当前回复会话，返回后恢复同一组回复和滚动位置。打开其他类型的链接、关闭弹层或切换动态时清理该会话。

系统预测返回遵循设置：关闭时使用仅处理完成事件的返回处理器，取消手势保留弹层；普通向下拖拽仍由 miuix-nav 处理。`NavigationGestureGate` 仅协调父子导航优先级，在弹层存在和退出期间暂停底层页面侧滑，退出后恢复；弹层内容自己的返回处理器保持优先。其他尚未迁移的组件窗口仍遵循其现有行为。

## Build and verification

JDK 21 and app JVM target 21 are required by Miuix's public inline navigation APIs. Lifecycle dependencies align with the library's 2.11.0 requirement. The serialization compiler plugin uses the project's Kotlin version.

- `AppNavigatorTest`: route serialization, special/nullable arguments, duplicate taps, repeated visits, account reset and pane replacement.
- `MiuixNavigationTest`: native drag completion/cancellation, pager and list arbitration, inner system-back priority, inactive pane handling, saved-state restoration and entry ViewModel lifetime.
- `MainSectionSwipeTest` 覆盖默认与全部自定义底栏排序的跨页横滑、四分之一屏慢拖、快速短滑、反向取消、从右到左布局、首页分类优先与防单次溢出及单分类双向切换。
- Compile and unit tests: `:app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest`.
- The navigation instrumentation class is `com.example.c001apk.compose.ui.MiuixNavigationTest`. Building its APK does not constitute a device test pass.

Verified on 2026-10-26: debug and instrumentation APK builds succeeded, all 87 JVM tests passed, and all 9 navigation instrumentation tests passed on an Android 16 / HyperOS phone. The test fixture brings the test-only activity into the foreground through the instrumentation shell before ActivityScenario starts, because HyperOS blocks its initial background launch; no device permission changes are required. Manual checks also loaded Home, switched to Profile, opened Settings, returned with an in-content swipe, and loaded a real Feed detail with its assisted Hilt ViewModel. These checks do not cover every screen or all tablet/foldable postures. The isolated verification packages were removed afterward; the production package was not replaced.
