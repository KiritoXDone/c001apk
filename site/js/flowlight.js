// Original WebGL2 / Canvas2D FlowLight Aurora Shader inspired by HyperOS & Miuix AboutScreen.

const VERT_SRC = `#version 300 es
in vec2 a_pos;
out vec2 v_uv;
void main() {
  v_uv = a_pos * 0.5 + 0.5;
  gl_Position = vec4(a_pos, 0.0, 1.0);
}`;

const FRAG_SRC = `#version 300 es
precision highp float;

in vec2 v_uv;
out vec4 outColor;

uniform vec2 u_res;
uniform float u_time;
uniform float u_dark;
uniform float u_pure_black;
uniform vec2 u_pointer;
uniform vec3 u_accent;

float hash21(vec2 p) {
  p = fract(p * vec2(123.34, 456.21));
  p += dot(p, p + 45.32);
  return fract(p.x * p.y);
}

float valueNoise(vec2 p) {
  vec2 i = floor(p);
  vec2 f = fract(p);
  vec2 u = f * f * (3.0 - 2.0 * f);
  return mix(
    mix(hash21(i), hash21(i + vec2(1.0, 0.0)), u.x),
    mix(hash21(i + vec2(0.0, 1.0)), hash21(i + vec2(1.0, 1.0)), u.x),
    u.y
  );
}

vec3 lightPalette(vec2 uv, float t, vec2 ptr) {
  vec2 p1 = vec2(0.16 + 0.14 * sin(t * 0.34), 0.80 + 0.12 * cos(t * 0.27)) + ptr * 0.05;
  vec2 p2 = vec2(0.84 + 0.13 * cos(t * 0.31), 0.76 + 0.14 * sin(t * 0.29)) - ptr * 0.05;
  vec2 p3 = vec2(0.56 + 0.18 * sin(t * 0.23 + 1.4), 0.30 + 0.14 * cos(t * 0.36)) + ptr * 0.04;
  vec2 p4 = vec2(0.24 + 0.15 * cos(t * 0.28 + 2.1), 0.26 + 0.12 * sin(t * 0.32));

  vec3 base = vec3(0.985, 0.986, 0.996);
  vec3 c1 = vec3(1.00, 0.86, 0.93); // airy sakura blush
  vec3 c2 = vec3(0.80, 0.87, 1.00); // luminous sky periwinkle
  vec3 c3 = mix(vec3(0.89, 0.85, 1.00), u_accent * 0.28 + 0.72, 0.30); // soft lavender mist
  vec3 c4 = vec3(0.83, 0.93, 1.00); // crisp ice blue

  float n = valueNoise(uv * 2.0 + vec2(t * 0.12, -t * 0.09)) * 0.10;
  float w1 = smoothstep(0.92, 0.0, length((uv - p1) * vec2(1.0, 1.15)) + n);
  float w2 = smoothstep(0.95, 0.0, length((uv - p2) * vec2(1.0, 1.1)) - n * 0.45);
  float w3 = smoothstep(0.88, 0.0, length((uv - p3) * vec2(1.1, 1.0)) + n * 0.5);
  float w4 = smoothstep(0.84, 0.0, length(uv - p4));

  vec3 col = base;
  col = mix(col, c1, w1 * 0.68);
  col = mix(col, c2, w2 * 0.66);
  col = mix(col, c3, w3 * 0.54);
  col = mix(col, c4, w4 * 0.42);
  return col;
}

vec3 darkPalette(vec2 uv, float t, vec2 ptr) {
  vec2 p1 = vec2(0.22 + 0.17 * sin(t * 0.32), 0.80 + 0.13 * cos(t * 0.26)) + ptr * 0.06;
  vec2 p2 = vec2(0.78 + 0.15 * cos(t * 0.29), 0.68 + 0.17 * sin(t * 0.31)) - ptr * 0.05;
  vec2 p3 = vec2(0.50 + 0.22 * sin(t * 0.22 + 1.2), 0.26 + 0.15 * cos(t * 0.35)) + ptr * 0.04;
  vec2 p4 = vec2(0.82 + 0.14 * cos(t * 0.25 + 2.4), 0.22 + 0.14 * sin(t * 0.30));

  vec3 base = mix(vec3(0.055, 0.062, 0.090), vec3(0.0, 0.0, 0.0), u_pure_black);
  vec3 c1 = vec3(0.03, 0.42, 0.68); // ocean cyan
  vec3 c2 = vec3(0.16, 0.18, 0.62); // deep sapphire
  vec3 c3 = mix(vec3(0.32, 0.14, 0.56), u_accent * 0.65, 0.35); // aurora indigo-accent
  vec3 c4 = vec3(0.05, 0.25, 0.58); // twilight blue

  float n = valueNoise(uv * 2.4 + vec2(-t * 0.11, t * 0.08)) * 0.14;
  float w1 = smoothstep(0.95, 0.0, length((uv - p1) * vec2(0.95, 1.15)) + n);
  float w2 = smoothstep(0.98, 0.0, length((uv - p2) * vec2(1.0, 1.1)) - n * 0.4);
  float w3 = smoothstep(0.88, 0.0, length((uv - p3) * vec2(1.1, 1.0)) + n * 0.5);
  float w4 = smoothstep(0.86, 0.0, length(uv - p4));

  float intensity = mix(1.0, 0.55, u_pure_black);
  vec3 col = base;
  col += c1 * w1 * 0.72 * intensity;
  col += c2 * w2 * 0.78 * intensity;
  col += c3 * w3 * 0.58 * intensity;
  col += c4 * w4 * 0.52 * intensity;
  return clamp(col, 0.0, 1.0);
}

void main() {
  vec2 uv = v_uv;
  vec3 l = lightPalette(uv, u_time, u_pointer);
  vec3 d = darkPalette(uv, u_time, u_pointer);
  vec3 col = mix(l, d, u_dark);

  // Subtle film-grain dither to eliminate 8-bit gradient banding
  float dither = (hash21(gl_FragCoord.xy + fract(u_time)) - 0.5) * (6.0 / 255.0);
  outColor = vec4(clamp(col + dither, 0.0, 1.0), 1.0);
}`;

