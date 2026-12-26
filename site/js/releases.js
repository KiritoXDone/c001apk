// Live GitHub Releases & Changelog module with instant static fallback.

const REPO = "KiritoXDone/c001apk";

const FALLBACK_RELEASES = {
  stable: {
    tag_name: "v1.9.0",
    name: "c001apk v1.9.0",
    published_at: "2026-12-24T12:00:00Z",
    html_url: `https://github.com/${REPO}/releases/latest`,
    apkUrl: `https://github.com/${REPO}/releases/latest`,
    shaUrl: `https://github.com/${REPO}/releases/latest`,
    sizeText: "~18 MB",
    prerelease: false,
  },
  beta: {
    tag_name: "v1.9.1-beta.2",
    name: "c001apk v1.9.1-beta.2",
    published_at: "2026-12-25T12:00:00Z",
    html_url: `https://github.com/${REPO}/releases`,
    apkUrl: `https://github.com/${REPO}/releases`,
    shaUrl: `https://github.com/${REPO}/releases`,
    sizeText: "~18 MB",
    prerelease: true,
  },
};

export const CHANGELOG_ENTRIES = [
  {
    version: "1.9.0",
    date: "2026-12-24",
    items: [
      "支持浏览问答、关注问题和发布回答，阅读回答时可返回原问题查看全部讨论。",
      "数码详情新增「评分详情」，区分机主与全部用户的评分分布、分项与趋势。",
      "动态新增「编辑历史」与「复制正文链接」；支持本地收藏评论并按时间排序。",
      "首页、话题、数码、酷图等页面默认开启「滚动时仅固定分类栏」，再点当前分类回顶或刷新。",
      "MCP 服务开启局域网访问后支持通过 Tailscale 等虚拟组网连接。",
    ],
  },
  {
    version: "1.8.5",
    date: "2026-12-18",
    items: [
      "设置新增独立「MCP 服务」入口，提供本地只读 Streamable HTTP 服务与调用记录。",
      "新增「启动时自动加载首页动态」、「折叠过长动态」与「自动折叠酷币评论」开关。",
      "新增「禁用 HDR 图片显示」；发帖与私信上传 HEIC/HEIF/AVIF 自动转为兼容 JPEG。",
    ],
  },
  {
    version: "1.8.4",
    date: "2026-12-16",
    items: [
      "更换全新蓝底无穷符号应用图标，支持系统主题图标。",
      "通知分类红点联动未读数；应用更新支持忽略当前或永久忽略更新。",
      "优化长按液态玻璃底栏连续拖动与大图长按就近菜单。",
    ],
  },
  {
    version: "1.8.3",
    date: "2026-12-13",
    items: [
      "重做搜索与设置搜索，采用 Miuix 折叠顶栏与胶囊搜索框。",
      "升级 Miuix 至 0.9.5-rc06，全面优化冷启动、列表滚动与液态玻璃底栏绘制性能。",
    ],
  },
  {
    version: "1.8.1",
    date: "2026-12-05",
    items: [
      "宽屏动态详情左侧展示正文、右侧展示评论，两栏可独立滚动。",
      "「全部关注」新增「最近更新」入口；更新设置新增「检查 Beta 版更新」。",
    ],
  },
  {
    version: "1.8.0",
    date: "2026-12-01",
    items: [
      "窄屏点击动态卡片无缝展开进入详情，返回时与顶栏、底栏流畅衔接。",
      "OS4 与液态玻璃底栏新增独立搜索按钮；重做「我的」与通知页。",
    ],
  },
];

function formatBytes(bytes) {
  if (!bytes || Number.isNaN(bytes)) return "";
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}

function formatDate(iso) {
  if (!iso) return "";
  try {
    return iso.slice(0, 10);
  } catch {
    return "";
  }
}

function parseRelease(rel) {
  const assets = Array.isArray(rel.assets) ? rel.assets : [];
  const apk = assets.find((a) => a.name?.endsWith(".apk"));
  const sha = assets.find((a) => a.name?.endsWith(".sha256"));
  return {
    tag_name: rel.tag_name || "v1.9.0",
    name: rel.name || rel.tag_name,
    published_at: rel.published_at || "",
    html_url: rel.html_url || `https://github.com/${REPO}/releases`,
    apkUrl: apk?.browser_download_url || rel.html_url || `https://github.com/${REPO}/releases/latest`,
    shaUrl: sha?.browser_download_url || rel.html_url || `https://github.com/${REPO}/releases/latest`,
    sizeText: apk?.size ? formatBytes(apk.size) : "arm64-v8a",
    prerelease: Boolean(rel.prerelease),
  };
}

