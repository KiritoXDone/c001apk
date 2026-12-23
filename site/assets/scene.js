(() => {
  'use strict';

  const root = document.documentElement;
  const $ = (selector, scope = document) => scope.querySelector(selector);
  const $$ = (selector, scope = document) => [...scope.querySelectorAll(selector)];
  const { SPECS, translate, fillText } = globalThis.C001apkSite;
  const { create: createDash } = globalThis.C001apkDash;
  const { shapePath } = globalThis.C001apkForms;
  const { create: createEngine, laneAcross, laneAround } = globalThis.C001apkCore;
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
  const easeOutBack = (t) => 1 + 2.70158 * (t - 1) ** 3 + 1.70158 * (t - 1) ** 2;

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

  function drawForm(svg, from, to = from, t = 0) {
    svg.firstElementChild.setAttribute('d', shapePath(from, to, t));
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
  const SWATCH_FORMS = ['squircle', 'clover', 'sunny', 'flower', 'cookie6', 'softBurst', 'clover8', 'cookie12'];
  const theme = { picked: null, style: 'tonal', mode: 'system', auto: 'purple' };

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

  // ---- Hero: Infinity emblem portal reveal ----

  const hero = {
    button: $('#start'),
    portal: $('#portal'),
    halo: $('#halo'),
    copy: $('#hero-copy'),
    hint: $('#scroll-hint'),
    chip: $('#run-chip'),
    letters: $$('#word span'),
    forms: $$('.hero .form[data-form]'),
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
    hero.stop = tween(520, (t) => {
      hero.running = lerp(from, on ? 1 : 0, easeOutBack(t));
      drawHero(heroAt);
    });
  }

  function drawHero(p) {
    heroAt = p;
    const { w, h } = page;
    const box = hero.box;
    if (!box) return;
    const open = live ? smooth(span(p, 0.06, 0.8)) : 0;
    const cover = (Math.hypot(w, h) / 0.86) * 1.04;
    const size = box.size * (cover / box.size) ** open;
    const cx = lerp(box.x, w / 2, open);
    const cy = lerp(box.y, h / 2, open);
    const turn = p * 1.6 + hero.running * 0.28;
    const full = open > 0.995;
    if (live) {
      hero.portal.style.clipPath = full
        ? 'none'
        : `path("${shapePath('squircle', 'cookie9', hero.running, { cx, cy, size, turn })}")`;
    }
    hero.button.style.transform = `scale(${lerp(1, 2.35, open).toFixed(3)}) rotate(${(hero.running * 180).toFixed(1)}deg)`;
    hero.button.style.opacity = 1 - span(open, 0.02, 0.26);
    hero.button.style.visibility = open > 0.3 ? 'hidden' : '';
    const haloSize = lerp(1, 1.12, unit(hero.running)) * (1 + open * 2.6);
    hero.halo.style.transform = `translate(-50%,-50%) scale(${haloSize.toFixed(3)}) rotate(${(-p * 80 + hero.running * 30).toFixed(1)}deg)`;
    hero.halo.style.opacity = 1 - span(open, 0.3, 0.6);
    if (!live) return;
    const away = span(p, 0, 0.5);
    hero.copy.style.transform = `translateY(${(-away * h * 0.34).toFixed(1)}px)`;
    hero.copy.style.opacity = 1 - span(p, 0.1, 0.3);
    hero.copy.style.visibility = p > 0.32 ? 'hidden' : '';
    hero.hint.style.opacity = hero.chip.style.opacity = 1 - span(p, 0.01, 0.1);
    hero.hint.style.visibility = p > 0.12 ? 'hidden' : '';
    hero.letters.forEach((letter, i) => {
      letter.style.transform = `translateY(${(-p * h * (0.24 + i * 0.075)).toFixed(1)}px)`;
    });
    hero.forms.forEach((form, i) => {
      const depth = [0.5, 0.85, 1.35][i];
      const sway = [1, -1, 1][i];
      drawForm(form, form.dataset.form, form.dataset.to, smooth(p * 1.4));
      form.style.transform = `translateY(${(-p * h * depth).toFixed(1)}px) rotate(${(p * 120 * sway).toFixed(1)}deg)`;
    });
  }

  scene($('.hero'), {
    still: 0,
    measure() {
      const { offsetLeft: x, offsetTop: y, offsetWidth: size } = hero.button;
      hero.box = { x: x + size / 2, y: y + size / 2, size };
      return () => {
        hero.halo.style.left = `${hero.box.x}px`;
        hero.halo.style.top = `${hero.box.y}px`;
        if (live) return;
        hero.button.style.setProperty('--fill', 'var(--primary)');
        hero.button.style.clipPath = `path("${shapePath('squircle', 'cookie9', 1, { cx: size / 2, cy: size / 2, size })}")`;
      };
    },
    update(p) {
      const own = p * HERO_PACE;
      if (own > 0.03 && !hero.on && !hero.touched) setRunning(true);
      drawHero(own);
    },
  });
  drawForm(hero.halo, 'cookie12');
  for (const form of hero.forms) drawForm(form, form.dataset.form);
  hero.button.addEventListener('click', () => {
    hero.touched = true;
    setRunning(!hero.on);
  });

  // ---- Experience: Emblem zoom -> Native Flow -> Verified Specs ----

  const FLOWS = [
    ['COMPOSE MD', 'feed/article', 'flowDst1', 0],
    ['AI SUMMARY', 'official / coolapk1s', 'flowDst2', 1],
    ['MEDIA3', 'Live Photo · HDR', 'flowDst3', 2],
    ['MIUIX NAV', 'coolapk.com/*', 'flowDst4', 3],
    ['FILTER', 'keyword / user / topic', 'flowDst5', 4],
  ];
  const FILTER_INDEX = 4;
  const CORE_FORMS = ['squircle', 'clover8', 'softBurst', 'clover', 'cookie6', 'cookie12'];

  const SPEC_KEYS = ['first', 'second', 'third'];
  const SPEC_FORMS = ['squircle', 'cookie9', 'sunny'];
  const SPEC_STOPS = [0.745, 0.85, 0.97];

  const core = {
    el: $('#core'),
    pin: $('#core-pin'),
    intro: $('#core-intro'),
    flow: $('#core-flow'),
    perf: $('#core-perf'),
    kind: $('#flow-kind'),
    rule: $('#flow-rule'),
    from: $$('#flow-src li'),
    to: $$('#flow-dst li'),
    rows: $$('.perf-row'),
    metrics: $$('#perf-metrics button'),
    engine: createEngine($('#engine')),
    set: 'arch',
    active: -1,
    p: -1,
    lean: [0, 0],
    aim: [0, 0],
  };
  core.rule.innerHTML = '<code></code><b></b>';

  function writeSpecs() {
    const group = SPECS[core.set];
    core.metrics.forEach((btn, i) => setText(btn, group.items[i].labelKey));
    core.rows.forEach((row, i) => {
      const item = group.items[i];
      setText($('.perf-name', row), item.labelKey);
      $('.perf-fig', row).textContent = item.value;
    });
    setText($('#perf-scope'), group.scopeKey);
  }

  function showSpecs(set) {
    if (set === core.set || !SPECS[set]) return;
    core.set = set;
    for (const button of $('#perf-seg').children) {
      const on = button.dataset.value === set;
      button.setAttribute('aria-selected', String(on));
      button.tabIndex = on ? 0 : -1;
    }
    writeSpecs();
    if (!live) paintStill();
  }

  $('#perf-seg').addEventListener('click', (event) => {
    const button = event.target.closest('[role="tab"]');
    if (button) showSpecs(button.dataset.value);
  });
  $('#perf-seg').addEventListener('keydown', (event) => {
    const by = { ArrowLeft: -1, ArrowRight: 1 }[event.key];
    if (!by) return;
    event.preventDefault();
    const tabs = [...event.currentTarget.children];
    const next = tabs[(tabs.indexOf(document.activeElement) + by + tabs.length) % tabs.length];
    next.focus();
    showSpecs(next.dataset.value);
  });
  $('#perf-metrics').addEventListener('click', (event) => {
    const at = SPEC_KEYS.indexOf(event.target.closest('[data-metric]')?.dataset.metric);
    if (at >= 0) seek(core.el, SPEC_STOPS[at]);
  });
  if (matchMedia('(hover: hover)').matches) {
    core.pin.addEventListener('pointermove', (event) => {
      core.aim = [event.clientX / page.w - 0.5, event.clientY / page.h - 0.5];
    });
  }

  function show(node, seen, shift = 0) {
    node.style.opacity = seen.toFixed(3);
    node.style.visibility = seen > 0.01 ? 'visible' : 'hidden';
    node.style.transform = shift ? `translateY(${shift.toFixed(1)}px)` : '';
  }

  function placeRule(active, own) {
    core.from.forEach((node, i) => node.classList.toggle('on', i === active));
    core.to.forEach((node, i) => node.classList.toggle('on', i === FLOWS[active][3] && own > 0.56));
    core.rule.classList.toggle('on', own > 0.3);
    core.kind.classList.toggle('on', own > 0.3);
    if (core.active === active) return;
    core.active = active;
    const [kind, value, dstKey] = FLOWS[active];
    core.kind.textContent = kind;
    core.rule.firstChild.textContent = `${kind} · ${value} →`;
    setText(core.rule.lastChild, dstKey);
  }

  function engineAt(spot, extra) {
    return {
      time: page.time / 1000,
      step: page.step,
      at: 0,
      drift: 0,
      side: 0,
      lean: core.lean,
      room: Infinity,
      reference: 0,
      fine: page.wide ? 1 : 0.62,
      beat: 1,
      grow: [1, 1],
      lanes: core.lanes,
      lit: [[0, 0, 0, 0, 0], [0, 0, 0, 0, 0]],
      core: ['squircle', 'squircle', 0],
      form: ['squircle', 'squircle', 0],
      share: 0.72,
      ...spot,
      ...extra,
    };
  }

  function paintStill() {
    core.engine.begin();
    core.engine.engine(engineAt(core.hub));
    const group = SPECS[core.set];
    core.spots.forEach((spot, i) => {
      const form = [SPEC_FORMS[i], SPEC_FORMS[i], 0];
      core.engine.engine(engineAt(spot, { side: 1, form, share: group.items[i].ratio }));
    });
  }

  scene(core.el, {
    moves: true,
    measure() {
      core.flow.style.transform = core.perf.style.transform = '';
      const base = core.pin.getBoundingClientRect();
      const boxOf = (node) => {
        const r = node.getBoundingClientRect();
        return { x: r.left - base.left + r.width / 2, y: r.top - base.top + r.height / 2, w: r.width, h: r.height };
      };
      const hub = boxOf($('#flow-core'));
      core.hub = { x: hub.x, y: hub.y, u: hub.w / 1.1 };
      core.lanes = FLOWS.map(([, , , exit], i) => {
        const from = boxOf(core.from[i]);
        const to = boxOf(core.to[exit]);
        const stopped = exit === FILTER_INDEX;
        const start = [from.x + from.w / 2 + (page.wide ? 9 : 6), from.y];
        const end = [to.x - to.w / 2 - (page.wide ? 9 : 6), to.y];
        const lane = { stopped };
        const aside = (row) => hub.w * (Math.abs(row - 2) === 2 ? 0.1 : 0.3);
        lane.into =
          page.wide || i === 2
            ? laneAcross(start, [hub.x - hub.w * 0.24, hub.y + (i - 2) * hub.h * 0.15], page.wide ? 9 : 5)
            : laneAround(start, [hub.x - aside(i), hub.y], 5);
        lane.out =
          page.wide || exit === 2
            ? laneAcross([hub.x + hub.w * 0.24, hub.y + (exit - 2) * hub.h * 0.15], end, page.wide ? 9 : 5, stopped ? 0.56 : 1)
            : laneAround(end, [hub.x + aside(exit), hub.y], 5, { back: true, share: stopped ? 0.62 : 1 });
        return lane;
      });
      const stage = boxOf($('#perf-stage'));
      core.stage = { x: stage.x, y: stage.y, reference: Math.min(stage.w, stage.h) * 0.92 };
      core.spots = $$('.perf-spot').map((node) => {
        const spot = boxOf(node);
        return { x: spot.x, y: spot.y, u: 0, reference: spot.w };
      });
      const { clientWidth, clientHeight } = core.pin;
      return () => {
        core.engine.resize(clientWidth, clientHeight);
        core.p = -1;
        writeSpecs();
        if (live) return;
        placeRule(0, 1);
        paintStill();
      };
    },
    update(p, past) {
      if (!live) return;
      const { engine, hub, stage } = core;
      const enter = unit((past + page.h) / page.h);
      core.lean = core.lean.map((value, i) => lerp(value, core.aim[i], 1 - Math.exp(-page.step / 220)));
      const zoom = span(p, 0.045, 0.2);
      const at = span(p, 0.27, 0.62) * FLOWS.length;
      const active = Math.min(Math.floor(at), FLOWS.length - 1);
      const own = at - active;
      const metric = smooth(span(p, 0.775, 0.825)) + smooth(span(p, 0.88, 0.93));

      if (core.p !== p) {
        core.p = p;
        show(core.intro, 1 - span(p, 0.03, 0.075), -zoom * page.h * 0.5);
        const flowOn = smooth(span(p, 0.2, 0.255));
        show(core.flow, flowOn * (1 - smooth(span(p, 0.625, 0.66))), (1 - flowOn) * 70);
        const perfOn = smooth(span(p, 0.665, 0.71));
        show(core.perf, perfOn, (1 - perfOn) * 70);
        placeRule(active, own);
        core.rows.forEach((row, i) => {
          row.style.transform = `translateY(${((i - metric) * 108).toFixed(2)}%)`;
          row.style.opacity = unit(1.6 - Math.abs(i - metric) * 2).toFixed(3);
        });
        core.metrics.forEach((button, i) => button.setAttribute('aria-pressed', String(i === Math.round(metric))));
      }

      engine.begin();
      const eye = zoom < 1 ? engine.emblem({ zoom, enter, hub }) : { ...hub, room: Infinity };
      const pos = active + smooth(span(own, 0.24, 0.5));
      const k = Math.min(Math.floor(pos), CORE_FORMS.length - 2);
      const side = smooth(span(p, 0.63, 0.71));
      const m = Math.min(Math.floor(metric), SPEC_KEYS.length - 2);
      const ratios = SPECS[core.set].items.map((item) => item.ratio);
      const lit = [
        FLOWS.map((_, i) => (i === active ? smooth(span(own, 0, 0.12)) * (1 - smooth(span(own, 0.92, 1))) : 0)),
        FLOWS.map((_, i) => (i === active ? smooth(span(own, 0.44, 0.58)) * (1 - smooth(span(own, 0.92, 1))) : 0)),
      ];
      engine.engine(
        engineAt(null, {
          x: lerp(eye.x, stage.x, side),
          y: lerp(eye.y, stage.y, side),
          u: hub.u,
          reference: stage.reference,
          at: p * 4,
          drift: smooth(span(p, 0.3, 0.62)),
          side,
          room: eye.room,
          beat: 1 + Math.sin(unit((own - 0.26) / 0.3) * Math.PI) * 0.09,
          grow: [smooth(span(p, 0.2, 0.27)), smooth(span(p, 0.235, 0.3))],
          lit,
          core: [CORE_FORMS[k], CORE_FORMS[k + 1], pos - k],
          form: [SPEC_FORMS[m], SPEC_FORMS[m + 1], metric - m],
          share: lerp(ratios[m], ratios[m + 1], metric - m),
        }),
      );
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
        const x = (past + page.h) * 0.34;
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

  // ---- Interface: OS4 Glass + 3D Layers + Miuix Squircle Comb ----

  const LEVEL_VALUES = {
    light: ['#F4F6FA', '#FFFFFF', '25 dp'],
    dark: ['#101010', '#1C1E22', '25 dp'],
    pureblack: ['#000000', '#141416', '25 dp'],
  };
  const ui = { stage: $('#ui-stage'), steps: $$('#ui-steps article'), levels: $$('#levels li') };
  ui.stage.innerHTML =
    '<svg class="form ui-form" viewBox="0 0 1000 1000"><path/></svg>' +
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
  const uiForm = $('.ui-form', ui.stage);
  const LEVEL_RISE = [-124, 0, 112, 194, 198];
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
          step.style.transform = `translateY(${((1 - come) * 70 - go * 70).toFixed(1)}px)`;
          step.style.visibility = come * (1 - go) < 0.02 ? 'hidden' : '';
        });
      }
      const joined = 1 - smooth(span(p, 0.6, 0.7));
      const tilt = smooth(span(p, 0.03, 0.38)) * joined;
      const apart = smooth(span(p, 0.23, 0.4)) * joined;
      const level = live && stepAt === 1 ? Math.min(Math.floor(span(p, 0.38, 0.6) * 3), 2) : -1;
      const litPlane = level === 2 ? 3 : level;
      stack.style.transform = `scale(calc(var(--k) * ${lerp(0.94, 0.78, tilt).toFixed(3)})) translate(${(tilt * 6).toFixed(1)}px,${(apart * -12).toFixed(1)}px) rotateX(${(tilt * 56).toFixed(2)}deg) rotateZ(${(tilt * -42).toFixed(2)}deg)`;
      stack.style.opacity = 1 - smooth(span(p, 0.66, 0.73));
      planes.forEach((plane, i) => {
        plane.style.transform = `translateZ(${(LEVEL_RISE[i] * apart).toFixed(1)}px)`;
        plane.classList.toggle('lit', i === litPlane);
      });
      ui.levels.forEach((node, i) => node.classList.toggle('on', i === level));
      for (const print of prints) print.style.opacity = apart;
      const bloom = (live ? smooth(span(past + page.h * 0.7, 0, page.h * 0.7)) : 1) * (1 - smooth(span(p, 0.6, 0.72)));
      drawForm(uiForm, 'squircle', 'flower', smooth(span(p, 0.05, 0.42)) * 0.55);
      uiForm.style.transform = `translate(-50%,-50%) scale(${lerp(0.55, 1, bloom).toFixed(3)}) rotate(${(p * 110).toFixed(1)}deg)`;
      uiForm.style.opacity = unit(bloom * 1.6).toFixed(3);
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

  // ---- Theme: swatch color wave across live OS4 + Blur preview ----

  const swatches = $('#swatches');
  swatches.innerHTML = ACCENTS.map(
    (accent) =>
      `<button class="swatch" type="button" role="radio" data-accent="${accent}" data-style="tonal" aria-checked="false">` +
      `<svg viewBox="0 0 1000 1000" aria-hidden="true"><path/></svg><svg class="tick" viewBox="0 0 24 24" aria-hidden="true"><path d="m6.5 12.5 3.7 3.7 7.3-8"/></svg>` +
      `<span data-i18n="color${accent[0].toUpperCase()}${accent.slice(1)}"></span></button>`,
  ).join('');
  const swatchNodes = [...swatches.children];
  swatchNodes.forEach((node, i) => drawForm(node.firstChild, SWATCH_FORMS[i]));
  const COLOR_WALK = ['purple', 'blue', 'teal', 'orange'];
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
    const full = 2.1 * Math.hypot(Math.max(x, page.w - x), Math.max(y, page.h - y));
    const form = SWATCH_FORMS[ACCENTS.indexOf(to)];
    const k = smooth(t);
    const grown = (rim) =>
      `path("${shapePath(form, 'circle', smooth(k * 1.6 - 0.6), { cx: x, cy: y, size: size * (full / size) ** k + rim, turn: t * 1.4 })}")`;
    front.style.clipPath = grown(64 * Math.sin(Math.PI * Math.sqrt(t)));
    over.style.clipPath = grown(0);
  }

  scene($('#theme'), {
    measure() {
      const base = skins.getBoundingClientRect();
      const box = preview.stage.getBoundingClientRect();
      for (const node of swatchNodes) {
        const own = node.firstChild.getBoundingClientRect();
        preview.origins[node.dataset.accent] = {
          x: own.left - base.left + own.width / 2,
          y: own.top - base.top + own.height / 2,
          size: node.firstChild.clientWidth,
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
      if (live) {
        swatchNodes.forEach((node, i) => {
          node.firstChild.style.transform = `rotate(${(p * 120 * (i % 2 ? -1 : 1)).toFixed(1)}deg)`;
        });
      }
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
    preview.stop = tween(900, (t) => {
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

  // ---- Features: 3D perspective card deck ----

  const DECK_POSES = [
    [0, 110, 80, -14, 0, 0],
    [0, 0, 0, 0, 0, 1],
    [-10, -44, -70, 14, 8, 1],
    [10, -92, -140, 24, -8, 0.85],
    [0, -120, -220, 32, 0, 0],
  ];
  const DECK_WIDTH = 320;
  const DECK_SPAN = [0.03, 0.97];
  const deck = { cards: $$('.deck-card'), views: $('#feat-views'), scale: 1, at: 0 };
  for (const svg of $$('#deck svg[data-form]')) drawForm(svg, svg.dataset.form);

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

  // ---- Download backdrop, organic wave edges & Footer wordmark ----

  const getForm = $('.form-get');
  drawForm(getForm, 'cookie9');
  scene($('#download'), {
    update(_, past) {
      if (!live) return;
      const seen = unit((past + page.h) / (page.h * 1.8));
      drawForm(getForm, getForm.dataset.form, getForm.dataset.to, smooth(seen));
      getForm.style.transform = `translateY(${((1 - seen) * page.h * 0.3).toFixed(1)}px) rotate(${(seen * 140).toFixed(1)}deg)`;
    },
  });

  const EDGE = { height: 44, period: 132, swing: 15 };
  const edges = $$('[data-edge]').map((svg) => ({ svg, path: svg.firstElementChild, up: svg.classList.contains('edge-top') }));

  function drawEdge(edge) {
    const { w, y, h } = page;
    if (edge.top > y + h * 1.2 || edge.top < y - h * 0.2) return;
    const half = EDGE.period / 2;
    const phase = live ? (y * 0.35 * (edge.up ? -1 : 1)) % EDGE.period : 0;
    const mid = EDGE.height / 2;
    let x = -EDGE.period + (phase - (phase < 0 ? 0 : EDGE.period));
    let sign = 1;
    let d = `M${x.toFixed(1)} ${edge.up ? EDGE.height : 0}V${mid}`;
    for (; x < w + half; x += half, sign = -sign) {
      d += `Q${(x + half / 2).toFixed(1)} ${mid + EDGE.swing * sign * 1.4} ${(x + half).toFixed(1)} ${mid}`;
    }
    edge.path.setAttribute('d', `${d}V${edge.up ? EDGE.height : 0}Z`);
    edge.svg.setAttribute('viewBox', `0 0 ${w} ${EDGE.height}`);
  }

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

  // ---- Header & Bottom Dynamic Ruler Rail ----

  const bar = $('#bar');
  const rail = $('#rail');
  const [railAhead, railPast, needle] = $('#rail-ticks').children;
  const stops = $$('a[data-part]', rail).map((link) => ({ link, el: $(link.hash), top: 0 }));
  const grounds = [['#core', 'field'], ['#platforms', 'tint'], ['#theme', 'tint'], ['#download', 'field']].map(([id, name]) => ({ name, el: $(id) }));
  const zones = $$('main > section, #foot').map((el) => ({ el, top: 0, height: 0 }));
  const TICKS = 6;
  const RAIL = 44;
  let barFrom = 0;
  let footTop = Infinity;

  const railGap = () => Math.min(Math.max(page.w * 0.11, 88), 156);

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

  function groundAt(y) {
    const under = grounds.find(({ el }) => {
      const own = scenes.find((entry) => entry.el === el);
      return y >= own.top && y < own.top + own.height;
    });
    return under?.name ?? 'page';
  }

  function drawRail() {
    const { w, h, y } = page;
    const { at, read } = railPlace(y);
    const gap = railGap();
    const from = w / 2 - at * gap;
    const paths = ['', ''];
    for (let i = 0; i <= (stops.length - 1) * TICKS; i++) {
      const own = i / TICKS;
      const long = (i % TICKS ? 5 : 11) + 5 * Math.exp(-(((own - at) / 0.42) ** 2));
      paths[own <= read + 0.01 ? 1 : 0] += `M${(from + own * gap).toFixed(1)} 0v${long.toFixed(1)}`;
    }
    railAhead.setAttribute('d', paths[0]);
    railPast.setAttribute('d', paths[1]);
    needle.setAttribute('d', `M${(w / 2).toFixed(1)} 0v17`);
    const ground = groundAt(y + h - RAIL / 2);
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
    for (const edge of edges) drawEdge(edge);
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
    for (const edge of edges) edge.top = topOf(edge.svg);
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
