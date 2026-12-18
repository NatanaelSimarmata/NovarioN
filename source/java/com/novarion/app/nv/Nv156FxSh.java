package com.novarion.app.nv;

/**
 * NovarioN 1.23 r5 (fx, item 9): GLSL ES 1.00 sources of the 14 new video effects. Pure Java (no android.*), so the VM
 * tests render exactly these strings with Mesa (qa156/fx). One fragment shader per effect, applied to the WHOLE composed
 * frame (background, video, layers, lyrics). Every size is relative to the short side of the frame ("A" = aspect vector,
 * 1 unit = short side) and every animation depends only on T (seconds of the video), so preview (small) and export
 * (up to 4K, any FPS) look the same. Uniforms: s = frame, b = small blurred frame, R = size in px, T = seconds, K = strength.
 */
public final class Nv156FxSh {
    private Nv156FxSh() {}

    public static final String VS =
            "attribute vec2 aPos; attribute vec2 aTex; varying vec2 v;\n"
          + "void main(){ v = aTex; gl_Position = vec4(aPos, 0.0, 1.0); }\n";

    /** Shared header: precision, uniforms, helpers. */
    public static final String HEAD =
            "#ifdef GL_FRAGMENT_PRECISION_HIGH\nprecision highp float;\n#else\nprecision mediump float;\n#endif\n"
          + "varying vec2 v; uniform sampler2D s; uniform sampler2D b; uniform vec2 R; uniform float T; uniform float K;\n"
          + "vec2 A(){ return R / min(R.x, R.y); }\n"
          + "float luma(vec3 c){ return dot(c, vec3(0.299, 0.587, 0.114)); }\n"
          + "float h12(vec2 p){ vec3 q = fract(vec3(p.xyx) * 0.1031); q += dot(q, q.yzx + 33.33); return fract((q.x + q.y) * q.z); }\n"
          + "vec4 h42(vec2 p){ vec4 q = fract(vec4(p.xyxy) * vec4(0.1031, 0.1030, 0.0973, 0.1099)); q += dot(q, q.wzxy + 33.33);"
          + " return fract((q.xxyz + q.yzzw) * q.zywx); }\n"
          + "vec3 hue(float h){ return clamp(abs(fract(h + vec3(0.0, 0.6667, 0.3333)) * 6.0 - 3.0) - 1.0, 0.0, 1.0); }\n";

    /** Plain copy (fallback / blit). */
    public static final String COPY = "void main(){ gl_FragColor = vec4(texture2D(s, v).rgb, 1.0); }\n";

    /** 4-tap box downsample (half-texel offsets come in through R = source size). */
    public static final String DOWN =
            "void main(){ vec2 o = 0.5 / R; vec3 c = texture2D(s, v + vec2(-o.x, -o.y)).rgb + texture2D(s, v + vec2(o.x, -o.y)).rgb"
          + " + texture2D(s, v + vec2(-o.x, o.y)).rgb + texture2D(s, v + vec2(o.x, o.y)).rgb; gl_FragColor = vec4(c * 0.25, 1.0); }\n";

    /** Separable 9-tap gaussian; direction in K (x) and T (y) — texel units of the small target R. */
    public static final String BLUR =
            "void main(){ vec2 d = vec2(K, T) / R; vec3 c = texture2D(s, v).rgb * 0.2270270;"
          + " c += (texture2D(s, v + d * 1.3846154).rgb + texture2D(s, v - d * 1.3846154).rgb) * 0.3162162;"
          + " c += (texture2D(s, v + d * 3.2307692).rgb + texture2D(s, v - d * 3.2307692).rgb) * 0.0702703;"
          + " gl_FragColor = vec4(c, 1.0); }\n";

