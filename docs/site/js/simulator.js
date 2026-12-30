// Interactive c001apk OS4 App Simulator — built directly on c001apk's real screens & motion.

import { SpringPillTracker } from "./spring.js";

const FEED_POSTS = [
  {
    id: "kuzhoubao",
    author: "牛啤小助理",
    avatarBg: "linear-gradient(135deg,#d9483b,#ff8c52)",
    avatarText: "牛",
    device: "Redmi Note 11T Pro+",
    location: "广东",
    time: "23 小时前",
    edited: true,
    title: "【酷周报•2652】红米 Note 18 系列、OPPO A7 Ultra 发布；京东注资追觅；尊界 V800 调查公布",
    summary:
      "2026 年进入尾声，手机和平板市场步入年末收官阶段。REDMI Note 18 系列 1499 元起，OPPO A7 Ultra 主打抗摔与超长续航，小米 MiMo 被曝独立融资，尊界 V800 调查结果正式公布。",
    aiModel: "Gemma 4 26B",
    aiSummary:
      "红米 Note 18 系列起售价 1499 元并配备超大电池；OPPO A7 Ultra 主打长续航与抗摔认证，首销 2799 元起；荣耀平板 X10 Note 支持 5G；京东宣布注资追觅，尊界 V800 将召回相关车型。",
    bodyBlocks: [
      { type: "p", text: "周五时间到，搬好小板凳，咱们一起闲聊本周数码圈新鲜事～" },
      { type: "h", text: "REDMI Note 18 系列发布：1499 元起" },
      { type: "p", text: "Note 18（6GB+128GB）1499 元起，搭载骁龙 4 Gen4 与高密度硅碳负极电池；Pro 版升级 1.5K 护眼直屏与金属中框。" },
      { type: "code", text: "c001apk --style=os4 --split-pane=auto\n# Compose 原生 Markdown 代码块渲染" },
    ],
    poll: {
      title: "本周数码热点你最关注哪一条？",
      options: [
        { label: "Miuix OS4 玻璃组件默认上线", votes: 318 },
        { label: "REDMI Note 18 系列超大电池", votes: 214 },
        { label: "本地只读 MCP + Tailscale 接入", votes: 189 },
      ],
    },
    revisions: [
      { time: "23 小时前 · 修订版 v2", note: "补充荣耀平板 X10 Note 售价与尊界 V800 官方通告原文链接。" },
      { time: "1 天前 · 初版 v1", note: "发布第 2652 期酷周报正文与封面。" },
    ],
    photos: [
      { bg: "linear-gradient(135deg,#b82925,#e24d2e 60%,#f59e42)", label: "酷周报", hdr: false, live: false },
    ],
    highlightReply: { user: "LingXin233", text: "AI 总结三句话把几千字酷周报讲明白了，省流神器！" },
    replies: 94,
    likes: 442,
    tag: "酷周报",
    comments: [
      { user: "Sirius745", bg: "#5b7c99", time: "17 小时前", text: "原生 Compose 渲染长图文流畅度拉满，宽屏左边看正文右边刷评论太舒服了。", likes: 27, sub: [{ user: "我假装笑得很开心", text: "确实，OS4 顶栏渐进模糊划过去超顺眼！" }] },
      { user: "LINYX0815", bg: "#3a7d5c", time: "4 小时前", text: "支持查看编辑历史好评，再也不怕帖子偷偷改参数了。", likes: 14, sub: [] },
      { user: "BossMay", bg: "#7654b8", time: "5 小时前", text: "顺便试了下 MCP 服务，Claude 直接帮我总结了十条评测贴。", likes: 19, sub: [] },
    ],
  },
  {
    id: "huangshan",
    author: "wfemg",
    avatarBg: "linear-gradient(135deg,#5a7a99,#2f4863)",
    avatarText: "W",
    device: "华为 Pura 90 Pro Max",
    location: "安徽",
    time: "6 小时前",
    edited: false,
    title: "",
    summary:
      "最幸运的一次！半年内二刷黄山，终于遇见了心心念念的黄山冬雪和云海。雪霁初晴的黄山，久等而来的风景，照片拍摄于 12 月 20 日与 21 日。 #手机摄影# #华为Pura90ProMax#",
    aiModel: "酷安 AI 助手",
    aiSummary: "作者半年内第二次登黄山，偶遇冬雪与云海奇观，使用华为 Pura 90 Pro Max 拍摄并分享了多张 HDR 与实况照片样张。",
    bodyBlocks: [
      { type: "p", text: "清晨五点半顶着零下八度爬上光明顶，日出破云的那一刻云海翻涌，手机直出 HDR 宽容度完全压住了雪面高光。" },
      { type: "p", text: "点击任意配图即可在 c001apk 独立全屏看图窗口中双指缩放、播放实况照片并保存原图。" },
    ],
    photos: [
      { bg: "linear-gradient(160deg,#d6c3a5 0%,#4c5d75 45%,#1d293a 100%)", label: "云海日出", hdr: false, live: true },
      { bg: "linear-gradient(155deg,#a9c4e2 0%,#5c718c 55%,#273242 100%)", label: "始信峰雪松", hdr: true, live: false },
      { bg: "linear-gradient(155deg,#e9d5b8 0%,#7b8799 48%,#2b3646 100%)", label: "绝壁云涛", hdr: true, live: false },
      { bg: "linear-gradient(160deg,#89b0d9 0%,#4e657d 52%,#1c2836 100%)", label: "光明顶", hdr: false, live: false },
      { bg: "linear-gradient(165deg,#cfdced 0%,#8399b5 50%,#324256 100%)", label: "云海翻涌", hdr: true, live: false },
      { bg: "linear-gradient(160deg,#7eb2e6 0%,#3e5f80 55%,#1b2b3d 100%)", label: "雪霁初晴", hdr: true, live: false },
    ],
    highlightReply: { user: "光影行者", text: "独立窗口全屏看图 + 实况播放静音不打断音乐，细节很到位！" },
    replies: 128,
    likes: 865,
    tag: "手机摄影",
    comments: [
      { user: "光影行者", bg: "#3b6ea5", time: "5 小时前", text: "云海质感绝了，点开原图细节一根松针都看得清！", likes: 42, sub: [] },
      { user: "云端漫步", bg: "#8c5c42", time: "3 小时前", text: "第一张实况照片风吹云动的感觉太治愈了。", likes: 16, sub: [] },
    ],
  },
  {
    id: "ssd-diy",
    author: "NekoCharm1209",
    avatarBg: "linear-gradient(135deg,#2d8a68,#1d5c48)",
    avatarText: "N",
    device: "iPhone 18 Pro Max",
    location: "上海",
    time: "12 小时前",
    edited: true,
    title: "如何自己手搓一块企业级 MLC 固态硬盘（含完整开卡教程）",
    summary:
      "手头一块 480GB 企业级 MLC 固态主控阵亡，热风枪拆下 8 颗 64GB 2CE 闪存颗粒，根据丝印 29F64B2AMCMG4 查明主控兼容表后重新植锡焊接并量产开卡。开启「折叠过长动态」开关后，此类长正文会自动收起节省屏幕空间，随时点击展开全文。",
    aiModel: "coolapk1s",
    aiSummary: "作者拆解故障的 480GB 企业级固态硬盘，回收 8 颗 64GB MLC 颗粒，查询闪存丝印匹配主控板并完成重新焊接与量产开卡。",
    bodyBlocks: [
      { type: "h", text: "第一步：识别闪存丝印与 CE 数量" },
      { type: "p", text: "单颗 64GB MLC，内部 2CE。匹配慧荣主控板后使用热风枪 330℃ 均热焊接，随后接入量产工具完成 RDT 扫描与固件写入。" },
      { type: "code", text: "Flash ID: 89 88 24 4B A9 84\nCapacity: 480 GB (MLC 2CE x 8)\nStatus:   RDT PASS (0 bad blocks)" },
    ],
    revisions: [
      { time: "10 小时前 · 修订版 v2", note: "补全热风枪温度曲线与量产工具版本号。" },
      { time: "12 小时前 · 初版 v1", note: "发布手搓固态硬盘图文教程。" },
    ],
    photos: [],
    highlightReply: { user: "硬核焊武帝", text: "真·酷安老哥手艺！代码块排版看着跟 IDE 一样舒服。" },
    replies: 76,
    likes: 519,
    tag: "硬件DIY",
    comments: [
      { user: "硬核焊武帝", bg: "#2e7d63", time: "9 小时前", text: "BGA 植锡一次点亮，瑞思拜！", likes: 31, sub: [] },
    ],
  },
];

const TECH_CATALOG = {
  hot: [
    { name: "小米 18", heat: "224.3万 热度", discuss: "2.6万 讨论", score: "9.4", ownerScore: "9.6", color: "linear-gradient(135deg,#4f2eb8,#9254ff)", badge: "18", dist: [76, 15, 5, 2, 2], ownerDist: [84, 11, 3, 1, 1] },
    { name: "iPhone 18 Pro Max", heat: "145.0万 热度", discuss: "4.5万 讨论", score: "9.1", ownerScore: "9.3", color: "linear-gradient(135deg,#667b99,#a7bbd6)", badge: "18P", dist: [68, 19, 7, 3, 3], ownerDist: [75, 16, 5, 2, 2] },
    { name: "REDMI K100 Pro Max", heat: "120.4万 热度", discuss: "4.6万 讨论", score: "9.3", ownerScore: "9.5", color: "linear-gradient(135deg,#8c1d2e,#d63c52)", badge: "K100", dist: [73, 17, 6, 2, 2], ownerDist: [80, 14, 4, 1, 1] },
    { name: "OPPO Find X8 Ultra", heat: "71.0万 热度", discuss: "17.0万 讨论", score: "9.2", ownerScore: "9.4", color: "linear-gradient(135deg,#b57a55,#e0b090)", badge: "X8U", dist: [70, 18, 7, 3, 2], ownerDist: [78, 15, 4, 2, 1] },
    { name: "小米 15", heat: "60.4万 热度", discuss: "23.2万 讨论", score: "9.5", ownerScore: "9.6", color: "linear-gradient(135deg,#2b3440,#5b6b80)", badge: "15", dist: [79, 14, 4, 2, 1], ownerDist: [85, 10, 3, 1, 1] },
    { name: "华为 Pura X View", heat: "58.5万 热度", discuss: "2.5万 讨论", score: "9.0", ownerScore: "9.2", color: "linear-gradient(135deg,#8f1d35,#c73654)", badge: "PX", dist: [65, 21, 8, 3, 3], ownerDist: [72, 18, 6, 2, 2] },
  ],
  phone: [
    { name: "小米 18", heat: "224.3万 热度", discuss: "2.6万 讨论", score: "9.4", ownerScore: "9.6", color: "linear-gradient(135deg,#4f2eb8,#9254ff)", badge: "18", dist: [76, 15, 5, 2, 2], ownerDist: [84, 11, 3, 1, 1] },
    { name: "vivo X500 Ultra", heat: "96.2万 热度", discuss: "8.1万 讨论", score: "9.3", ownerScore: "9.5", color: "linear-gradient(135deg,#1d4073,#3f7de0)", badge: "X500", dist: [74, 16, 6, 2, 2], ownerDist: [81, 13, 4, 1, 1] },
    { name: "一加 15", heat: "54.8万 热度", discuss: "9.3万 讨论", score: "9.1", ownerScore: "9.3", color: "linear-gradient(135deg,#1b4d3e,#319173)", badge: "15", dist: [69, 19, 7, 3, 2], ownerDist: [76, 15, 5, 2, 2] },
  ],
  tablet: [
    { name: "小米平板 8 Pro", heat: "48.1万 热度", discuss: "6.4万 讨论", score: "9.4", ownerScore: "9.5", color: "linear-gradient(135deg,#2a5496,#5c93eb)", badge: "Pad", dist: [77, 15, 5, 2, 1], ownerDist: [82, 12, 4, 1, 1] },
    { name: "一加平板 2 Pro", heat: "39.5万 热度", discuss: "4.2万 讨论", score: "9.2", ownerScore: "9.4", color: "linear-gradient(135deg,#354259,#6a7f9e)", badge: "2P", dist: [71, 18, 6, 3, 2], ownerDist: [79, 14, 4, 2, 1] },
    { name: "荣耀平板 X10 Note", heat: "32.0万 热度", discuss: "2.1万 讨论", score: "8.9", ownerScore: "9.1", color: "linear-gradient(135deg,#3f4b6e,#7b8ec2)", badge: "X10", dist: [62, 22, 9, 4, 3], ownerDist: [70, 19, 6, 3, 2] },
  ],
  audio: [
    { name: "Xiaomi Buds 6 Pro", heat: "29.4万 热度", discuss: "3.3万 讨论", score: "9.2", ownerScore: "9.4", color: "linear-gradient(135deg,#232933,#536175)", badge: "B6", dist: [72, 17, 6, 3, 2], ownerDist: [79, 14, 4, 2, 1] },
    { name: "AirPods Pro 3", heat: "44.7万 热度", discuss: "5.8万 讨论", score: "9.3", ownerScore: "9.5", color: "linear-gradient(135deg,#7c8ca3,#b5c2d6)", badge: "AP3", dist: [75, 16, 5, 2, 2], ownerDist: [82, 12, 4, 1, 1] },
  ],
};

