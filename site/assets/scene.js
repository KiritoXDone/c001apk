(() => {
  'use strict';

  const root = document.documentElement;
  const $ = (selector, scope = document) => scope.querySelector(selector);
  const $$ = (selector, scope = document) => [...scope.querySelectorAll(selector)];
  const { translate, fillText } = globalThis.C001apkSite;
  const { create: createDash } = globalThis.C001apkDash;
  const { squirclePath } = globalThis.C001apkForms;
  const { create: createEngine } = globalThis.C001apkCore;
  const stillQuery = matchMedia('(prefers-reduced-motion: reduce)');
  const darkQuery = matchMedia('(prefers-color-scheme: dark)');
  const live = root.classList.contains('js') && !stillQuery.matches;
  root.classList.toggle('live', live);

  const TAU = Math.PI * 2;
  const unit = (value) => Math.min(Math.max(value, 0), 1);
  const lerp = (a, b, t) => a + (b - a) * t;
  const smooth = (value) => {
    const t = unit(value);
    return t * t * (3 - 2 * t);
  };
  const span = (value, from, to) => unit((value - from) / (to - from));
  const easeOut = (t) => 1 - (1 - t) ** 3;

  function currentLang() {
    return root.lang.startsWith('zh') ? 'zh' : 'en';
  }

  function setText(node, key) {
    node.dataset.i18n = key;
    fillText(node, translate(currentLang(), key));
  }

  function showView(list, at) {
    [...list.children].forEach((view, i) => {
      if (view.classList.contains('on') === (i === at)) return;
      view.classList.toggle('on', i === at);
      $('button', view).setAttribute('aria-pressed', String(i === at));
    });
  }

  function wireViews(list, onPick) {
    list.addEventListener('click', (event) => {
      const view = event.target.closest('.view');
      if (view) onPick([...list.children].indexOf(view));
    });
  }

  // ---- Page metrics & frame loop ----

  const page = { w: 0, h: 0, scroll: 0, y: 0, wide: true, time: 0, step: 0 };
  const scenes = [];
  const tweens = new Set();
  let frame = 0;
  let lastTime = 0;

  function topOf(node) {
    return node.getBoundingClientRect().top + scrollY;
  }

  function measure() {
    page.w = root.clientWidth;
    page.h = innerHeight;
    page.wide = page.w >= 900;
    for (const scene of scenes) {
      scene.top = topOf(scene.el);
      scene.height = scene.el.offsetHeight;
    }
    const writes = scenes.map((scene) => scene.measure?.());
    for (const write of writes) write?.();
    draw(true);
  }

  function play(scene) {
    const travel = scene.height - page.h;
    scene.update(live && travel > 0 ? unit((page.y - scene.top) / travel) : scene.still ?? 0, page.y - scene.top);
  }

  function draw(all) {
    for (const scene of scenes) {
      const near = scene.top < page.y + page.h * 1.6 && scene.top + scene.height > page.y - page.h * 0.6;
      if (near || all) play(scene);
    }
    chrome();
  }

  function running() {
    return scenes.filter((scene) => live && scene.moves && scene.top < page.y + page.h && scene.top + scene.height > page.y);
  }

  function tick(time) {
    const step = Math.min(time - (lastTime || time - 16), 64);
    const first = !lastTime;
    lastTime = time;
    page.step = step;
    page.time += step;
    const from = page.y;
    const gap = page.scroll - page.y;
    page.y = live && Math.abs(gap) > 0.4 && Math.abs(gap) < page.h * 3 ? page.y + gap * (1 - Math.exp(-step / 70)) : page.scroll;
    for (const tween of tweens) tween(time);
    if (first || tweens.size || page.y !== from) draw(false);
    else running().forEach(play);
    page.step = 0;
    if (tweens.size || page.y !== page.scroll || running().length) frame = requestAnimationFrame(tick);
    else frame = lastTime = 0;
  }

  function wake() {
    if (!frame) frame = requestAnimationFrame(tick);
  }

  function tween(duration, onStep) {
    let begun = 0;
    const run = (time) => {
      begun ||= time;
      const t = unit((time - begun) / duration);
      onStep(t);
      if (t === 1) tweens.delete(run);
    };
    if (!live) {
      onStep(1);
      return () => {};
    }
    tweens.add(run);
    wake();
    return () => tweens.delete(run);
  }

  function scene(el, spec) {
    if (el) scenes.push({ el, top: 0, height: 0, ...spec });
  }

  function seek(el, p) {
    const own = scenes.find((entry) => entry.el === el);
    scrollTo({ top: own.top + p * (own.height - page.h), behavior: 'smooth' });
  }

  // ---- Theme ----

  const ACCENTS = ['blue', 'indigo', 'teal', 'green', 'purple', 'sakura', 'orange', 'bluegrey'];
  const theme = { picked: null, style: 'tonal', mode: 'system', auto: 'blue' };

  function isDark() {
    if (theme.mode === 'pureblack' || theme.mode === 'dark') return true;
    if (theme.mode === 'light') return false;
    return darkQuery.matches;
  }

  function easeOnScreen() {
    const { y, h } = page;
    for (const { el, top, height } of zones) el.classList.toggle('eases', top < y + h * 1.1 && top + height > y - h * 0.1);
  }

  function paintTheme(accent) {
    if (root.dataset.accent !== accent) {
      root.dataset.accent = accent;
      for (const swatch of $$('.swatch')) swatch.setAttribute('aria-checked', String(swatch.dataset.accent === accent));
      if (!live) paintStill();
    }
  }

  function accentHere() {
    if (theme.picked) return theme.picked;
    const line = page.y + page.h * 0.5;
    let accent = 'blue';
    for (const { el, top } of scenes) {
      if (top > line) continue;
      if (el.dataset.accentStep) accent = el.dataset.accentStep;
      else if (el.id === 'theme') accent = theme.auto;
    }
    return accent;
  }

  function checkRadio(group, value) {
    for (const button of group.children) {
      const on = button.dataset.value === value;
      button.setAttribute('aria-checked', String(on));
      button.tabIndex = on ? 0 : -1;
    }
  }

  function wireRadio(group, onPick) {
    group.addEventListener('click', (event) => {
      const button = event.target.closest('[role="radio"]');
      if (button) onPick(button.dataset.value ?? button.dataset.accent);
    });
    group.addEventListener('keydown', (event) => {
      const by = { ArrowLeft: -1, ArrowUp: -1, ArrowRight: 1, ArrowDown: 1 }[event.key];
      if (!by) return;
      event.preventDefault();
      const all = $$('[role="radio"]', group);
      const next = all[(all.indexOf(document.activeElement) + by + all.length) % all.length];
      next.focus();
      next.click();
    });
  }

  // ---- Hero: Pure Miuix Squircle App Emblem Portal ----

  const hero = {
    button: $('#start'),
    portal: $('#portal'),
    ring: $('#hero-glass-ring'),
    glow: $('#hero-glow'),
    copy: $('#hero-copy'),
    hint: $('#scroll-hint'),
    chip: $('#run-chip'),
    letters: $$('#word span'),
    running: 0,
    on: false,
    touched: false,
  };
  const HERO_PACE = 1.26;
  let heroAt = 0;

  function setRunning(on) {
    if (hero.on === on) return;
    hero.on = on;
    root.classList.toggle('running', on);
    hero.button.setAttribute('aria-pressed', String(on));
    setText($('span', hero.chip), on ? 'heroChipOn' : 'heroChipOff');
    hero.stop?.();
    const from = hero.running;
    hero.stop = tween(420, (t) => {
      hero.running = lerp(from, on ? 1 : 0, easeOut(t));
      drawHero(heroAt);
    });
  }

  function drawHero(p) {
    heroAt = p;
    const { w, h } = page;
    const box = hero.box;
    if (!box) return;
    const open = live ? smooth(span(p, 0.06, 0.8)) : 0;
    const cover = Math.hypot(w, h) * 1.15;
    const size = box.size * (cover / box.size) ** open;
    const cx = lerp(box.x, w / 2, open);
    const cy = lerp(box.y, h / 2, open);
    const full = open > 0.995;
    if (live) {
      const power = lerp(3.7, 2.6, open);
      hero.portal.style.clipPath = full ? 'none' : `path("${squirclePath(power, { cx, cy, size })}")`;
    }
    const pulse = 1 + hero.running * 0.04;
    hero.button.style.transform = `scale(${(lerp(1, 2.2, open) * pulse).toFixed(3)})`;
    hero.button.style.opacity = 1 - span(open, 0.02, 0.28);
    hero.button.style.visibility = open > 0.32 ? 'hidden' : '';
    const ringScale = (1 + hero.running * 0.05) * (1 + open * 1.9);
    hero.ring.style.transform = `translate(-50%,-50%) scale(${ringScale.toFixed(3)})`;
    hero.ring.style.opacity = 1 - span(open, 0.16, 0.45);
    hero.glow.style.transform = `translate(-50%,-50%) scale(${(1 + open * 2.2).toFixed(3)})`;
    hero.glow.style.opacity = 1 - span(open, 0.25, 0.55);
    if (!live) return;
    const away = span(p, 0, 0.5);
    hero.copy.style.transform = `translateY(${(-away * h * 0.32).toFixed(1)}px)`;
    hero.copy.style.opacity = 1 - span(p, 0.1, 0.3);
    hero.copy.style.visibility = p > 0.32 ? 'hidden' : '';
    hero.hint.style.opacity = hero.chip.style.opacity = 1 - span(p, 0.01, 0.1);
    hero.hint.style.visibility = p > 0.12 ? 'hidden' : '';
    hero.letters.forEach((letter, i) => {
      letter.style.transform = `translateY(${(-p * h * (0.22 + i * 0.065)).toFixed(1)}px)`;
    });
  }

  scene($('.hero'), {
    still: 0,
    measure() {
      const { offsetLeft: x, offsetTop: y, offsetWidth: size } = hero.button;
      hero.box = { x: x + size / 2, y: y + size / 2, size };
      return () => {
        hero.ring.style.left = hero.glow.style.left = `${hero.box.x}px`;
        hero.ring.style.top = hero.glow.style.top = `${hero.box.y}px`;
        if (live) return;
        hero.button.style.background = 'linear-gradient(155deg, #244675 0%, var(--primary) 100%)';
        hero.button.style.clipPath = `path("${squirclePath(3.7, { cx: size / 2, cy: size / 2, size })}")`;
      };
    },
    update(p) {
      const own = p * HERO_PACE;
      if (own > 0.03 && !hero.on && !hero.touched) setRunning(true);
      drawHero(own);
    },
  });
  hero.button.addEventListener('click', () => {
    hero.touched = true;
    setRunning(!hero.on);
  });

  // ---- Experience Studio: Emblem Zoom -> 5 Browsing Scenes -> Live Bar & Blur Lab ----

  const SCENE_LEADS = ['scene1Lead', 'scene2Lead', 'scene3Lead', 'scene4Lead', 'scene5Lead'];
  const SCENE_STOPS = [0.24, 0.33, 0.42, 0.51, 0.60];
  const BAR_STYLES = ['os4', 'liquid', 'floating', 'classic'];
  const BAR_DESCS = {
    os4: 'barsDescOs4',
    liquid: 'barsDescLiquid',
    floating: 'barsDescFloating',
    classic: 'barsDescClassic',
  };

  const core = {
    el: $('#core'),
    pin: $('#core-pin'),
    intro: $('#core-intro'),
    browse: $('#core-browse'),
    bars: $('#core-bars'),
    tabs: $$('#browse-tabs [role="tab"]'),
    scenes: $$('#browse-stage .browse-scene'),
    lead: $('#browse-lead'),
    barTabs: $$('#bars-seg [role="tab"]'),
    blurBtn: $('#bars-blur-toggle'),
    blurSw: $('#bars-blur-sw'),
    blurState: $('#bars-blur-state'),
    barDesc: $('#bars-desc'),
    labPhone: $('#lab-phone'),
    engine: createEngine($('#engine')),
    sceneIndex: 0,
    barStyle: 'os4',
    barPicked: false,
    blurOn: true,
    p: -1,
    lean: [0, 0],
    aim: [0, 0],
  };

  function show(node, seen, shift = 0) {
    node.style.opacity = seen.toFixed(3);
    node.style.visibility = seen > 0.01 ? 'visible' : 'hidden';
    node.style.transform = shift ? `translateY(${shift.toFixed(1)}px)` : '';
  }

  function setBrowseScene(index) {
    const next = Math.min(Math.max(index, 0), core.scenes.length - 1);
    if (next === core.sceneIndex) return;
    core.sceneIndex = next;
    core.tabs.forEach((btn, i) => {
      const on = i === next;
      btn.setAttribute('aria-selected', String(on));
      btn.tabIndex = on ? 0 : -1;
    });
    core.scenes.forEach((panel, i) => panel.classList.toggle('on', i === next));
    setText(core.lead, SCENE_LEADS[next]);
    const tab = core.tabs[next];
    const bar = tab?.parentElement;
    if (bar && bar.scrollWidth > bar.clientWidth + 4) {
      bar.scrollTo({ left: Math.max(0, tab.offsetLeft - (bar.clientWidth - tab.offsetWidth) / 2), behavior: 'smooth' });
    }
  }

  function setBarStyle(style, manual = false) {
    if (!BAR_DESCS[style]) return;
    if (manual) core.barPicked = true;
    if (style === core.barStyle) return;
    core.barStyle = style;
    core.barTabs.forEach((btn) => {
      const on = btn.dataset.bar === style;
      btn.setAttribute('aria-selected', String(on));
      btn.tabIndex = on ? 0 : -1;
    });
    core.labPhone.dataset.barStyle = style;
    setText(core.barDesc, BAR_DESCS[style]);
  }

  function setBarBlur(enabled) {
    core.blurOn = enabled;
    core.labPhone.dataset.blur = String(enabled);
    core.blurBtn.setAttribute('aria-checked', String(enabled));
    core.blurSw.classList.toggle('on', enabled);
    setText(core.blurState, enabled ? 'barsBlurOn' : 'barsBlurOff');
  }

  $('#browse-tabs').addEventListener('click', (event) => {
    const btn = event.target.closest('[role="tab"]');
    if (!btn) return;
    const idx = Number(btn.dataset.scene);
    if (live) seek(core.el, SCENE_STOPS[idx]);
    else setBrowseScene(idx);
  });
  $('#browse-tabs').addEventListener('keydown', (event) => {
    const by = { ArrowLeft: -1, ArrowRight: 1 }[event.key];
    if (!by) return;
    event.preventDefault();
    const cur = core.tabs.indexOf(document.activeElement);
    if (cur < 0) return;
    const next = (cur + by + core.tabs.length) % core.tabs.length;
    core.tabs[next].focus();
    if (live) seek(core.el, SCENE_STOPS[next]);
    else setBrowseScene(next);
  });

  $('#bars-seg').addEventListener('click', (event) => {
    const btn = event.target.closest('[role="tab"]');
    if (btn) setBarStyle(btn.dataset.bar, true);
  });
  $('#bars-seg').addEventListener('keydown', (event) => {
    const by = { ArrowLeft: -1, ArrowRight: 1 }[event.key];
    if (!by) return;
    event.preventDefault();
    const cur = core.barTabs.indexOf(document.activeElement);
    if (cur < 0) return;
    const next = (cur + by + core.barTabs.length) % core.barTabs.length;
    core.barTabs[next].focus();
    setBarStyle(core.barTabs[next].dataset.bar, true);
  });
  core.blurBtn.addEventListener('click', () => setBarBlur(!core.blurOn));

  if (matchMedia('(hover: hover)').matches) {
    core.pin.addEventListener('pointermove', (event) => {
      core.aim = [event.clientX / page.w - 0.5, event.clientY / page.h - 0.5];
    });
  }

  function paintStill() {
    core.engine.render({ zoom: 1, enter: 1, scenePos: core.sceneIndex, time: 0, lean: [0, 0] });
  }

  scene(core.el, {
    moves: true,
    measure() {
      core.browse.style.transform = core.bars.style.transform = '';
      const { clientWidth, clientHeight } = core.pin;
      return () => {
        core.engine.resize(clientWidth, clientHeight);
        core.p = -1;
        if (!live) paintStill();
      };
    },
    update(p, past) {
      if (!live) return;
      const enter = unit((past + page.h) / page.h);
      core.lean = core.lean.map((value, i) => lerp(value, core.aim[i], 1 - Math.exp(-page.step / 220)));
      const zoom = span(p, 0.04, 0.18);
      const browseAt = span(p, 0.22, 0.62) * (core.scenes.length - 0.001);
      const activeScene = Math.min(Math.floor(browseAt), core.scenes.length - 1);
      const barsAt = span(p, 0.72, 0.96) * BAR_STYLES.length;
      const autoBar = Math.min(Math.floor(barsAt), BAR_STYLES.length - 1);

      if (core.p !== p) {
        core.p = p;
        show(core.intro, 1 - span(p, 0.03, 0.075), -zoom * page.h * 0.45);
        const browseOn = smooth(span(p, 0.17, 0.22));
        show(core.browse, browseOn * (1 - smooth(span(p, 0.63, 0.67))), (1 - browseOn) * 48);
        const barsOn = smooth(span(p, 0.675, 0.72));
        show(core.bars, barsOn, (1 - barsOn) * 48);
        if (p >= 0.18 && p < 0.66) setBrowseScene(activeScene);
        if (p >= 0.7 && !core.barPicked) setBarStyle(BAR_STYLES[autoBar], false);
      }

      const scenePos = p < 0.65 ? browseAt : 5;
      core.engine.render({ zoom, enter, scenePos, time: page.time / 1000, lean: core.lean });
    },
  });

  // ---- Marquee channels ----

  for (const row of $$('.proto-row')) {
    for (const item of [...row.children]) {
      const copy = item.cloneNode(true);
      copy.setAttribute('aria-hidden', 'true');
      row.append(copy);
    }
  }
  scene($('#proto'), {
    update(_, past) {
      if (!live) return;
      for (const row of $$('.proto-row')) {
        const drift = Number(row.dataset.drift);
        const x = (past + page.h) * 0.32;
        row.style.transform = `translateX(${(drift < 0 ? -x : x - page.w * 0.9).toFixed(1)}px)`;
      }
    },
  });

  // ---- Adaptive Layout: OS4 + Blur Phone <-> Tablet Split Pane ----

  const plat = { stage: $('#device'), views: $('#plat-views'), dash: createDash($('#device')) };

  function placeDash(dash, at, fit) {
    const { w, h } = dash.layout(at);
    const scale = Math.min(fit.w / (w + 20), fit.h / (h + 18));
    dash.root.style.transform = `translate(-50%,-50%) scale(${scale.toFixed(4)})`;
  }

  scene($('#platforms'), {
    still: 1,
    measure() {
      plat.fit = { w: plat.stage.clientWidth, h: plat.stage.clientHeight };
    },
    update(p) {
      const at = span(p, 0.06, 0.86);
      placeDash(plat.dash, at, plat.fit);
      showView(plat.views, at < 0.5 ? 0 : 1);
    },
  });
  wireViews(plat.views, (i) => {
    if (live) return seek($('#platforms'), i);
    placeDash(plat.dash, i, plat.fit);
    showView(plat.views, i);
  });

  // ---- Interface: OS4 Glass + 3D Miuix Layers + Squircle Comb ----

  const LEVEL_VALUES = {
    light: ['#F7F7F7', '#FFFFFF', '25 dp'],
    dark: ['#101010', '#1C1D20', '25 dp'],
    pureblack: ['#000000', '#141416', '25 dp'],
  };
  const ui = { stage: $('#ui-stage'), steps: $$('#ui-steps article'), levels: $$('#levels li') };
  ui.stage.innerHTML =
    '<div class="ui-glow" aria-hidden="true"></div>' +
    '<div class="stack">' +
      '<div class="lv lv-page"><div class="print"><i></i></div></div>' +
      '<div class="lv lv-card"><div class="print"><i></i><i></i><i></i></div></div>' +
      '<div class="lv lv-block"><i></i><i></i><i></i></div>' +
      '<div class="lv lv-glass-layer">' +
        '<div class="lv-glass-bar"><span class="on" data-i18n="mockNavHome"></span><span data-i18n="mockNavFollow"></span><span data-i18n="mockNavMine"></span></div>' +
        '<div class="lv-glass-search"><svg viewBox="0 0 24 24"><circle cx="10.8" cy="10.8" r="6.3"/><path d="m15.6 15.6 4 4"/></svg></div>' +
      '</div>' +
      '<div class="lv lv-text">' +
        '<div class="lv-header"><b data-i18n="mockHomeTitle"></b><em>OS4 · Blur</em></div>' +
        '<span class="lv-ai-title" data-i18n="mockAiTitle"></span>' +
        '<p class="lv-ai-body" data-i18n="lvAiSample"></p>' +
        '<span class="lv-stat-a" data-i18n="lvBlurSwitch"></span><i class="sw on"></i>' +
        '<span class="lv-stat-b" data-i18n="lvGlassSwitch"></span><i class="sw two on"></i>' +
      '</div>' +
    '</div>' +
    '<svg class="comb"><path class="comb-fill"/><path class="comb-hair"/><path class="comb-top"/><path class="comb-edge"/></svg>' +
    '<p class="comb-key"><span data-i18n="cornerPlain"></span><span data-i18n="cornerSuper"></span></p>';

  const stack = $('.stack', ui.stage);
  const planes = $$('.lv', ui.stage);
  const prints = $$('.print', ui.stage);
  const uiGlow = $('.ui-glow', ui.stage);
  const LEVEL_RISE = [-116, 0, 108, 188, 192];
  const comb = $('.comb', ui.stage);
  const combKeys = $$('.comb-key span', ui.stage);

  function drawComb(morph, shown) {
    const size = ui.size;
    if (!size) return;
    const radius = size * 0.5;
    const reach = radius * lerp(1, 1.53, morph);
    const power = lerp(2, 3.26, morph);
    const inset = size * 0.24;
    const end = size * 1.3;
    const line = [[end, inset]];
    const FINE = 360;
    for (let i = 0; i <= FINE; i++) {
      const angle = (i / FINE) * (Math.PI / 2);
      line.push([inset + reach * (1 - Math.sin(angle) ** (2 / power)), inset + reach * (1 - Math.cos(angle) ** (2 / power))]);
    }
    line.push([inset, end]);
    const lengths = [0];
    for (let i = 1; i < line.length; i++) lengths.push(lengths[i - 1] + Math.hypot(line[i][0] - line[i - 1][0], line[i][1] - line[i - 1][1]));
    const total = lengths[lengths.length - 1];
    const HAIRS = 144;
    const step = total / HAIRS;
    const even = [];
    for (let i = 0, j = 0; i <= HAIRS; i++) {
      while (j < line.length - 2 && lengths[j + 1] < i * step) j++;
      const t = (i * step - lengths[j]) / (lengths[j + 1] - lengths[j] || 1);
      even.push([lerp(line[j][0], line[j + 1][0], t), lerp(line[j][1], line[j + 1][1], t)]);
    }
    const near = (i) => even[Math.min(Math.max(i, 0), HAIRS)];
    const bends = even.map(([x, y], i) => {
      const [ax, ay] = near(i - 2);
      const [bx, by] = near(i + 2);
      if (i < 2 || i > HAIRS - 2) return 0;
      const bend = Math.abs(Math.atan2(y - ay, x - ax) - Math.atan2(by - y, bx - x));
      return Math.min(bend, TAU - bend) / (2 * step);
    });
    const scale = size * size * 0.085 * shown;
    let edge = '';
    let hair = '';
    let top = '';
    even.forEach(([x, y], i) => {
      const [ax, ay] = near(i - 1);
      const [bx, by] = near(i + 1);
      const totalLen = Math.hypot(bx - ax, by - ay) || 1;
      const tip = `${(x + ((by - ay) / totalLen) * -bends[i] * scale).toFixed(1)} ${(y + (-(bx - ax) / totalLen) * -bends[i] * scale).toFixed(1)}`;
      edge += `${i ? 'L' : 'M'}${x.toFixed(1)} ${y.toFixed(1)}`;
      top += `${i ? 'L' : 'M'}${tip}`;
      if (bends[i] * scale > 1) hair += `M${x.toFixed(1)} ${y.toFixed(1)}L${tip}`;
    });
    const [fill, hairPath, topPath, edgePath] = comb.children;
    fill.setAttribute('d', `${edge}H${end}Z`);
    hairPath.setAttribute('d', hair);
    topPath.setAttribute('d', top);
    edgePath.setAttribute('d', edge);
  }

  function labelLevels() {
    const mode = theme.mode === 'pureblack' ? 'pureblack' : isDark() ? 'dark' : 'light';
    ui.levels.forEach((node, i) => (node.lastElementChild.textContent = LEVEL_VALUES[mode][i]));
  }

  function followTheme() {
    labelLevels();
    if (!live) paintStill();
  }

  scene($('#interface'), {
    still: 0.42,
    measure() {
      ui.size = Math.min(ui.stage.clientWidth, ui.stage.clientHeight);
      return () => {
        comb.setAttribute('viewBox', `0 0 ${ui.size} ${ui.size}`);
        stack.style.setProperty('--k', (ui.size / 570).toFixed(3));
      };
    },
    update(p, past) {
      const stepAt = p < 0.32 ? 0 : p < 0.64 ? 1 : 2;
      if (live) {
        const stops = [0.32, 0.64];
        ui.steps.forEach((step, i) => {
          const come = i === 0 ? 1 : smooth(span(p, stops[i - 1], stops[i - 1] + 0.07));
          const go = i === 2 ? 0 : smooth(span(p, stops[i] - 0.05, stops[i] + 0.01));
          step.style.opacity = come * (1 - go);
          step.style.transform = `translateY(${((1 - come) * 60 - go * 60).toFixed(1)}px)`;
          step.style.visibility = come * (1 - go) < 0.02 ? 'hidden' : '';
        });
      }
      const joined = 1 - smooth(span(p, 0.6, 0.7));
      const tilt = smooth(span(p, 0.03, 0.38)) * joined;
      const apart = smooth(span(p, 0.23, 0.4)) * joined;
      const level = live && stepAt === 1 ? Math.min(Math.floor(span(p, 0.38, 0.6) * 3), 2) : -1;
      const litPlane = level === 2 ? 3 : level;
      stack.style.transform = `scale(calc(var(--k) * ${lerp(0.94, 0.78, tilt).toFixed(3)})) translate(${(tilt * 6).toFixed(1)}px,${(apart * -12).toFixed(1)}px) rotateX(${(tilt * 54).toFixed(2)}deg) rotateZ(${(tilt * -40).toFixed(2)}deg)`;
      stack.style.opacity = 1 - smooth(span(p, 0.66, 0.73));
      planes.forEach((plane, i) => {
        plane.style.transform = `translateZ(${(LEVEL_RISE[i] * apart).toFixed(1)}px)`;
        plane.classList.toggle('lit', i === litPlane);
      });
      ui.levels.forEach((node, i) => node.classList.toggle('on', i === level));
      for (const print of prints) print.style.opacity = apart;
      const bloom = (live ? smooth(span(past + page.h * 0.7, 0, page.h * 0.7)) : 1) * (1 - smooth(span(p, 0.6, 0.72)));
      uiGlow.style.transform = `translate(-50%,-50%) scale(${lerp(0.7, 1.05, bloom).toFixed(3)})`;
      uiGlow.style.opacity = unit(bloom).toFixed(3);
      const comb0 = smooth(span(p, 0.68, 0.76));
      comb.style.opacity = comb0;
      if (comb0 > 0 || !live) {
        const morph = smooth(span(p, 0.8, 0.94));
        drawComb(morph, smooth(span(p, 0.7, 0.8)));
        combKeys[0].classList.toggle('on', morph < 0.5);
        combKeys[1].classList.toggle('on', morph >= 0.5);
      }
      combKeys[0].parentNode.style.opacity = comb0;
    },
  });

  // ---- Theme Playground: Clean Miuix Squircle Swatches + Smooth Squircle Wave ----

  const swatches = $('#swatches');
  swatches.innerHTML = ACCENTS.map(
    (accent) =>
      `<button class="swatch" type="button" role="radio" data-accent="${accent}" data-style="tonal" aria-checked="false">` +
      `<span class="swatch-chip"><svg class="tick" viewBox="0 0 24 24" aria-hidden="true"><path d="m6.5 12.5 3.7 3.7 7.3-8"/></svg></span>` +
      `<span data-i18n="color${accent[0].toUpperCase()}${accent.slice(1)}"></span></button>`,
  ).join('');
  const swatchNodes = [...swatches.children];
  const COLOR_WALK = ['blue', 'indigo', 'teal', 'purple'];
  const skins = $('#skins');
  skins.innerHTML = ['skin', 'skin-front', 'skin'].map((name) => `<div class="${name}" data-style="${theme.style}"></div>`).join('');
  const [under, front, over] = skins.children;
  const preview = { stage: $('#theme-stage'), dashes: [under, over].map(createDash), origins: {}, busy: false, at: COLOR_WALK[0] };

  function paintSkins(from, to, t) {
    const moving = from !== to && t > 0 && t < 1;
    preview.at = t < 0.5 ? from : to;
    const wear = (node, accent) => node.dataset.accent !== accent && (node.dataset.accent = accent);
    wear(under, t < 1 ? from : to);
    wear(over, to);
    wear(front, to);
    front.style.visibility = over.style.visibility = moving ? 'visible' : 'hidden';
    if (!moving) return;
    const { x, y, size } = preview.origins[to];
    const full = 2.15 * Math.hypot(Math.max(x, page.w - x), Math.max(y, page.h - y));
    const k = smooth(t);
    const power = lerp(3.6, 2.1, k);
    const grown = (rim) => `path("${squirclePath(power, { cx: x, cy: y, size: size * (full / size) ** k + rim })}")`;
    front.style.clipPath = grown(48 * Math.sin(Math.PI * Math.sqrt(t)));
    over.style.clipPath = grown(0);
  }

  scene($('#theme'), {
    measure() {
      const base = skins.getBoundingClientRect();
      const box = preview.stage.getBoundingClientRect();
      for (const node of swatchNodes) {
        const chip = $('.swatch-chip', node).getBoundingClientRect();
        preview.origins[node.dataset.accent] = {
          x: chip.left - base.left + chip.width / 2,
          y: chip.top - base.top + chip.height / 2,
          size: chip.width,
        };
      }
      return () => {
        for (const dash of preview.dashes) {
          const { w, h } = dash.layout(1);
          const scale = Math.min(box.width / (w + 4), box.height / (h + 4));
          dash.root.style.left = `${(box.left - base.left + box.width / 2).toFixed(1)}px`;
          dash.root.style.top = `${(box.top - base.top + box.height / 2).toFixed(1)}px`;
          dash.root.style.transform = `translate(-50%,-50%) scale(${scale.toFixed(4)})`;
        }
      };
    },
    update(p) {
      if (preview.busy) return;
      if (theme.picked) return paintSkins(theme.picked, theme.picked, 0);
      const at = span(p, 0.03, 0.97) * (COLOR_WALK.length - 1);
      const step = Math.min(Math.floor(at), COLOR_WALK.length - 2);
      paintSkins(COLOR_WALK[step], COLOR_WALK[step + 1], span(at - step, 0.08, 0.92));
      theme.auto = preview.at;
    },
  });

  function pickAccent(accent) {
    const from = preview.at;
    theme.picked = accent;
    paintTheme(accent);
    preview.stop?.();
    preview.busy = from !== accent;
    if (!preview.busy) return paintSkins(accent, accent, 0);
    preview.stop = tween(720, (t) => {
      paintSkins(from, accent, t);
      if (t === 1) preview.busy = false;
    });
  }

  wireRadio(swatches, pickAccent);
  wireRadio($('#style-seg'), (style) => {
    theme.style = style;
    theme.picked ||= root.dataset.accent;
    root.dataset.style = style;
    for (const node of skins.children) node.dataset.style = style;
    checkRadio($('#style-seg'), style);
    followTheme();
  });
  wireRadio($('#mode-seg'), (mode) => {
    theme.mode = mode;
    if (mode === 'system') {
      delete root.dataset.theme;
      delete root.dataset.pureBlack;
    } else if (mode === 'pureblack') {
      root.dataset.theme = 'dark';
      root.dataset.pureBlack = 'true';
    } else {
      root.dataset.theme = mode;
      delete root.dataset.pureBlack;
    }
    checkRadio($('#mode-seg'), mode);
    followTheme();
  });
  checkRadio($('#style-seg'), 'tonal');
  checkRadio($('#mode-seg'), 'system');
  darkQuery.addEventListener('change', followTheme);
  labelLevels();

  // ---- Features: 3D Miuix Squircle Card Deck ----

  const DECK_POSES = [
    [0, 100, 75, -12, 0, 0],
    [0, 0, 0, 0, 0, 1],
    [-8, -42, -68, 12, 6, 1],
    [8, -86, -134, 21, -6, 0.85],
    [0, -112, -210, 28, 0, 0],
  ];
  const DECK_WIDTH = 320;
  const DECK_SPAN = [0.03, 0.97];
  const deck = { cards: $$('.deck-card'), views: $('#feat-views'), scale: 1, at: 0 };

  function deckPose(depth) {
    const t = Math.min(Math.max(depth, -1), 3) + 1;
    const i = Math.min(Math.floor(t), DECK_POSES.length - 2);
    return DECK_POSES[i].map((value, k) => lerp(value, DECK_POSES[i + 1][k], t - i));
  }

  function deckSlot(offset) {
    const count = deck.cards.length;
    let depth = ((offset % count) + count) % count;
    let seen = 1;
    if (depth > count - 1) {
      const passed = count - depth;
      depth = passed <= 0.5 ? -passed * 2 : count - (passed * 2 - 1);
      if (passed > 0.5) seen = passed * 2 - 1;
    }
    const pose = deckPose(depth);
    pose[5] *= seen;
    return { depth, pose };
  }

  function placeDeck(at) {
    deck.at = at;
    deck.cards.forEach((card, i) => {
      const { depth, pose } = deckSlot(i - at);
      const [x, y, z, tilt, turn, opacity] = pose;
      const k = deck.scale;
      card.style.opacity = opacity.toFixed(3);
      card.style.visibility = opacity > 0.004 ? 'visible' : 'hidden';
      card.style.zIndex = Math.round(50 - depth * 10);
      card.style.setProperty('--deep', unit(depth / 2).toFixed(3));
      card.style.transform =
        `translate(-50%,-50%) perspective(${(1000 * k).toFixed(0)}px) translate3d(${(x * k).toFixed(1)}px,${(y * k).toFixed(1)}px,${(z * k).toFixed(1)}px) ` +
        `rotateX(${tilt.toFixed(2)}deg) rotateY(${turn.toFixed(2)}deg)`;
    });
    showView(deck.views, Math.round(at) % deck.cards.length);
  }

  scene($('#features'), {
    measure() {
      deck.scale = deck.cards[0].offsetWidth / DECK_WIDTH;
      return () => {
        if (!live) placeDeck(deck.at);
      };
    },
    update(p) {
      if (!live) return;
      const at = span(p, ...DECK_SPAN) * (deck.cards.length - 1);
      const from = Math.floor(at);
      placeDeck(from + smooth(span(at - from, 0.2, 0.8)));
    },
  });
  wireViews(deck.views, (i) => {
    if (live) seek($('#features'), lerp(...DECK_SPAN, i / (deck.cards.length - 1)));
    else placeDeck(i);
  });

  // ---- Footer wordmark ----

  const footWord = $('#foot-word');
  footWord.innerHTML = [...'c001apk'].map((letter) => `<span>${letter}</span>`).join('');
  scene($('#foot'), {
    update() {
      if (!live) return;
      const seen = unit((page.y + page.h - scenes[scenes.length - 1].top) / scenes[scenes.length - 1].height);
      [...footWord.children].forEach((letter, i) => {
        letter.style.transform = `translateY(${((1 - smooth(span(seen, i * 0.05, 0.7 + i * 0.05))) * 70).toFixed(1)}%)`;
      });
    },
  });

  // ---- Header & Floating OS4 Glass Capsule Rail ----

  const bar = $('#bar');
  const rail = $('#rail');
  const [railAhead, railPast, needle] = $('#rail-ticks').children;
  const stops = $$('a[data-part]', rail).map((link) => ({ link, el: $(link.hash), top: 0 }));
  const zones = $$('main > section, #foot').map((el) => ({ el, top: 0, height: 0 }));
  const TICKS = 5;
  const RAIL = 58;
  let barFrom = 0;
  let footTop = Infinity;
  let railWidth = 560;

  const railGap = () => Math.min(Math.max(railWidth * 0.21, 76), 116);

  function railPlace(y) {
    const { h } = page;
    const last = stops.length - 1;
    const early = h * 0.1;
    let i = last;
    while (i > 0 && y < stops[i].top - early) i--;
    const next = i < last ? stops[i + 1].top : footTop;
    const leave = Math.max(next - h, stops[i].top + 1);
    return { at: i < last ? i + smooth(span(y, leave, next - early)) : i, read: i + span(y, stops[i].top, leave) };
  }

  function isOverStudio(y) {
    const own = scenes.find((entry) => entry.el === core.el);
    return own ? y >= own.top && y < own.top + own.height : false;
  }

  function drawRail() {
    const { h, y } = page;
    const { at, read } = railPlace(y);
    const gap = railGap();
    const cx = railWidth / 2;
    const from = cx - at * gap;
    const paths = ['', ''];
    for (let i = 0; i <= (stops.length - 1) * TICKS; i++) {
      const own = i / TICKS;
      const long = (i % TICKS ? 4 : 9) + 4 * Math.exp(-(((own - at) / 0.42) ** 2));
      paths[own <= read + 0.01 ? 1 : 0] += `M${(from + own * gap).toFixed(1)} 0v${long.toFixed(1)}`;
    }
    railAhead.setAttribute('d', paths[0]);
    railPast.setAttribute('d', paths[1]);
    needle.setAttribute('d', `M${cx.toFixed(1)} 0v14`);
    const ground = isOverStudio(y + h - RAIL / 2) ? 'studio' : 'glass';
    if (rail.dataset.ground !== ground) rail.dataset.ground = ground;
    const now = Math.round(at);
    stops.forEach(({ link }, i) => {
      link.style.transform = `translateX(${(from + (i - 0.5) * gap).toFixed(1)}px)`;
      link.classList.toggle('near', Math.abs(i - now) <= 1);
      if (i === now) link.setAttribute('aria-current', 'true');
      else link.removeAttribute('aria-current');
    });
  }

  function chrome() {
    easeOnScreen();
    paintTheme(accentHere());
    const y = page.scroll;
    if (y < 80) bar.classList.remove('away');
    else if (y > barFrom + 6) bar.classList.add('away');
    else if (y < barFrom - 6) bar.classList.remove('away');
    barFrom = y;
    rail.classList.toggle('shown', page.y > stops[0].top - page.h * 0.35 && page.y + page.h < footTop + RAIL);
    drawRail();
  }

  scenes.sort((a, b) => (a.el.compareDocumentPosition(b.el) & Node.DOCUMENT_POSITION_FOLLOWING ? -1 : 1));

  function relayout() {
    size = sizeNow();
    railWidth = rail.clientWidth || Math.min(page.w - 28, 560);
    for (const stop of stops) stop.top = topOf(stop.el);
    footTop = topOf($('#foot'));
    for (const zone of zones) {
      zone.top = topOf(zone.el);
      zone.height = zone.el.offsetHeight;
    }
    rail.style.setProperty('--gap', `${railGap()}px`);
    measure();
  }

  const sizeNow = () => `${root.clientWidth}x${document.body.offsetHeight}x${innerHeight}`;
  let size = '';
  new ResizeObserver(() => {
    if (sizeNow() !== size) relayout();
  }).observe(document.body);
  addEventListener('resize', relayout);
  addEventListener(
    'scroll',
    () => {
      page.scroll = scrollY;
      wake();
    },
    { passive: true },
  );
  document.fonts?.ready.then(relayout);
  page.y = page.scroll = scrollY;
  relayout();
  if (scrollY < innerHeight * 0.2) {
    setTimeout(() => {
      if (!hero.touched) setRunning(true);
    }, 900);
  } else setRunning(true);
  root.classList.add('ready');
})();