    // ------------------------------------------------------------------ effects (index = Nv156FxPure id)
    /** 0 Kaca pecah: the frame seen through a shattered pane (Voronoi shards, each shifted/zoomed, crack lines, glints). */
    static final String SHATTER =
            "void main(){ vec2 a = A(); vec2 p = v * a * 5.5; vec2 ip = floor(p), fp = fract(p);\n"
          + " float d1 = 9.0, d2 = 9.0; vec2 id = vec2(0.0), cc = vec2(0.0);\n"
          + " for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) { vec2 n = vec2(float(x), float(y));"
          + "  vec2 o = n + 0.15 + 0.7 * vec2(h12(ip + n), h12(ip + n + 71.3)); float d = length(fp - o);"
          + "  if (d < d1) { d2 = d1; d1 = d; id = ip + n; cc = o; } else if (d < d2) { d2 = d; } }\n"
          + " vec4 h = h42(id * 1.7 + 3.1); vec2 cen = (ip + cc) / (a * 5.5);\n"
          + " vec2 uv = v + (h.xy - 0.5) * 0.045 * K / a + (v - cen) * (h.z - 0.5) * 0.10 * K;\n"
          + " vec3 c = texture2D(s, clamp(uv, 0.0, 1.0)).rgb; c *= 1.0 + (h.w - 0.5) * 0.35 * K;\n"
          + " float e = d2 - d1; float crack = 1.0 - smoothstep(0.0, 0.045, e);\n"
          + " c = mix(c, vec3(1.0), crack * 0.75 * K); c *= 1.0 - 0.35 * K * (1.0 - smoothstep(0.045, 0.11, e)) * (1.0 - crack);\n"
          + " float g = fract(dot(v * a, vec2(0.62, 0.78)) * 0.6 - T * 0.18); g = smoothstep(0.07, 0.0, abs(g - 0.5));\n"
          + " c += g * step(0.55, h.z) * 0.28 * K;\n"
          + " gl_FragColor = vec4(clamp(c, 0.0, 1.0), 1.0); }\n";

    /** 1 Cetakan retro: two-ink risograph halftone (pink + teal) on paper, slight misregistration. */
    static final String RETRO =
            "float dotk(vec2 q, float ang, float cells, float ch, out vec2 cuv){ float cs = cos(ang), sn = sin(ang);\n"
          + " mat2 m = mat2(cs, -sn, sn, cs); vec2 g = m * q * cells; vec2 cen = floor(g) + 0.5;\n"
          + " cuv = (cen * m) / cells; return length(fract(g) - 0.5); }\n"
          + "void main(){ vec2 a = A(); vec2 q = v * a; float cells = 95.0; float aa = cells / min(R.x, R.y) + 0.02;\n"
          + " vec2 c1, c2; float d1 = dotk(q, 0.2618, cells, 0.0, c1); float d2 = dotk(q + vec2(0.0035, -0.0025), 1.309, cells, 0.0, c2);\n"
          + " vec3 s1 = texture2D(s, clamp(c1 / a, 0.0, 1.0)).rgb; vec3 s2 = texture2D(s, clamp((c2 - vec2(0.0035, -0.0025)) / a, 0.0, 1.0)).rgb;\n"
          + " float i1 = clamp(1.0 - pow(s1.g * 0.7 + s1.b * 0.3, 0.55), 0.0, 1.0); float i2 = clamp(1.0 - pow(s2.r * 0.75 + s2.g * 0.25, 0.55), 0.0, 1.0);\n"
          + " float r1 = sqrt(i1) * 0.62, r2 = sqrt(i2) * 0.62;\n"
          + " float k1 = smoothstep(r1 + aa, r1 - aa, d1) * step(0.02, i1), k2 = smoothstep(r2 + aa, r2 - aa, d2) * step(0.02, i2);\n"
          + " vec3 paper = vec3(0.96, 0.93, 0.85); vec3 pink = vec3(1.0, 0.36, 0.58), teal = vec3(0.05, 0.50, 0.62);\n"
          + " vec3 pr = paper * mix(vec3(1.0), pink, k1) * mix(vec3(1.0), teal, k2);\n"
          + " float n = h12(floor(q * 600.0)) - 0.5; pr += n * 0.035;\n"
          + " vec3 c = texture2D(s, v).rgb; gl_FragColor = vec4(clamp(mix(c, pr, K), 0.0, 1.0), 1.0); }\n";