const COOLPIC_TILES = [
  { title: "极简点阵 · 曜石黑", bg: "radial-gradient(circle at 25% 25%, #3a3d45, #181a1f 75%)", res: "4K · HDR", live: false },
  { title: "极简点阵 · 琥珀黄", bg: "linear-gradient(145deg, #f5a60a 0%, #f5a60a 52%, #24262b 52.5%, #1c1e22 100%)", res: "4K · AMOLED", live: false },
  { title: "极简点阵 · 深海蓝", bg: "linear-gradient(145deg, #0b2d69 0%, #0b2d69 52%, #262930 52.5%, #191b20 100%)", res: "4K · 全面屏", live: false },
  { title: "极简点阵 · 炽烈红", bg: "linear-gradient(145deg, #d91818 0%, #d91818 52%, #25272c 52.5%, #17181c 100%)", res: "4K · 全面屏", live: false },
  { title: "HyperOS 流光 · 丝绸白", bg: "radial-gradient(circle at 38% 35%, #f5f5f5 0%, #9fa3ab 45%, #14161a 88%)", res: "2K · Live", live: true },
  { title: "HyperOS 流光 · 幻夜紫", bg: "radial-gradient(circle at 60% 35%, #f57bc2 0%, #7d59f5 48%, #151428 88%)", res: "4K · Live", live: true },
  { title: "HyperOS 流光 · 极光青", bg: "radial-gradient(circle at 42% 35%, #9bf041 0%, #00b89c 48%, #0a1f24 88%)", res: "4K · HDR", live: false },
  { title: "HyperOS 流光 · 落日熔金", bg: "radial-gradient(circle at 52% 35%, #ffb43b 0%, #f0284c 52%, #1d0c16 88%)", res: "4K · HDR", live: false },
  { title: "HyperOS 流光 · 霓虹棱镜", bg: "conic-gradient(from 190deg at 52% 48%, #ff3b6b, #ffba33, #38d9a9, #4d88ff, #9c5cff, #ff3b6b)", res: "4K · Live", live: true },
];

const ICONS = {
  home: `<svg viewBox="0 0 24 24" fill="currentColor"><path d="M12 3.3 3.6 10.1a1 1 0 0 0 .63 1.78H6v7.12c0 .55.45 1 1 1h3.5v-5.2c0-.44.36-.8.8-.8h1.4c.44 0 .8.36.8.8V20H17c.55 0 1-.45 1-1v-7.12h1.77a1 1 0 0 0 .63-1.78L12 3.3Z"/></svg>`,
  follow: `<svg viewBox="0 0 24 24" fill="currentColor"><path d="M12 20.6c-.34 0-.68-.12-.95-.35C6.2 16.05 3 13.15 3 9.25 3 6.22 5.38 4 8.25 4c1.66 0 3.16.82 3.75 2.02C12.59 4.82 14.09 4 15.75 4 18.62 4 21 6.22 21 9.25c0 3.9-3.2 6.8-8.05 11-.27.23-.61.35-.95.35Z"/></svg>`,
  me: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9"><circle cx="12" cy="12" r="9"/><circle cx="12" cy="9.5" r="2.8"/><path d="M6.8 18.2a6.4 6.4 0 0 1 10.4 0" stroke-linecap="round"/></svg>`,
  search: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><circle cx="11" cy="11" r="6.8"/><path d="m16.2 16.2 4.3 4.3"/></svg>`,
  back: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><path d="M14.5 6.5 9 12l5.5 5.5"/></svg>`,
  more: `<svg viewBox="0 0 24 24" fill="currentColor"><circle cx="12" cy="6" r="1.6"/><circle cx="12" cy="12" r="1.6"/><circle cx="12" cy="18" r="1.6"/></svg>`,
  settings: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linejoin="round"><path d="M12 3.5 19.2 7.7v8.6L12 20.5l-7.2-4.2V7.7L12 3.5Z"/><circle cx="12" cy="12" r="2.6"/></svg>`,
  sparkle: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="m12 3 1.9 5.1L19 10l-5.1 1.9L12 17l-1.9-5.1L5 10l5.1-1.9L12 3Z"/></svg>`,
  chevron: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="m9 6 6 6-6 6"/></svg>`,
  heart: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9"><path d="M14 9V5a3 3 0 0 0-3-3l-4 9v11h11.3a2 2 0 0 0 2-1.7l1.4-9a2 2 0 0 0-2-2.3H14Z" stroke-linejoin="round"/><path d="M7 22H4a2 2 0 0 1-2-2v-7a2 2 0 0 1 2-2h3"/></svg>`,
  reply: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linejoin="round"><path d="M21 11.5a8.38 8.38 0 0 1-.9 3.8 8.5 8.5 0 0 1-7.6 4.7 8.38 8.38 0 0 1-3.8-.9L3 21l1.9-5.7a8.38 8.38 0 0 1-.9-3.8 8.5 8.5 0 0 1 4.7-7.6 8.38 8.38 0 0 1 3.8-.9h.5a8.48 8.48 0 0 1 8 8v.5Z"/></svg>`,
  splitPane: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linejoin="round"><rect x="3" y="4" width="18" height="16" rx="3"/><path d="M12 4v16"/></svg>`,
};

