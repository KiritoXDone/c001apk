(() => {
  'use strict';

  // Pure Miuix continuous superellipse (squircle) geometry — zero scalloped/flower MD3 shapes.
  const SAMPLES = 160;
  const TAU = Math.PI * 2;
  const COS = Float64Array.from({ length: SAMPLES }, (_, i) => Math.cos((i / SAMPLES) * TAU));
  const SIN = Float64Array.from({ length: SAMPLES }, (_, i) => Math.sin((i / SAMPLES) * TAU));
  const cache = new Map();

  function superellipseRadii(power) {
    const key = power.toFixed(2);
    let radii = cache.get(key);
    if (radii) return radii;
    radii = new Float64Array(SAMPLES);
    for (let i = 0; i < SAMPLES; i++) {
      const c = Math.abs(COS[i]);
      const s = Math.abs(SIN[i]);
      radii[i] = 0.5 / (c ** power + s ** power) ** (1 / power);
    }
    cache.set(key, radii);
    return radii;
  }

  function walk(power, { cx = 500, cy = 500, size = 1000, turn = 0 }, move, curve) {
    const radii = superellipseRadii(power);
    const cos = Math.cos(turn) * size;
    const sin = Math.sin(turn) * size;
    const spot = (i) => {
      const k = i % SAMPLES;
      const r = radii[k];
      const x = COS[k] * r;
      const y = SIN[k] * r;
      return [cx + x * cos - y * sin, cy + x * sin + y * cos];
    };
    let [px, py] = spot(0);
    let [nx, ny] = spot(1);
    move((px + nx) / 2, (py + ny) / 2);
    for (let i = 1; i <= SAMPLES; i++) {
      [px, py] = [nx, ny];
      [nx, ny] = spot(i + 1);
      curve(px, py, (px + nx) / 2, (py + ny) / 2);
    }
  }

  function squirclePath(power, at = {}) {
    const digits = (at.size ?? 1000) > 400 ? 1 : 2;
    const text = (...values) => values.map((value) => value.toFixed(digits)).join(' ');
    let d = '';
    walk(power, at, (x, y) => (d = `M${text(x, y)}`), (...points) => (d += `Q${text(...points)}`));
    return `${d}Z`;
  }

  function traceSquircle(ctx, power, at) {
    ctx.beginPath();
    walk(power, at, (x, y) => ctx.moveTo(x, y), (...points) => ctx.quadraticCurveTo(...points));
    ctx.closePath();
  }

  globalThis.C001apkForms = { squirclePath, traceSquircle };
})();