    /** 2 Sinar tepi: neon glow on the edges (Sobel), colour slowly cycling. */
    static final String EDGE =
            "float L(vec2 uv){ return luma(texture2D(s, uv).rgb); }\n"
          + "void main(){ vec2 o = vec2(0.0026) / A();\n"
          + " float tl = L(v + vec2(-o.x, o.y)), t = L(v + vec2(0.0, o.y)), tr = L(v + o), l = L(v - vec2(o.x, 0.0)), r = L(v + vec2(o.x, 0.0));\n"
          + " float bl = L(v - o), bm = L(v - vec2(0.0, o.y)), br = L(v + vec2(o.x, -o.y));\n"
          + " float gx = (tr + 2.0 * r + br) - (tl + 2.0 * l + bl), gy = (tl + 2.0 * t + tr) - (bl + 2.0 * bm + br);\n"
          + " float e = smoothstep(0.10, 0.55, length(vec2(gx, gy)));\n"
          + " vec3 neon = hue(T * 0.08 + v.y * 0.45 + v.x * 0.15) * 1.15 + 0.15;\n"
          + " vec3 c = texture2D(s, v).rgb; c = c * (1.0 - 0.55 * K) + neon * e * 1.5 * K;\n"
          + " gl_FragColor = vec4(clamp(c, 0.0, 1.0), 1.0); }\n";

    /** 3 HDR: local contrast + tone curve + vibrance. */
    static final String HDR =
            "void main(){ vec2 o = vec2(0.006) / A(); vec3 c = texture2D(s, v).rgb;\n"
          + " vec3 m = texture2D(s, v + vec2(o.x, 0.0)).rgb + texture2D(s, v - vec2(o.x, 0.0)).rgb + texture2D(s, v + vec2(0.0, o.y)).rgb"
          + " + texture2D(s, v - vec2(0.0, o.y)).rgb + texture2D(s, v + o * 1.8).rgb + texture2D(s, v - o * 1.8).rgb"
          + " + texture2D(s, v + vec2(o.x, -o.y) * 1.8).rgb + texture2D(s, v + vec2(-o.x, o.y) * 1.8).rgb; m *= 0.125;\n"
          + " vec3 x = c + (c - m) * 2.2 * K; vec3 bb = texture2D(b, v).rgb; x += (c - bb) * 0.6 * K;\n"
          + " x = mix(x, x * x * (3.0 - 2.0 * x), 0.55 * K); float l = luma(x); x = mix(vec3(l), x, 1.0 + 0.5 * K);\n"
          + " gl_FragColor = vec4(clamp(x, 0.0, 1.0), 1.0); }\n";

    /** 4 Riak: water ripples spreading from the centre (plus a second, slower source). */
    static final String RIPPLE =
            "vec2 rip(vec2 q, vec2 c0, float f, float sp, out float w){ vec2 d = q - c0; float r = length(d);"
          + " w = sin(r * f - T * sp) * exp(-r * 1.4); return r > 0.0001 ? d / r * w : vec2(0.0); }\n"
          + "void main(){ vec2 a = A(); vec2 q = v * a; float w1, w2;\n"
          + " vec2 d = rip(q, a * 0.5, 46.0, 5.0, w1) + 0.6 * rip(q, a * vec2(0.25, 0.78), 34.0, 3.4, w2);\n"
          + " vec2 uv = clamp(v + d * 0.022 * K / a, 0.0, 1.0); vec3 c = texture2D(s, uv).rgb;\n"
          + " c += vec3(0.85, 0.95, 1.0) * max(w1 + 0.6 * w2, 0.0) * 0.16 * K; c *= 1.0 - min(w1 + 0.6 * w2, 0.0) * -0.10 * K;\n"
          + " gl_FragColor = vec4(clamp(c, 0.0, 1.0), 1.0); }\n";

    /** 5 Luminans: deep shadows, luminous highlights that bloom, and a soft band of light passing through them. */
    static final String LUMA =
            "void main(){ vec2 a = A(); vec3 c = texture2D(s, v).rgb; vec3 bb = texture2D(b, v).rgb; float l = luma(c);\n"
          + " float hi = smoothstep(0.18, 0.75, luma(bb));\n"
          + " float sw = 0.5 + 0.5 * sin(dot(v * a, vec2(2.2, 3.1)) - T * 1.5); sw = sw * sw * sw;\n"
          + " vec3 x = c * mix(1.0, 0.45 + 0.55 * smoothstep(0.0, 0.55, l), K);\n"
          + " x += bb * (0.35 + hi * 1.6) * (0.7 + 0.8 * sw) * K; x += vec3(0.9, 0.95, 1.0) * (0.25 + hi) * sw * 0.22 * K;\n"
          + " gl_FragColor = vec4(clamp(x, 0.0, 1.0), 1.0); }\n";