export function initSimulator({ themeState, onThemeChange, i18n, onToast }) {
  const shell = document.getElementById("sim-device-shell");
  const screen = document.getElementById("sim-device-screen");
  if (!shell || !screen) return null;

  const state = {
    formFactor: "phone", // phone | tablet
    tabletDetailMode: "browse", // browse (list + spacious single detail) | split (full dual-column reading)
    tabletSettingsPane: "appearance", // appearance | content | mcp | about
    topBarStyle: "os4", // os4 | classic_contour | classic
    bottomBarStyle: "os4", // os4 | liquid_glass | floating | classic
    mainPage: "home", // home | follow | me | settings | appearance | mcp | about
    homeTab: "feed", // app | feed | hot | topic | tech | coolpic
    techCat: "hot",
    followFilter: "all",
    bannerIdx: 0,
    activePostId: "kuzhoubao",
    detailOpen: false,
    likedPosts: new Set(["huangshan"]),
    bookmarkedPosts: new Set(),
    votedOption: null,
    foldLongFeeds: false,
    foldCoinReplies: true,
    coinRepliesExpanded: false,
    enableAiSummary: true,
    mcpRunning: true,
    mcpAllowLan: true,
    localCollectionMode: "local",
    titleCollapsed: false,
    aiStreamTimer: null,
  };

  let tabPillTracker = null;
  let bottomPillTracker = null;

  function isSettingsPage() {
    return ["settings", "appearance", "mcp", "about"].includes(state.mainPage);
  }

  function applyShellAttrs() {
    const isTablet = state.formFactor === "tablet";
    const isTabletSettings = isTablet && isSettingsPage();
    const isTabletSplit = isTablet && !isTabletSettings && state.tabletDetailMode === "split";
    const activeTabletTab = isTabletSettings ? "settings" : state.tabletDetailMode;

    shell.classList.toggle("is-tablet", isTablet);
    shell.classList.toggle("is-tablet-settings", isTabletSettings);
    shell.classList.toggle("is-tablet-split", isTabletSplit);
    screen.setAttribute("data-sim-top", state.topBarStyle);
    screen.setAttribute("data-sim-bottom", state.bottomBarStyle);

    document.querySelectorAll("[data-sim-bottom-ctrl]").forEach((b) =>
      b.classList.toggle("is-active", b.dataset.simBottomCtrl === state.bottomBarStyle),
    );
    document.querySelectorAll("[data-sim-tablet-mode]").forEach((b) =>
      b.classList.toggle("is-active", b.dataset.simTabletMode === activeTabletTab),
    );
  }

  function renderMainScrollContent() {
    if (state.mainPage === "home") {
      if (state.homeTab === "feed") return renderFeedTab();
      if (state.homeTab === "hot") return renderHotTab();
      if (state.homeTab === "tech") return renderTechTab();
      if (state.homeTab === "coolpic") return renderCoolpicTab();
      if (state.homeTab === "app") return renderAppsTab();
      return renderTopicTab();
    }
    if (state.mainPage === "follow") return renderFollowPage();
    if (state.mainPage === "me") return renderMePage();
    if (state.formFactor === "tablet" && isSettingsPage()) return renderTabletSettingsSidebar();
    if (state.mainPage === "settings") return renderSettingsPage();
    if (state.mainPage === "appearance") return renderAppearancePage();
    if (state.mainPage === "mcp") return renderMcpPage();
    return renderAboutPage();
  }

  function renderFeedCard(post) {
    const liked = state.likedPosts.has(post.id);
    const likeCount = post.likes + (liked ? 1 : 0);
    const isFolded = state.foldLongFeeds && post.summary.length > 72;
    const isSelectedPane = state.formFactor === "tablet" && state.activePostId === post.id;

    return `
      <article class="sim-feed-card${isSelectedPane ? " is-selected-pane" : ""}" data-open-post="${post.id}">
        <div class="sim-feed-author">
          <div class="sim-avatar" style="background:${post.avatarBg}">${post.avatarText}</div>
          <div class="sim-author-meta">
            <div class="sim-author-name">${post.author}</div>
            <div class="sim-author-sub">来自头条推荐 · ${post.device}</div>
          </div>
          ${post.edited ? `<span class="sim-edited-badge">已编辑</span>` : ""}
        </div>
        ${post.title ? `<div class="sim-feed-title">${post.title}</div>` : ""}
        <div class="sim-feed-text${isFolded ? " is-folded" : ""}">${post.summary.replace(/(#[^#]+#)/g, '<span class="sim-hashtag">$1</span>')}</div>
        ${
          post.photos.length > 1
            ? `<div class="sim-photo-grid">
                ${post.photos
                  .map(
                    (ph, idx) => `
                  <div class="sim-photo-tile" style="background:${ph.bg}" data-view-photo-bg="${ph.bg}" data-view-photo-title="${ph.label}" data-view-photo-live="${ph.live ? "1" : "0"}">
                    ${ph.live ? `<span class="sim-photo-live">LIVE</span>` : ""}
                    ${ph.hdr ? `<span class="sim-photo-badge">HDR</span>` : ""}
                  </div>`,
                  )
                  .join("")}
              </div>`
            : post.photos.length === 1
              ? `<div style="height:108px;border-radius:14px;background:${post.photos[0].bg};display:flex;align-items:center;justify-content:center;color:#fff;font-size:24px;font-weight:800;letter-spacing:.06em;margin-bottom:9px;box-shadow:inset 0 0 28px rgba(0,0,0,.18)">${post.photos[0].label}</div>`
              : ""
        }
        ${
          post.highlightReply
            ? `<div class="sim-highlight-reply"><b>${post.highlightReply.user}</b>: ${post.highlightReply.text}</div>`
            : ""
        }
        <div class="sim-feed-foot">
          <span>${post.time}${post.edited ? " · 已编辑" : ""}</span>
          <div class="sim-feed-stats">
            <span class="sim-stat-btn">${ICONS.reply.replace('viewBox="0 0 24 24"', 'viewBox="0 0 24 24" width="13" height="13"')} ${post.replies}</span>
            <button type="button" class="sim-stat-btn${liked ? " is-liked" : ""}" data-like-post="${post.id}">
              ${ICONS.heart.replace('viewBox="0 0 24 24"', 'viewBox="0 0 24 24" width="13" height="13"')} <span class="tabular-nums">${likeCount}</span>
            </button>
          </div>
        </div>
      </article>`;
  }

  function renderFeedTab() {
    const banners = [
      { eyebrow: "机主专属活动", title: "vivo X500 系列光影集", pill: "晒样张赢好礼 · 点击切换" },
      { eyebrow: "Miuix OS4 现已默认", title: "渐进模糊 × 宽屏双栏阅读", pill: "c001apk v1.10.0 原生体验" },
    ];
    const b = banners[state.bannerIdx % banners.length];
    return `
      <div class="sim-banner" data-next-banner>
        <div>
          <div class="sim-banner-eyebrow">${b.eyebrow}</div>
          <div class="sim-banner-title">${b.title}</div>
          <span class="sim-banner-pill">${b.pill}</span>
        </div>
        <div class="sim-banner-lens" aria-hidden="true"></div>
        <div class="sim-banner-dots">
          <span class="${state.bannerIdx % 2 === 0 ? "is-active" : ""}"></span>
          <span class="${state.bannerIdx % 2 === 1 ? "is-active" : ""}"></span>
        </div>
      </div>

      <div class="sim-channels">
        <button type="button" class="sim-channel-item" data-sim-tab-quick="hot"><span class="sim-channel-ico" style="background:#3482ff">✓</span><span>值得看</span></button>
        <button type="button" class="sim-channel-item" data-sim-tab-quick="hot"><span class="sim-channel-ico" style="background:#f5a623">▤</span><span>热闻</span></button>
        <button type="button" class="sim-channel-item" data-sim-tab-quick="topic"><span class="sim-channel-ico" style="background:#eb4d4b">▲</span><span>活动</span></button>
        <button type="button" class="sim-channel-item" data-sim-tab-quick="tech"><span class="sim-channel-ico" style="background:#26b368">PK</span><span>选机</span></button>
        <button type="button" class="sim-channel-item" data-open-post="kuzhoubao"><span class="sim-channel-ico" style="background:#2b8af7">AI</span><span>AI 摘要</span></button>
      </div>

      <div class="sim-topic-strip">
        <span class="sim-topic-chip"><span class="sim-topic-dot" style="background:#3482ff">H</span>HyperOS主题</span>
        <span class="sim-topic-chip"><span class="sim-topic-dot" style="background:#26b368">K</span>KernelSU</span>
        <span class="sim-topic-chip"><span class="sim-topic-dot" style="background:#7254d8">A</span>Android 17</span>
        <span class="sim-topic-chip"><span class="sim-topic-dot" style="background:#e67e22">M</span>Miuix OS4</span>
      </div>

      ${FEED_POSTS.map(renderFeedCard).join("")}
    `;
  }

  function renderHotTab() {
    return `
      <div class="sim-channels">
        <div class="sim-channel-item"><span class="sim-channel-ico" style="background:#ee4d4d">赞</span><span>周榜</span></div>
        <div class="sim-channel-item"><span class="sim-channel-ico" style="background:#1fb6d4">月</span><span>月榜</span></div>
        <div class="sim-channel-item"><span class="sim-channel-ico" style="background:#f59e0b">★</span><span>收藏榜</span></div>
        <div class="sim-channel-item"><span class="sim-channel-ico" style="background:#8b5cf6">↗</span><span>酷安指数</span></div>
        <div class="sim-channel-item"><span class="sim-channel-ico" style="background:#ef4444">▮</span><span>酷图榜</span></div>
      </div>

      <div class="sim-feed-card" style="cursor:default">
        <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px;font-size:11.5px;color:var(--on-surface)">
          <div>• 小米 18 热度登顶</div>
          <div>• Miuix OS4 玻璃组件</div>
          <div>• 本地 MCP + Tailscale</div>
          <div>• 宽屏分栏双独立滚动</div>
        </div>
      </div>

      ${renderFeedCard(FEED_POSTS[1])}
      ${renderFeedCard(FEED_POSTS[0])}
    `;
  }

  function renderTechTab() {
    const cats = [
      { id: "hot", label: "热门" },
      { id: "phone", label: "手机" },
      { id: "tablet", label: "平板" },
      { id: "audio", label: "耳机" },
    ];
    const items = TECH_CATALOG[state.techCat] || TECH_CATALOG.hot;
    return `
      <div class="sim-tech-layout">
        <div class="sim-tech-sidebar">
          ${cats
            .map(
              (c) =>
                `<button type="button" class="sim-tech-cat${state.techCat === c.id ? " is-active" : ""}" data-tech-cat="${c.id}">${c.label}</button>`,
            )
            .join("")}
        </div>
        <div class="sim-tech-list">
          <div style="font-size:11px;color:var(--on-surface-tertiary);margin:0 4px 8px">点击任意机型查看 v1.9.0「评分详情」</div>
          ${items
            .map(
              (d, idx) => `
            <div class="sim-product-card" data-open-rating="${state.techCat}:${idx}">
              <div class="sim-product-thumb" style="background:${d.color}">${d.badge}</div>
              <div style="min-width:0">
                <div class="sim-product-name">${d.name}</div>
                <div class="sim-product-meta tabular-nums">${d.heat} · ${d.discuss}</div>
              </div>
              <span class="sim-product-score tabular-nums">${d.score}</span>
            </div>`,
            )
            .join("")}
        </div>
      </div>`;
  }

  function renderCoolpicTab() {
    return `
      <div style="display:grid;grid-template-columns:repeat(5,1fr);gap:6px;margin-bottom:10px">
        ${[
          { label: "#风景#", bg: "linear-gradient(135deg,#995566,#334466)" },
          { label: "#二次元#", bg: "linear-gradient(135deg,#4f80c2,#38477d)" },
          { label: "#生活#", bg: "linear-gradient(135deg,#8c6e54,#3d3026)" },
          { label: "#艺术#", bg: "linear-gradient(135deg,#3e6478,#203445)" },
          { label: "#极简#", bg: "linear-gradient(135deg,#4d4f57,#1e2026)" },
        ]
          .map(
            (t) =>
              `<div style="aspect-ratio:1;border-radius:12px;background:${t.bg};display:flex;align-items:center;justify-content:center;color:#fff;font-size:10px;font-weight:700">${t.label}</div>`,
          )
          .join("")}
      </div>

      <div class="sim-feed-card" style="cursor:default">
        <div class="sim-feed-author">
          <div class="sim-avatar" style="background:linear-gradient(135deg,#2e4a7d,#5e8ad6)">B</div>
          <div class="sim-author-meta">
            <div class="sim-author-name">boyssan</div>
            <div class="sim-author-sub">iPhone 14 Plus · 点击任意壁纸全屏看图</div>
          </div>
        </div>
        <div class="sim-feed-text"><span class="sim-hashtag">#壁纸# #HyperOS#</span> 原生全屏看图支持缩放转场、双指缩放与实况播放</div>
        <div class="sim-photo-grid">
          ${COOLPIC_TILES.map(
            (tile) => `
            <div class="sim-photo-tile" style="background:${tile.bg}" data-view-photo-bg="${tile.bg}" data-view-photo-title="${tile.title} · ${tile.res}" data-view-photo-live="${tile.live ? "1" : "0"}">
              ${tile.live ? `<span class="sim-photo-live">LIVE</span>` : ""}
            </div>`,
          ).join("")}
        </div>
        <div class="sim-feed-foot">
          <span>2 天前</span>
          <span>♡ 49 · 4K 原图</span>
        </div>
      </div>`;
  }

  function renderAppsTab() {
    const apps = [
      { name: "c001apk", ver: "v1.10.0 · Miuix OS4", score: "9.8", bg: "#244675", mark: "∞" },
      { name: "Miuix Demo", ver: "0.9.5-rc07 · KMP", score: "9.6", bg: "#3482ff", mark: "M" },
      { name: "Tailscale", ver: "虚拟组网 · MCP 远程访问", score: "9.5", bg: "#2d3440", mark: "TS" },
      { name: "KernelSU Next", ver: "内核级权限管理", score: "9.4", bg: "#1f7a53", mark: "K" },
    ];
    return apps
      .map(
        (a) => `
      <div class="sim-product-card" style="padding:12px 14px">
        <div class="sim-product-thumb" style="width:44px;height:44px;border-radius:13px;background:${a.bg};font-size:16px">${a.mark}</div>
        <div>
          <div class="sim-product-name">${a.name}</div>
          <div class="sim-product-meta">${a.ver}</div>
        </div>
        <span class="sim-product-score tabular-nums">${a.score}</span>
      </div>`,
      )
      .join("");
  }

  function renderTopicTab() {
    const topics = [
      { name: "#Miuix#", count: "18.4 万讨论", desc: "Compose 多平台 HyperOS 风格组件库" },
      { name: "#酷周报#", count: "62.1 万讨论", desc: "每周五准时更新数码科技圈要闻" },
      { name: "#手机摄影#", count: "312 万讨论", desc: "HDR 与实况样张交流阵地" },
      { name: "#宽屏分栏#", count: "9.2 万讨论", desc: "平板与折叠屏独立双栏阅读体验" },
    ];
    return topics
      .map(
        (t) => `
      <div class="sim-feed-card" data-open-post="kuzhoubao">
        <div class="sim-feed-title" style="color:var(--primary)">${t.name}</div>
        <div class="sim-feed-text" style="margin-bottom:4px">${t.desc}</div>
        <div class="sim-feed-foot"><span>${t.count}</span><span>查看讨论 →</span></div>
      </div>`,
      )
      .join("");
  }

  function renderFollowPage() {
    const filters = [
      { id: "all", label: "全部" },
      { id: "user", label: "用户" },
      { id: "topic", label: "话题" },
      { id: "device", label: "设备" },
    ];
    return `
      <div style="display:flex;gap:6px;margin-bottom:12px">
        ${filters
          .map(
            (f) => `
          <button type="button" class="mini-bar-pill${state.followFilter === f.id ? " is-active" : ""}" data-follow-filter="${f.id}">${f.label}</button>`,
          )
          .join("")}
      </div>
      <div class="sim-feed-card" style="cursor:default">
        <div style="font-size:12px;font-weight:700;margin-bottom:10px;color:var(--on-surface-secondary)">最近更新（本地关注）</div>
        <div style="display:flex;gap:14px;overflow-x:auto">
          ${FEED_POSTS.map(
            (p) => `
            <button type="button" style="display:flex;flex-direction:column;align-items:center;gap:4px;font-size:11px;color:var(--on-surface)" data-open-post="${p.id}">
              <span class="sim-avatar" style="width:40px;height:40px;background:${p.avatarBg};box-shadow:0 0 0 2px var(--surface),0 0 0 3.5px var(--primary)">${p.avatarText}</span>
              <span>${p.author.slice(0, 5)}</span>
            </button>`,
          ).join("")}
        </div>
      </div>
      ${FEED_POSTS.filter((_, idx) => state.followFilter === "all" || (state.followFilter === "user" && idx !== 2) || (state.followFilter === "topic" && idx === 0) || (state.followFilter === "device" && idx === 1))
        .map(renderFeedCard)
        .join("")}
    `;
  }

  function renderMePage() {
    return `
      <div class="sim-pref-group" style="padding:14px;display:flex;align-items:center;gap:12px">
        <div class="sim-avatar" style="width:46px;height:46px;background:var(--surface-container-high);color:var(--on-surface-tertiary);font-size:20px">∞</div>
        <div style="flex:1">
          <div style="font-size:15px;font-weight:700">游客模式 · 本地同步</div>
          <div style="font-size:11.5px;color:var(--on-surface-tertiary)">支持多账号切换与本地关注收藏</div>
        </div>
        <button type="button" class="mini-bar-pill is-active" data-sim-nav-page="appearance">换外观</button>
      </div>

      <div style="font-size:11.5px;font-weight:600;color:var(--on-surface-tertiary);margin:12px 6px 6px">消息</div>
      <div class="sim-pref-group">
        <div class="sim-pref-row">
          <div class="sim-pref-left">
            <div><div class="sim-pref-title">通知</div><div class="sim-pref-sub">赞、评论、关注与 @我的</div></div>
          </div>
          <span style="padding:2px 7px;border-radius:99px;background:#ef4444;color:#fff;font-size:11px;font-weight:700">3</span>
        </div>
        <div class="sim-pref-row">
          <div class="sim-pref-left">
            <div><div class="sim-pref-title">私信</div><div class="sim-pref-sub">聊天与私信会话自动保存草稿</div></div>
          </div>
          <span class="sim-pref-val">${ICONS.chevron.replace('viewBox="0 0 24 24"', 'viewBox="0 0 24 24" width="14" height="14"')}</span>
        </div>
      </div>

      <div style="font-size:11.5px;font-weight:600;color:var(--on-surface-tertiary);margin:12px 6px 6px">收藏与记录</div>
      <div class="sim-pref-group">
        <button type="button" class="sim-pref-row" data-toggle-collection-mode>
          <div class="sim-pref-left">
            <div><div class="sim-pref-title">我的收藏</div><div class="sim-pref-sub">点击切换本地 / 云端收藏源</div></div>
          </div>
          <span class="sim-pref-val" style="color:var(--primary);font-weight:600">${state.localCollectionMode === "local" ? "本地收藏" : "云端收藏"} (${state.bookmarkedPosts.size + 4})</span>
        </button>
        <button type="button" class="sim-pref-row" data-sim-nav-page="settings">
          <div class="sim-pref-left">
            <div><div class="sim-pref-title">设置</div><div class="sim-pref-sub">OS4 外观、MCP 服务、多语言与关于</div></div>
          </div>
          <span class="sim-pref-val">${ICONS.chevron.replace('viewBox="0 0 24 24"', 'viewBox="0 0 24 24" width="14" height="14"')}</span>
        </button>
      </div>
    `;
  }

  function renderSettingsPage() {
    const langLabel = { "zh-CN": "简体中文", "zh-TW": "繁體中文", en: "English", ja: "日本語", ko: "한국어" }[i18n.lang] || "简体中文";
    return `
      <div class="sim-large-title">${i18n.t("sim.settings")}</div>
      <div class="sim-pref-group">
        <button type="button" class="sim-pref-row" data-sim-nav-page="appearance">
          <div class="sim-pref-left"><div><div class="sim-pref-title">${i18n.t("sim.appearance")}</div><div class="sim-pref-sub">实时联动整个网页的主题色与 OS4 栏样式</div></div></div>
          <span class="sim-pref-val">OS4 ${ICONS.chevron.replace('viewBox="0 0 24 24"', 'viewBox="0 0 24 24" width="14" height="14"')}</span>
        </button>
        <button type="button" class="sim-pref-row" data-cycle-lang>
          <div class="sim-pref-left"><div><div class="sim-pref-title">语言</div><div class="sim-pref-sub">五种语言实时热切换</div></div></div>
          <span class="sim-pref-val">${langLabel} ↕</span>
        </button>
      </div>
      <div class="sim-pref-group">
        <div class="sim-pref-row">
          <div class="sim-pref-left"><div><div class="sim-pref-title">启用 AI 总结</div><div class="sim-pref-sub">在详情页流式生成 AI 摘要卡片</div></div></div>
          <button type="button" class="miuix-switch" role="switch" aria-checked="${state.enableAiSummary}" data-sim-toggle="enableAiSummary" aria-label="启用 AI 总结"></button>
        </div>
        <div class="sim-pref-row">
          <div class="sim-pref-left"><div><div class="sim-pref-title">折叠过长动态</div><div class="sim-pref-sub">信息流自动收起超长文本</div></div></div>
          <button type="button" class="miuix-switch" role="switch" aria-checked="${state.foldLongFeeds}" data-sim-toggle="foldLongFeeds" aria-label="折叠过长动态"></button>
        </div>
        <div class="sim-pref-row">
          <div class="sim-pref-left"><div><div class="sim-pref-title">自动折叠酷币评论</div><div class="sim-pref-sub">合并仅含酷币表情的回复</div></div></div>
          <button type="button" class="miuix-switch" role="switch" aria-checked="${state.foldCoinReplies}" data-sim-toggle="foldCoinReplies" aria-label="自动折叠酷币评论"></button>
        </div>
      </div>
      <div class="sim-pref-group">
        <button type="button" class="sim-pref-row" data-sim-nav-page="mcp">
          <div class="sim-pref-left"><div><div class="sim-pref-title">${i18n.t("sim.mcp")}</div><div class="sim-pref-sub">${state.mcpRunning ? "运行中 · 127.0.0.1:18080" : "已停止 · Streamable HTTP"}</div></div></div>
          <span class="sim-pref-val">${ICONS.chevron.replace('viewBox="0 0 24 24"', 'viewBox="0 0 24 24" width="14" height="14"')}</span>
        </button>
        <button type="button" class="sim-pref-row" data-sim-nav-page="about">
          <div class="sim-pref-left"><div><div class="sim-pref-title">${i18n.t("sim.about")}</div><div class="sim-pref-sub">HyperOS 流光背景 · v1.10.0</div></div></div>
          <span class="sim-pref-val">${ICONS.chevron.replace('viewBox="0 0 24 24"', 'viewBox="0 0 24 24" width="14" height="14"')}</span>
        </button>
      </div>
    `;
  }

  function renderTabletSettingsSidebar() {
    const langLabel = { "zh-CN": "简体中文", "zh-TW": "繁體中文", en: "English", ja: "日本語", ko: "한국어" }[i18n.lang] || "简体中文";
    const panes = [
      { id: "appearance", title: i18n.t("sim.appearance"), sub: "主题配色与 OS4 栏样式" },
      { id: "content", title: "内容与 AI 偏好", sub: "AI 总结、长动态与酷币折叠" },
      { id: "mcp", title: i18n.t("sim.mcp"), sub: state.mcpRunning ? "运行中 · :18080" : "已停止" },
      { id: "about", title: i18n.t("sim.about"), sub: "v1.10.0 · Miuix OS4" },
    ];
    return `
      <div class="sim-large-title">${i18n.t("sim.settings")}</div>
      <div class="sim-pref-group">
        ${panes
          .map(
            (p) => `
          <button type="button" class="sim-pref-row${state.tabletSettingsPane === p.id ? " is-selected" : ""}" data-tablet-settings-pane="${p.id}">
            <div class="sim-pref-left">
              <div>
                <div class="sim-pref-title">${p.title}</div>
                <div class="sim-pref-sub">${p.sub}</div>
              </div>
            </div>
            <span class="sim-pref-val">${ICONS.chevron.replace('viewBox="0 0 24 24"', 'viewBox="0 0 24 24" width="14" height="14"')}</span>
          </button>`,
          )
          .join("")}
      </div>
      <div class="sim-pref-group">
        <button type="button" class="sim-pref-row" data-cycle-lang>
          <div class="sim-pref-left"><div><div class="sim-pref-title">界面语言</div><div class="sim-pref-sub">五种语言实时切换</div></div></div>
          <span class="sim-pref-val">${langLabel} ↕</span>
        </button>
      </div>
    `;
  }

  function renderContentPrefsPage() {
    return `
      <div class="sim-large-title">内容与 AI 偏好</div>
      <div class="sim-pref-group">
        <div class="sim-pref-row">
          <div class="sim-pref-left"><div><div class="sim-pref-title">启用 AI 总结</div><div class="sim-pref-sub">在详情页流式生成 AI 摘要卡片</div></div></div>
          <button type="button" class="miuix-switch" role="switch" aria-checked="${state.enableAiSummary}" data-sim-toggle="enableAiSummary" aria-label="启用 AI 总结"></button>
        </div>
        <div class="sim-pref-row">
          <div class="sim-pref-left"><div><div class="sim-pref-title">折叠过长动态</div><div class="sim-pref-sub">信息流自动收起超长文本</div></div></div>
          <button type="button" class="miuix-switch" role="switch" aria-checked="${state.foldLongFeeds}" data-sim-toggle="foldLongFeeds" aria-label="折叠过长动态"></button>
        </div>
        <div class="sim-pref-row">
          <div class="sim-pref-left"><div><div class="sim-pref-title">自动折叠酷币评论</div><div class="sim-pref-sub">合并仅含酷币表情的回复</div></div></div>
          <button type="button" class="miuix-switch" role="switch" aria-checked="${state.foldCoinReplies}" data-sim-toggle="foldCoinReplies" aria-label="自动折叠酷币评论"></button>
        </div>
      </div>
    `;
  }

  function renderTabletSettingsDetail() {
    if (state.tabletSettingsPane === "about") {
      return `<div class="sim-tablet-settings-pane is-about-pane">${renderAboutPage()}</div>`;
    }
    const content =
      state.tabletSettingsPane === "mcp"
        ? renderMcpPage()
        : state.tabletSettingsPane === "content"
          ? renderContentPrefsPage()
          : renderAppearancePage();
    return `<div class="sim-tablet-settings-pane"><div class="sim-tablet-settings-inner">${content}</div></div>`;
  }

  function renderAppearancePage() {
    const topLabel = { os4: "OS4", classic_contour: "经典轮廓", classic: "经典" }[state.topBarStyle];
    const bottomLabel = { os4: "OS4", liquid_glass: "液态玻璃", floating: "悬浮", classic: "经典" }[state.bottomBarStyle];
    return `
      <div class="sim-large-title">${i18n.t("sim.appearance")}</div>
      <div class="sim-pref-group">
        <div class="sim-pref-row">
          <div class="sim-pref-left"><div><div class="sim-pref-title">深色主题</div><div class="sim-pref-sub">同步切换整站明暗模式</div></div></div>
          <button type="button" class="miuix-switch" role="switch" aria-checked="${themeState.theme === "dark"}" data-sync-theme="dark" aria-label="深色主题"></button>
        </div>
        <div class="sim-pref-row">
          <div class="sim-pref-left"><div><div class="sim-pref-title">纯黑背景</div><div class="sim-pref-sub">AMOLED #000000 极致省电</div></div></div>
          <button type="button" class="miuix-switch" role="switch" aria-checked="${themeState.pureBlack}" data-sync-theme="pureBlack" aria-label="纯黑背景"></button>
        </div>
        <div class="sim-pref-row" style="flex-direction:column;align-items:stretch;gap:8px">
          <div class="sim-pref-title">主题颜色（实时联动网页）</div>
          <div class="palette-dots">
            ${[
              ["default", "#3482ff"],
              ["sapphire", "#244675"],
              ["green", "#2e9e44"],
              ["purple", "#7254d8"],
              ["sakura", "#e45d7b"],
              ["orange", "#eb7c15"],
              ["teal", "#0c9488"],
              ["bluegrey", "#577487"],
            ]
              .map(
                ([id, hex]) =>
                  `<button type="button" class="palette-dot${themeState.accent === id ? " is-active" : ""}" style="background:${hex}" data-sync-accent="${id}" aria-label="${id}"></button>`,
              )
              .join("")}
          </div>
        </div>
      </div>

      <div class="sim-pref-group">
        <button type="button" class="sim-pref-row" data-cycle-top-style>
          <div class="sim-pref-left"><div><div class="sim-pref-title">顶栏样式</div><div class="sim-pref-sub">点击循环切换</div></div></div>
          <span class="sim-pref-val" style="color:var(--primary);font-weight:600">${topLabel} ↕</span>
        </button>
        <button type="button" class="sim-pref-row" data-cycle-bottom-style>
          <div class="sim-pref-left"><div><div class="sim-pref-title">底栏样式</div><div class="sim-pref-sub">支持液态玻璃拖拽阻尼动效</div></div></div>
          <span class="sim-pref-val" style="color:var(--primary);font-weight:600">${bottomLabel} ↕</span>
        </button>
        <div class="sim-pref-row">
          <div class="sim-pref-left"><div><div class="sim-pref-title">栏背景模糊</div><div class="sim-pref-sub">Android 13+ AGSL 渐进模糊</div></div></div>
          <button type="button" class="miuix-switch" role="switch" aria-checked="${themeState.blur}" data-sync-theme="blur" aria-label="栏背景模糊"></button>
        </div>
      </div>
    `;
  }

  function renderMcpPage() {
    const endpoint = state.mcpAllowLan ? "http://100.88.12.4:18080/mcp" : "http://127.0.0.1:18080/mcp";
    return `
      <div class="sim-large-title">${i18n.t("sim.mcp")}</div>
      <div class="sim-pref-group">
        <div class="sim-pref-row">
          <div class="sim-pref-left"><div><div class="sim-pref-title">启用只读 MCP 服务</div><div class="sim-pref-sub">${state.mcpRunning ? `运行中 · ${endpoint}` : "已停止"}</div></div></div>
          <button type="button" class="miuix-switch" role="switch" aria-checked="${state.mcpRunning}" data-sim-toggle="mcpRunning" aria-label="启用 MCP"></button>
        </div>
        <div class="sim-pref-row">
          <div class="sim-pref-left"><div><div class="sim-pref-title">允许局域网 / Tailscale</div><div class="sim-pref-sub">支持通过虚拟组网连接外部 AI 客户端</div></div></div>
          <button type="button" class="miuix-switch" role="switch" aria-checked="${state.mcpAllowLan}" data-sim-toggle="mcpAllowLan" aria-label="允许局域网"></button>
        </div>
      </div>
      <div class="sim-pref-group" style="padding:14px">
        <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:8px">
          <span style="font-size:12px;font-weight:700;color:var(--primary)">Streamable HTTP 连接配置</span>
          <button type="button" class="mini-bar-pill is-active" data-copy-mcp>复制 JSON</button>
        </div>
        <pre class="mini-code-pill" style="margin:0;white-space:pre-wrap">{
  "mcpServers": {
    "c001apk": {
      "url": "${endpoint}",
      "headers": { "Authorization": "Bearer <your-token>" }
    }
  }
}</pre>
      </div>
    `;
  }

  function renderAboutPage() {
    return `
      <div class="sim-about-screen">
        <img src="assets/favicon.svg" alt="c001apk" style="width:72px;height:72px;border-radius:20px;margin-bottom:12px;box-shadow:0 12px 28px rgba(36,70,117,.3)">
        <div style="font-size:28px;font-weight:800;letter-spacing:-.03em;margin-bottom:2px">c001apk</div>
        <div style="font-size:12.5px;color:var(--on-surface-secondary);margin-bottom:22px">v1.10.0 · Miuix OS4</div>
        <div class="sim-pref-group" style="width:100%;background:var(--hero-card-bg);backdrop-filter:var(--glass-blur);text-align:left">
          <div class="sim-pref-row"><div class="sim-pref-title">自动检查更新</div><button type="button" class="miuix-switch" role="switch" aria-checked="true" aria-label="自动检查更新"></button></div>
          <div class="sim-pref-row"><div class="sim-pref-title">项目主页</div><span class="sim-pref-val">KiritoXDone/c001apk</span></div>
          <div class="sim-pref-row"><div class="sim-pref-title">开源许可证</div><span class="sim-pref-val">GNU AGPL v3</span></div>
        </div>
      </div>
    `;
  }

  function renderDetailBody(post, layoutMode = "phone") {
    const totalVotes = post.poll
      ? post.poll.options.reduce((sum, o, idx) => sum + o.votes + (state.votedOption === idx ? 1 : 0), 0)
      : 0;

    const articleCol = `
      <div class="sim-feed-card" style="cursor:default">
        <div class="sim-feed-author">
          <div class="sim-avatar" style="background:${post.avatarBg}">${post.avatarText}</div>
          <div class="sim-author-meta">
            <div class="sim-author-name">${post.author}</div>
            <div class="sim-author-sub">${post.time} · ${post.location} · ${post.device}</div>
          </div>
          ${post.edited ? `<button type="button" class="sim-edited-badge" data-open-history="${post.id}">已编辑</button>` : ""}
        </div>
        ${post.title ? `<div class="sim-feed-title" style="font-size:16px">${post.title}</div>` : ""}
        ${
          state.enableAiSummary
            ? `<div class="sim-ai-card">
                <div class="sim-ai-head">
                  <span class="sim-ai-title">${ICONS.sparkle.replace('viewBox="0 0 24 24"', 'viewBox="0 0 24 24" width="14" height="14"')} AI 总结</span>
                  <span class="sim-ai-model">${post.aiModel}</span>
                </div>
                <div class="sim-ai-text" data-ai-stream-target="${post.id}">${post.aiSummary}</div>
                <div class="sim-ai-foot">
                  <span>摘要由 AI 生成，仅供参考</span>
                  <button type="button" class="sim-ai-replay" data-replay-ai="${post.id}">重播流式生成 ↻</button>
                </div>
              </div>`
            : ""
        }
        ${post.bodyBlocks
          .map((blk) => {
            if (blk.type === "h") return `<div style="font-size:14.5px;font-weight:750;margin:10px 0 5px">${blk.text}</div>`;
            if (blk.type === "code")
              return `<pre class="mini-code-pill" style="padding:10px 12px;border-radius:12px;background:var(--surface-container-high);margin:8px 0">${blk.text}</pre>`;
            return `<p style="margin:0 0 8px;font-size:13px;line-height:1.65">${blk.text}</p>`;
          })
          .join("")}
        ${
          post.photos.length > 1
            ? `<div class="sim-photo-grid" style="margin-top:8px">
                ${post.photos
                  .map(
                    (ph) => `
                  <div class="sim-photo-tile" style="background:${ph.bg}" data-view-photo-bg="${ph.bg}" data-view-photo-title="${ph.label}" data-view-photo-live="${ph.live ? "1" : "0"}">
                    ${ph.live ? `<span class="sim-photo-live">LIVE</span>` : ""}
                    ${ph.hdr ? `<span class="sim-photo-badge">HDR</span>` : ""}
                  </div>`,
                  )
                  .join("")}
              </div>`
            : ""
        }
        ${
          post.poll
            ? `<div class="sim-poll-card">
                <div class="sim-poll-title">📊 ${post.poll.title}</div>
                ${post.poll.options
                  .map((o, idx) => {
                    const count = o.votes + (state.votedOption === idx ? 1 : 0);
                    const pct = state.votedOption !== null ? Math.round((count / totalVotes) * 100) : 0;
                    return `
                    <button type="button" class="sim-poll-opt" data-vote-opt="${idx}">
                      <div class="sim-poll-bar" style="width:${pct}%"></div>
                      <span>${state.votedOption === idx ? "✓ " : ""}${o.label}</span>
                      <span class="tabular-nums" style="font-weight:700;color:var(--primary)">${state.votedOption !== null ? `${pct}%` : "投票"}</span>
                    </button>`;
                  })
                  .join("")}
              </div>`
            : ""
        }
      </div>`;

    const commentsCol = `
      <div style="display:flex;align-items:center;justify-content:space-between;margin:6px 4px 10px;font-size:12.5px">
        <span style="font-weight:700">评论 (${post.replies})</span>
        <span style="color:var(--primary);font-weight:600">默认 · 最新 · 热门</span>
      </div>
      ${
        state.foldCoinReplies && !state.coinRepliesExpanded
          ? `<button type="button" class="sim-coin-fold" data-expand-coin>
              <span>🪙 已自动折叠 3 条酷币表情评论</span>
              <span style="color:var(--primary);font-weight:650">展开</span>
            </button>`
          : state.foldCoinReplies
            ? `<div class="sim-comment-card" style="font-size:12px;color:var(--on-surface-secondary)">🪙 酷友A、酷友B、酷友C 发送了 [酷币] · <button type="button" style="color:var(--primary);font-weight:600" data-expand-coin>收起</button></div>`
            : ""
      }
      ${post.comments
        .map(
          (c) => `
        <div class="sim-comment-card">
          <div class="sim-feed-author" style="margin-bottom:6px">
            <div class="sim-avatar" style="width:28px;height:28px;font-size:11px;background:${c.bg}">${c.user[0]}</div>
            <div class="sim-author-meta">
              <div class="sim-author-name" style="font-size:12.5px">${c.user}</div>
              <div class="sim-author-sub">${c.time}</div>
            </div>
            <span style="font-size:11px;color:var(--on-surface-tertiary)">♡ ${c.likes}</span>
          </div>
          <div style="font-size:12.5px;line-height:1.55;margin-bottom:${c.sub.length ? "8px" : "0"}">${c.text}</div>
          ${
            c.sub.length
              ? `<div class="sim-highlight-reply" style="margin-bottom:0">${c.sub.map((s) => `<b>${s.user}</b> 回复：${s.text}`).join("<br>")}</div>`
              : ""
          }
        </div>`,
        )
        .join("")}
    `;

    if (layoutMode === "split") {
      return `
        <div class="sim-detail-columns">
          <div class="sim-detail-col">${articleCol}</div>
          <div class="sim-detail-col">${commentsCol}</div>
        </div>`;
    }
    if (layoutMode === "single") {
      return `
        <div class="sim-detail-single">
          <div class="sim-detail-inner">${articleCol}${commentsCol}</div>
        </div>`;
    }
    return `<div class="sim-scroll is-detail-scroll">${articleCol}${commentsCol}</div>`;
  }

  function render() {
    const isHome = state.mainPage === "home";
    const isSubSetting = isSettingsPage();
    const isTablet = state.formFactor === "tablet";
    const isTabletSettings = isTablet && isSubSetting;
    const isTabletSplit = isTablet && !isTabletSettings && state.tabletDetailMode === "split";
    const activePost = FEED_POSTS.find((p) => p.id === state.activePostId) || FEED_POSTS[0];
    const pageTitle = {
      home: i18n.t("sim.home"),
      follow: i18n.t("sim.follow"),
      me: i18n.t("sim.me"),
      settings: "",
      appearance: "",
      mcp: "",
      about: "",
    }[state.mainPage];

    const homeTabs = [
      { id: "app", label: i18n.t("sim.tabApps") },
      { id: "feed", label: i18n.t("sim.tabFeed") },
      { id: "hot", label: i18n.t("sim.tabHot") },
      { id: "topic", label: i18n.t("sim.tabTopic") },
      { id: "tech", label: i18n.t("sim.tabTech") },
      { id: "coolpic", label: i18n.t("sim.tabCoolpic") },
    ];

    const navItems = [
      { id: "home", label: i18n.t("sim.home"), icon: ICONS.home },
      { id: "follow", label: i18n.t("sim.follow"), icon: ICONS.follow },
      { id: "me", label: i18n.t("sim.me"), icon: ICONS.me },
    ];

    const isTechLayout = isHome && state.homeTab === "tech";
    const rightPaneTitle = isTabletSettings
      ? ""
      : isTabletSplit
        ? `${i18n.t("sim.article")} · ${i18n.t("studio.tabletSplit")}`
        : i18n.t("sim.article");

    screen.innerHTML = `
      <div class="sim-status-bar">
        <span class="tabular-nums">4:18</span>
        <div class="sim-camera-dot" aria-hidden="true"></div>
        <div class="sim-status-right"><span>5G</span><span>▮▮▮</span></div>
      </div>

      <div class="sim-workspace">
        <aside class="sim-rail" aria-label="宽屏侧栏导航">
          ${navItems
            .map(
              (item) => `
            <button type="button" class="sim-rail-item${state.mainPage === item.id ? " is-active" : ""}" data-sim-nav-page="${item.id}">
              ${item.icon}<span>${item.label}</span>
            </button>`,
            )
            .join("")}
          <div class="sim-rail-spacer"></div>
          <button type="button" class="sim-rail-item" data-open-search aria-label="搜索">${ICONS.search}<span>搜索</span></button>
          <button type="button" class="sim-rail-item${isSubSetting ? " is-active" : ""}" data-sim-nav-page="settings" aria-label="设置">${ICONS.settings}<span>${i18n.t("sim.settings")}</span></button>
        </aside>

        <div class="sim-panes">
          <div class="sim-main-pane">
            <div class="sim-topbar-wrap ${state.mainPage === "about" && !isTablet ? "" : themeState.blur ? "has-progressive-blur" : "is-solid-top"}${state.titleCollapsed && isHome ? " is-title-collapsed" : ""}" id="sim-topbar">
              <div class="sim-title-row">
                <div class="sim-top-left">
                  ${
                    isSubSetting && !isTablet
                      ? `<button type="button" class="sim-top-icon-btn" data-sim-back aria-label="返回">${ICONS.back}</button>`
                      : ""
                  }
                </div>
                <span class="sim-top-title">${pageTitle}</span>
                <div class="sim-top-right">
                  ${
                    state.mainPage === "me"
                      ? `<button type="button" class="sim-top-icon-btn" data-sim-nav-page="settings" aria-label="设置">${ICONS.settings}</button>`
                      : state.mainPage === "settings"
                        ? `<button type="button" class="sim-top-icon-btn" data-open-search aria-label="搜索设置">${ICONS.search}</button>`
                        : isHome && state.bottomBarStyle !== "os4" && state.bottomBarStyle !== "liquid_glass"
                          ? `<button type="button" class="sim-top-icon-btn" data-open-search aria-label="搜索">${ICONS.search}</button>`
                          : ""
                  }
                </div>
              </div>
              ${
                isHome
                  ? `<div class="sim-tabs-track" id="sim-tabs-track">
                      <div class="sim-tabs-indicator" id="sim-tabs-indicator"></div>
                      ${homeTabs
                        .map(
                          (tab) =>
                            `<button type="button" class="sim-tab-btn${state.homeTab === tab.id ? " is-active" : ""}" data-pill-item data-home-tab="${tab.id}">${tab.label}</button>`,
                        )
                        .join("")}
                    </div>`
                  : ""
              }
            </div>

            ${
              isTechLayout
                ? renderTechTab()
                : `<div class="sim-scroll${isHome ? "" : " no-tabs"}" id="sim-main-scroll">${renderMainScrollContent()}</div>`
            }

            ${
              !isSubSetting
                ? `<div class="sim-bottom-bar-host">
                    <div class="sim-nav-capsule" id="sim-bottom-capsule">
                      <div class="sim-nav-indicator" id="sim-bottom-indicator"></div>
                      ${navItems
                        .map(
                          (item) => `
                        <button type="button" class="sim-nav-btn${state.mainPage === item.id ? " is-active" : ""}" data-pill-item data-sim-nav-page="${item.id}">
                          ${item.icon}<span>${item.label}</span>
                        </button>`,
                        )
                        .join("")}
                    </div>
                    <button type="button" class="sim-search-fab" data-open-search aria-label="搜索">${ICONS.search}</button>
                  </div>`
                : ""
            }
          </div>

          <!-- Wide-Screen Detail / Settings Right Pane (Tablet Mode) -->
          <div class="sim-split-detail">
            ${
              isTabletSettings
                ? renderTabletSettingsDetail()
                : `
                  <div class="sim-topbar-wrap ${themeState.blur ? "has-progressive-blur" : "is-solid-top"}">
                    <div class="sim-title-row">
                      <div class="sim-top-left">
                        ${
                          isTabletSplit
                            ? `<button type="button" class="sim-top-icon-btn" data-tablet-mode-toggle="browse" aria-label="返回列表">${ICONS.back}</button>`
                            : ""
                        }
                      </div>
                      <span class="sim-top-title">${rightPaneTitle}</span>
                      <div class="sim-top-right">
                        ${
                          isTabletSplit
                            ? ""
                            : `<button type="button" class="sim-top-pill-btn" data-tablet-mode-toggle="split">${ICONS.splitPane}<span>${i18n.t("sim.splitRead")}</span></button>`
                        }
                        <button type="button" class="sim-top-icon-btn" data-open-post-menu="${activePost.id}" aria-label="更多操作">${ICONS.more}</button>
                      </div>
                    </div>
                  </div>
                  ${renderDetailBody(activePost, isTabletSplit ? "split" : "single")}
                `
            }
          </div>
        </div>
      </div>

      <!-- Phone Shared-Element Card Expansion Detail Overlay -->
      <div class="sim-detail-overlay${state.detailOpen && state.formFactor === "phone" ? " is-open" : ""}" id="sim-detail-overlay">
        <div class="sim-topbar-wrap ${themeState.blur ? "has-progressive-blur" : "is-solid-top"}">
          <div class="sim-title-row">
            <div class="sim-top-left">
              <button type="button" class="sim-top-icon-btn" data-close-detail aria-label="返回">${ICONS.back}</button>
            </div>
            <span class="sim-top-title">${i18n.t("sim.article")}</span>
            <div class="sim-top-right">
              <button type="button" class="sim-top-icon-btn" data-open-post-menu="${activePost.id}" aria-label="更多操作">${ICONS.more}</button>
            </div>
          </div>
        </div>
        ${renderDetailBody(activePost, "phone")}
      </div>

      <!-- In-device Sheet Modal (Ratings / Search / History / Post Glass Menu) -->
      <div class="sim-modal-backdrop" id="sim-modal-backdrop">
        <div class="sim-sheet" id="sim-modal-sheet"></div>
      </div>

      <!-- In-device Fullscreen Image Viewer -->
      <div class="sim-image-viewer" id="sim-image-viewer">
        <div class="sim-viewer-art" id="sim-viewer-art"></div>
        <div class="sim-viewer-bar">
          <span id="sim-viewer-caption">4K 原图</span>
          <div style="display:flex;gap:8px">
            <button type="button" class="mini-bar-pill" style="background:rgba(255,255,255,.16);color:#fff;border:none" id="sim-viewer-zoom-btn">双指缩放 1.4x</button>
            <button type="button" class="mini-bar-pill" style="background:rgba(255,255,255,.16);color:#fff;border:none" id="sim-viewer-close-btn">关闭</button>
          </div>
        </div>
      </div>

      <div class="sim-home-indicator" aria-hidden="true"></div>
    `;

    applyShellAttrs();
    bindInteractiveHandlers();
    initPillTrackers();
  }

  function initPillTrackers() {
    const tabTrack = document.getElementById("sim-tabs-track");
    const tabInd = document.getElementById("sim-tabs-indicator");
    if (tabTrack && tabInd) {
      tabPillTracker = new SpringPillTracker(tabTrack, tabInd);
      const activeTab = tabTrack.querySelector(".sim-tab-btn.is-active");
      requestAnimationFrame(() => tabPillTracker.moveTo(activeTab, true));
    }

    const bottomCapsule = document.getElementById("sim-bottom-capsule");
    const bottomInd = document.getElementById("sim-bottom-indicator");
    if (bottomCapsule && bottomInd) {
      const canDrag = state.bottomBarStyle === "liquid_glass" || state.bottomBarStyle === "os4";
      bottomPillTracker = new SpringPillTracker(bottomCapsule, bottomInd, {
        draggable: canDrag,
        onSelect: (el) => {
          const next = el.dataset.simNavPage;
          if (next && next !== state.mainPage) {
            state.mainPage = next;
            state.titleCollapsed = false;
            render();
          }
        },
      });
      const activeBtn = bottomCapsule.querySelector(".sim-nav-btn.is-active");
      requestAnimationFrame(() => bottomPillTracker.moveTo(activeBtn, true));
    }
  }

  function streamAiSummary(postId) {
    if (state.aiStreamTimer) clearInterval(state.aiStreamTimer);
    const post = FEED_POSTS.find((p) => p.id === postId);
    const targets = screen.querySelectorAll(`[data-ai-stream-target="${postId}"]`);
    if (!post || !targets.length) return;
    const full = post.aiSummary;
    let i = 0;
    targets.forEach((el) => (el.textContent = ""));
    state.aiStreamTimer = setInterval(() => {
      i += 3;
      const chunk = full.slice(0, i);
      targets.forEach((el) => (el.textContent = chunk));
      if (i >= full.length) {
        clearInterval(state.aiStreamTimer);
        state.aiStreamTimer = null;
      }
    }, 24);
  }

  function openSheet(html) {
    const backdrop = document.getElementById("sim-modal-backdrop");
    const sheet = document.getElementById("sim-modal-sheet");
    if (!backdrop || !sheet) return;
    sheet.innerHTML = html;
    backdrop.classList.add("is-open");
    backdrop.onclick = (e) => {
      if (e.target === backdrop) backdrop.classList.remove("is-open");
    };
    sheet.querySelector("[data-close-sheet]")?.addEventListener("click", () => {
      backdrop.classList.remove("is-open");
    });
  }

  function openRatingSheet(cat, idx, ownerMode = false) {
    const dev = (TECH_CATALOG[cat] || TECH_CATALOG.hot)[idx];
    if (!dev) return;
    const score = ownerMode ? dev.ownerScore : dev.score;
    const dist = ownerMode ? dev.ownerDist : dev.dist;
    openSheet(`
      <div class="sim-sheet-head">
        <div>
          <div class="sim-sheet-title">${dev.name} · 评分详情</div>
          <div style="font-size:11.5px;color:var(--on-surface-tertiary)">${dev.heat} · ${dev.discuss}</div>
        </div>
        <button type="button" class="mini-bar-pill" data-close-sheet>完成</button>
      </div>
      <div class="popup-segmented" style="grid-template-columns:1fr 1fr;margin-bottom:14px">
        <button type="button" class="${!ownerMode ? "is-active" : ""}" data-rating-mode="all">全部用户</button>
        <button type="button" class="${ownerMode ? "is-active" : ""}" data-rating-mode="owner">认证机主</button>
      </div>
      <div style="display:flex;align-items:center;gap:16px;margin-bottom:14px">
        <div style="text-align:center;min-width:68px">
          <div style="font-size:34px;font-weight:800;color:var(--primary);line-height:1" class="tabular-nums">${score}</div>
          <div style="font-size:11px;color:var(--on-surface-tertiary);margin-top:4px">${ownerMode ? "机主均分" : "综合评分"}</div>
        </div>
        <div class="mini-score-bars" style="flex:1">
          ${[5, 4, 3, 2, 1]
            .map(
              (star, i) => `
            <div class="mini-score-row">
              <span>${star} 星</span>
              <div class="mini-score-track"><div class="mini-score-fill" style="width:${dist[i]}%"></div></div>
              <span class="tabular-nums">${dist[i]}%</span>
            </div>`,
            )
            .join("")}
        </div>
      </div>
    `);
    document.querySelectorAll("[data-rating-mode]").forEach((btn) => {
      btn.addEventListener("click", () => {
        openRatingSheet(cat, idx, btn.dataset.ratingMode === "owner");
      });
    });
  }

  function openSearchSheet() {
    openSheet(`
      <div class="sim-sheet-head">
        <div class="sim-sheet-title">搜索动态、数码与设置</div>
        <button type="button" class="mini-bar-pill" data-close-sheet>取消</button>
      </div>
      <input type="search" id="sim-search-input" placeholder="输入关键词，如：OS4、小米18、MCP、黄山…" style="width:100%;height:40px;padding:0 14px;border-radius:99px;border:1px solid var(--card-border);background:var(--surface-container-high);margin-bottom:12px;font-size:13px">
      <div id="sim-search-results" style="display:flex;flex-direction:column;gap:8px"></div>
    `);
    const input = document.getElementById("sim-search-input");
    const results = document.getElementById("sim-search-results");
    const items = [
      { label: "【酷周报•2652】红米 Note 18 / AI 总结", action: () => openPost("kuzhoubao") },
      { label: "黄山冬雪云海 HDR & 实况样张", action: () => openPost("huangshan") },
      { label: "小米 18 · 评分详情 (9.4)", action: () => { state.mainPage = "home"; state.homeTab = "tech"; render(); openRatingSheet("hot", 0, false); } },
      { label: "设置 → 外观（OS4 / 液态玻璃 / 主题色）", action: () => { state.mainPage = "appearance"; state.tabletSettingsPane = "appearance"; render(); } },
      { label: "设置 → MCP 服务（Streamable HTTP）", action: () => { state.mainPage = "mcp"; state.tabletSettingsPane = "mcp"; render(); } },
    ];
    const renderList = (q) => {
      const filtered = items.filter((it) => !q || it.label.toLowerCase().includes(q.toLowerCase()));
      results.innerHTML = filtered
        .map((it, idx) => `<button type="button" class="popup-menu-item" style="background:var(--surface-container-high)" data-sr-idx="${idx}">${it.label}</button>`)
        .join("") || `<div style="font-size:12.5px;color:var(--on-surface-tertiary);padding:8px">无匹配结果</div>`;
      results.querySelectorAll("[data-sr-idx]").forEach((btn) => {
        btn.addEventListener("click", () => {
          document.getElementById("sim-modal-backdrop")?.classList.remove("is-open");
          filtered[Number(btn.dataset.srIdx)].action();
        });
      });
    };
    renderList("");
    input?.focus();
    input?.addEventListener("input", () => renderList(input.value));
  }

  function openPost(postId, sourceCardEl = null) {
    state.activePostId = postId;
    if (state.formFactor === "tablet") {
      render();
      streamAiSummary(postId);
      return;
    }
    state.detailOpen = true;
    render();
    const overlay = document.getElementById("sim-detail-overlay");
    if (sourceCardEl && overlay) {
      // FLIP Card Expansion feel (matching FeedCardExpansion)
      const sRect = screen.getBoundingClientRect();
      const cRect = sourceCardEl.getBoundingClientRect();
      const dx = cRect.left - sRect.left;
      const dy = cRect.top - sRect.top;
      const sx = Math.max(0.75, cRect.width / sRect.width);
      const sy = Math.max(0.35, cRect.height / sRect.height);
      overlay.style.transition = "none";
      overlay.style.transformOrigin = "top left";
      overlay.style.transform = `translate3d(${dx}px, ${dy}px, 0) scale(${sx}, ${sy})`;
      overlay.style.borderRadius = "20px";
      requestAnimationFrame(() => {
        overlay.style.transition = "transform 0.42s cubic-bezier(0.22, 1, 0.36, 1), border-radius 0.36s ease, opacity 0.25s ease";
        overlay.style.transform = "translate3d(0, 0, 0) scale(1, 1)";
        overlay.style.borderRadius = "0px";
      });
    }
    streamAiSummary(postId);
  }

  function bindInteractiveHandlers() {
    // Scroll-linked title collapse (v1.9.0 "滚动时仅固定分类栏")
    const mainScroll = document.getElementById("sim-main-scroll");
    const topbar = document.getElementById("sim-topbar");
    if (mainScroll && topbar && state.mainPage === "home") {
      mainScroll.addEventListener(
        "scroll",
        () => {
          const shouldCollapse = mainScroll.scrollTop > 38;
          if (shouldCollapse !== state.titleCollapsed) {
            state.titleCollapsed = shouldCollapse;
            topbar.classList.toggle("is-title-collapsed", shouldCollapse);
          }
        },
        { passive: true },
      );
    }

    // Home category tabs
    screen.querySelectorAll("[data-home-tab]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const next = btn.dataset.homeTab;
        if (next === state.homeTab) {
          document.getElementById("sim-main-scroll")?.scrollTo({ top: 0, behavior: "smooth" });
          return;
        }
        tabPillTracker?.moveTo(btn);
        state.homeTab = next;
        state.titleCollapsed = false;
        setTimeout(() => render(), 130);
      });
    });

    // Quick channel tab jumps
    screen.querySelectorAll("[data-sim-tab-quick]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.homeTab = btn.dataset.simTabQuick;
        state.titleCollapsed = false;
        render();
      });
    });

    // Main nav pages (Home / Follow / Me / Settings / Appearance / MCP / About)
    screen.querySelectorAll("[data-sim-nav-page]").forEach((btn) => {
      btn.addEventListener("click", () => {
        if (bottomPillTracker?.dragMoved) return;
        const next = btn.dataset.simNavPage;
        if (state.formFactor === "tablet") {
          state.tabletDetailMode = "browse";
          if (["appearance", "mcp", "about"].includes(next)) {
            state.tabletSettingsPane = next;
          }
        }
        if (next === state.mainPage && !state.detailOpen && state.formFactor !== "tablet") return;
        state.detailOpen = false;
        state.mainPage = next;
        state.titleCollapsed = false;
        render();
      });
    });

    // Tablet Settings category selection
    screen.querySelectorAll("[data-tablet-settings-pane]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.tabletSettingsPane = btn.dataset.tabletSettingsPane;
        render();
      });
    });

    // In-device Tablet reading mode toggle (Browse List+Detail <-> Full Split-Pane Reading)
    screen.querySelectorAll("[data-tablet-mode-toggle]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.tabletDetailMode = btn.dataset.tabletModeToggle;
        render();
        setTimeout(() => tabPillTracker?.remeasure(), 120);
      });
    });

    // Back in Settings subpages
    screen.querySelector("[data-sim-back]")?.addEventListener("click", () => {
      state.mainPage = state.mainPage === "settings" ? "me" : "settings";
      render();
    });

    // Banner carousel click
    screen.querySelector("[data-next-banner]")?.addEventListener("click", () => {
      state.bannerIdx = (state.bannerIdx + 1) % 2;
      render();
    });

    // Feed card open -> FLIP Card Expansion
    screen.querySelectorAll("[data-open-post]").forEach((el) => {
      el.addEventListener("click", (e) => {
        if (e.target.closest("[data-like-post], [data-view-photo-bg]")) return;
        openPost(el.dataset.openPost, el);
      });
    });

    // Close phone detail overlay
    screen.querySelector("[data-close-detail]")?.addEventListener("click", () => {
      state.detailOpen = false;
      render();
    });

    // Like post button
    screen.querySelectorAll("[data-like-post]").forEach((btn) => {
      btn.addEventListener("click", (e) => {
        e.stopPropagation();
        const id = btn.dataset.likePost;
        if (state.likedPosts.has(id)) state.likedPosts.delete(id);
        else state.likedPosts.add(id);
        render();
      });
    });

    // Photo click -> Fullscreen Image Viewer inside device
    screen.querySelectorAll("[data-view-photo-bg]").forEach((tile) => {
      tile.addEventListener("click", (e) => {
        e.stopPropagation();
        const viewer = document.getElementById("sim-image-viewer");
        const art = document.getElementById("sim-viewer-art");
        const cap = document.getElementById("sim-viewer-caption");
        if (!viewer || !art) return;
        art.style.background = tile.dataset.viewPhotoBg;
        art.innerHTML = tile.dataset.viewPhotoLive === "1"
          ? `<span class="sim-photo-live" style="left:12px;top:12px;font-size:11px;padding:3px 9px">● LIVE 实况静音播放中</span>`
          : "";
        if (cap) cap.textContent = tile.dataset.viewPhotoTitle || "原图预览";
        viewer.classList.remove("is-zoomed");
        viewer.classList.add("is-open");
      });
    });

    const viewer = document.getElementById("sim-image-viewer");
    document.getElementById("sim-viewer-zoom-btn")?.addEventListener("click", () => {
      viewer?.classList.toggle("is-zoomed");
    });
    document.getElementById("sim-viewer-close-btn")?.addEventListener("click", () => {
      viewer?.classList.remove("is-open", "is-zoomed");
    });
    document.getElementById("sim-viewer-art")?.addEventListener("click", () => {
      viewer?.classList.toggle("is-zoomed");
    });

    // Tech category sidebar & ratings
    screen.querySelectorAll("[data-tech-cat]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.techCat = btn.dataset.techCat;
        render();
      });
    });
    screen.querySelectorAll("[data-open-rating]").forEach((card) => {
      card.addEventListener("click", () => {
        const [cat, idx] = card.dataset.openRating.split(":");
        openRatingSheet(cat, Number(idx), false);
      });
    });

    // Follow filter
    screen.querySelectorAll("[data-follow-filter]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.followFilter = btn.dataset.followFilter;
        render();
      });
    });

    // Local/cloud collection toggle
    screen.querySelector("[data-toggle-collection-mode]")?.addEventListener("click", () => {
      state.localCollectionMode = state.localCollectionMode === "local" ? "cloud" : "local";
      render();
    });

    // Interactive Poll voting
    screen.querySelectorAll("[data-vote-opt]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.votedOption = Number(btn.dataset.voteOpt);
        render();
        onToast?.("投票成功，票数分布已更新");
      });
    });

    // Expand/collapse folded coin replies
    screen.querySelectorAll("[data-expand-coin]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.coinRepliesExpanded = !state.coinRepliesExpanded;
        render();
      });
    });

    // Replay AI stream
    screen.querySelectorAll("[data-replay-ai]").forEach((btn) => {
      btn.addEventListener("click", () => streamAiSummary(btn.dataset.replayAi));
    });

    // Edit History sheet
    screen.querySelectorAll("[data-open-history]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const post = FEED_POSTS.find((p) => p.id === btn.dataset.openHistory);
        if (!post?.revisions) return;
        openSheet(`
          <div class="sim-sheet-head">
            <div class="sim-sheet-title">编辑历史 (v1.9.0)</div>
            <button type="button" class="mini-bar-pill" data-close-sheet>关闭</button>
          </div>
          ${post.revisions
            .map(
              (r) => `
            <div class="sim-comment-card" style="background:var(--surface-container-high)">
              <div style="font-size:12px;font-weight:700;color:var(--primary);margin-bottom:4px">${r.time}</div>
              <div style="font-size:12.5px">${r.note}</div>
            </div>`,
            )
            .join("")}
        `);
      });
    });

    // OS4 Post More menu
    screen.querySelectorAll("[data-open-post-menu]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const id = btn.dataset.openPostMenu;
        const isBm = state.bookmarkedPosts.has(id);
        openSheet(`
          <div class="sim-sheet-head">
            <div class="sim-sheet-title">OS4 玻璃菜单操作</div>
            <button type="button" class="mini-bar-pill" data-close-sheet>关闭</button>
          </div>
          <div style="display:flex;flex-direction:column;gap:6px">
            <button type="button" class="popup-menu-item" style="background:var(--surface-container-high)" data-act="bm">${isBm ? "✓ 已加入本地收藏" : "☆ 本地收藏此动态"}</button>
            <button type="button" class="popup-menu-item" style="background:var(--surface-container-high)" data-act="md">导出 Markdown / 离线 HTML</button>
            <button type="button" class="popup-menu-item" style="background:var(--surface-container-high)" data-act="links">复制正文链接</button>
          </div>
        `);
        document.querySelectorAll("[data-act]").forEach((a) => {
          a.addEventListener("click", () => {
            document.getElementById("sim-modal-backdrop")?.classList.remove("is-open");
            if (a.dataset.act === "bm") {
              if (state.bookmarkedPosts.has(id)) state.bookmarkedPosts.delete(id);
              else state.bookmarkedPosts.add(id);
              onToast?.(state.bookmarkedPosts.has(id) ? "已保存到本地收藏" : "已取消本地收藏");
            } else if (a.dataset.act === "md") {
              onToast?.("已生成 Markdown 离线文档");
            } else {
              onToast?.("已提取正文中的所有链接");
            }
          });
        });
      });
    });

    // Search trigger
    screen.querySelectorAll("[data-open-search]").forEach((btn) => {
      btn.addEventListener("click", openSearchSheet);
    });

    // Simulator toggles
    screen.querySelectorAll("[data-sim-toggle]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const key = btn.dataset.simToggle;
        state[key] = !state[key];
        render();
      });
    });

    // Live-wired theme controls inside simulator -> syncs ENTIRE webpage!
    screen.querySelectorAll("[data-sync-theme]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const k = btn.dataset.syncTheme;
        if (k === "dark") onThemeChange({ theme: themeState.theme === "dark" ? "light" : "dark" });
        if (k === "pureBlack") onThemeChange({ theme: "dark", pureBlack: !themeState.pureBlack });
        if (k === "blur") onThemeChange({ blur: !themeState.blur });
      });
    });
    screen.querySelectorAll("[data-sync-accent]").forEach((btn) => {
      btn.addEventListener("click", () => onThemeChange({ accent: btn.dataset.syncAccent }));
    });
    screen.querySelector("[data-cycle-top-style]")?.addEventListener("click", () => {
      const order = ["os4", "classic_contour", "classic"];
      state.topBarStyle = order[(order.indexOf(state.topBarStyle) + 1) % order.length];
      render();
    });
    screen.querySelector("[data-cycle-bottom-style]")?.addEventListener("click", () => {
      const order = ["os4", "liquid_glass", "floating", "classic"];
      state.bottomBarStyle = order[(order.indexOf(state.bottomBarStyle) + 1) % order.length];
      render();
    });
    screen.querySelector("[data-cycle-lang]")?.addEventListener("click", () => {
      const codes = ["zh-CN", "zh-TW", "en", "ja", "ko"];
      i18n.setLang(codes[(codes.indexOf(i18n.lang) + 1) % codes.length]);
    });
    screen.querySelector("[data-copy-mcp]")?.addEventListener("click", () => {
      onToast?.("MCP Streamable HTTP 连接配置已复制");
    });
  }

  function closeOverlays() {
    document.getElementById("sim-modal-backdrop")?.classList.remove("is-open");
    document.getElementById("sim-image-viewer")?.classList.remove("is-open", "is-zoomed");
  }

  function scheduleRemeasure() {
    setTimeout(() => {
      tabPillTracker?.remeasure();
      bottomPillTracker?.remeasure();
    }, 360);
    setTimeout(() => {
      tabPillTracker?.remeasure();
      bottomPillTracker?.remeasure();
    }, 760);
  }

  function applyStageScene(scene) {
    closeOverlays();
    state.titleCollapsed = false;

    if (scene === "os4") {
      state.formFactor = "phone";
      state.mainPage = "home";
      state.homeTab = "feed";
      state.detailOpen = false;
      render();
      scheduleRemeasure();
      return;
    }

    if (scene === "reading-article") {
      state.formFactor = "phone";
      state.mainPage = "home";
      state.homeTab = "feed";
      state.activePostId = "kuzhoubao";
      state.detailOpen = true;
      render();
      streamAiSummary("kuzhoubao");
      return;
    }

    if (scene === "reading-tech") {
      state.formFactor = "phone";
      state.mainPage = "home";
      state.homeTab = "tech";
      state.detailOpen = false;
      render();
      scheduleRemeasure();
      openRatingSheet("hot", 0, false);
      return;
    }

    if (scene === "reading-coolpic") {
      state.formFactor = "phone";
      state.mainPage = "home";
      state.homeTab = "coolpic";
      state.detailOpen = false;
      render();
      scheduleRemeasure();
      return;
    }

    if (scene === "tablet-browse") {
      state.formFactor = "tablet";
      state.mainPage = "home";
      state.homeTab = "feed";
      state.detailOpen = false;
      state.tabletDetailMode = "browse";
      render();
      scheduleRemeasure();
      return;
    }

    if (scene === "tablet-split") {
      state.formFactor = "tablet";
      state.mainPage = "home";
      state.detailOpen = false;
      state.tabletDetailMode = "split";
      render();
      scheduleRemeasure();
      return;
    }

    if (scene === "tablet-settings") {
      state.formFactor = "tablet";
      state.mainPage = "settings";
      state.tabletSettingsPane = "appearance";
      state.detailOpen = false;
      state.tabletDetailMode = "browse";
      render();
      scheduleRemeasure();
    }
  }

  // External Stage Control Bindings
  document.querySelectorAll("[data-sim-bottom-ctrl]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.bottomBarStyle = btn.dataset.simBottomCtrl;
      if (state.formFactor === "tablet") state.formFactor = "phone";
      state.detailOpen = false;
      render();
      scheduleRemeasure();
      if (state.bottomBarStyle === "liquid_glass") {
        onToast?.("已切换液态玻璃底栏：按住底部胶囊左右拖动试试！");
      }
    });
  });

  document.querySelectorAll("[data-sim-tablet-mode]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const mode = btn.dataset.simTabletMode;
      if (mode === "settings") {
        applyStageScene("tablet-settings");
      } else if (mode === "split") {
        applyStageScene("tablet-split");
      } else {
        applyStageScene("tablet-browse");
      }
    });
  });

  let lastTabletMorph = false;

  function setContinuousMorph(at) {
    const shouldBeTablet = at >= 0.45;
    if (shouldBeTablet !== lastTabletMorph) {
      lastTabletMorph = shouldBeTablet;
      state.formFactor = shouldBeTablet ? "tablet" : "phone";
      if (shouldBeTablet) {
        state.detailOpen = false;
      } else if (isSettingsPage()) {
        state.mainPage = "home";
      }
      render();
      scheduleRemeasure();
    }
    const splitPane = screen.querySelector(".sim-split-detail");
    if (splitPane && shouldBeTablet) {
      const paneFade = Math.min(1, Math.max(0, (at - 0.45) / 0.22));
      splitPane.style.opacity = paneFade.toFixed(3);
    }
  }

  render();

  return {
    rerender: () => render(),
    applyStageScene,
    setContinuousMorph,
    setBarStyles: ({ top, bottom }) => {
      if (top) state.topBarStyle = top;
      if (bottom) {
        state.bottomBarStyle = bottom;
        state.formFactor = "phone";
      }
      render();
      scheduleRemeasure();
    },
  };
}
