in vec3 vPos, vNor, vOwn, vOwnNor, vCol; in vec4 vLit; flat in int vKind; flat in vec4 vTurn; in float vChance; out vec4 oCol;
vec3 turnBack(vec3 v) { return turn(vTurn, v); }
void main() {
    vec3 view = normalize(uEye.xyz - vPos), n = normalize(vNor), col = vCol, glow = vec3(0); if (dot(n, view) < 0.0) n = -n;
    vec3 an = abs(vOwnNor); vec2 q = an.y > an.x && an.y > an.z ? vOwn.xz : an.x > an.z ? vOwn.zy : vOwn.xy; q += vChance * 7.0;
    vec3 w = an.y > an.x && an.y > an.z ? vec3(0, 1, 0) : an.x > an.z ? vec3(1, 0, 0) : vec3(0, 0, 1), own = vOwn + (w.y > 0.5 ? vec3(7, 0, 7) : w.x > 0.5 ? vec3(0, 7, 7) : vec3(7, 7, 0)) * vChance, on = normalize(vOwnNor);
    #define ROUGH(scale, lumps, cells) n = normalize(n + turnBack(rough(own, on, w, scale, vec2(lumps, cells) * near) - on))
    float open = vLit.x, sun = vLit.y, tip = vLit.z, through = 0.0, shine = 0.0, l = length(uEye.xyz - vPos), near = exp(-l * 0.06);
    if (vKind == 0) {            // stony coral: small cups, pale growing tips
        vec4 a = texture(uNoise, q * 1.6); ROUGH(1.6, 0.0, 0.022); col *= 0.78 + 0.40 * smoothstep(0.1, 0.55, a.g);
        col = mix(col, col * 0.4 + vec3(0.62, 0.60, 0.68), tip * 0.75); glow = col * (0.25 + tip * 1.1);
    } else if (vKind == 1) {     // brain coral
        vec4 a = texture(uNoise, q * 0.9); float g = smoothstep(0.08, 0.55, a.b); ROUGH(0.9, 0.05, 0.0); col = mix(col * vec3(0.30, 0.42, 0.28), col * 1.25, g); glow = col * vec3(0.3, 1.2, 0.5) * (1.0 - g);
    } else if (vKind == 2) {     // sponge
        vec4 a = texture(uNoise, q * 1.3); ROUGH(1.3, 0.08, -0.014); col *= 0.65 + 0.7 * a.r; col += tip * vCol * 0.35; through = 0.25; glow = col * 0.15;
    } else if (vKind == 3) {     // grass and weed
        float v = texture(uNoise, vOwn.xy * 1.1 + vChance).r; col *= 0.7 + 0.6 * v; col = mix(col, vec3(0.45, 0.40, 0.10), tip * tip * 0.35 * v); through = 0.75; shine = 0.25;
    } else if (vKind == 4) {     // soft tentacles
        col = mix(col * 0.55, col * 1.15, vLit.w); col = mix(col, mix(vec3(0.85, 0.75, 0.55), vec3(0.75, 0.30, 0.65), step(0.5, fract(vChance * 7.0))), tip * 0.7); through = 0.6; shine = 0.2; glow = mix(vec3(0.05, 0.6, 0.35), vec3(0.55, 0.15, 0.7), step(0.5, fract(vChance * 7.0))) * (tip * 1.2 + 0.12);
    } else if (vKind == 5) {     // sea fan
        col *= 0.75 + 0.5 * texture(uNoise, q * 3.0).r; through = 0.5; glow = col * 0.2;
    } else if (vKind == 6) {     // thin plates
        vec4 a = texture(uNoise, q * 1.4); ROUGH(1.4, 0.04, 0.016); col *= 0.55 + 0.6 * a.g + 0.3 * a.r; col = mix(col, vec3(0.75, 0.70, 0.78), tip * 0.8); glow = col * (0.15 + tip); through = 0.15;
    } else if (vKind == 7) {
        vec4 a = texture(uNoise, q * 5.0); ROUGH(5.0, 0.0, 0.008); col *= 0.6 + 0.7 * a.g;
    } else {                     // giant clam: the flesh shimmers
        vec4 a = texture(uNoise, q * 2.2);
        if (tip > 0.5) { float s = smoothstep(0.25, 0.7, a.r); col = mix(vCol * 0.35, vCol * 1.9 + vec3(0.05, 0.12, 0.15), s); shine = 0.9; glow = vCol * 1.3 * s; }
        else { col = vec3(0.50, 0.45, 0.38) * (0.6 + 0.6 * a.r); ROUGH(2.2, 0.06, 0.0); }
    }
    vec3 c = col * lightOn(vPos, n, open, sun);
    // thin things let light through from behind
    c += col * sunAt(vPos) * net(vPos) * through * sun * (0.35 + 0.65 * max(dot(-view, uSun.xyz) * 0.5 + 0.5, 0.0));
    vec3 hv = normalize(view + uSun.xyz); c += sunAt(vPos) * shine * pow(max(dot(n, hv), 0.0), 40.0) * sun;
    // at night corals answer the blue light with colours of their own
    c += glow * uMood.x * (0.16 + 0.06 * uMood.y + 0.34 * uMood.z) * (0.6 + 0.4 * sin(uEye.w * 0.35 + vPos.x * 0.8 + vPos.y * 1.3));
    oCol = vec4(throughWater(c, vPos), 1);
}
