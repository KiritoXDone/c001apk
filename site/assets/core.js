(() => {
  'use strict';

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

  // Soft HyperOS FlowLight dark aurora palettes per browsing scene.
  const PALETTES = [
    [[52, 130, 255], [102, 74, 224], [30, 174, 232]],  // Feed & Markdown
    [[74, 114, 255], [134, 82, 245], [56, 198, 228]],  // AI Summary
    [[148, 86, 240], [228, 82, 148], [64, 142, 255]],  // Live Photos & CoolPic
    [[48, 136, 255], [242, 138, 48], [84, 96, 232]],   // Digital & Charts
    [[24, 174, 158], [58, 132, 255], [104, 88, 228]],  // Replies & Threads
    [[52, 130, 255], [76, 172, 255], [126, 92, 242]],  // Bar & Blur Lab
  ];

  function mixRgb(a, b, t) {
    return [
      Math.round(lerp(a[0], b[0], t)),
      Math.round(lerp(a[1], b[1], t)),
      Math.round(lerp(a[2], b[2], t)),
    ];
  }

  function create(canvas) {
    const ctx = canvas.getContext('2d');
    let w = 0;
    let h = 0;
    let dpr = 1;

    function resize(width, height) {
      const next = Math.min(devicePixelRatio || 1, 2);
      if (width === w && height === h && next === dpr) return;
      [w, h, dpr] = [width, height, next];
      canvas.width = Math.round(w * dpr);
      canvas.height = Math.round(h * dpr);
    }

    function drawOrb(cx, cy, radius, rgb, alpha) {
      const grad = ctx.createRadialGradient(cx, cy, 0, cx, cy, radius);
      grad.addColorStop(0, `rgba(${rgb[0]},${rgb[1]},${rgb[2]},${alpha.toFixed(3)})`);
      grad.addColorStop(0.52, `rgba(${rgb[0]},${rgb[1]},${rgb[2]},${(alpha * 0.36).toFixed(3)})`);
      grad.addColorStop(1, `rgba(${rgb[0]},${rgb[1]},${rgb[2]},0)`);
      ctx.fillStyle = grad;
      ctx.beginPath();
      ctx.arc(cx, cy, radius, 0, Math.PI * 2);
      ctx.fill();
    }

    function render({ zoom, enter, scenePos, time, lean }) {
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
      ctx.clearRect(0, 0, w, h);

      // Blend ambient HyperOS FlowLight orbs smoothly across scenes
      const maxIndex = PALETTES.length - 1;
      const clamped = Math.min(Math.max(scenePos, 0), maxIndex);
      const idx = Math.min(Math.floor(clamped), maxIndex - 1);
      const frac = clamped - idx;
      const c0 = mixRgb(PALETTES[idx][0], PALETTES[idx + 1][0], frac);
      const c1 = mixRgb(PALETTES[idx][1], PALETTES[idx + 1][1], frac);
      const c2 = mixRgb(PALETTES[idx][2], PALETTES[idx + 1][2], frac);

      const driftX = Math.sin(time * 0.32) * w * 0.045 + lean[0] * 38;
      const driftY = Math.cos(time * 0.27) * h * 0.045 + lean[1] * 30;
      const baseR = Math.max(w, h) * 0.56;

      drawOrb(w * 0.74 + driftX, h * 0.28 + driftY, baseR, c0, 0.32);
      drawOrb(w * 0.24 - driftX * 0.8, h * 0.76 - driftY * 0.7, baseR * 0.92, c1, 0.26);
      drawOrb(w * 0.56 + driftY * 0.6, h * 0.58 - driftX * 0.6, baseR * 0.76, c2, 0.18);

      // Zoom cleanly through c001apk's real infinity ribbon emblem during Act 1
      if (zoom < 0.995) {
        const small = Math.min(w * 0.64, h * 0.7) / 340;
        const far = Math.hypot(w, h) * 0.72;
        const k = small * (far / MARK_EYE.r / small) ** smooth(zoom);
        const pull = smooth(zoom * 1.55);
        const rise = ((1 - smooth(enter * 1.35)) * 0.15 - (1 - enter) * 0.28) * h;
        const eyeX = lerp(w * 0.5 + (MARK_EYE.x - 256) * small, w * 0.5, pull);
        const eyeY = lerp(h * 0.43, h * 0.5, pull) + rise;
        const fade = 1 - smooth((zoom - 0.78) / 0.22);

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
        ctx.globalAlpha = 0.52 * fade;
        ctx.stroke(MARK_CROSS);
        ctx.globalAlpha = 0.96 * fade;
        ctx.stroke(MARK_LOOP);
        ctx.restore();
      }
    }

    return { resize, render };
  }

  globalThis.C001apkCore = { create };
})();
