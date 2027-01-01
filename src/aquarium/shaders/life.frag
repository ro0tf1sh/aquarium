in vec3 vPos, vNor, vOwnNor; in vec4 vBody; in vec2 vFree; flat in vec4 vTint; flat in float vChance, vPhase; out vec4 oCol;
uniform int uLook; uniform float uScales;
float band(float x, float at, float half_, float soft) { return smoothstep(half_ + soft, half_, abs(x - at)); }
float bell(float x, float at, float w) { x = (x - at) / w; return exp(-x * x); }

void main() {
    float s = vBody.x, y = vBody.y, part = vBody.z, edge = vFree.y; bool body = part < 0.5, eye = part > 2.5 && part < 3.5 && (uLook < 20 || uLook == 23);
    vec3 view = normalize(uEye.xyz - vPos), n = normalize(vNor); if (dot(n, view) < 0.0 && !body) n = -n;
    float l = length(uEye.xyz - vPos), px = max(fwidth(s), fwidth(y)) + 1e-5, up = clamp(y * 5.0, -1.0, 1.0), fin = body ? 0.0 : 1.0;
    vec3 col = vec3(0.5), glow = vec3(0); float mirror = 0.12, wet = 0.35, thin = body ? 0.0 : 0.45, rays = 0.3;
    vec4 no = texture(uNoise, vec2(s, y) * 1.1 + vChance * 3.0);

    if (uLook == 0) {          // blue-green chromis
        col = mix(vec3(0.12, 0.50, 0.42), vec3(0.03, 0.30, 0.50), smoothstep(-0.05, 0.16, y)); col = mix(col, vec3(0.50, 0.72, 0.60), smoothstep(-0.04, -0.17, y)); mirror = 0.38;
    } else if (uLook == 1) {   // anthias
        col = mix(vec3(0.95, 0.20, 0.045), vec3(0.95, 0.36, 0.30), smoothstep(0.02, -0.14, y)); col = mix(col, vec3(0.55, 0.12, 0.55), band(y + s * 0.18, 0.005, 0.010, 0.012) * step(s, 0.32) * (1.0 - fin));
        col = mix(col, vec3(0.75, 0.10, 0.45), fin * smoothstep(0.5, 1.0, edge)); mirror = 0.15;
    } else if (uLook == 2) {   // clownfish
        float a = s + y * y * 1.6 - 0.02, b = s - 0.35 * bell(y, 0.02, 0.05) * 0.16, w = max(band(a, 0.255, 0.036, px), max(band(b, 0.555, 0.045, px) , band(s, 0.915, 0.026, px)));
        float k = max(band(a, 0.255, 0.050, px), max(band(b, 0.555, 0.060, px), band(s, 0.915, 0.040, px)));
        col = mix(vec3(0.95, 0.17, 0.008), vec3(0.98, 0.33, 0.03), smoothstep(0.05, -0.15, y)); k *= 1.0 - 0.75 * fin; w *= 1.0 - 0.9 * fin * step(0.15, edge); col = mix(col, vec3(0.012), k); col = mix(col, vec3(0.88, 0.90, 0.92), w);
        col = mix(col, vec3(0.012), fin * smoothstep(0.78, 0.9, edge)); mirror = 0.05; thin *= 0.6;
    } else if (uLook == 3) {   // blue tang
        col = mix(vec3(0.010, 0.085, 0.62), vec3(0.025, 0.16, 0.75), smoothstep(0.1, -0.15, y));
        float top = smoothstep(-0.005, 0.02, y - 0.085 + 0.05 * smoothstep(0.55, 0.95, s)) * smoothstep(0.10, 0.16, s), hook = bell(s, 0.56, 0.20) * smoothstep(-0.085, -0.06, y) * smoothstep(0.12, 0.1, y), isle = 1.0 - smoothstep(0.95, 1.15, length(vec2((s - 0.50) / 0.20, (y - 0.035) / 0.055)));
        float ink = clamp(top + smoothstep(0.35, 0.5, hook), 0.0, 1.0) * (1.0 - isle); col = mix(col, vec3(0.006, 0.008, 0.02), ink * (1.0 - fin));
        if (s > 0.94) { float t = smoothstep(0.0, 0.02, 0.9 * (s - 0.95) + 0.035 - abs(y) * 0.62); col = mix(vec3(0.008, 0.012, 0.05), vec3(0.98, 0.62, 0.01), t); }
        col = mix(col, vec3(0.006, 0.01, 0.04), fin * smoothstep(0.72, 0.9, edge) * step(s, 0.94)); mirror = 0.10;
    } else if (uLook == 4) {   // yellow tang
        col = mix(vec3(0.98, 0.58, 0.008), vec3(1.0, 0.72, 0.05), no.r); col = mix(col, vec3(0.95), band(s, 0.955, 0.02, 0.004) * band(y, 0.0, 0.008, 0.004) * (1.0 - fin)); mirror = 0.06;
    } else if (uLook == 5) {   // butterflyfish
        col = mix(vec3(0.90, 0.90, 0.86), vec3(0.98, 0.58, 0.01), smoothstep(0.42, 0.78, s + y * 0.9)); float q = s * 0.8 + abs(y - 0.03) * 0.9; col = mix(col, vec3(0.25, 0.22, 0.20), 0.55 * (1.0 - fin) * smoothstep(0.25, 0.3, s) * smoothstep(0.72, 0.66, s) * smoothstep(0.55, 0.85, sin(q * 95.0)));
        col = mix(col, vec3(0.008), band(s - y * 0.12, 0.175, 0.032, px)); col = mix(col, vec3(0.008), smoothstep(0.052, 0.045, length(vec2(s - 0.80, y - 0.20)))); col = mix(col, vec3(0.01), band(s, 1.10, 0.012, px) * fin); mirror = 0.06;
    } else if (uLook == 6) {   // emperor angelfish
        float q = y - (s - 0.35) * 0.20, line = smoothstep(0.1, 0.55, sin(q * 190.0)); col = mix(vec3(0.015, 0.035, 0.30), vec3(0.98, 0.62, 0.02), line * smoothstep(0.30, 0.36, s + y * 0.25));
        float cheek = smoothstep(0.34, 0.30, s + y * 0.25); col = mix(col, vec3(0.20, 0.34, 0.62), cheek * smoothstep(0.02, -0.1, y)); col = mix(col, vec3(0.85, 0.82, 0.62), smoothstep(0.10, 0.06, s));
        float mask = band(s - 0.10 * y, 0.165, 0.045, px) * smoothstep(-0.06, -0.03, y); col = mix(col, vec3(0.04, 0.30, 0.85), band(s - 0.10 * y, 0.165, 0.058, px) * smoothstep(-0.075, -0.05, y)); col = mix(col, vec3(0.006, 0.008, 0.02), mask);
        col = mix(col, vec3(0.008, 0.012, 0.06), band(s + 0.5 * y, 0.325, 0.03, 0.012) * smoothstep(0.10, 0.0, y)); if (s > 0.955) col = vec3(0.98, 0.50, 0.01); mirror = 0.08;
    } else if (uLook == 7) {   // moorish idol
        col = mix(vec3(0.90, 0.90, 0.84), vec3(0.98, 0.70, 0.04), smoothstep(0.42, 0.66, s)); col = mix(col, vec3(0.008), band(s + y * 0.05, 0.225, 0.075, px)); col = mix(col, vec3(0.008), band(s - y * 0.1, 0.745, 0.085, px)); col = mix(col, vec3(0.9), band(s, 0.845, 0.006, px) * (1.0 - fin));
        if (s > 0.95) col = mix(vec3(0.008), vec3(0.9), smoothstep(0.85, 0.95, edge) * fin); col = mix(col, vec3(0.95, 0.30, 0.02), bell(s, 0.06, 0.025) * smoothstep(0.0, 0.03, y) * (1.0 - fin)); if (fin > 0.5 && y > 0.5) col = vec3(0.92); mirror = 0.06;
    } else if (uLook == 8) {   // parrotfish
        col = mix(vec3(0.02, 0.42, 0.42), vec3(0.05, 0.30, 0.62), smoothstep(-0.12, 0.15, y)); col = mix(col, vec3(0.80, 0.25, 0.42), 0.55 * bell(y, -0.02, 0.07) * (1.0 - fin));
        float face = smoothstep(0.27, 0.22, s); float m = smoothstep(0.35, 0.6, sin(y * 75.0 + sin(s * 26.0) * 1.6)); col = mix(col, mix(vec3(0.04, 0.45, 0.50), vec3(0.95, 0.35, 0.30), m), face * 0.85); col = mix(col, vec3(0.85, 0.82, 0.72), smoothstep(0.028, 0.02, s));
        col = mix(col, vec3(0.95, 0.35, 0.40), fin * band(edge, 0.55, 0.16, 0.06)); mirror = 0.14;
    } else if (uLook == 9) {   // silver shoal
        col = mix(vec3(0.55, 0.60, 0.62), vec3(0.03, 0.12, 0.16), smoothstep(0.035, 0.075, y)); col = mix(col, vec3(0.75, 0.60, 0.15), band(y, 0.035, 0.007, 0.006) * (1.0 - fin) * 0.6); mirror = mix(0.85, 0.15, smoothstep(0.045, 0.08, y)) * (1.0 - fin); wet = 1.0;
    } else if (uLook == 10) {  // reef shark
        float e = smoothstep(-0.022, 0.006, y - 0.012 * sin(s * 11.0)); col = mix(vec3(0.62, 0.64, 0.62), vec3(0.17, 0.18, 0.18), e) * (0.85 + 0.3 * no.r); if (!body) { col = vec3(0.19, 0.20, 0.20); col = mix(col, vec3(0.012), smoothstep(0.66, 0.80, edge)); } thin = 0.0; mirror = 0.04;
        float slit = body ? max(max(band(s, 0.215, 0.0018, px), band(s, 0.229, 0.0018, px)), max(band(s, 0.243, 0.0018, px), max(band(s, 0.257, 0.0018, px), band(s, 0.271, 0.0018, px)))) * band(y, 0.0, 0.026, 0.006) : 0.0; col *= 1.0 - 0.8 * slit; col *= 1.0 - 0.75 * band(y + 0.024 + s * 0.06, 0.0, 0.0022, px) * step(0.03, s) * step(s, 0.10);
    } else if (uLook == 11) {  // humpback
        float e = smoothstep(-0.075, -0.02, y + 0.02 * no.r); col = mix(vec3(0.42, 0.45, 0.47), vec3(0.035, 0.05, 0.07), e); float g = smoothstep(0.2, 0.9, sin(y * 520.0)) * smoothstep(0.0, -0.03, y) * smoothstep(0.52, 0.42, s); col *= 1.0 - 0.6 * g; if (!body) col = mix(vec3(0.05, 0.065, 0.08), vec3(0.5), smoothstep(0.55, 0.75, no.r + edge * 0.15) * 0.8);
        col = mix(col, vec3(0.45), smoothstep(0.62, 0.72, texture(uNoise, vec2(s, y) * 9.0).r) * smoothstep(0.16, 0.02, s) * 0.5); thin = 0.0; mirror = 0.03; col *= 1.0 - 0.7 * band(y - 0.01 + s * 0.10, 0.0, 0.0016, px) * step(s, 0.20) * (1.0 - fin);
    } else if (uLook == 12) {  // lanternfish
        col = mix(vec3(0.10, 0.14, 0.16), vec3(0.015, 0.03, 0.045), smoothstep(-0.05, 0.05, y)); mirror = 0.45; float c = abs(fract(s * 13.0) - 0.5) / 13.0, o = smoothstep(0.010, 0.004, length(vec2(c, y + 0.072 - 0.03 * smoothstep(0.55, 1.0, s)))) + smoothstep(0.009, 0.003, length(vec2(abs(fract(s * 6.0) - 0.5) / 6.0, y + 0.03)));
        glow = vec3(0.15, 0.95, 0.90) * o * (1.0 - fin) * step(0.2, s) * (0.25 + 3.5 * uMood.x) * (0.7 + 0.3 * sin(uEye.w * 1.3 + s * 7.0 + vChance * 9.0));
    } else if (uLook == 13) {  // for the cat: yellow and white, nothing else here looks like it
        col = mix(vec3(1.0, 0.56, 0.0), vec3(1.0, 0.93, 0.62), smoothstep(0.02, -0.08, y)); glow = col * (0.10 + 0.25 * uMood.x); mirror = 0.1;
    } else if (uLook == 14) {  // coral grouper
        col = mix(vec3(0.75, 0.075, 0.02), vec3(0.88, 0.26, 0.10), smoothstep(0.04, -0.14, y)); vec2 g = vec2(s * 21.0, y * 21.0); g.x += 0.5 * mod(floor(g.y), 2.0); vec2 c = fract(g) - 0.5 + 0.22 * vec2(sin(floor(g.x) * 7.0 + floor(g.y) * 3.0), cos(floor(g.x) * 5.0)); float d = length(c);
        col = mix(col, vec3(0.05, 0.04, 0.10), smoothstep(0.24, 0.19, d)); col = mix(col, vec3(0.12, 0.45, 0.95), smoothstep(0.17, 0.12, d)); mirror = 0.06;
    } else if (uLook == 20) {  // sea turtle
        thin = 0.0; mirror = 0.05; float e;
        if (part < 0.5) {      // shell: plates with seams and rays of colour
            vec2 q = vFree * vec2(3.2, 3.2); q.x += 0.5 * mod(floor(q.y + 0.5), 2.0); vec2 c = fract(q) - 0.5; e = max(abs(c.x), abs(c.y) * 0.9 + abs(c.x) * 0.3); float ray = 0.5 + 0.5 * sin(atan(c.y, c.x) * 9.0 + no.r * 5.0);
            col = mix(vec3(0.10, 0.045, 0.015), vec3(0.46, 0.25, 0.06), ray * smoothstep(0.0, 0.5, length(c)) * 0.9); col = mix(col, vec3(0.55, 0.45, 0.22), smoothstep(0.43, 0.49, e) * 0.8); if (vOwnNor.y < -0.2) col = vec3(0.62, 0.55, 0.34); wet = 0.8;
        } else { vec4 k = texture(uNoise, vFree * vec2(0.35, 0.55) + part * 0.3); e = smoothstep(0.22, 0.42, k.a); col = mix(vec3(0.60, 0.55, 0.36), vec3(0.11, 0.085, 0.045), e); }
        if (part > 0.5 && part < 1.5 && length(vec2(s - 0.915, y - 0.045)) < 0.014) { col = vec3(0.004); wet = 1.5; }
    } else if (uLook == 21) {  // a record
        float d = length(vFree), a = atan(vFree.y, vFree.x) + vPhase * 0.6; thin = 0.0; col = vec3(0.010, 0.010, 0.012); float groove = 0.5 + 0.5 * sin(d * 520.0); vec3 t = normalize(vec3(-sin(a), 0, cos(a)));
        float fan_ = pow(abs(cos(a * 1.0 - 0.6)), 24.0) + pow(abs(cos(a + 0.9)), 40.0) * 0.7; vec3 rain = 0.5 + 0.5 * cos(6.28 * (d * 2.4 + vec3(0, 0.33, 0.67)) + dot(view, n) * 9.0);
        if (d < 0.33) { col = mix(vec3(0.80, 0.16, 0.05), vec3(0.95, 0.75, 0.35), smoothstep(0.02, 0.0, abs(d - 0.27) - 0.008)); if (d > 0.10 && d < 0.24 && abs(fract(vFree.y * 16.0) - 0.5) < 0.16 && abs(vFree.x) < 0.17) col = vec3(0.08); if (d < 0.035) col = vec3(0.01); wet = 0.3; }
        else if (d < 0.96) { glow = (rain * 0.5 + 0.35) * fan_ * (0.30 + 0.25 * groove) * sunAt(vPos) * 0.28; wet = 0.8; if (abs(d - 0.52) < 0.006 || abs(d - 0.74) < 0.006) { glow *= 0.1; } }
    } else if (uLook == 22) {  // crab
        col = mix(vec3(0.62, 0.085, 0.025), vec3(0.85, 0.28, 0.08), no.r + 0.3 * (1.0 - edge) * step(0.5, part)); col *= 0.6 + 0.8 * texture(uNoise, vFree * 1.3).g; thin = 0.0; wet = 0.8; if (part > 3.5) { col = vec3(0.006); wet = 2.0; } if (vOwnNor.y < -0.5) col = vec3(0.75, 0.55, 0.4);
    } else if (uLook == 23) {  // garden eel
        float d = smoothstep(0.32, 0.42, texture(uNoise, vec2(s * 2.2 + vChance, vFree.x * 0.3)).g); col = mix(vec3(0.03, 0.025, 0.02), vec3(0.78, 0.72, 0.55), d); thin = 0.0;
    }

    if (body && uScales > 0.0) {
        // rows of scales like tiles, each tilted a little differently so that single ones flash
        vec2 q = vec2(s, y) * uScales; q.y *= 1.25; q.x += 0.5 * mod(floor(q.y), 2.0); float arc = fract(q.y) - 0.5; q.x += arc * arc * 1.7; vec2 c = fract(q) - 0.5; float fine = smoothstep(0.55, 0.12, px * uScales) * smoothstep(0.16, 0.26, s), d = length(c * vec2(1.0, 0.9) + vec2(0.18, 0)), h = fract(sin(dot(floor(q), vec2(12.99, 78.23))) * 43758.5);
        col *= 1.0 - fine * (0.30 * smoothstep(0.22, 0.5, c.x) - 0.10 * smoothstep(0.0, -0.45, c.x)); col *= 1.0 + fine * 0.16 * (h - 0.5); vec3 f = normalize(dFdx(vPos) * 0.0 + n); n = normalize(f + fine * (vec3(h - 0.5, c.y * 0.5, c.x * 0.4)) * 0.16);
        // gill cover and the line along the flank
        float gill = s - 0.262 + y * y * 1.9; col *= 1.0 - 0.5 * band(gill, 0.0, 0.004, px + 0.003) * smoothstep(0.16, 0.10, abs(y)); col *= 1.0 - 0.45 * band(y + 0.02 - 0.35 * s, 0.0, 0.0, 0.006 + px) * smoothstep(0.055, 0.03, s);
    }
    if (body && uLook < 20 && uLook != 10 && uLook != 11) { float m = y + 0.006 + s * 0.16; col *= 1.0 - 0.72 * band(m, 0.0, 0.0008, 0.0022 + px) * smoothstep(0.062, 0.045, s); }
    float a = 1.0;
    if (!body && !eye && uLook < 20 && uLook != 10 && uLook != 11) {
        float r = abs(fract(vFree.x * (s > 0.95 ? 15.0 : 13.0)) - 0.5) * 2.0, k = smoothstep(0.0, 0.35, fwidth(vFree.x) * 13.0); col *= mix(0.72 + 0.5 * smoothstep(0.25, 0.75, r), 1.0, k);
        a = mix(1.0, 0.72, edge) * smoothstep(1.0, 0.94, edge + 0.07 * r * (1.0 - k)); mirror = 0.0; wet = 0.05;
    }
    if (eye && uLook != 20 && uLook != 22) {
        // a large dark pupil in a thin ring of metal, set flush into the head; no white
        float d = length(vFree), ring = smoothstep(0.68, 0.74, d); vec3 iris = mix(vec3(0.24, 0.17, 0.06), vec3(0.26, 0.29, 0.30), step(uLook == 9 || uLook == 0 ? 0.0 : 1.0, 0.5)); if (uLook == 3 || uLook == 6 || uLook == 14) iris = vec3(0.16, 0.085, 0.03); if (uLook == 10) iris = vec3(0.25, 0.26, 0.20);
        col = mix(vec3(0.003, 0.004, 0.006), iris * (0.55 + 0.45 * vFree.y), ring * (1.0 - smoothstep(0.86, 0.95, d))); if (d > 0.9) col = col * 0.3; wet = 0.5; mirror = 0.03; thin = 0.0; a = 1.0;
    }

    float sun = vTint.a; vec3 c = col * vTint.rgb * lightOn(vPos, n, 0.95, sun), li = sunAt(vPos) * net(vPos) * sun;
    c += col * li * thin * (0.5 + 0.5 * max(-dot(normalize(vNor), uSun.xyz) * sign(dot(vNor, view)), 0.0));
    // at night the eye gets used to the dark: the swimmers show their colours and stand out from the stone
    c += uMood.x * (uLook < 20 ? 1.0 + 0.10 * length(uEye.xyz - vPos) : 0.3) * (col * vec3(0.26, 0.30, 0.34) * (0.6 + 0.4 * n.y) + vec3(0.010, 0.020, 0.028) * pow(1.0 - max(dot(n, view), 0.0), 2.0));
    // silver is a mirror: it shows the water from the other side
    vec3 back = reflect(-view, n); float fres = 0.04 + 0.96 * pow(1.0 - max(dot(n, view), 0.0), 5.0); vec3 env = waterCol(back) * (1.0 + 1.4 * smoothstep(0.2, 0.9, back.y));
    vec3 shimmer = 0.75 + 0.35 * cos(6.28 * (vec3(0.0, 0.33, 0.67) + 1.4 * dot(n, view) + s * 0.8)); c = mix(c, env * mix(vec3(1), shimmer, 0.6) * (0.55 + 0.45 * sun), clamp(mirror * 0.75 + fres * 0.35 * wet, 0.0, 0.9));
    vec3 hv = normalize(view + uSun.xyz); float sp = max(dot(n, hv), 0.0); c += li * wet * (0.28 * pow(sp, 30.0) + 0.9 * mirror * pow(sp, 12.0)); if (eye) c += (sunAt(vPos) * 0.35 + uAmbUp.rgb * 0.5) * smoothstep(0.17, 0.08, length(vFree - vec2(-0.22, 0.34)));
    oCol = vec4(throughWater(c + glow, vPos), a);
}