    /** 6 Kromatik: RGB split, radial, slowly breathing. */
    static final String CHROMA =
            "void main(){ vec2 c0 = v - 0.5; float w = 1.0 + 0.3 * sin(T * 2.1);\n"
          + " vec2 d = c0 * 0.028 * K * w + vec2(0.0035 * K, 0.0);\n"
          + " float r = texture2D(s, clamp(v + d, 0.0, 1.0)).r, g = texture2D(s, v).g, bl = texture2D(s, clamp(v - d, 0.0, 1.0)).b;\n"
          + " gl_FragColor = vec4(r, g, bl, 1.0); }\n";

    /** 7 Perapian: glowing embers rising from the bottom, warm light below. */
    static final String EMBERS =
            "vec3 layer(vec2 q, float sc, float sp, float seed){ vec2 p = q * sc; p.y -= T * sp * sc;"
          + " p.x += sin(p.y * 0.8 + T * 1.3 + seed) * 0.35; vec2 ip = floor(p), fp = fract(p); vec3 acc = vec3(0.0);\n"
          + " for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) { vec2 n = vec2(float(x), float(y)); vec4 h = h42(ip + n + seed * 17.0);"
          + "  if (h.z > 0.32 + 0.45 * K) continue; vec2 o = n + 0.2 + 0.6 * h.xy; float d = length(fp - o);"
          + "  float r = 0.035 + 0.05 * h.w; float f = 0.55 + 0.45 * sin(T * (3.0 + 6.0 * h.w) + h.x * 40.0);"
          + "  float g = r * r / (d * d + r * r * 0.25) * smoothstep(0.5, 0.0, d);"
          + "  acc += mix(vec3(1.0, 0.30, 0.04), vec3(1.0, 0.78, 0.30), h.y) * g * f; } return acc; }\n"
          + "void main(){ vec2 q = v * A(); vec3 c = texture2D(s, v).rgb;\n"
          + " vec3 e = layer(q, 6.0, 0.10, 1.0) + layer(q, 10.0, 0.16, 2.0) * 0.8 + layer(q, 15.0, 0.22, 3.0) * 0.6;\n"
          + " float fall = 0.35 + 0.65 * smoothstep(1.05, 0.0, v.y);\n"
          + " c += e * fall * (0.6 + 0.6 * K); c += vec3(0.30, 0.09, 0.0) * K * pow(1.0 - v.y, 2.5) * 0.7;\n"
          + " gl_FragColor = vec4(clamp(c, 0.0, 1.0), 1.0); }\n";

    /** 8 Bintik salju: falling snow in three depths. */
    static final String SNOW =
            "float layer(vec2 q, float sc, float sp, float seed, float sz){ vec2 p = q * sc; p.y += T * sp * sc;"
          + " p.x += sin(p.y * 0.6 + T * 0.9 + seed) * 0.4; vec2 ip = floor(p), fp = fract(p); float acc = 0.0;\n"
          + " for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) { vec2 n = vec2(float(x), float(y)); vec4 h = h42(ip + n + seed * 23.0);"
          + "  if (h.z > 0.40 + 0.55 * K) continue; vec2 o = n + 0.2 + 0.6 * h.xy; float d = length(fp - o);"
          + "  float r = sz * (0.6 + 0.8 * h.w); acc = max(acc, smoothstep(r, r * 0.25, d) * (0.6 + 0.4 * h.w)); } return acc; }\n"
          + "void main(){ vec2 q = v * A(); vec3 c = texture2D(s, v).rgb;\n"
          + " float f = max(max(layer(q, 5.0, 0.09, 1.0, 0.075), layer(q, 9.0, 0.13, 2.0, 0.07) * 0.85), layer(q, 16.0, 0.2, 3.0, 0.06) * 0.7);\n"
          + " c = mix(c, vec3(1.0), f * (0.55 + 0.45 * K)); c = mix(c, c * vec3(0.94, 0.98, 1.06) + 0.02, 0.5 * K);\n"
          + " gl_FragColor = vec4(clamp(c, 0.0, 1.0), 1.0); }\n";

