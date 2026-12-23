// Live OS4 + Blur c001apk interface mockup, morphing from Phone single-column to Tablet split-pane.
globalThis.C001apkDash = (() => {
  'use strict';

  const FRAMES = [
    { w: 308, h: 644, r: 42, bezel: 9 },
    { w: 1080, h: 680, r: 22, bezel: 2 },
  ];

  const i18n = (key, tag = 'span', cls = '') =>
    `<${tag}${cls ? ` class="${cls}"` : ''} data-i18n="${key}"></${tag}>`;

  const ICO = {
    home: '<path d="M4.5 10.5 12 4.2l7.5 6.3V19a1.8 1.8 0 0 1-1.8 1.8H6.3A1.8 1.8 0 0 1 4.5 19Z"/>',
    follow: '<path d="M12 19.6s-7-4.4-7-9.6a4.1 4.1 0 0 1 7-2.9 4.1 4.1 0 0 1 7 2.9c0 5.2-7 9.6-7 9.6Z"/>',
    profile: '<circle cx="12" cy="9" r="3.4"/><path d="M5.6 19.2a6.4 6.4 0 0 1 12.8 0"/>',
    search: '<circle cx="10.8" cy="10.8" r="6.3"/><path d="m15.6 15.6 4 4"/>',
    compose: '<path d="M12 5v14M5 12h14"/>',
    back: '<path d="m14.5 6-6 6 6 6"/>',
    more: '<circle cx="6.5" cy="12" r="1.4" fill="currentColor" stroke="none"/><circle cx="12" cy="12" r="1.4" fill="currentColor" stroke="none"/><circle cx="17.5" cy="12" r="1.4" fill="currentColor" stroke="none"/>',
    sparkle: '<path d="M12 3.5 14 9l5.5 2L14 13l-2 5.5L10 13 4.5 11 10 9Z" fill="currentColor" stroke="none"/>',
  };

  const icon = (name) => `<svg viewBox="0 0 24 24" aria-hidden="true">${ICO[name]}</svg>`;

  const lerp = (a, b, t) => a + (b - a) * t;
  const unit = (value) => Math.min(Math.max(value, 0), 1);
  const smooth = (value) => {
    const t = unit(value);
    return t * t * (3 - 2 * t);
  };

  function markup() {
    return (
      // Left wide-screen MiuixNavigationRail
      `<aside class="c-rail">` +
        `<div class="c-rail-item on">${icon('home')}${i18n('mockNavHome')}</div>` +
        `<div class="c-rail-item">${icon('follow')}${i18n('mockNavFollow')}</div>` +
        `<div class="c-rail-item">${icon('profile')}${i18n('mockNavMine')}</div>` +
        `<div class="c-rail-search">${icon('search')}</div>` +
      `</aside>` +

      // OS4 Progressive Blur Top Bar + GlassSegmentedTabRow
      `<header class="c-topbar">` +
        `<div class="c-topbar-blur"></div>` +
        `<div class="c-topbar-row">` +
          `${i18n('mockHomeTitle', 'span', 'c-page-title')}` +
          `<div class="c-glass-btn">${icon('compose')}</div>` +
        `</div>` +
        `<div class="c-os4-tabs">` +
          `${i18n('mockTabApp', 'span')}` +
          `${i18n('mockTabFeed', 'span', 'on')}` +
          `${i18n('mockTabHot', 'span')}` +
          `${i18n('mockTabTopic', 'span')}` +
          `${i18n('mockTabDigital', 'span')}` +
          `${i18n('mockTabCoolpic', 'span')}` +
        `</div>` +
      `</header>` +

      // Feed column scrolling behind OS4 blurred top & bottom bars
      `<div class="c-feed-col">` +
        `<div class="c-banner">` +
          `<span class="c-banner-tag">OS4 · Blur</span>` +
          `${i18n('mockBannerTitle', 'b')}` +
          `${i18n('mockBannerSub', 'small')}` +
        `</div>` +
        `<div class="c-quick-row">` +
          `<div class="c-quick"><i>★</i>${i18n('mockQuickPick')}</div>` +
          `<div class="c-quick"><i>⚡</i>${i18n('mockQuickHot')}</div>` +
          `<div class="c-quick"><i>AI</i>${i18n('mockQuickAi')}</div>` +
          `<div class="c-quick"><i>◎</i>${i18n('mockQuickPic')}</div>` +
        `</div>` +
        `<article class="c-card picked">` +
          `<div class="c-author"><span class="c-av">K</span><div class="c-meta"><b>Kirito</b><small>Xiaomi 15 Ultra · OS4</small></div></div>` +
          `${i18n('mockFeed1Body', 'p', 'c-body')}` +
          `<div class="c-thumb-strip"><div class="c-thumb"><span class="c-live-tag">LIVE</span></div><div class="c-thumb two"></div></div>` +
          `<div class="c-foot-row"><span class="c-topic-chip">#Miuix</span><span>💬 128 · 👍 642</span></div>` +
        `</article>` +
        `<article class="c-card">` +
          `<div class="c-author"><span class="c-av alt">L</span><div class="c-meta"><b>Lin</b><small>Pixel 9 Pro · Android 16</small></div></div>` +
          `${i18n('mockFeed2Body', 'p', 'c-body')}` +
          `<div class="c-foot-row"><span class="c-topic-chip">#MCP</span><span>💬 54 · 👍 319</span></div>` +
        `</article>` +
        `<article class="c-card">` +
          `<div class="c-author"><span class="c-av warm">M</span><div class="c-meta"><b>MiuixFan</b><small>Pad 7 Pro · Split</small></div></div>` +
          `${i18n('mockFeed3Body', 'p', 'c-body')}` +
          `<div class="c-foot-row"><span class="c-topic-chip">#c001apk</span><span>💬 37 · 👍 215</span></div>` +
        `</article>` +
      `</div>` +

      // Right Independent Detail Pane (visible in Wide Tablet / Foldable layout)
      `<section class="c-detail-pane">` +
        `<div class="c-detail-topbar">` +
          `<div class="c-glass-btn">${icon('back')}</div>` +
          `${i18n('mockDetailTitle', 'span', 'c-detail-topbar-title')}` +
          `<div class="c-detail-actions"><div class="c-glass-btn">${icon('more')}</div></div>` +
        `</div>` +
        `<div class="c-detail-scroll">` +
          `<div class="c-detail-article">` +
            `<div class="c-author"><span class="c-av">K</span><div class="c-meta"><b>Kirito</b><small>Xiaomi 15 Ultra · 10 min</small></div></div>` +
            `${i18n('mockArticleHeading', 'h4')}` +
            `<div class="c-ai-card">` +
              `<div class="c-ai-head"><span>${icon('sparkle')}${i18n('mockAiTitle')}</span><small>${i18n('mockAiModel')}</small></div>` +
              `${i18n('mockAiBody', 'p')}` +
              `${i18n('mockAiDisclaimer', 'footer')}` +
            `</div>` +
            `${i18n('mockArticleText', 'p', 'c-body')}` +
            `<div class="c-md-code"><b>OS4</b> · progressiveBarBlur(backdrop) + GlassNavigationBar</div>` +
          `</div>` +
          `<div class="c-replies">` +
            `<div class="c-replies-head">${i18n('mockReplyCount')}<span>${i18n('mockReplySort')}</span></div>` +
            `<div class="c-reply-row"><span class="c-av alt">L</span><div><b>Lin</b>${i18n('mockReply1', 'p')}</div></div>` +
            `<div class="c-reply-row"><span class="c-av warm">M</span><div><b>MiuixFan</b>${i18n('mockReply2', 'p')}</div></div>` +
          `</div>` +
        `</div>` +
      `</section>` +

      // OS4 Floating Glass Bottom Bar + Standalone Circular Glass Search Button (Phone Mode)
      `<div class="c-dock-wrap">` +
        `<div class="c-os4-dock">` +
          `<div class="c-dock-item on">${icon('home')}${i18n('mockNavHome')}</div>` +
          `<div class="c-dock-item">${icon('follow')}${i18n('mockNavFollow')}</div>` +
          `<div class="c-dock-item">${icon('profile')}<i class="c-badge-dot"></i>${i18n('mockNavMine')}</div>` +
        `</div>` +
        `<div class="c-os4-search">${icon('search')}</div>` +
      `</div>` +

      // Phone & Tablet status bars
      `<div class="d-bar"><b>9:41</b><i class="hole"></i><i class="cell"></i></div>` +
      `<div class="c-tablet-bar"><span>9:41 · c001apk</span><span>5G · 98%</span></div>`
    );
  }

  function create(host) {
    const root = document.createElement('div');
    root.className = 'dash';
    root.innerHTML = markup();
    host.append(root);

    const topbar = root.querySelector('.c-topbar');
    const feedCol = root.querySelector('.c-feed-col');
    const detail = root.querySelector('.c-detail-pane');
    const dockWrap = root.querySelector('.c-dock-wrap');
    const rail = root.querySelector('.c-rail');
    const phoneBar = root.querySelector('.d-bar');
    const tabletBar = root.querySelector('.c-tablet-bar');
    const size = { w: 0, h: 0 };
    let last = null;

    function layout(at) {
      if (at === last) return size;
      last = at;
      const across = smooth(at / 0.72);
      const along = smooth((at - 0.28) / 0.72);
      const wide = smooth((at - 0.3) / 0.7);

      size.w = lerp(FRAMES[0].w, FRAMES[1].w, across);
      size.h = lerp(FRAMES[0].h, FRAMES[1].h, along);
      root.style.width = `${size.w.toFixed(2)}px`;
      root.style.height = `${size.h.toFixed(2)}px`;
      root.style.borderRadius = `${lerp(FRAMES[0].r, FRAMES[1].r, along).toFixed(2)}px`;
      root.style.setProperty('--bezel', `${lerp(FRAMES[0].bezel, FRAMES[1].bezel, along).toFixed(2)}px`);
      root.style.setProperty('--t', wide.toFixed(4));

      phoneBar.style.opacity = unit(1 - wide * 3.5).toFixed(4);
      tabletBar.style.opacity = unit(wide * 3 - 1.8).toFixed(4);

      const railX = lerp(-86, 0, smooth((at - 0.38) / 0.48));
      rail.style.transform = `translateX(${railX.toFixed(2)}px)`;

      const feedLeft = lerp(0, 82, smooth((at - 0.36) / 0.5));
      const feedWidth = lerp(size.w, 438, across);
      topbar.style.transform = `translateX(${feedLeft.toFixed(2)}px)`;
      topbar.style.width = `${feedWidth.toFixed(2)}px`;
      feedCol.style.transform = `translateX(${feedLeft.toFixed(2)}px)`;
      feedCol.style.width = `${feedWidth.toFixed(2)}px`;
      feedCol.style.height = `${size.h.toFixed(2)}px`;

      const detailLeft = feedLeft + feedWidth;
      const detailWidth = Math.max(0, size.w - detailLeft);
      detail.style.transform = `translateX(${detailLeft.toFixed(2)}px)`;
      detail.style.width = `${detailWidth.toFixed(2)}px`;
      detail.style.height = `${size.h.toFixed(2)}px`;
      detail.style.opacity = smooth((at - 0.32) / 0.45).toFixed(4);

      const dockW = Math.min(284, size.w - 24);
      const dockY = size.h - 68 + smooth((at - 0.16) / 0.34) * 100;
      dockWrap.style.width = `${dockW.toFixed(2)}px`;
      dockWrap.style.transform = `translate(${((size.w - dockW) / 2).toFixed(2)}px, ${dockY.toFixed(2)}px)`;
      dockWrap.style.opacity = unit(1 - smooth((at - 0.18) / 0.28)).toFixed(4);

      return size;
    }

    return { root, layout };
  }

  return { create };
})();
