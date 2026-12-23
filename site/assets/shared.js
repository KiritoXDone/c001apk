globalThis.C001apkSite = (() => {
  'use strict';

  const REPO = 'https://github.com/KiritoXDone/c001apk';
  const FIRST_PAGE = 3;
  const ENTRY_LIMIT = 5;
  const STRINGS = globalThis.C001apkStrings || { zh: {}, en: {} };

  // Verifiable repository specifications shown in Section 2 Phase 3.
  const SPECS = {
    arch: {
      scopeKey: 'specScopeArch',
      items: [
        { key: 'first', labelKey: 'specNative', value: '100%', ratio: 0.92 },
        { key: 'second', labelKey: 'specLangs', value: '5', ratio: 0.68 },
        { key: 'third', labelKey: 'specMinApi', value: '7.0+', ratio: 0.82 },
      ],
    },
    look: {
      scopeKey: 'specScopeLook',
      items: [
        { key: 'first', labelKey: 'specColors', value: '19+', ratio: 0.86 },
        { key: 'second', labelKey: 'specStyles', value: '9', ratio: 0.72 },
        { key: 'third', labelKey: 'specBars', value: '4', ratio: 0.6 },
      ],
    },
    eco: {
      scopeKey: 'specScopeEco',
      items: [
        { key: 'first', labelKey: 'specChannels', value: '6', ratio: 0.78 },
        { key: 'second', labelKey: 'specMcp', value: '5', ratio: 0.64 },
        { key: 'third', labelKey: 'specOpenCi', value: '100%', ratio: 0.94 },
      ],
    },
  };

  function translate(lang, key, params = null) {
    const dict = STRINGS[lang] || STRINGS.zh || {};
    let value = dict[key] ?? (STRINGS.zh && STRINGS.zh[key]) ?? key;
    if (params && typeof value === 'string') {
      for (const [name, replacement] of Object.entries(params)) {
        value = value.replaceAll(`{${name}}`, String(replacement));
      }
    }
    return value;
  }

  function escapeHtml(text) {
    return String(text).replace(/[&<>"]/g, (ch) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' })[ch]);
  }

  // Parses c001apk's `.github/CHANGELOG.md` format: `## 1.8.5 — 2026-12-18` with `- ...` entries.
  function parseChangelog(markdown) {
    const versions = [];
    let current = null;
    let lastEntry = null;
    for (const raw of markdown.split(/\r?\n/)) {
      const line = raw.trimEnd();
      const head = line.match(/^##\s+v?(\d+\.\d+\.\d+(?:-[0-9A-Za-z.-]+)?)\s*(?:[—–-]\s*(\d{4}-\d{2}-\d{2})|\((\d{4}-\d{2}-\d{2})\))?\s*$/);
      if (head) {
        const version = head[1];
        current = {
          tag: `v${version}`,
          version,
          date: head[2] || head[3] || '',
          entries: [],
        };
        versions.push(current);
        lastEntry = null;
        continue;
      }
      if (!current) continue;
      const item = line.match(/^[-*]\s+(.+)$/);
      if (item) {
        lastEntry = { text: item[1].trim() };
        current.entries.push(lastEntry);
        continue;
      }
      if (lastEntry && /^\s+\S/.test(raw)) {
        lastEntry.text += ` ${raw.trim()}`;
      }
    }
    return versions;
  }

  function formatDate(iso, lang) {
    if (!iso) return '';
    return new Intl.DateTimeFormat(lang === 'zh' ? 'zh-CN' : 'en-US', {
      year: 'numeric',
      month: lang === 'zh' ? 'long' : 'short',
      day: 'numeric',
      timeZone: 'UTC',
    }).format(new Date(`${iso}T00:00:00Z`));
  }

  function changelogMeta(versions, lang) {
    const dated = versions.filter((v) => v.date);
    const oldest = dated[dated.length - 1];
    if (!oldest) return '';
    return translate(lang, 'clMeta', { count: versions.length, date: formatDate(oldest.date, lang) });
  }

  // Marks breakable boundaries in Chinese display headings via `|`.
  function fillText(node, text) {
    const parts = String(text).split('|');
    node.replaceChildren(...parts.flatMap((part, i) => (i ? [document.createElement('wbr'), part] : [part])));
  }

  function highlightPlain(text, query) {
    if (!query) return escapeHtml(text);
    const lower = text.toLowerCase();
    let html = '';
    let from = 0;
    for (let at = lower.indexOf(query); at !== -1; at = lower.indexOf(query, from)) {
      html += `${escapeHtml(text.slice(from, at))}<mark>${escapeHtml(text.slice(at, at + query.length))}</mark>`;
      from = at + query.length;
    }
    return html + escapeHtml(text.slice(from));
  }

  // Formats inline backtick code spans and GitHub #PR / #Issue references safely.
  function formatEntry(text, query) {
    const parts = text.split(/(`[^`]+`|#\d+)/g);
    return parts
      .map((part) => {
        if (part.startsWith('`') && part.endsWith('`') && part.length > 2) {
          return `<code>${highlightPlain(part.slice(1, -1), query)}</code>`;
        }
        if (/^#\d+$/.test(part)) {
          const num = part.slice(1);
          return `<a class="pr-link" href="${REPO}/issues/${num}">${highlightPlain(part, query)}</a>`;
        }
        return highlightPlain(part, query);
      })
      .join('');
  }

  function releaseHtml(version, entries, { lang, query = '', isLatest = false, ago = null }) {
    const tag = escapeHtml(version.tag);
    let held = 0;
    const rows = entries.map((entry, index) => {
      const extra = !query && index >= ENTRY_LIMIT;
      if (extra) held++;
      return `<li class="${extra ? 'entry extra' : 'entry'}"><span class="entry-text">${formatEntry(entry.text, query)}</span></li>`;
    });
    const titleAttr = ago && version.date ? ` title="${escapeHtml(ago(version.date))}"` : '';
    const dateHtml = version.date
      ? `<time datetime="${version.date}"${titleAttr}>${escapeHtml(formatDate(version.date, lang))}</time>`
      : '';
    const expandHtml = held
      ? `<button class="expand" type="button" data-expand>${escapeHtml(translate(lang, 'clExpand', { count: held }))}</button>`
      : '';
    return (
      `<article class="release" id="${tag}">` +
        `<header class="release-head">` +
          `<h3 class="ver-row">` +
            `<a class="ver" href="#${tag}">${highlightPlain(version.version, query)}</a>` +
            (isLatest ? `<span class="latest">${escapeHtml(translate(lang, 'clLatest'))}</span>` : '') +
          `</h3>` +
          `<p class="when">${dateHtml}<a href="${REPO}/releases/tag/${tag}" aria-label="${escapeHtml(translate(lang, 'clOnGithubLabel', { version: version.version }))}">${escapeHtml(translate(lang, 'clOnGithub'))}</a></p>` +
        `</header>` +
        `<div class="release-body"><ul class="entries">${rows.join('')}</ul>${expandHtml}</div>` +
      `</article>`
    );
  }

  function timelineHtml(items, { lang, query = '', latestTag = '', ago = null }) {
    return items
      .map(({ version, entries }) => releaseHtml(version, entries, { lang, query, isLatest: version.tag === latestTag, ago }))
      .join('');
  }

  return {
    REPO,
    FIRST_PAGE,
    ENTRY_LIMIT,
    STRINGS,
    SPECS,
    translate,
    escapeHtml,
    parseChangelog,
    formatDate,
    changelogMeta,
    fillText,
    timelineHtml,
  };
})();