    /** 9 Bingkai prisma: iridescent glass frame that refracts the picture, rainbow light leak. */
    static final String PRISM =
            "void main(){ vec2 a = A(); vec2 q = v * a; float de = min(min(q.x, a.x - q.x), min(q.y, a.y - q.y));\n"
          + " float bw = 0.035 + 0.025 * K; float inb = 1.0 - smoothstep(bw - 0.004, bw + 0.004, de);\n"
          + " vec2 tc = (vec2(0.5) - v) * 0.03 * inb; vec3 sp = vec3(texture2D(s, clamp(v + tc * 1.6, 0.0, 1.0)).r, texture2D(s, clamp(v + tc, 0.0, 1.0)).g,"
          + " texture2D(s, clamp(v + tc * 0.4, 0.0, 1.0)).b);\n"
          + " vec3 rb = hue(dot(q, vec2(0.7, 0.45)) * 0.9 - T * 0.12);\n"
          + " vec3 c = mix(texture2D(s, v).rgb, sp * 0.85 + rb * 0.35 + 0.05, inb * K);\n"
          + " c += vec3(1.0) * exp(-abs(de - bw) * min(R.x, R.y) * 0.35) * 0.55 * K;\n"
          + " float lk = smoothstep(0.22, 0.0, abs(q.x - q.y * 0.55 - 0.12 - 0.12 * sin(T * 0.45))) * smoothstep(1.1, 0.1, length(q - vec2(0.0, a.y)));\n"
          + " c += hue(q.y * 1.5 + T * 0.07) * lk * 0.32 * K;\n"
          + " gl_FragColor = vec4(clamp(c, 0.0, 1.0), 1.0); }\n";

    /** 10 Sinar lembut: soft dreamy glow (screen of the blurred frame). */
    static final String SOFT =
            "void main(){ vec3 c = texture2D(s, v).rgb; vec3 bb = texture2D(b, v).rgb;\n"
          + " vec3 g = bb * (1.0 + 1.8 * smoothstep(0.15, 0.8, luma(bb))); vec3 x = 1.0 - (1.0 - c) * (1.0 - clamp(g * 1.1 * K, 0.0, 1.0)); x = mix(x, mix(x, bb * 1.15, 0.3), K);\n"
          + " x = mix(x, x * vec3(1.03, 1.0, 1.04) + 0.015, K);\n"
          + " gl_FragColor = vec4(clamp(x, 0.0, 1.0), 1.0); }\n";

    /** 11 VHS: line jitter, tracking band, chroma shift, scanlines, tape noise, faded colour. */
    static final String VHS =
            "void main(){ float tq = mod(floor(T * 24.0), 997.0); float ln = floor(v.y * 240.0);\n"
          + " float yb = fract(-T * 0.11); float band = smoothstep(0.07, 0.0, abs(v.y - yb));\n"
          + " float j = (h12(vec2(ln, tq)) - 0.5) * 0.004 * K + band * (h12(vec2(ln * 1.3, tq + 5.0)) - 0.5) * 0.035 * K;\n"
          + " vec2 uv = vec2(clamp(v.x + j, 0.0, 1.0), v.y); float cs = 0.0065 * K;\n"
          + " vec3 c = vec3(texture2D(s, vec2(clamp(uv.x + cs, 0.0, 1.0), uv.y)).r, texture2D(s, uv).g, texture2D(s, vec2(clamp(uv.x - cs, 0.0, 1.0), uv.y)).b);\n"
          + " float l = luma(c); c = mix(c, vec3(l), 0.18 * K); c = c * (1.0 - 0.06 * K) + vec3(0.05, 0.035, 0.02) * K;\n"
          + " c *= 1.0 - 0.16 * K * (0.5 + 0.5 * sin(v.y * 240.0 * 6.2831853));\n"
          + " float n = h12(floor(v * vec2(720.0, 405.0)) + tq * 1.37) - 0.5; c += n * 0.07 * K + band * h12(vec2(floor(v.x * 160.0), ln + tq)) * 0.28 * K;\n"
          + " vec2 d = v - 0.5; c *= 1.0 - 0.35 * K * dot(d, d);\n"
          + " gl_FragColor = vec4(clamp(c, 0.0, 1.0), 1.0); }\n";

