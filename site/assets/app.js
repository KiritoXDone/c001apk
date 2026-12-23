(() => {
  'use strict';

  const CHANNELS = ['stable', 'beta'];
  const PAGE = 10;
  const LABELS = [
    ['#langs', 'langGroup'],
    ['#rail', 'railLabel'],
    ['#perf-metrics', 'perfMetricLabel'],
    ['#perf-seg', 'perfScopeLabel'],
    ['#swatches', 'themeColor'],
    ['#style-seg', 'themeStyle'],
    ['#mode-seg', 'themeMode'],
    ['#channel-seg', 'dlChannelLabel'],
  ];

  const { REPO, FIRST_PAGE, parseChangelog, translate, formatDate, changelogMeta, fillText, timelineHtml } =
    globalThis.C001apkSite;
  const SITE = new URL('..', document.currentScript.src);
  const root = document.documentElement;
  const $ = (selector, scope = document) => scope.querySelector(selector);
  const reducedMotion = matchMedia('(prefers-reduced-motion: reduce)');

  const state = {
    lang: root.lang.startsWith('zh') ? 'zh' : 'en',
    channel: 'stable',
    isAndroid: /android/i.test(navigator.userAgent),
    stable: null,
    beta: null,
    stars: null,
    releaseFailed: false,
    versions: [],
    changelogFailed: false,
    shown: FIRST_PAGE,
    query: '',
  };

  function t(key, params) {
    return translate(state.lang, key, params);
  }

  function el(tag, props, ...children) {
    const node = document.createElement(tag);
    if (props) {
      for (const [key, value] of Object.entries(props)) {
        if (value == null || value === false) continue;
        if (key === 'class') node.className = value;
        else if (key === 'text') node.textContent = value;
        else if (key.startsWith('on')) node.addEventListener(key.slice(2), value);
        else node.setAttribute(key, value === true ? '' : value);
      }
    }
    for (const child of children.flat()) {
      if (child == null || child === false) continue;
      node.append(child);
    }
    return node;
  }

  function svg(markup) {
    const template = document.createElement('template');
    template.innerHTML = markup.trim();
    return template.content.firstChild;
  }

  const ICON_DOWN =
    '<svg viewBox="0 0 20 20" width="18" height="18" aria-hidden="true"><path d="M10 3.5v11m0 0-4.5-4.5m4.5 4.5 4.5-4.5" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"/></svg>';
  const ICON_COPY =
    '<svg class="ico-copy" viewBox="0 0 20 20" width="16" height="16" aria-hidden="true"><rect x="6.75" y="6.75" width="9.5" height="9.5" rx="2.25" fill="none" stroke="currentColor" stroke-width="1.5"/><path d="M13.25 4.75v-.5a1.5 1.5 0 0 0-1.5-1.5h-6.5a2.5 2.5 0 0 0-2.5 2.5v6.5a1.5 1.5 0 0 0 1.5 1.5h.5" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"/></svg>';
  const ICON_CHECK =
    '<svg class="ico-check" viewBox="0 0 20 20" width="16" height="16" aria-hidden="true"><path d="m4.5 10.5 3.5 3.5 7.5-8" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"/></svg>';

  function rise(node, index) {
    if (reducedMotion.matches || !node.animate) return;
    node.animate([{ opacity: 0, translate: '0 14px' }, { opacity: 1, translate: '0 0' }], {
      duration: 560,
      delay: 40 * index,
      easing: 'cubic-bezier(0.22, 1, 0.36, 1)',
      fill: 'backwards',
    });
  }

  function locale() {
    return state.lang === 'zh' ? 'zh-CN' : 'en-US';
  }

  function formatAgo(iso) {
    if (!iso) return '';
    const days = Math.round((Date.now() - Date.parse(`${iso}T00:00:00Z`)) / 86400000);
    const rtf = new Intl.RelativeTimeFormat(locale(), { numeric: 'auto' });
    if (days < 7) return rtf.format(-Math.max(days, 0), 'day');
    if (days < 30) return rtf.format(-Math.round(days / 7), 'week');
    if (days < 365) return rtf.format(-Math.round(days / 30.4), 'month');
    return rtf.format(-Math.round(days / 365), 'year');
  }

  function formatSize(bytes) {
    return `${(bytes / 1048576).toFixed(1)} MB`;
  }

  function normalizeRelease(raw) {
    if (!raw || !raw.tag) return null;
    const version = raw.tag.replace(/^v/, '');
    const assets = new Map((raw.assets || []).map((asset) => [asset.name, asset]));
    return {
      tag: raw.tag,
      version,
      date: (raw.publishedAt || '').slice(0, 10),
      prerelease: Boolean(raw.prerelease),
      assets,
    };
  }

  function activeRelease() {
    if (state.channel === 'beta' && state.beta) return state.beta;
    return state.stable || state.beta;
  }

  function apkAssetFor(release) {
    if (!release) return null;
    const prefix = `c001apk-v${release.version}-android-arm64`;
    const apkName = `${prefix}.apk`;
    const asset = release.assets?.get(apkName) || [...(release.assets?.values() || [])].find((a) => a.name.endsWith('.apk'));
    const name = asset?.name || apkName;
    const shaName = `${prefix}.sha256`;
    const reportName = `${prefix}.apk.json`;
    const hasAssets = release.assets && release.assets.size > 0;
    const urlOf = (filename) =>
      hasAssets && !release.assets.has(filename)
        ? `${REPO}/releases/tag/${release.tag}`
        : `${REPO}/releases/download/${release.tag}/${filename}`;
    return {
      name,
      href: urlOf(name),
      shaHref: urlOf(shaName),
      reportHref: urlOf(reportName),
      shaName,
      size: asset?.size ?? null,
      digest: asset?.digest ? asset.digest.replace(/^sha256:/, '') : null,
    };
  }

  async function loadData() {
    const [markdown, release] = await Promise.allSettled([
      fetch(new URL('CHANGELOG.md', SITE), { cache: 'no-cache' }).then((r) => (r.ok ? r.text() : Promise.reject(r.status))),
      fetch(new URL('release.json', SITE), { cache: 'no-cache' }).then((r) => (r.ok ? r.json() : null)),
    ]);

    if (markdown.status === 'fulfilled') state.versions = parseChangelog(markdown.value);
    else state.changelogFailed = true;

    const meta = release.status === 'fulfilled' ? release.value : null;
    if (meta) {
      state.stable = normalizeRelease(meta.stable || (meta.tag ? meta : null));
      state.beta = normalizeRelease(meta.beta);
      if (typeof meta.stars === 'number') state.stars = meta.stars;
    }

    if (!state.stable && state.versions.length) {
      const latest = state.versions[0];
      state.stable = { tag: latest.tag, version: latest.version, date: latest.date, prerelease: false, assets: null };
    }
    if (!state.stable && !state.beta) state.releaseFailed = true;
  }

  function applyStaticText() {
    root.lang = state.lang === 'zh' ? 'zh-CN' : 'en';
    document.title = t('pageTitle');
    $('meta[name="description"]').content = t('pageDescription');
    for (const node of document.querySelectorAll('[data-i18n]')) fillText(node, t(node.dataset.i18n));
    for (const node of document.querySelectorAll('[data-i18n-placeholder]')) {
      node.placeholder = t(node.dataset.i18nPlaceholder);
    }
    for (const [selector, key] of LABELS) {
      const node = $(selector);
      if (node) node.setAttribute('aria-label', t(key));
    }
    $('#start')?.setAttribute('aria-label', t('startLabel'));
    for (const link of $('#langs').children) {
      if (link.dataset.lang === state.lang) link.setAttribute('aria-current', 'page');
      else link.removeAttribute('aria-current');
    }
  }

  function renderStars() {
    if (typeof state.stars !== 'number') return;
    const compact = new Intl.NumberFormat(locale(), { notation: 'compact', maximumFractionDigits: 1 }).format(state.stars);
    const stars = $('#stars');
    stars.textContent = compact;
    stars.hidden = false;
    $('#gh-link').setAttribute('aria-label', `GitHub, ${t('stars', { count: compact })}`);
  }

  function renderCta() {
    const cta = $('#cta');
    const sub = $('#cta-sub');
    const note = $('#cta-note');
    note.hidden = state.isAndroid;
    note.textContent = state.isAndroid ? '' : t('ctaDesktopNote');

    const release = state.stable || state.beta;
    const apk = apkAssetFor(release);
    if (!apk) {
      $('#cta-title').textContent = t('ctaChoose');
      sub.textContent = '';
      cta.href = '#download';
      return;
    }
    $('#cta-title').textContent = t('ctaDownload');
    sub.textContent = `v${release.version} · arm64-v8a`;
    cta.href = apk.href;
  }

  function selectTab(group, value) {
    for (const button of group.querySelectorAll('[role="tab"]')) {
      const selected = button.dataset.value === value;
      button.setAttribute('aria-selected', String(selected));
      button.tabIndex = selected ? 0 : -1;
    }
  }

  function wireTabs(group, onSelect) {
    group.addEventListener('click', (event) => {
      const button = event.target.closest('[role="tab"]');
      if (button && !button.disabled) onSelect(button.dataset.value);
    });
    group.addEventListener('keydown', (event) => {
      if (!['ArrowLeft', 'ArrowRight', 'Home', 'End'].includes(event.key)) return;
      const tabs = [...group.querySelectorAll('[role="tab"]:not([disabled])')];
      const index = tabs.indexOf(document.activeElement);
      if (index < 0) return;
      event.preventDefault();
      let next = index;
      if (event.key === 'ArrowLeft') next = (index - 1 + tabs.length) % tabs.length;
      if (event.key === 'ArrowRight') next = (index + 1) % tabs.length;
      if (event.key === 'Home') next = 0;
      if (event.key === 'End') next = tabs.length - 1;
      tabs[next].focus();
      onSelect(tabs[next].dataset.value);
    });
  }

  function commandBlock(text) {
    return el(
      'div',
      { class: 'cmd' },
      el('pre', {}, el('code', { text })),
      el(
        'button',
        { class: 'copy', type: 'button', 'aria-label': t('copy'), onclick: (event) => copyText(text, event.currentTarget) },
        svg(ICON_COPY),
        svg(ICON_CHECK),
      ),
    );
  }

  function tip(titleKey, textKey, ...extra) {
    return el('div', { class: 'tip' }, el('h3', { text: t(titleKey) }), el('p', { text: t(textKey) }), ...extra);
  }

  function renderPanel(withMotion) {
    const betaBtn = $('#tab-beta');
    if (betaBtn) betaBtn.hidden = !state.beta;
    if (state.channel === 'beta' && !state.beta) state.channel = 'stable';
    selectTab($('#channel-seg'), state.channel);

    const release = activeRelease();
    const apk = apkAssetFor(release);
    if (release) {
      $('#dl-version').textContent = release.version;
      $('#dl-meta').textContent = release.date ? t('dlMeta', { date: formatDate(release.date, state.lang) }) : '';
    }

    const hintKey = state.channel === 'beta' ? 'dlHintBeta' : 'dlHintStable';
    $('#panel-hint').textContent = `${t('dlLead')} ${t(hintKey)}`;
    $('#panel').setAttribute('aria-labelledby', `tab-${state.channel}`);

    const files = $('#files');
    if (apk) {
      const sha = apk.digest
        ? el('button', {
            class: 'sha',
            type: 'button',
            text: 'SHA-256',
            title: apk.digest,
            'aria-label': t('copySha', { name: apk.name }),
            onclick: (event) => copyText(apk.digest, event.currentTarget),
          })
        : null;
      const badgeClass = state.channel === 'beta' ? 'rec-tag beta' : 'rec-tag';
      const badgeText = state.channel === 'beta' ? t('dlBetaTag') : t('dlRecommended');
      const row = el(
        'li',
        { class: 'file rec' },
        el(
          'div',
          { class: 'file-main' },
          el(
            'p',
            { class: 'file-head' },
            el('a', { class: 'file-title', href: apk.href, title: apk.name, text: t('dlArm64Title') }),
            el('span', { class: badgeClass, text: badgeText }),
          ),
          el(
            'p',
            { class: 'file-sub' },
            el('span', { class: 'note', text: t('dlArm64Note') }),
            el('span', { class: 'kind', text: 'APK' }),
            apk.size ? el('span', { class: 'size', text: formatSize(apk.size) }) : null,
            sha,
          ),
        ),
        el('span', { class: 'go', 'aria-hidden': 'true' }, svg(ICON_DOWN)),
      );
      files.replaceChildren(row);
      $('#sums-link').href = apk.shaHref;
      $('#report-link').href = apk.reportHref;
    } else {
      files.replaceChildren();
    }

    $('#dl-error').hidden = !state.releaseFailed;
    $('#dl-error').textContent = state.releaseFailed ? t('dlError') : '';

    const extras = [
      tip('tipInstallTitle', 'tipInstall'),
      apk ? tip('tipVerifyTitle', 'tipVerify', commandBlock(`sha256sum -c ${apk.shaName}`)) : null,
      tip(
        'tipSourceTitle',
        'tipSource',
        commandBlock(
          [
            `git clone ${REPO}.git && cd c001apk`,
            'python scripts/prebuild.py',
            'python scripts/build.py build-apk --build-type debug',
          ].join('\n'),
        ),
        el('p', {}, el('a', { href: `${REPO}/blob/main/docs/BUILDING.md`, text: t('tipSourceLink') })),
      ),
    ].filter(Boolean);

    $('#extras').replaceChildren(...extras);
    if (withMotion) [...files.children, ...$('#extras').children].forEach(rise);
  }

  function setChannel(channel) {
    if (!CHANNELS.includes(channel) || channel === state.channel) return;
    state.channel = channel;
    renderPanel(true);
  }

  // ---- Changelog ----

  function matchEntries(version, query) {
    if (version.version.toLowerCase().includes(query) || version.tag.toLowerCase().includes(query)) return version.entries;
    return version.entries.filter((entry) => entry.text.toLowerCase().includes(query));
  }

  function appendReleases(container, items, query) {
    const template = document.createElement('template');
    template.innerHTML = timelineHtml(items, {
      lang: state.lang,
      query,
      latestTag: state.versions[0]?.tag || '',
      ago: formatAgo,
    });
    container.append(template.content);
  }

  function renderTimeline() {
    const timeline = $('#timeline');
    const status = $('#cl-status');
    const more = $('#cl-more');

    if (state.changelogFailed) {
      status.replaceChildren(t('clError'), ' ', el('a', { href: `${REPO}/blob/main/.github/CHANGELOG.md`, text: t('clErrorLink') }));
      more.hidden = true;
      return;
    }
    timeline.replaceChildren();

    const versions = state.versions;
    $('#cl-meta').textContent = changelogMeta(versions, state.lang);

    const query = state.query.trim().toLowerCase();
    if (!query) {
      status.replaceChildren();
      appendReleases(timeline, versions.slice(0, state.shown).map((version) => ({ version, entries: version.entries })), '');
      updateMore();
      return;
    }

    const matches = versions
      .map((version) => ({ version, entries: matchEntries(version, query) }))
      .filter(({ entries }) => entries.length > 0);
    const entryCount = matches.reduce((sum, { entries }) => sum + entries.length, 0);
    const clear = el('button', {
      type: 'button',
      text: t('clClear'),
      onclick: () => {
        $('#cl-search').value = '';
        state.query = '';
        renderTimeline();
        $('#cl-search').focus();
      },
    });
    if (matches.length) status.replaceChildren(t('clResults', { entries: entryCount, versions: matches.length }), ' ', clear);
    else status.replaceChildren(t('clNone', { query: state.query.trim() }), ' ', clear);
    appendReleases(timeline, matches, query);
    more.hidden = true;
  }

  function updateMore() {
    const more = $('#cl-more');
    const remaining = state.versions.length - state.shown;
    more.hidden = remaining <= 0 || Boolean(state.query.trim());
    more.textContent = remaining > 0 ? t('clMore', { count: remaining }) : '';
  }

  function showMore() {
    const from = state.shown;
    state.shown = Math.min(state.versions.length, state.shown + PAGE);
    appendReleases(
      $('#timeline'),
      state.versions.slice(from, state.shown).map((version) => ({ version, entries: version.entries })),
      '',
    );
    updateMore();
  }

  function revealHash() {
    let tag;
    try {
      tag = decodeURIComponent(location.hash.slice(1));
    } catch {
      return;
    }
    const index = state.versions.findIndex((v) => v.tag === tag);
    if (index < 0) return;
    if (index >= state.shown) {
      state.shown = Math.min(state.versions.length, Math.ceil((index + 1) / PAGE) * PAGE);
      renderTimeline();
    }
    requestAnimationFrame(() => document.getElementById(tag)?.scrollIntoView());
  }

  async function copyText(text, button) {
    let ok = false;
    try {
      await navigator.clipboard.writeText(text);
      ok = true;
    } catch {
      const area = el('textarea', { readonly: true, style: 'position:fixed;opacity:0' });
      area.value = text;
      document.body.append(area);
      area.select();
      try {
        ok = document.execCommand('copy');
      } catch {}
      area.remove();
    }
    if (!ok) return;
    button.classList.add('done');
    const label = button.classList.contains('sha') ? button.textContent : null;
    if (label) button.textContent = t('copied');
    clearTimeout(button._reset);
    button._reset = setTimeout(() => {
      button.classList.remove('done');
      if (label) button.textContent = label;
    }, 1600);
  }

  function rememberLang(lang) {
    try {
      localStorage.setItem('c001apk.lang', lang);
    } catch {}
  }

  function anchorAtTop() {
    const line = (parseFloat(getComputedStyle(root).scrollPaddingTop) || 0) + 1;
    let anchor = '';
    for (const node of document.querySelectorAll('#core, #platforms, #interface, #theme, #features, #download, #changelog, .release')) {
      if (node.getBoundingClientRect().top > line) break;
      anchor = `#${node.id}`;
    }
    return anchor;
  }

  function carryView(link) {
    if (!link.dataset.base) link.dataset.base = link.getAttribute('href');
    const url = new URL(link.dataset.base, location.href);
    if (state.channel !== 'stable') url.searchParams.set('channel', state.channel);
    const query = state.query.trim();
    if (query) url.searchParams.set('q', query);
    url.hash = anchorAtTop();
    link.href = url.href;
  }

  function takeCarriedView() {
    const params = new URLSearchParams(location.search);
    const view = { channel: params.get('channel'), query: params.get('q') };
    if (!['channel', 'q'].some((key) => params.has(key))) return view;
    for (const key of ['channel', 'q']) params.delete(key);
    const search = params.toString();
    history.replaceState(history.state, '', `${location.pathname}${search ? `?${search}` : ''}${location.hash}`);
    return view;
  }

  function setLang(next) {
    state.lang = next;
    rememberLang(next);
    applyStaticText();
    renderStars();
    renderCta();
    renderPanel(false);
    renderTimeline();
  }

  function wireEvents() {
    wireTabs($('#channel-seg'), setChannel);

    $('#langs').addEventListener('click', (event) => {
      const link = event.target.closest('[data-lang]');
      if (!link) return;
      const next = link.dataset.lang;
      if (next === state.lang || !root.dataset.pageLang) {
        event.preventDefault();
        if (next !== state.lang) setLang(next);
        return;
      }
      rememberLang(next);
      carryView(link);
    });

    let searchTimer = 0;
    $('#cl-search').addEventListener('input', (event) => {
      clearTimeout(searchTimer);
      searchTimer = setTimeout(() => {
        state.query = event.target.value;
        renderTimeline();
      }, 80);
    });
    $('#cl-search').addEventListener('keydown', (event) => {
      if (event.key === 'Escape' && event.target.value) {
        event.target.value = '';
        state.query = '';
        renderTimeline();
      }
    });
    document.addEventListener('keydown', (event) => {
      if (event.key !== '/' || event.metaKey || event.ctrlKey || event.altKey) return;
      if (event.target.closest('input, textarea, [contenteditable]')) return;
      event.preventDefault();
      $('#cl-search').focus({ preventScroll: true });
      $('#changelog').scrollIntoView();
    });
    $('#cl-more').addEventListener('click', showMore);
    $('#timeline').addEventListener('click', (event) => {
      const button = event.target.closest('[data-expand]');
      if (!button) return;
      const release = button.closest('.release');
      release.classList.add('open');
      release.querySelector('.extra')?.focus?.({ preventScroll: true });
    });
    addEventListener('hashchange', revealHash);
  }

  async function start() {
    const carried = takeCarriedView();
    applyStaticText();
    renderCta();
    wireEvents();

    await loadData();
    if (CHANNELS.includes(carried.channel)) state.channel = carried.channel;
    if (carried.query) {
      state.query = carried.query;
      $('#cl-search').value = carried.query;
    }

    renderStars();
    renderCta();
    renderPanel(false);
    renderTimeline();
    if (location.hash) revealHash();
  }

  start();
})();
