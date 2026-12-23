(() => {
  'use strict';

  const { traceSquircle } = globalThis.C001apkForms;
  const unit = (value) => Math.min(Math.max(value, 0), 1);
  const lerp = (a, b, t) => a + (b - a) * t;
  const smooth = (value) => {
    const t = unit(value);
    return t * t * (3 - 2 * t);
  };

  // Exact infinity mark geometry from app/src/main/res/drawable/ic_launcher_foreground.xml.
  const MARK_LOOP = new Path2D('M214,298 A59.4,59.4 0 1,1 214,214 L298,298 A59.4,59.4 0 1,0 298,214');
  const MARK_CROSS = new Path2D('M298,214 L214,298');
  const MARK_EYE = { x: 340, y: 256, r: 40 };

  // Concentric frosted glass Miuix squircle rings (calm, architectural, zero wavy blobs).
  const RINGS = [
    { scale: 2.35, fillAlpha: 0.05, strokeAlpha: 0.14, power: 3.4, depth: 5 },
    { scale: 1.78, fillAlpha: 0.08, strokeAlpha: 0.2, power: 3.6, depth: 10 },
    { scale: 1.34, fillAlpha: 0.13, strokeAlpha: 0.28, power: 3.8, depth: 15 },
  ];
  const TRACKS = [-1, 0, 1];
  const DASH = [14, 16];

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
    let accent = '#3482ff';

    function resize(width, height) {
      const next = Math.min(devicePixelRatio || 1, 2);
      if (width === w && height === h && next === dpr) return;
      [w, h, dpr] = [width, height, next];
      canvas.width = Math.round(w * dpr);
      canvas.height = Math.round(h * dpr);
    }

    function begin() {
      accent = ink.getPropertyValue('--primary').trim() || '#3482ff';
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
      ctx.clearRect(0, 0, w, h);
      ctx.globalAlpha = 1;
      ctx.lineCap = 'round';
    }

    function emblem({ zoom, enter, hub }) {
      const small = Math.min(w * 0.68, h * 0.74) / 340;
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
      ctx.strokeStyle = '#ebf0f7';
      ctx.lineWidth = 38;
      ctx.lineCap = 'round';
      ctx.lineJoin = 'round';
      ctx.globalAlpha = 0.56 * (1 - smooth((zoom - 0.85) / 0.15));
      ctx.stroke(MARK_CROSS);
      ctx.globalAlpha = 0.96 * (1 - smooth((zoom - 0.88) / 0.12));
      ctx.stroke(MARK_LOOP);
      ctx.restore();
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
      return { x: eyeX, y: eyeY, room: (MARK_EYE.r * k * 0.84) / 0.46 };
    }

    function lane(tracks, grow, lit, alpha, fine, index, step) {
      flowed[index] += step * lerp(0.04, 0.16, lit);
      ctx.setLineDash(DASH);
      ctx.strokeStyle = lit > 0.35 ? '#ffffff' : accent;
      ctx.lineWidth = lerp(2.2, 4.4, lit) * fine;
      ctx.globalAlpha = lerp(0.24, 0.95, lit) * alpha;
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
      ctx.strokeStyle = '#ffffff';
      ctx.lineWidth = 5 * fine;
      ctx.globalAlpha = lerp(0.35, 0.95, lit) * alpha;
      ctx.beginPath();
      ctx.moveTo(d[0] + dx * 14 - dy * 18, d[1] + dy * 14 + dx * 18);
      ctx.lineTo(d[0] + dx * 14 + dy * 18, d[1] + dy * 14 - dx * 18);
      ctx.stroke();
    }

    function engine(s) {
      const { x, y, u, step, side } = s;

      // Subtle accent radial glow behind the glass squircle hub
      const glowRadius = Math.max(40, lerp(u * 1.9, s.reference * 0.72, side));
      const glow = ctx.createRadialGradient(x, y, 0, x, y, glowRadius);
      glow.addColorStop(0, accent);
      glow.addColorStop(1, 'transparent');
      ctx.globalAlpha = 0.28;
      ctx.fillStyle = glow;
      ctx.beginPath();
      ctx.arc(x, y, glowRadius, 0, Math.PI * 2);
      ctx.fill();

      // Concentric frosted glass Miuix squircle rings
      const [first, ...others] = RINGS;
      const outerSize = lerp(Math.min(first.scale * u, s.room), s.reference * 0.92, side);
      const outerBox = {
        cx: x + s.lean[0] * first.depth * (1 - side),
        cy: y + s.lean[1] * first.depth * (1 - side),
        size: outerSize,
        turn: 0,
      };
      const outerPower = lerp(first.power, s.specPower, side);
      traceSquircle(ctx, outerPower, outerBox);
      ctx.fillStyle = '#ffffff';
      ctx.globalAlpha = lerp(first.fillAlpha, 0.14, side);
      ctx.fill();
      ctx.strokeStyle = '#ffffff';
      ctx.lineWidth = 1.5;
      ctx.globalAlpha = lerp(first.strokeAlpha, 0.42, side);
      ctx.stroke();

      if (side < 1) {
        for (const ring of others) {
          const ringSize = Math.min(ring.scale * u, s.room);
          traceSquircle(ctx, ring.power, {
            cx: x + s.lean[0] * ring.depth,
            cy: y + s.lean[1] * ring.depth,
            size: ringSize,
            turn: 0,
          });
          ctx.fillStyle = '#ffffff';
          ctx.globalAlpha = ring.fillAlpha * (1 - side);
          ctx.fill();
          ctx.strokeStyle = '#ffffff';
          ctx.lineWidth = 1.25;
          ctx.globalAlpha = ring.strokeAlpha * (1 - side);
          ctx.stroke();
        }
      }

      if (s.lanes && side < 1) {
        const alpha = 1 - unit(side * 2.4);
        s.lanes.forEach(({ into, out, stopped }, i) => {
          lane(into, s.grow[0], s.lit[0][i], alpha, s.fine, i, step);
          lane(out, s.grow[1], s.lit[1][i], alpha, s.fine, i + 8, step);
          if (stopped && s.grow[1] === 1) gate(out[1], s.lit[1][i], alpha, s.fine);
        });
      }

      // Inner solid crisp white Miuix Squircle core / Spec highlight gauge
      const innerSize = lerp(Math.min(0.92 * u * s.beat, s.room * 0.5), s.reference * 0.92 * Math.sqrt(s.share), side);
      const innerBox = {
        cx: lerp(x + s.lean[0] * 18, x, side),
        cy: lerp(y + s.lean[1] * 18, y, side),
        size: innerSize,
        turn: 0,
      };
      traceSquircle(ctx, lerp(3.8, s.specPower, side), innerBox);
      ctx.fillStyle = '#ffffff';
      ctx.globalAlpha = 0.96;
      ctx.fill();
    }

    return { resize, begin, emblem, engine };
  }

  globalThis.C001apkCore = { create, laneAcross, laneAround };
})();
