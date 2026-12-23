(() => {
  'use strict';

  const { traceShape } = globalThis.C001apkForms;
  const TAU = Math.PI * 2;
  const unit = (value) => Math.min(Math.max(value, 0), 1);
  const lerp = (a, b, t) => a + (b - a) * t;
  const smooth = (value) => {
    const t = unit(value);
    return t * t * (3 - 2 * t);
  };

  // Exact infinity mark geometry from app/src/main/res/drawable/ic_launcher_foreground.xml.
  // Zooms smoothly through the right loop of the infinity ribbon straight onto the hub.
  const MARK_LOOP = new Path2D('M214,298 A59.4,59.4 0 1,1 214,214 L298,298 A59.4,59.4 0 1,0 298,214');
  const MARK_CROSS = new Path2D('M298,214 L214,298');
  const MARK_EYE = { x: 340, y: 256, r: 40 };

  const LAYERS = [
    { size: 3.1, alpha: 0.1, forms: ['squircle', 'cookie12'], turn: 0.05, by: 1.4, depth: 5 },
    { size: 2.34, alpha: 0.14, forms: ['clover8', 'sunny'], turn: -0.07, by: -2.2, depth: 10 },
    { size: 1.72, alpha: 0.24, forms: ['softBurst', 'squircle'], turn: 0.12, by: 3.0, depth: 16 },
  ];
  const TRACKS = [-1, 0, 1];
  const DASH = [16, 19];

  function headOf([a, b, c, d], t) {
    const mix = (p, q) => [lerp(p[0], q[0], t), lerp(p[1], q[1], t)];
    const ab = mix(a, b);
    const bc = mix(b, c);
    const cd = mix(c, d);
    const abc = mix(ab, bc);
    return [a, ab, abc, mix(abc, mix(bc, cd))];
  }

  function lengthOf(points) {
    let total = 0;
    let [px, py] = points[0];
    for (let i = 1; i <= 24; i++) {
      const [, , , [x, y]] = headOf(points, i / 24);
      total += Math.hypot(x - px, y - py);
      [px, py] = [x, y];
    }
    return total;
  }

  function laneAcross([ax, ay], [bx, by], gap, share = 1) {
    const slope = Math.atan2(2 * (by - ay), bx - ax);
    const mid = (ax + bx) / 2;
    return TRACKS.map((track) => {
      const off = track * gap;
      const dx = ((-8 * Math.sin(slope)) / 6) * off;
      const dy = ((8 * Math.cos(slope) - 2) / 6) * off;
      const points = [[ax, ay + off], [mid + dx, ay + dy], [mid + dx, by + dy], [bx, by + off]];
      return share < 1 ? headOf(points, share) : points;
    });
  }

  function laneAround([ax, ay], [bx, by], gap, { share = 1, back = false } = {}) {
    const down = by > ay ? 1 : -1;
    const tracks = TRACKS.map((track) => {
      const off = track * gap;
      const x = bx - off * down * (back ? -1 : 1);
      const points = [[ax, ay + off], [x, ay + off], [x, lerp(ay, by, 0.25)], [x, by]];
      if (back) points.reverse();
      return share < 1 ? headOf(points, share) : points;
    });
    if (!back) for (const track of tracks) track.shift = lengthOf(tracks[1]) - lengthOf(track);
    return tracks;
  }

  function create(canvas) {
    const ctx = canvas.getContext('2d');
    const ink = getComputedStyle(canvas);
    const flowed = new Float64Array(16);
    let w = 0;
    let h = 0;
    let dpr = 1;
    let field = '';
    let paper = '';

    function resize(width, height) {
      const next = Math.min(devicePixelRatio || 1, 2);
      if (width === w && height === h && next === dpr) return;
      [w, h, dpr] = [width, height, next];
      canvas.width = Math.round(w * dpr);
      canvas.height = Math.round(h * dpr);
    }

    function begin() {
      field = ink.getPropertyValue('--primary');
      paper = ink.getPropertyValue('--on-primary');
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
      ctx.clearRect(0, 0, w, h);
      ctx.globalAlpha = 1;
      ctx.lineCap = 'round';
    }

    function emblem({ zoom, enter, hub }) {
      const small = Math.min(w * 0.72, h * 0.78) / 340;
      const far = Math.hypot(Math.max(hub.x, w - hub.x), Math.max(hub.y, h - hub.y));
      const k = small * ((far * 1.15) / MARK_EYE.r / small) ** smooth(zoom);
      const pull = smooth(zoom * 1.65);
      const rise = ((1 - smooth(enter * 1.35)) * 0.16 - (1 - enter) * 0.3) * h;
      const eyeX = lerp(w * 0.5 + (MARK_EYE.x - 256) * small, hub.x, pull);
      const eyeY = lerp(h * 0.44, hub.y, pull) + rise;

      ctx.save();
      ctx.setTransform(
        dpr * k, 0, 0, dpr * k,
        dpr * (eyeX - MARK_EYE.x * k),
        dpr * (eyeY - MARK_EYE.y * k),
      );
      ctx.strokeStyle = paper;
      ctx.lineWidth = 38;
      ctx.lineCap = 'round';
      ctx.lineJoin = 'round';
      ctx.globalAlpha = 0.62 * (1 - smooth((zoom - 0.85) / 0.15));
      ctx.stroke(MARK_CROSS);
      ctx.globalAlpha = 1 - smooth((zoom - 0.88) / 0.12);
      ctx.stroke(MARK_LOOP);
      ctx.restore();
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
      return { x: eyeX, y: eyeY, room: (MARK_EYE.r * k * 0.84) / 0.46 };
    }

    function lane(tracks, grow, lit, alpha, fine, index, step) {
      flowed[index] += step * lerp(0.045, 0.17, lit);
      ctx.setLineDash(DASH);
      ctx.lineWidth = lerp(3.4, 6.2, lit) * fine;
      ctx.globalAlpha = lerp(0.28, 1, lit) * alpha;
      for (const track of tracks) {
        const [a, b, c, d] = grow < 1 ? headOf(track, grow) : track;
        ctx.lineDashOffset = (track.shift ?? 0) - flowed[index];
        ctx.beginPath();
        ctx.moveTo(...a);
        ctx.bezierCurveTo(...b, ...c, ...d);
        ctx.stroke();
      }
      ctx.setLineDash([]);
    }

    function gate(track, lit, alpha, fine) {
      const [, , c, d] = track;
      const total = Math.hypot(d[0] - c[0], d[1] - c[1]) || 1;
      const [dx, dy] = [((d[0] - c[0]) / total) * fine, ((d[1] - c[1]) / total) * fine];
      ctx.lineWidth = 7 * fine;
      ctx.globalAlpha = lerp(0.4, 1, lit) * alpha;
      ctx.beginPath();
      ctx.moveTo(d[0] + dx * 15 - dy * 21, d[1] + dy * 15 + dx * 21);
      ctx.lineTo(d[0] + dx * 15 + dy * 21, d[1] + dy * 15 - dx * 21);
      ctx.stroke();
    }

    function engine(s) {
      const { x, y, u, step, side } = s;
      ctx.strokeStyle = ctx.fillStyle = paper;
      const [first, ...others] = LAYERS;
      const drawLayer = (spec) => {
        const size = Math.min(spec.size * u, s.room);
        ctx.globalAlpha = spec.alpha * (1 - side);
        traceShape(ctx, spec.forms[0], spec.forms[1], s.drift, {
          cx: x + s.lean[0] * spec.depth,
          cy: y + s.lean[1] * spec.depth,
          size: lerp(size, s.reference * 0.9, side),
          turn: s.time * spec.turn + s.at * spec.by,
        });
        ctx.fill();
      };
      const common = s.time * 0.08 + s.at * 1.8;
      const even = (turn) => {
        const gap = (((turn - common) % TAU) + TAU) % TAU;
        return common + (gap > Math.PI ? gap - TAU : gap) * (1 - side);
      };

      ctx.globalAlpha = lerp(first.alpha, 0.25, side);
      const outer = {
        cx: x + s.lean[0] * first.depth * (1 - side),
        cy: y + s.lean[1] * first.depth * (1 - side),
        size: lerp(Math.min(first.size * u, s.room), s.reference, side),
        turn: even(s.time * first.turn + s.at * first.by),
      };
      const [from, to, t] = side < 1 ? ['squircle', s.form[0], side] : s.form;
      traceShape(ctx, from, to, t, outer);
      ctx.fill();
      if (side < 1) others.forEach(drawLayer);

      if (s.lanes && side < 1) {
        const alpha = 1 - unit(side * 2.4);
        s.lanes.forEach(({ into, out, stopped }, i) => {
          lane(into, s.grow[0], s.lit[0][i], alpha, s.fine, i, step);
          lane(out, s.grow[1], s.lit[1][i], alpha, s.fine, i + 8, step);
          if (stopped && s.grow[1] === 1) gate(out[1], s.lit[1][i], alpha, s.fine);
        });
      }

      ctx.globalAlpha = 1;
      const inner = {
        cx: lerp(x + s.lean[0] * 20, x, side),
        cy: lerp(y + s.lean[1] * 20, y, side),
        size: lerp(Math.min(1.08 * u * s.beat, s.room * 0.5), s.reference * Math.sqrt(s.share), side),
        turn: even(s.at * 4.5),
      };
      const [a, b, k] = side <= 0 ? s.core : side < 1 ? [s.core[1], s.form[0], side] : s.form;
      traceShape(ctx, a, b, k, inner);
      ctx.fill();

      if (side > 0.6) {
        traceShape(ctx, from, to, t, outer);
        ctx.lineWidth = 2.5;
        for (const [color, alpha] of [[paper, 1], [field, 0.5]]) {
          ctx.strokeStyle = color;
          ctx.globalAlpha = (alpha * (side - 0.6)) / 0.4;
          ctx.stroke();
        }
      }
    }

    return { resize, begin, emblem, engine };
  }

  globalThis.C001apkCore = { create, laneAcross, laneAround };
})();
