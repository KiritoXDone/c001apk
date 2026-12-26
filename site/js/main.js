// Main orchestrator for c001apk Miuix OS4 Homepage.

import { FlowLightRenderer } from "./flowlight.js";
import { createI18n, LANGUAGES } from "./i18n.js";
import { initReleases } from "./releases.js";
import { initSimulator } from "./simulator.js";
import { SpringPillTracker } from "./spring.js";

const GALLERY_SETS = {
  browse: {
    light: "assets/screenshots/browse.webp",
    dark: "assets/screenshots/browse-dark.webp",
    captionKey: "gallery.capBrowse",
  },
  reading: {
    light: "assets/screenshots/reading.webp",
    dark: "assets/screenshots/reading-dark.webp",
    captionKey: "gallery.capReading",
  },
  customize: {
    light: "assets/screenshots/customize.webp",
    dark: "assets/screenshots/customize-dark.webp",
    captionKey: "gallery.capCustomize",
  },
};

function init() {
  const params = new URLSearchParams(window.location.search);
  const queryTheme = params.get("theme");
  const prefersDark = window.matchMedia("(prefers-color-scheme: dark)").matches;
  const themeState = {
    theme:
      queryTheme === "dark" || queryTheme === "light"
        ? queryTheme
        : localStorage.getItem("c001apk_theme") || (prefersDark ? "dark" : "light"),
    pureBlack: params.get("pureBlack") === "true" || localStorage.getItem("c001apk_pure_black") === "true",
    accent: params.get("accent") || localStorage.getItem("c001apk_accent") || "default",
    blur: localStorage.getItem("c001apk_blur") !== "false",
  };

  let toastTimer = null;
  const toastEl = document.getElementById("miuix-toast");
  function showToast(msg) {
    if (!toastEl) return;
    toastEl.textContent = msg;
    toastEl.classList.add("is-shown");
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => toastEl.classList.remove("is-shown"), 2400);
  }

  const i18n = createI18n();
  const flowCanvas = document.getElementById("flowlight-canvas");
  const flowLight = flowCanvas ? new FlowLightRenderer(flowCanvas) : null;

  let simulator = null;

  function applyTheme() {
    const root = document.documentElement;
    root.setAttribute("data-theme", themeState.theme);
    root.setAttribute("data-pure-black", String(themeState.pureBlack));
    root.setAttribute("data-accent", themeState.accent);
    root.setAttribute("data-blur", String(themeState.blur));

    localStorage.setItem("c001apk_theme", themeState.theme);
    localStorage.setItem("c001apk_pure_black", String(themeState.pureBlack));
    localStorage.setItem("c001apk_accent", themeState.accent);
    localStorage.setItem("c001apk_blur", String(themeState.blur));

    // Sync popup buttons & hero switch
    document.querySelectorAll("[data-theme-mode]").forEach((b) => {
      const m = b.dataset.themeMode;
      const active =
        (m === "light" && themeState.theme === "light") ||
        (m === "dark" && themeState.theme === "dark" && !themeState.pureBlack) ||
        (m === "pureBlack" && themeState.theme === "dark" && themeState.pureBlack);
      b.classList.toggle("is-active", active);
    });
    document.querySelectorAll("[data-accent-choice]").forEach((b) => {
      b.classList.toggle("is-active", b.dataset.accentChoice === themeState.accent);
    });
    document.getElementById("popup-blur-switch")?.setAttribute("aria-checked", String(themeState.blur));
    document.getElementById("hero-dark-switch")?.setAttribute("aria-checked", String(themeState.theme === "dark"));

    flowLight?.syncTheme();
    simulator?.rerender();
  }

  function updateTheme(patch) {
    Object.assign(themeState, patch);
    applyTheme();
  }

  // Initialize simulator
  simulator = initSimulator({
    themeState,
    onThemeChange: updateTheme,
    i18n,
    onToast: showToast,
  });

  // Apply initial theme & i18n
  applyTheme();
  i18n.applyDom();

  // ========================
  // Splash Infinity Unfold
  // ========================
  const heroIconBtn = document.getElementById("hero-app-icon");
  const triggerSplashUnfold = () => {
    if (!heroIconBtn) return;
    heroIconBtn.classList.remove("is-unfolding");
    void heroIconBtn.offsetWidth;
    heroIconBtn.classList.add("is-unfolding");
  };
  triggerSplashUnfold();
  heroIconBtn?.addEventListener("click", () => {
    triggerSplashUnfold();
    showToast("c001apk · 原生 AnimatedVectorDrawable 启动动画");
  });

  // Hero interactive mini widgets
  document.getElementById("hero-dark-switch")?.addEventListener("click", () => {
    updateTheme({ theme: themeState.theme === "dark" ? "light" : "dark" });
  });
  document.querySelectorAll("[data-hero-accent]").forEach((btn) => {
    btn.addEventListener("click", () => updateTheme({ accent: btn.dataset.heroAccent }));
  });

  // Subtle 3D mouse tilt on hero phone stage
  const heroStage = document.getElementById("hero-stage");
  const heroPhone = document.getElementById("hero-phone-stack");
  if (heroStage && heroPhone && !window.matchMedia("(prefers-reduced-motion: reduce)").matches) {
    heroStage.addEventListener("pointermove", (e) => {
      const r = heroStage.getBoundingClientRect();
      const nx = (e.clientX - r.left) / r.width - 0.5;
      const ny = (e.clientY - r.top) / r.height - 0.5;
      heroPhone.style.transform = `rotateY(${(nx * 10).toFixed(2)}deg) rotateX(${(-ny * 8).toFixed(2)}deg)`;
    });
    heroStage.addEventListener("pointerleave", () => {
      heroPhone.style.transition = "transform 0.6s cubic-bezier(0.22, 1, 0.36, 1)";
      heroPhone.style.transform = "rotateY(0deg) rotateX(0deg)";
      setTimeout(() => (heroPhone.style.transition = ""), 600);
    });
  }

  // ========================
  // OS4 Header Nav Spring Pill & Scroll-Spy
  // ========================
  const header = document.getElementById("site-header");
  const headerNav = document.getElementById("header-nav");
  const headerInd = document.getElementById("header-nav-indicator");
  const headerLinks = headerNav ? [...headerNav.querySelectorAll("a")] : [];
  const mobileLinks = [...document.querySelectorAll(".mobile-dock-capsule a")];
  const navPill = headerNav && headerInd ? new SpringPillTracker(headerNav, headerInd) : null;

  function setActiveSection(id) {
    headerLinks.forEach((a) => {
      const active = a.getAttribute("href") === `#${id}`;
      a.classList.toggle("is-active", active);
      if (active) navPill?.moveTo(a);
    });
    mobileLinks.forEach((a) => {
      a.classList.toggle("is-active", a.getAttribute("href") === `#${id}`);
    });
  }

  if (headerLinks.length) {
    requestAnimationFrame(() => navPill?.moveTo(headerLinks[0], true));
    window.addEventListener("resize", () => navPill?.remeasure(), { passive: true });
  }

  window.addEventListener(
    "scroll",
    () => {
      header?.classList.toggle("is-scrolled", window.scrollY > 36);
    },
    { passive: true },
  );

  const sections = ["overview", "studio", "gallery", "features", "download"]
    .map((id) => document.getElementById(id))
    .filter(Boolean);

  if ("IntersectionObserver" in window && sections.length) {
    const spy = new IntersectionObserver(
      (entries) => {
        const visible = entries
          .filter((e) => e.isIntersecting)
          .sort((a, b) => b.intersectionRatio - a.intersectionRatio)[0];
        if (visible?.target?.id) setActiveSection(visible.target.id);
      },
      { rootMargin: "-25% 0px -55% 0px", threshold: [0.1, 0.35, 0.6] },
    );
    sections.forEach((s) => spy.observe(s));
  }

  // ========================
  // Anchored OS4 Glass Popups (Theme & Language)
  // ========================
  const popups = [
    { btn: document.getElementById("theme-popup-btn"), panel: document.getElementById("theme-popup") },
    { btn: document.getElementById("lang-popup-btn"), panel: document.getElementById("lang-popup") },
  ];

  function closeAllPopups() {
    popups.forEach(({ btn, panel }) => {
      panel?.classList.remove("is-open");
      btn?.setAttribute("aria-expanded", "false");
    });
  }

  popups.forEach(({ btn, panel }) => {
    btn?.addEventListener("click", (e) => {
      e.stopPropagation();
      const wasOpen = panel?.classList.contains("is-open");
      closeAllPopups();
      if (!wasOpen) {
        panel?.classList.add("is-open");
        btn.setAttribute("aria-expanded", "true");
      }
    });
    panel?.addEventListener("click", (e) => e.stopPropagation());
  });

  document.addEventListener("click", closeAllPopups);
  document.addEventListener("keydown", (e) => {
    if (e.key === "Escape") {
      closeAllPopups();
      document.getElementById("gallery-lightbox")?.classList.remove("is-open");
    }
  });

  // Theme popup handlers
  document.querySelectorAll("[data-theme-mode]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const m = btn.dataset.themeMode;
      if (m === "light") updateTheme({ theme: "light", pureBlack: false });
      if (m === "dark") updateTheme({ theme: "dark", pureBlack: false });
      if (m === "pureBlack") updateTheme({ theme: "dark", pureBlack: true });
    });
  });

  document.querySelectorAll("[data-accent-choice]").forEach((btn) => {
    btn.addEventListener("click", () => updateTheme({ accent: btn.dataset.accentChoice }));
  });

  document.getElementById("popup-blur-switch")?.addEventListener("click", () => {
    updateTheme({ blur: !themeState.blur });
  });

  // Populate Language Menu Popup
  const langMenu = document.getElementById("lang-popup-list");
  function renderLangMenu() {
    if (!langMenu) return;
    langMenu.innerHTML = LANGUAGES.map(
      (l) => `
      <button type="button" class="popup-menu-item${i18n.lang === l.code ? " is-selected" : ""}" data-lang-pick="${l.code}">
        <span>${l.label}</span>
        <span>${i18n.lang === l.code ? "✓" : ""}</span>
      </button>`,
    ).join("");
    langMenu.querySelectorAll("[data-lang-pick]").forEach((btn) => {
      btn.addEventListener("click", () => {
        i18n.setLang(btn.dataset.langPick);
        closeAllPopups();
      });
    });
  }
  renderLangMenu();

  // Bento mini language pills
  document.querySelectorAll("[data-bento-lang]").forEach((btn) => {
    btn.addEventListener("click", () => i18n.setLang(btn.dataset.bentoLang));
  });

  i18n.subscribe((nextLang) => {
    renderLangMenu();
    document.querySelectorAll("[data-bento-lang]").forEach((btn) => {
      btn.classList.toggle("is-active", btn.dataset.bentoLang === nextLang);
    });
    updateGalleryCaption();
    simulator?.rerender();
    requestAnimationFrame(() => navPill?.remeasure());
  });

  // Bento bar-style interactive pills
  document.querySelectorAll("[data-bento-bar]").forEach((btn) => {
    btn.addEventListener("click", () => {
      document.querySelectorAll("[data-bento-bar]").forEach((b) => b.classList.remove("is-active"));
      btn.classList.add("is-active");
      const style = btn.dataset.bentoBar;
      simulator?.setBarStyles({ bottom: style, top: style === "classic" ? "classic" : "os4" });
      showToast(`已联动切换模拟器底栏为 ${btn.textContent}`);
    });
  });

  // ========================
  // Real OS4 Screenshot Split-Curtain Comparator & Lightbox
  // ========================
  let activeGalleryKey = "browse";
  let curtainPct = 50;

  const galleryTabsWrap = document.getElementById("gallery-segmented");
  const galleryInd = document.getElementById("gallery-segmented-indicator");
  const galleryPill = galleryTabsWrap && galleryInd ? new SpringPillTracker(galleryTabsWrap, galleryInd) : null;
  const curtainShell = document.getElementById("curtain-shell");
  const curtainViewport = document.getElementById("curtain-viewport");
  const curtainOverlay = document.getElementById("curtain-overlay");
  const curtainDivider = document.getElementById("curtain-divider");
  const curtainLightImg = document.getElementById("curtain-light-img");
  const curtainDarkImg = document.getElementById("curtain-dark-img");
  const curtainCaption = document.getElementById("curtain-caption");

  function setCurtain(pct) {
    curtainPct = Math.max(0, Math.min(100, pct));
    if (curtainOverlay) curtainOverlay.style.clipPath = `inset(0 ${(100 - curtainPct).toFixed(2)}% 0 0)`;
    if (curtainDivider) curtainDivider.style.left = `${curtainPct.toFixed(2)}%`;
  }

  function updateGalleryCaption() {
    if (!curtainCaption) return;
    curtainCaption.textContent = i18n.t(GALLERY_SETS[activeGalleryKey].captionKey);
  }

  function selectGallery(key, btnEl) {
    const spec = GALLERY_SETS[key];
    if (!spec) return;
    activeGalleryKey = key;
    if (curtainLightImg) curtainLightImg.src = spec.light;
    if (curtainDarkImg) curtainDarkImg.src = spec.dark;
    updateGalleryCaption();
    document.querySelectorAll("[data-gallery-tab]").forEach((b) => {
      b.classList.toggle("is-active", b.dataset.galleryTab === key);
    });
    if (btnEl) galleryPill?.moveTo(btnEl);
  }

  document.querySelectorAll("[data-gallery-tab]").forEach((btn) => {
    btn.addEventListener("click", () => selectGallery(btn.dataset.galleryTab, btn));
  });
  requestAnimationFrame(() => {
    const firstTab = document.querySelector("[data-gallery-tab].is-active");
    if (firstTab) galleryPill?.moveTo(firstTab, true);
    updateGalleryCaption();
    setCurtain(50);
  });

  if (curtainViewport) {
    let dragging = false;
    const updateFromClientX = (clientX) => {
      const r = curtainViewport.getBoundingClientRect();
      setCurtain(((clientX - r.left) / r.width) * 100);
    };
    curtainViewport.addEventListener("pointerdown", (e) => {
      dragging = true;
      curtainShell?.classList.add("is-dragging");
      curtainViewport.setPointerCapture(e.pointerId);
      updateFromClientX(e.clientX);
    });
    curtainViewport.addEventListener("pointermove", (e) => {
      if (!dragging) return;
      updateFromClientX(e.clientX);
    });
    const endDrag = (e) => {
      if (!dragging) return;
      dragging = false;
      curtainShell?.classList.remove("is-dragging");
      try {
        curtainViewport.releasePointerCapture(e.pointerId);
      } catch {
        // ignore
      }
    };
    curtainViewport.addEventListener("pointerup", endDrag);
    curtainViewport.addEventListener("pointercancel", endDrag);
  }

  document.querySelectorAll("[data-curtain-preset]").forEach((btn) => {
    btn.addEventListener("click", () => setCurtain(Number(btn.dataset.curtainPreset)));
  });

  // Lightbox
  const lightbox = document.getElementById("gallery-lightbox");
  const lightboxImg = document.getElementById("lightbox-img");
  document.getElementById("gallery-zoom-btn")?.addEventListener("click", () => {
    const spec = GALLERY_SETS[activeGalleryKey];
    if (!lightbox || !lightboxImg || !spec) return;
    lightboxImg.src = themeState.theme === "dark" ? spec.dark : spec.light;
    lightbox.classList.add("is-open");
  });
  document.getElementById("lightbox-close")?.addEventListener("click", () => lightbox?.classList.remove("is-open"));
  lightbox?.addEventListener("click", (e) => {
    if (e.target === lightbox) lightbox.classList.remove("is-open");
  });

  // ========================
  // Bento Cursor Specular Glow & Scroll Reveal
  // ========================
  document.querySelectorAll(".bento-card").forEach((card) => {
    card.addEventListener(
      "pointermove",
      (e) => {
        const r = card.getBoundingClientRect();
        card.style.setProperty("--mx", `${((e.clientX - r.left) / r.width) * 100}%`);
        card.style.setProperty("--my", `${((e.clientY - r.top) / r.height) * 100}%`);
      },
      { passive: true },
    );
  });

  const reveals = [...document.querySelectorAll("[data-reveal]")];
  const revealVisibleNow = () => {
    const vh = window.innerHeight || 900;
    reveals.forEach((el) => {
      if (el.classList.contains("is-visible")) return;
      const r = el.getBoundingClientRect();
      if (r.top < vh + 120 && r.bottom > -120) {
        el.classList.add("is-visible");
      }
    });
  };
  if ("IntersectionObserver" in window && reveals.length) {
    const revealObs = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) {
            entry.target.classList.add("is-visible");
            revealObs.unobserve(entry.target);
          }
        });
      },
      { threshold: 0.01, rootMargin: "80px 0px 80px 0px" },
    );
    reveals.forEach((el) => revealObs.observe(el));
    revealVisibleNow();
    window.addEventListener("hashchange", () => setTimeout(revealVisibleNow, 60));
    window.addEventListener("scroll", revealVisibleNow, { passive: true });
  } else {
    reveals.forEach((el) => el.classList.add("is-visible"));
  }

  // Releases & Changelog
  initReleases({ onToast: showToast });
}

if (document.readyState === "loading") {
  document.addEventListener("DOMContentLoaded", init);
} else {
  init();
}