export function initReleases({ onToast }) {
  const data = { ...FALLBACK_RELEASES };
  let activeChannel = "stable";

  const verEl = document.getElementById("release-version");
  const badgeEl = document.getElementById("release-tag-badge");
  const dateEl = document.getElementById("release-date");
  const sizeEl = document.getElementById("release-size");
  const dlBtn = document.getElementById("release-download-btn");
  const shaBtn = document.getElementById("release-sha-btn");
  const heroVerPill = document.getElementById("hero-version-tag");
  const brandVerPill = document.getElementById("brand-version-badge");
  const channelBtns = document.querySelectorAll("[data-channel]");

  function render() {
    const rel = data[activeChannel] || data.stable;
    if (verEl) verEl.textContent = rel.tag_name;
    if (badgeEl) badgeEl.textContent = rel.prerelease ? "Pre-release" : "Latest";
    if (dateEl) dateEl.textContent = formatDate(rel.published_at);
    if (sizeEl) sizeEl.textContent = rel.sizeText;
    if (dlBtn) dlBtn.href = rel.apkUrl;
    if (shaBtn) shaBtn.dataset.shaUrl = rel.shaUrl;
    if (heroVerPill) heroVerPill.textContent = data.stable.tag_name;
    if (brandVerPill) brandVerPill.textContent = data.stable.tag_name;

    channelBtns.forEach((btn) => {
      btn.classList.toggle("is-active", btn.dataset.channel === activeChannel);
    });
  }

  channelBtns.forEach((btn) => {
    btn.addEventListener("click", () => {
      activeChannel = btn.dataset.channel;
      render();
    });
  });

  if (shaBtn) {
    shaBtn.addEventListener("click", async () => {
      const url = shaBtn.dataset.shaUrl || data[activeChannel].shaUrl;
      try {
        await navigator.clipboard.writeText(url);
        onToast?.("SHA-256 校验文件链接已复制");
      } catch {
        window.open(url, "_blank", "noopener");
      }
    });
  }

  // Render Changelog Accordion
  const listEl = document.getElementById("changelog-list");
  if (listEl) {
    listEl.innerHTML = CHANGELOG_ENTRIES.map(
      (entry, idx) => `
      <div class="changelog-item${idx === 0 ? " is-open" : ""}">
        <button class="changelog-trigger" type="button" aria-expanded="${idx === 0}">
          <div>
            <span class="changelog-ver tabular-nums">v${entry.version}</span>
            <span class="changelog-date tabular-nums">${entry.date}</span>
          </div>
          <svg class="changelog-chevron" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <path d="M6 9l6 6 6-6"/>
          </svg>
        </button>
        <div class="changelog-body-wrap">
          <div class="changelog-body">
            <ul>${entry.items.map((it) => `<li>${it}</li>`).join("")}</ul>
          </div>
        </div>
      </div>`,
    ).join("");

    listEl.querySelectorAll(".changelog-trigger").forEach((btn) => {
      btn.addEventListener("click", () => {
        const item = btn.closest(".changelog-item");
        const isOpen = item.classList.toggle("is-open");
        btn.setAttribute("aria-expanded", String(isOpen));
      });
    });
  }

  render();

  // Fetch latest live GitHub Releases asynchronously (non-blocking)
  fetch(`https://api.github.com/repos/${REPO}/releases?per_page=8`, {
    headers: { Accept: "application/vnd.github+json" },
  })
    .then((r) => (r.ok ? r.json() : null))
    .then((releases) => {
      if (!Array.isArray(releases) || !releases.length) return;
      const latestStable = releases.find((r) => !r.prerelease && !r.draft);
      const latestBeta = releases.find((r) => r.prerelease && !r.draft);
      if (latestStable) data.stable = parseRelease(latestStable);
      if (latestBeta) data.beta = parseRelease(latestBeta);
      render();
    })
    .catch(() => {
      // Static fallback already rendered cleanly
    });
}
