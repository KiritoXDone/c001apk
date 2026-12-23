(() => {
  'use strict';

  const SAMPLES = 200;
  const TAU = Math.PI * 2;
  const COS = Float64Array.from({ length: SAMPLES }, (_, i) => Math.cos((i / SAMPLES) * TAU));
  const SIN = Float64Array.from({ length: SAMPLES }, (_, i) => Math.sin((i / SAMPLES) * TAU));
  const radiiCache = new Map();

  // Smooth C-infinity polar shapes centered on the unit square, including Miuix's squircle.
  const FORMULAS = {
    circle: () => 0.495,
    squircle: (a) => 0.47 / (Math.abs(Math.cos(a)) ** 3.3 + Math.abs(Math.sin(a)) ** 3.3) ** (1 / 3.3),
    clover: (a) => 0.425 + 0.068 * Math.cos(4 * a - Math.PI / 4) + 0.008 * Math.cos(8 * a),
    clover8: (a) => 0.452 + 0.043 * Math.cos(8 * a),
    cookie6: (a) => 0.448 + 0.048 * Math.cos(6 * a),
    cookie9: (a) => 0.456 + 0.039 * Math.cos(9 * a),
    cookie12: (a) => 0.466 + 0.029 * Math.cos(12 * a),
    flower: (a) => 0.422 + 0.068 * Math.cos(8 * a) + 0.012 * Math.cos(16 * a),
    sunny: (a) => 0.446 + 0.05 * Math.cos(8 * a - Math.PI / 8),
    softBurst: (a) => 0.438 + 0.056 * Math.cos(10 * a),
    burst: (a) => 0.424 + 0.07 * Math.cos(12 * a),
  };

  function radiiOf(name) {
    let radii = radiiCache.get(name);
    if (radii) return radii;
    const fn = FORMULAS[name] || FORMULAS.circle;
    radii = new Float64Array(SAMPLES);
    for (let i = 0; i < SAMPLES; i++) {
      radii[i] = fn((i / SAMPLES) * TAU);
    }
    radiiCache.set(name, radii);
    return radii;
  }

  function walk(from, to, t, { cx = 500, cy = 500, size = 1000, turn = 0 }, move, curve) {
    const a = radiiOf(from);
    const b = radiiOf(to);
    const cos = Math.cos(turn) * size;
    const sin = Math.sin(turn) * size;
    const spot = (i) => {
      const k = i % SAMPLES;
      const r = a[k] + (b[k] - a[k]) * t;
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

  function shapePath(from, to, t, at = {}) {
    const digits = (at.size ?? 1000) > 400 ? 1 : 2;
    const text = (...values) => values.map((value) => value.toFixed(digits)).join(' ');
    let d = '';
    walk(from, to, t, at, (x, y) => (d = `M${text(x, y)}`), (...points) => (d += `Q${text(...points)}`));
    return `${d}Z`;
  }

  function traceShape(ctx, from, to, t, at) {
    ctx.beginPath();
    walk(from, to, t, at, (x, y) => ctx.moveTo(x, y), (...points) => ctx.quadraticCurveTo(...points));
    ctx.closePath();
  }

  globalThis.C001apkForms = { shapePath, traceShape };
})();