function parseCssRgb(str) {
  const parts = str.split(",").map((s) => Number(s.trim()) / 255);
  if (parts.length === 3 && parts.every((n) => !Number.isNaN(n))) return parts;
  return [52 / 255, 130 / 255, 255 / 255];
}

export class FlowLightRenderer {
  constructor(canvas) {
    this.canvas = canvas;
    this.isDark = false;
    this.darkProgress = 0;
    this.isPureBlack = false;
    this.pureBlackProgress = 0;
    this.accent = [52 / 255, 130 / 255, 255 / 255];
    this.pointer = { x: 0, y: 0, tx: 0, ty: 0 };
    this.visible = true;
    this.reducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    this.rafId = null;
    this.time = 1.4;
    this.lastTs = 0;

    this.gl = canvas.getContext("webgl2", { antialias: false, alpha: false, powerPreference: "low-power" });
    if (this.gl) {
      this._initWebGL();
    } else {
      this.ctx2d = canvas.getContext("2d");
    }

    this._bindEvents();
    this.syncTheme();
    this.resize();
    this.start();
  }

  _initWebGL() {
    const gl = this.gl;
    const compile = (type, src) => {
      const sh = gl.createShader(type);
      gl.shaderSource(sh, src);
      gl.compileShader(sh);
      return sh;
    };
    const prog = gl.createProgram();
    gl.attachShader(prog, compile(gl.VERTEX_SHADER, VERT_SRC));
    gl.attachShader(prog, compile(gl.FRAGMENT_SHADER, FRAG_SRC));
    gl.linkProgram(prog);
    if (!gl.getProgramParameter(prog, gl.LINK_STATUS)) {
      this.gl = null;
      this.ctx2d = this.canvas.getContext("2d");
      return;
    }
    this.program = prog;
    const buf = gl.createBuffer();
    gl.bindBuffer(gl.ARRAY_BUFFER, buf);
    gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 1, -1, -1, 1, 1, 1]), gl.STATIC_DRAW);
    const loc = gl.getAttribLocation(prog, "a_pos");
    gl.enableVertexAttribArray(loc);
    gl.vertexAttribPointer(loc, 2, gl.FLOAT, false, 0, 0);

    this.uRes = gl.getUniformLocation(prog, "u_res");
    this.uTime = gl.getUniformLocation(prog, "u_time");
    this.uDark = gl.getUniformLocation(prog, "u_dark");
    this.uPureBlack = gl.getUniformLocation(prog, "u_pure_black");
    this.uPointer = gl.getUniformLocation(prog, "u_pointer");
    this.uAccent = gl.getUniformLocation(prog, "u_accent");
  }

  _bindEvents() {
    window.addEventListener("resize", () => this.resize(), { passive: true });
    window.addEventListener(
      "pointermove",
      (e) => {
        if (!this.visible) return;
        this.pointer.tx = (e.clientX / window.innerWidth - 0.5) * 2;
        this.pointer.ty = (e.clientY / window.innerHeight - 0.5) * -2;
      },
      { passive: true },
    );

    if ("IntersectionObserver" in window) {
      const obs = new IntersectionObserver(
        (entries) => {
          this.visible = entries[0]?.isIntersecting ?? true;
          if (this.visible) this.start();
        },
        { threshold: 0.01 },
      );
      obs.observe(this.canvas);
    }
  }

  syncTheme() {
    const root = document.documentElement;
    this.isDark = root.getAttribute("data-theme") === "dark";
    this.isPureBlack = root.getAttribute("data-pure-black") === "true";
    const rgb = getComputedStyle(root).getPropertyValue("--primary-rgb");
    if (rgb) this.accent = parseCssRgb(rgb);
    if (this.reducedMotion) {
      this.darkProgress = this.isDark ? 1 : 0;
      this.pureBlackProgress = this.isPureBlack ? 1 : 0;
      this._drawFrame();
    }
  }

  resize() {
    const dpr = Math.min(window.devicePixelRatio || 1, 1.5);
    const rect = this.canvas.getBoundingClientRect();
    const w = Math.max(2, Math.floor(rect.width * dpr));
    const h = Math.max(2, Math.floor(rect.height * dpr));
    if (this.canvas.width !== w || this.canvas.height !== h) {
      this.canvas.width = w;
      this.canvas.height = h;
    }
    if (this.gl) {
      this.gl.viewport(0, 0, w, h);
    }
    this._drawFrame();
  }

  start() {
    if (this.rafId || !this.visible) return;
    if (this.reducedMotion) {
      this._drawFrame();
      return;
    }
    this.lastTs = performance.now();
    const loop = (now) => {
      if (!this.visible) {
        this.rafId = null;
        return;
      }
      const dt = Math.min((now - this.lastTs) / 1000, 0.05);
      this.lastTs = now;
      this.time += dt;
      this.darkProgress += ((this.isDark ? 1 : 0) - this.darkProgress) * Math.min(1, dt * 6);
      this.pureBlackProgress += ((this.isPureBlack ? 1 : 0) - this.pureBlackProgress) * Math.min(1, dt * 6);
      this.pointer.x += (this.pointer.tx - this.pointer.x) * Math.min(1, dt * 3.5);
      this.pointer.y += (this.pointer.ty - this.pointer.y) * Math.min(1, dt * 3.5);
      this._drawFrame();
      this.rafId = requestAnimationFrame(loop);
    };
    this.rafId = requestAnimationFrame(loop);
  }

  _drawFrame() {
    if (this.gl && this.program) {
      const gl = this.gl;
      gl.useProgram(this.program);
      gl.uniform2f(this.uRes, this.canvas.width, this.canvas.height);
      gl.uniform1f(this.uTime, this.time);
      gl.uniform1f(this.uDark, this.darkProgress);
      gl.uniform1f(this.uPureBlack, this.pureBlackProgress);
      gl.uniform2f(this.uPointer, this.pointer.x, this.pointer.y);
      gl.uniform3f(this.uAccent, this.accent[0], this.accent[1], this.accent[2]);
      gl.drawArrays(gl.TRIANGLE_STRIP, 0, 4);
      return;
    }

    if (!this.ctx2d) return;
    const ctx = this.ctx2d;
    const w = this.canvas.width;
    const h = this.canvas.height;
    ctx.fillStyle = this.isDark ? (this.isPureBlack ? "#000000" : "#0e1018") : "#fafbff";
    ctx.fillRect(0, 0, w, h);

    const blobs = this.isDark
      ? [
          { x: 0.25 + 0.1 * Math.sin(this.time * 0.4), y: 0.25, r: 0.6, c: "rgba(18, 108, 186, 0.45)" },
          { x: 0.78, y: 0.35 + 0.1 * Math.cos(this.time * 0.35), r: 0.65, c: "rgba(56, 42, 168, 0.48)" },
          { x: 0.5, y: 0.75, r: 0.55, c: "rgba(32, 82, 186, 0.34)" },
        ]
      : [
          { x: 0.20 + 0.1 * Math.sin(this.time * 0.4), y: 0.20, r: 0.62, c: "rgba(255, 212, 232, 0.72)" },
          { x: 0.82, y: 0.24 + 0.1 * Math.cos(this.time * 0.35), r: 0.64, c: "rgba(196, 214, 255, 0.76)" },
          { x: 0.52, y: 0.72, r: 0.58, c: "rgba(226, 216, 255, 0.58)" },
        ];

    for (const b of blobs) {
      const grad = ctx.createRadialGradient(w * b.x, h * b.y, 0, w * b.x, h * b.y, Math.max(w, h) * b.r);
      grad.addColorStop(0, b.c);
      grad.addColorStop(1, "transparent");
      ctx.fillStyle = grad;
      ctx.fillRect(0, 0, w, h);
    }
  }
}
