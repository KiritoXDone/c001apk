// Live GitHub Releases & Changelog module with instant static fallback.

const REPO = "KiritoXDone/c001apk";

const FALLBACK_STABLE = {
  tag_name: "v1.10.1",
  name: "c001apk v1.10.1",
  published_at: "2026-12-30",
  html_url: `https://github.com/${REPO}/releases/latest`,
  apkUrl: `https://github.com/${REPO}/releases/latest`,
  shaUrl: `https://github.com/${REPO}/releases/latest`,
  sizeText: "APK",
  prerelease: false,
};

const FALLBACK_RELEASES = {
  stable: FALLBACK_STABLE,
  beta: { ...FALLBACK_STABLE },
};

export const CHANGELOG_ENTRIES = [
  {
    version: "1.10.1",
    date: "2026-12-30",
    items: [
      "Miuix 升级至 0.9.5-rc08，修复部分搭载骁龙 8 至尊版的设备在显示玻璃效果时可能闪退的问题。",
      "修复快速连点设置项后玻璃下拉菜单可能无法关闭的问题。",
      "多个对话框叠加时，关闭上层对话框不再意外收起下层输入框的键盘。",
    ],
  },
  {
    version: "1.10.0",
    date: "2026-12-30",
    items: [
      "首页首个标签页与「关注」支持左右滑动切换；动态详情新增右下角悬浮回复按钮选项。",
      "支持为已关注用户设置私密备注，关注、粉丝与本地关注列表新增按昵称、UID 或备注搜索。",
      "新增「下载管理」统一管理并去重 APK 下载任务，支持点击下载中系统通知直达；MCP 服务新增无状态协议支持，数码产品库首屏分帧加载更流畅。",
    ],
  },
  {
    version: "1.9.2",
    date: "2026-12-28",
    items: [
      "修复回复与私信输入框选中文本后插入表情可能闪退及图片未即时刷新的问题。",
      "Miuix 升级至 0.9.5-rc07，带来平滑圆角、渐进模糊与弹窗退场交互优化。",
      "统一设置及子页面前置图标为纯线性 Miuix 符号，浏览历史、未点赞与 AI 总结改用原生线性图标。",
    ],
  },
  {
    version: "1.9.1",
    date: "2026-12-26",
    items: [
      "默认顶栏与底栏样式调整为 OS4；底栏改为跟随系统真实底部安全区。",
      "修复图文详情、编辑历史与 Markdown 正文查看大图时无法左右滑动切换全部图片的问题。",
      "修复查看大图时部分动图只播放一次就停止，以及搜索框胶囊按压高亮溢出圆角的问题。",
    ],
  },
  {
    version: "1.9.0",
    date: "2026-12-24",
    items: [
      "支持浏览问答、关注问题和发布回答；数码详情新增机主与全用户「评分详情」。",
      "动态新增「编辑历史」与「复制正文链接」；支持本地收藏评论。",
      "首页、话题、数码等页默认开启「滚动时仅固定分类栏」；MCP 服务支持 Tailscale 虚拟组网。",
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
    tag_name: rel.tag_name || FALLBACK_STABLE.tag_name,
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
      data.beta = latestBeta ? parseRelease(latestBeta) : { ...data.stable };
      render();
    })
    .catch(() => {
      // Static fallback already rendered cleanly
    });
}
