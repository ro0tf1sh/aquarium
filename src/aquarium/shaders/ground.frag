in vec3 vPos, vNor; in vec3 vLit; out vec4 oCol;
vec4 sides(vec3 p, vec3 w, float s) { return texture(uNoise, p.zy * s) * w.x + texture(uNoise, p.xz * s) * w.y + texture(uNoise, p.xy * s) * w.z; }
void main() {
    vec3 n = normalize(vNor), col; float l = length(vPos - uEye.xyz), open = vLit.x, sun = vLit.y, gloss = 0.0;
    if (vLit.z > 0.5) {
        vec4 a = texture(uNoise, vPos.xz * 0.11), b = texture(uNoise, vPos.xz * 1.9);
        // ripples that the water leaves, bent and broken
        float w = vPos.z * 9.5 + vPos.x * 2.2 + (a.r - 0.5) * 26.0, calm = smoothstep(0.35, 0.62, a.r), near = exp(-l * 0.05);
        float rip = pow(0.5 + 0.5 * sin(w), 1.6) * calm, slope = 1.6 * pow(0.5 + 0.5 * sin(w), 0.6) * 0.5 * cos(w) * calm * 0.020;
        n = normalize(n - vec3(slope * 2.2, 0, slope * 9.5) * near); n = rough(vPos, n, vec3(0, 1, 0), 1.9, vec2(0.05, 0.004) * near);
        col = mix(vec3(0.40, 0.31, 0.20), vec3(0.56, 0.46, 0.32), a.r * 0.6 + rip * 0.4) * (0.72 + 0.5 * b.r);
        float grain = texture(uNoise, vPos.xz * 7.0).r; col *= 1.0 + (grain - 0.5) * 0.7 * exp(-l * 0.14);
        col = mix(col, vec3(0.28, 0.24, 0.17), smoothstep(0.62, 0.35, open) * 0.5);
    } else {
        vec3 w = pow(abs(n), vec3(4)); w /= w.x + w.y + w.z;
        w = max(w - 0.12, 0.0); w /= w.x + w.y + w.z; vec4 a = sides(vPos, w, 0.16), b = sides(vPos, w, 0.75), c = l < 16.0 ? mix(sides(vPos, w, 2.9), vec4(0.5), smoothstep(11.0, 16.0, l)) : vec4(0.5);
        n = rough(vPos, n, w, 0.75, vec2(0.34, -0.02)); if (l < 16.0) n = rough(vPos, n, w, 2.9, vec2(0.075, -0.012) * exp(-l * 0.05) * smoothstep(16.0, 11.0, l));
        col = mix(vec3(0.15, 0.125, 0.10), vec3(0.34, 0.27, 0.21), b.r * 1.3 - 0.1);
        // what covers the stone: violet crust, turf on top, sponge in the shade, pale dust where sand settles
        col = mix(col, vec3(0.40, 0.14, 0.27), smoothstep(0.50, 0.64, a.r + (b.r - 0.5) * 0.45) * 0.8);
        col = mix(col, vec3(0.19, 0.25, 0.07), smoothstep(0.52, 0.66, 1.0 - a.r + (c.r - 0.5) * 0.35) * smoothstep(0.1, 0.7, n.y) * 0.85);
        col = mix(col, vec3(0.62, 0.20, 0.045), smoothstep(0.60, 0.72, a.a + (b.r - 0.5) * 0.5) * smoothstep(0.5, -0.1, vNor.y) * 0.8);
        col = mix(col, vec3(0.52, 0.46, 0.35), smoothstep(0.75, 0.98, n.y) * smoothstep(0.4, 0.6, b.r) * 0.45);
        col *= 0.55 + 0.9 * c.r; open *= 0.55 + 0.75 * b.r;
    }
    vec3 c = col * lightOn(vPos, n, open, sun);
    // a little life in the stone at night
    oCol = vec4(throughWater(c, vPos), 1);
}
