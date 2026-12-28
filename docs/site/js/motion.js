// Damped Single-Device Continuous Scroll-Morph Engine (Miuix OS4 Edition).

const unit = (v) => Math.min(Math.max(v, 0), 1);
const lerp = (a, b, t) => a + (b - a) * t;
const smooth = (v) => {
  const t = unit(v);
  return t * t * (3 - 2 * t);
};
const span = (v, from, to) => unit((v - from) / (to - from));

const STAGE_STOPS = [0, 0.33, 0.68, 0.94];
const STAGE_NAMES = ["overview", "studio", "tablet", "gallery"];

export function initFlowMotion({
  simulator,
  setActiveNav,
  setCurtain,
  hasUserDraggedCurtain,
  onGalleryVisible,
}) {
  const root = document.documentElement;
  const stillQuery = window.matchMedia("(prefers-reduced-motion: reduce)");

  const track = document.getElementById("showcase");
  const pin = document.getElementById("flow-pin");
  const stageEl = document.getElementById("flow-stage");
  const flowCanvas = document.getElementById("flowlight-canvas");
  const flowFade = document.getElementById("flow-fade-bottom");
  const leftStack = document.getElementById("flow-left-stack");
  const topBar = document.getElementById("flow-top-bar");
  const scrollCue = document.getElementById("flow-scroll-cue");
  const device = document.getElementById("sim-device-shell");
  const deviceGlow = document.getElementById("flow-device-glow");
  const screenClip = document.getElementById("flow-device-screen-clip");
  const layerHero = document.getElementById("flow-layer-hero");
  const layerSim = document.getElementById("flow-layer-sim");
  const layerGallery = document.getElementById("flow-layer-gallery");
  const copySteps = [...document.querySelectorAll(".flow-copy-step")];
  const topSteps = [...document.querySelectorAll(".flow-top-step")];
  const jumpBtns = [...document.querySelectorAll("[data-stage-jump]")];
  const downloadEl = document.getElementById("download");
  const header = document.getElementById("site-header");

  const page = {
    w: window.innerWidth,
    h: window.innerHeight,
    stageW: 1200,
    trackTop: 0,
    trackHeight: 0,
    scroll: window.scrollY,
    y: window.scrollY,
    live: false,
    wide: true,
    pace: 60,
    mobileCopyH0: 240,
    mobileCopyH1: 180,
    mobileTopH: 108,
  };

  let activeStep = -1;
  let staticStep = 0;
  let rafId = 0;
  let lastTs = 0;

  function computeLive() {
    page.live = !stillQuery.matches;
    page.wide = window.innerWidth > 960;
    root.classList.toggle("live", page.live);
  }

  function applyStepClasses(step) {
    if (step === activeStep) return;
    activeStep = step;
    pin?.setAttribute("data-stage", STAGE_NAMES[step] || "overview");

    copySteps.forEach((el) => {
      const idx = Number(el.dataset.copyStep);
      el.classList.toggle("is-active", idx === step);
      el.classList.toggle("is-before", idx < step);
    });

    topSteps.forEach((el) => {
      const idx = Number(el.dataset.topStep);
      el.classList.toggle("is-active", idx === step);
    });

    jumpBtns.forEach((btn) => {
      if (btn.classList.contains("flow-dot") || btn.closest(".flow-mobile-tabs")) {
        btn.classList.toggle("is-active", Number(btn.dataset.stageJump) === step);
      }
    });

    if (step === 3) onGalleryVisible?.();
  }

  function renderFrame(p) {
    const t01 = smooth(span(p, 0.06, 0.24));
    const t12 = smooth(span(p, 0.42, 0.6));
    const t23 = smooth(span(p, 0.77, 0.87));

    const step = p < 0.16 ? 0 : p < 0.51 ? 1 : p < 0.82 ? 2 : 3;
    applyStepClasses(step);

    // 1. FlowLight backdrop gently dissolves to clean Miuix surface
    const flowOp = 1 - smooth(span(p, 0.03, 0.22));
    if (flowCanvas) flowCanvas.style.opacity = flowOp.toFixed(3);
    if (flowFade) flowFade.style.opacity = flowOp.toFixed(3);

    // 2. Scroll cue fades out immediately on scroll
    if (scrollCue) {
      const cueOp = 1 - span(p, 0, 0.08);
      scrollCue.style.opacity = cueOp.toFixed(3);
      scrollCue.style.transform = `translate3d(-50%, ${((1 - cueOp) * 12).toFixed(1)}px, 0)`;
      scrollCue.style.pointerEvents = cueOp > 0.2 ? "auto" : "none";
    }

    // 3. Left/Top copy column glides softly away as device unfolds into wide Tablet
    if (leftStack && page.live) {
      const leftOut = smooth(span(p, 0.4, 0.5));
      leftStack.style.opacity = (1 - leftOut).toFixed(3);
      leftStack.style.transform = page.wide
        ? `translate3d(${(-36 * leftOut).toFixed(1)}px, -50%, 0)`
        : `translate3d(0, ${(-22 * leftOut).toFixed(1)}px, 0)`;
      leftStack.style.pointerEvents = leftOut < 0.5 ? "auto" : "none";
    }

    // 4. Top compact header glides in for Wide Tablet & Curtain stages
    if (topBar && page.live) {
      const topIn = smooth(span(p, 0.52, 0.62));
      topBar.style.opacity = topIn.toFixed(3);
      topBar.style.transform = `translate3d(0, ${lerp(-14, 0, topIn).toFixed(1)}px, 0)`;
      topBar.style.pointerEvents = topIn > 0.5 ? "auto" : "none";
    }

    // 5. Continuous single-device geometry morph (Desktop horizontal split OR Mobile vertical flow!)
    if (device) {
      let w;
      let h;
      let r;
      let pad;
      let tx;
      let ty;

      if (page.live && page.wide) {
        const rightX = Math.min(286, page.stageW * 0.235);
        const w01 = lerp(324, 376, t01);
        const h01 = lerp(668, 736, t01);
        const r01 = lerp(46, 48, t01);
        const pad01 = lerp(9, 10, t01);

        const w12 = lerp(w01, 1080, t12);
        const h12 = lerp(h01, 628, t12);
        const r12 = lerp(r01, 32, t12);

        w = lerp(w12, 940, t23);
        h = lerp(h12, 636, t23);
        r = lerp(r12, 26, t23);
        pad = lerp(pad01, 0, t23);

        tx = lerp(rightX, -14, t12);
        ty = lerp(22, 54, t12);

        const availW = Math.max(320, page.stageW - 96);
        const availH = Math.max(420, page.h - lerp(114, 186, t12));
        const scale = Math.min(availW / w, availH / h, 1);

        device.style.width = `${w.toFixed(1)}px`;
        device.style.height = `${h.toFixed(1)}px`;
        device.style.padding = `${pad.toFixed(1)}px`;
        device.style.borderRadius = `${r.toFixed(1)}px`;
        device.style.transform = `translate3d(calc(-50% + ${tx.toFixed(1)}px), calc(-50% + ${ty.toFixed(1)}px), 0) scale(${scale.toFixed(4)})`;
      } else if (page.live) {
        // Mobile / Portrait / Narrow Side-Panel Continuous 60fps Scroll Morph!
        const dockReserve = 86;
        const copyTop = 66;
        const copyZoneH = lerp(lerp(page.mobileCopyH0, page.mobileCopyH1, t01), page.mobileTopH, t12);
        const stageTop = copyTop + copyZoneH + 14;
        const stageBottom = page.h - dockReserve;
        const availW = Math.max(260, page.w - 28);
        const availH = Math.max(240, stageBottom - stageTop);

        const tabW = page.w < 640 ? 880 : 1020;
        const tabH = page.w < 640 ? 570 : 620;
        const curW = Math.min(760, availW);
        const curFootH = curW < 480 ? 104 : 54;
        const curH = Math.min(availH, Math.round((curW * 1080) / 1600) + curFootH);

        const w01 = lerp(320, 368, t01);
        const h01 = lerp(658, 720, t01);
        const r01 = lerp(44, 46, t01);
        const pad01 = lerp(8, 9, t01);

        const w12 = lerp(w01, tabW, t12);
        const h12 = lerp(h01, tabH, t12);
        const r12 = lerp(r01, 30, t12);

        w = lerp(w12, curW, t23);
        h = lerp(h12, curH, t23);
        r = lerp(r12, 22, t23);
        pad = lerp(pad01, 0, t23);

        const scalePhone = Math.min(availW / w01, availH / h01, 1);
        const scaleTablet = Math.min(availW / tabW, availH / tabH, 1);
        const scale12 = lerp(scalePhone, scaleTablet, t12);
        const scale = lerp(scale12, 1, t23);

        const centerY = (stageTop + stageBottom) * 0.5;
        ty = centerY - page.h * 0.5;

        device.style.width = `${w.toFixed(1)}px`;
        device.style.height = `${h.toFixed(1)}px`;
        device.style.padding = `${pad.toFixed(1)}px`;
        device.style.borderRadius = `${r.toFixed(1)}px`;
        device.style.transform = `translate3d(-50%, calc(-50% + ${ty.toFixed(1)}px), 0) scale(${scale.toFixed(4)})`;
      } else {
        // Reduced-motion static sizing per selected tab
        w = step === 0 ? 304 : step === 1 ? 364 : step === 2 ? Math.min(920, page.w - 28) : Math.min(860, page.w - 28);
        h = step === 0 ? 626 : step === 1 ? 690 : step === 2 ? 600 : Math.round((w * 1080) / 1600) + 54;
        r = step <= 1 ? 46 : step === 2 ? 30 : 24;
        pad = step === 3 ? 0 : 9;
        device.style.width = `${w}px`;
        device.style.height = `${h}px`;
        device.style.padding = `${pad}px`;
        device.style.borderRadius = `${r}px`;
        device.style.transform = "";
      }

      if (screenClip) {
        screenClip.style.borderRadius = `${Math.max(0, r - pad).toFixed(1)}px`;
      }
      device.classList.toggle("is-frameless", t23 > 0.7);
      if (deviceGlow) {
        deviceGlow.style.opacity = lerp(0.95, 0.25, t12).toFixed(3);
      }
    }

    // 6. Clean sequential crossfades (no muddy double-exposure ghosting)
    const heroOut = smooth(span(p, 0.11, 0.18));
    const simIn = smooth(span(p, 0.16, 0.23));
    const simOut = smooth(span(p, 0.78, 0.83));
    const galIn = smooth(span(p, 0.83, 0.88));

    const heroOp = 1 - heroOut;
    const simOp = simIn * (1 - simOut);
    const galOp = galIn;

    if (layerHero) {
      layerHero.style.opacity = heroOp.toFixed(3);
      layerHero.classList.toggle("is-visible", heroOp > 0.05);
    }
    if (layerSim) {
      layerSim.style.opacity = simOp.toFixed(3);
      layerSim.classList.toggle("is-visible", simOp > 0.05);
    }
    if (layerGallery) {
      layerGallery.style.opacity = galOp.toFixed(3);
      layerGallery.classList.toggle("is-visible", galOp > 0.05);
    }

    // 7. Sync live simulator continuous Phone <-> Tablet morph
    simulator?.setContinuousMorph(t12);

    // 8. Gently sweep Android 16 Light/Dark curtain as user scrolls through Chapter 3
    if (page.live && galOp > 0.4 && !hasUserDraggedCurtain?.()) {
      const sweep = smooth(span(p, 0.88, 0.99));
      setCurtain?.(lerp(72, 28, sweep));
    }
  }

  function updateNav(y) {
    header?.classList.toggle("is-scrolled", y > 36);
    const dlTop = downloadEl ? downloadEl.getBoundingClientRect().top : Infinity;
    if (dlTop < page.h * 0.52) {
      setActiveNav?.("download");
    } else {
      setActiveNav?.(STAGE_NAMES[activeStep] || "overview");
    }
  }

  function draw(immediate = false) {
    const y = immediate ? page.scroll : page.y;
    const travel = Math.max(1, page.trackHeight - page.h);
    const p = page.live ? unit((y - page.trackTop) / travel) : STAGE_STOPS[staticStep];
    renderFrame(p);
    updateNav(y);
  }

  function tick(now) {
    rafId = 0;
    const dt = lastTs ? Math.min(now - lastTs, 64) : 16;
    lastTs = now;

    if (page.live) {
      const alpha = 1 - Math.exp(-dt / page.pace);
      page.y += (page.scroll - page.y) * alpha;
      if (Math.abs(page.scroll - page.y) < 0.25) page.y = page.scroll;
    } else {
      page.y = page.scroll;
    }

    draw(false);

    if (Math.abs(page.scroll - page.y) >= 0.25) {
      rafId = requestAnimationFrame(tick);
    } else {
      lastTs = 0;
    }
  }

  function kick() {
    if (!rafId) rafId = requestAnimationFrame(tick);
  }

  function measure() {
    computeLive();
    page.w = root.clientWidth;
    page.h = window.innerHeight;
    page.stageW = stageEl ? stageEl.clientWidth : Math.min(1240, page.w);
    page.trackTop = track ? track.getBoundingClientRect().top + window.scrollY : 0;
    page.trackHeight = track ? track.offsetHeight : page.h;
    page.scroll = window.scrollY;
    page.y = window.scrollY;
    if (!page.wide) {
      page.mobileCopyH0 = copySteps[0]?.offsetHeight || 220;
      page.mobileCopyH1 = copySteps[1]?.offsetHeight || 190;
      page.mobileTopH = Math.max(topSteps[0]?.offsetHeight || 96, topSteps[1]?.offsetHeight || 96);
    }
    draw(true);
  }

  function jumpToStage(stepIdx) {
    const clamped = Math.max(0, Math.min(STAGE_STOPS.length - 1, stepIdx));
    if (page.live && track) {
      const travel = Math.max(0, track.offsetHeight - page.h);
      const dest = page.trackTop + travel * STAGE_STOPS[clamped];
      window.scrollTo({ top: Math.max(0, dest), behavior: "smooth" });
    } else {
      staticStep = clamped;
      draw(true);
      if (track && window.scrollY > track.offsetTop + 120) {
        window.scrollTo({ top: track.offsetTop, behavior: "smooth" });
      }
    }
  }

  jumpBtns.forEach((btn) => {
    btn.addEventListener("click", (e) => {
      e.preventDefault();
      jumpToStage(Number(btn.dataset.stageJump));
    });
  });

  // Smooth scroll to Download anchor
  document.querySelectorAll('a[href="#download"]').forEach((link) => {
    link.addEventListener("click", (e) => {
      if (!downloadEl) return;
      e.preventDefault();
      const dest = downloadEl.getBoundingClientRect().top + window.scrollY - 24;
      window.scrollTo({ top: Math.max(0, dest), behavior: "smooth" });
    });
  });

  // Chapter 1 quick phone scene switcher
  document.querySelectorAll("[data-phone-scene]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const scene = btn.dataset.phoneScene;
      document.querySelectorAll("[data-phone-scene]").forEach((b) => {
        b.classList.toggle("is-active", b.dataset.phoneScene === scene);
      });
      if (scene === "article") simulator?.applyStageScene("reading-article");
      else if (scene === "tech") simulator?.applyStageScene("reading-tech");
      else simulator?.applyStageScene("os4");
    });
  });

  window.addEventListener(
    "scroll",
    () => {
      page.scroll = window.scrollY;
      kick();
    },
    { passive: true },
  );

  let resizeTimer = null;
  window.addEventListener(
    "resize",
    () => {
      clearTimeout(resizeTimer);
      resizeTimer = setTimeout(measure, 90);
    },
    { passive: true },
  );

  stillQuery.addEventListener?.("change", measure);

  measure();
  requestAnimationFrame(measure);

  return {
    remeasure: measure,
    jumpToStage,
  };
}
