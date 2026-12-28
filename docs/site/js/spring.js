// Real damped spring physics inspired by Jetpack Compose spring() & DampedDragAnimation.

export class SpringValue {
  constructor(initial = 0, { stiffness = 360, dampingRatio = 0.82, precision = 0.001 } = {}) {
    this.value = initial;
    this.target = initial;
    this.velocity = 0;
    this.stiffness = stiffness;
    this.dampingRatio = dampingRatio;
    this.precision = precision;
  }

  setTarget(target, { stiffness, dampingRatio } = {}) {
    this.target = target;
    if (stiffness !== undefined) this.stiffness = stiffness;
    if (dampingRatio !== undefined) this.dampingRatio = dampingRatio;
  }

  snap(val) {
    this.value = val;
    this.target = val;
    this.velocity = 0;
  }

  step(dt) {
    const clampedDt = Math.min(dt, 0.032);
    const damping = 2 * this.dampingRatio * Math.sqrt(this.stiffness);
    const displacement = this.value - this.target;
    const accel = -this.stiffness * displacement - damping * this.velocity;
    this.velocity += accel * clampedDt;
    this.value += this.velocity * clampedDt;

    if (Math.abs(this.velocity) < this.precision && Math.abs(this.value - this.target) < this.precision) {
      this.value = this.target;
      this.velocity = 0;
      return false;
    }
    return true;
  }
}

/**
 * Animates a sliding OS4 pill indicator behind a set of sibling tabs/buttons
 * using real spring physics for both x-offset and width, plus optional
 * squash-and-stretch drag interaction (matching DampedDragAnimation).
 */
export class SpringPillTracker {
  constructor(containerEl, indicatorEl, { draggable = false, onSelect = null } = {}) {
    this.container = containerEl;
    this.indicator = indicatorEl;
    this.draggable = draggable;
    this.onSelect = onSelect;
    this.x = new SpringValue(0, { stiffness: 460, dampingRatio: 0.82, precision: 0.05 });
    this.w = new SpringValue(64, { stiffness: 460, dampingRatio: 0.84, precision: 0.05 });
    this.scaleX = new SpringValue(1, { stiffness: 250, dampingRatio: 0.6, precision: 0.002 });
    this.scaleY = new SpringValue(1, { stiffness: 250, dampingRatio: 0.7, precision: 0.002 });
    this.rafId = null;
    this.lastTs = 0;
    this.isDragging = false;
    this.dragOffset = 0;
    this.dragStartX = 0;
    this.dragMoved = false;
    this.activeEl = null;

    if (draggable) this._bindDrag();
  }

  moveTo(el, instant = false) {
    if (!el || !this.container || !this.indicator) return;
    this.activeEl = el;
    const cRect = this.container.getBoundingClientRect();
    const tRect = el.getBoundingClientRect();
    if (tRect.width === 0) return;
    const padLeft = parseFloat(getComputedStyle(this.container).paddingLeft) || 0;
    const targetX = tRect.left - cRect.left - padLeft;
    const targetW = tRect.width;

    if (instant) {
      this.x.snap(targetX);
      this.w.snap(targetW);
      this.scaleX.snap(1);
      this.scaleY.snap(1);
      this._render();
      return;
    }

    this.x.setTarget(targetX);
    this.w.setTarget(targetW);
    this._kick();
  }

  remeasure() {
    if (this.activeEl) this.moveTo(this.activeEl, true);
  }

  _kick() {
    if (this.rafId) return;
    this.lastTs = performance.now();
    const tick = (now) => {
      const dt = (now - this.lastTs) / 1000;
      this.lastTs = now;
      const a = this.x.step(dt);
      const b = this.w.step(dt);
      const c = this.scaleX.step(dt);
      const d = this.scaleY.step(dt);
      this._render();
      if (a || b || c || d || this.isDragging) {
        this.rafId = requestAnimationFrame(tick);
      } else {
        this.rafId = null;
      }
    };
    this.rafId = requestAnimationFrame(tick);
  }

  _render() {
    this.indicator.style.width = `${Math.max(0, this.w.value).toFixed(2)}px`;
    this.indicator.style.transform = `translate3d(${this.x.value.toFixed(2)}px, 0, 0) scale(${this.scaleX.value.toFixed(3)}, ${this.scaleY.value.toFixed(3)})`;
  }

  _bindDrag() {
    let lastClientX = 0;

    this.container.addEventListener("pointerdown", (e) => {
      const items = [...this.container.querySelectorAll("[data-pill-item]")];
      if (!items.length) return;
      this.isDragging = true;
      this.dragMoved = false;
      this.dragStartX = e.clientX;
      lastClientX = e.clientX;
      this.container.setPointerCapture(e.pointerId);
      // Slight tactile expansion on press (matches LiquidGlassBottomBar pressedScale)
      this.scaleX.setTarget(1.08);
      this.scaleY.setTarget(1.06);
      this._kick();
    });

    this.container.addEventListener("pointermove", (e) => {
      if (!this.isDragging) return;
      const dx = e.clientX - lastClientX;
      lastClientX = e.clientX;
      if (Math.abs(e.clientX - this.dragStartX) > 6) {
        this.dragMoved = true;
      }
      if (!this.dragMoved) return;

      const items = [...this.container.querySelectorAll("[data-pill-item]")];
      if (!items.length) return;
      const cRect = this.container.getBoundingClientRect();
      const padLeft = parseFloat(getComputedStyle(this.container).paddingLeft) || 0;
      const innerWidth = cRect.width - padLeft * 2;
      const pillW = this.w.value;
      const rawX = e.clientX - cRect.left - padLeft - pillW / 2;
      const clampedX = Math.max(-6, Math.min(innerWidth - pillW + 6, rawX));

      // Velocity-driven squash & stretch matching DampedDragAnimation.kt
      const stretch = Math.min(0.18, Math.abs(dx) * 0.011);
      this.x.setTarget(clampedX, { stiffness: 780, dampingRatio: 0.9 });
      this.scaleX.setTarget(1.08 + stretch);
      this.scaleY.setTarget(1.05 - stretch * 0.55);
      this._kick();
    });

    const finishDrag = (e) => {
      if (!this.isDragging) return;
      this.isDragging = false;
      try {
        this.container.releasePointerCapture(e.pointerId);
      } catch {
        // Ignore if pointer capture already released
      }

      const items = [...this.container.querySelectorAll("[data-pill-item]")];
      this.scaleX.setTarget(1);
      this.scaleY.setTarget(1);
      this.x.stiffness = 460;
      this.x.dampingRatio = 0.82;

      if (this.dragMoved && items.length) {
        const cRect = this.container.getBoundingClientRect();
        const padLeft = parseFloat(getComputedStyle(this.container).paddingLeft) || 0;
        const centerX = this.x.value + this.w.value / 2 + cRect.left + padLeft;
        let closest = items[0];
        let bestDist = Infinity;
        for (const item of items) {
          const r = item.getBoundingClientRect();
          const dist = Math.abs(r.left + r.width / 2 - centerX);
          if (dist < bestDist) {
            bestDist = dist;
            closest = item;
          }
        }
        this.moveTo(closest);
        if (this.onSelect) this.onSelect(closest);
      } else if (this.activeEl) {
        this.moveTo(this.activeEl);
      }
      this._kick();
    };

    this.container.addEventListener("pointerup", finishDrag);
    this.container.addEventListener("pointercancel", finishDrag);
  }
}