    /** 12 Butiran film: animated grain (24 steps/s at any FPS), flicker, vignette, the odd scratch. */
    static final String GRAIN =
            "void main(){ vec2 a = A(); float tq = mod(floor(T * 24.0), 997.0); vec3 c = texture2D(s, v).rgb;\n"
          + " vec2 g = floor(v * a * 820.0); float n = h12(g + tq * vec2(3.17, 1.91)) + h12(g * 1.37 + tq * vec2(1.13, 2.71)) - 1.0;\n"
          + " float l = luma(c); c += n * 0.24 * K * (0.4 + 2.6 * l * (1.0 - l));\n"
          + " c *= 1.0 + (h12(vec2(tq, 3.0)) - 0.5) * 0.06 * K;\n"
          + " vec2 d = (v - 0.5) * a / max(a.x, a.y); c *= 1.0 - 0.45 * K * smoothstep(0.25, 0.75, length(d));\n"
          + " float sx = h12(vec2(tq, 9.0)); float scr = step(0.72, h12(vec2(tq, 11.0))) * smoothstep(0.0012, 0.0, abs(v.x - sx));\n"
          + " c = mix(c, vec3(0.92), scr * 0.5 * K);\n"
          + " gl_FragColor = vec4(clamp(c, 0.0, 1.0), 1.0); }\n";

    /** 13 Bokeh: soft out-of-focus light discs drifting, picture slightly defocused. */
    static final String BOKEH =
            "vec3 layer(vec2 q, float sc, float seed, float al){ vec2 p = q * sc + vec2(T * 0.05 * seed, -T * 0.08); vec2 ip = floor(p), fp = fract(p); vec3 acc = vec3(0.0);\n"
          + " for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) { vec2 n = vec2(float(x), float(y)); vec4 h = h42(ip + n + seed * 31.0);"
          + "  if (h.z > 0.45 + 0.4 * K) continue; vec2 o = n + 0.25 + 0.5 * h.xy; float d = length(fp - o); float r = 0.16 + 0.17 * h.w;"
          + "  float disc = smoothstep(r, r - 0.04, d); float rim = smoothstep(0.05, 0.0, abs(d - r * 0.9)) * 0.5;"
          + "  vec2 cuv = clamp((ip + o - vec2(T * 0.05 * seed, -T * 0.08)) / sc / A(), 0.0, 1.0);"
          + "  vec3 col = mix(texture2D(b, cuv).rgb * 1.6 + 0.12, hue(h.x * 0.25 + 0.05 + seed * 0.4), 0.35);"
          + "  float f = 0.65 + 0.35 * sin(T * (0.8 + h.y) + h.w * 30.0); acc += col * (disc + rim) * al * f; } return acc; }\n"
          + "void main(){ vec2 q = v * A(); vec3 c = mix(texture2D(s, v).rgb, texture2D(b, v).rgb, 0.35 * K);\n"
          + " vec3 bo = layer(q, 3.2, 1.0, 0.26) + layer(q, 5.5, 2.0, 0.2) + layer(q, 8.0, 3.0, 0.14);\n"
          + " c = 1.0 - (1.0 - c) * (1.0 - clamp(bo * (0.6 + 0.6 * K), 0.0, 1.0));\n"
          + " gl_FragColor = vec4(clamp(c, 0.0, 1.0), 1.0); }\n";

    /** Fragment body of effect id (Nv156FxPure ids). */
    public static String body(int id) {
        switch (id) {
            case 0: return SHATTER;
            case 1: return RETRO;
            case 2: return EDGE;
            case 3: return HDR;
            case 4: return RIPPLE;
            case 5: return LUMA;
            case 6: return CHROMA;
            case 7: return EMBERS;
            case 8: return SNOW;
            case 9: return PRISM;
            case 10: return SOFT;
            case 11: return VHS;
            case 12: return GRAIN;
            case 13: return BOKEH;
            default: return COPY;
        }
    }

    /** Full fragment source of effect id (HEAD + body). */
    public static String fs(int id) { return HEAD + body(id); }
    public static String fsCopy() { return HEAD + COPY; }
    public static String fsDown() { return HEAD + DOWN; }
    public static String fsBlur() { return HEAD + BLUR; }
}
