in vec3 vPos, vNor; in vec4 vBody; in vec2 vFree; flat in vec4 vTint; flat in float vPhase, vChance; out vec4 oCol;
void main() {
    vec3 v = normalize(uEye.xyz - vPos), n = normalize(vNor); float u = vBody.x, a = vBody.y, part = vBody.z, f = pow(1.0 - abs(dot(n, v)), 2.2), alpha, lit; vec3 col = vTint.rgb, pale = mix(col, vec3(1), 0.55), light = (lightOn(vPos, vec3(0, 1, 0), 1.0, 0.9) - lamps(vPos, vec3(0, 1, 0)) * 0.75) * 0.55 + uAmbUp.rgb * 0.4, glow;
    if (part < 0.5) {
        // clear jelly: seen edge-on it is thick, seen from the front almost nothing. Canals run to the rim, four rings lie in the middle
        float canal = pow(0.5 + 0.5 * cos(a * 16.0), 14.0) * smoothstep(0.35, 0.95, u), rim = smoothstep(0.90, 0.99, u); vec2 q = vec2(cos(a), sin(a)) * u; float ring = 1e3; for (int i = 0; i < 4; i++) { float w = float(i) * 1.5708 + 0.4; ring = min(ring, abs(length((q - 0.26 * vec2(cos(w), sin(w)))) - 0.135)); }
        ring = smoothstep(0.055, 0.02, ring); alpha = 0.07 + 0.62 * f + 0.16 * canal + 0.34 * rim + 0.45 * ring; lit = 0.35 + 0.9 * f + 0.6 * rim + 1.1 * ring + 0.35 * canal; glow = mix(col, pale, 0.3) * lit;
    } else if (part < 1.5) { alpha = 0.55 * (1.0 - u) * smoothstep(1.0, 0.3, abs(vFree.y)); glow = pale * 0.9; }
    else { alpha = (0.30 + 0.35 * abs(vFree.y)) * (1.0 - u * u); glow = pale * (0.45 + 0.5 * abs(vFree.y)); }
    alpha = clamp(alpha, 0.0, 0.95); float l = length(uEye.xyz - vPos); vec3 t = exp(-uFade.rgb * l);
    vec3 c = throughWater(pale * light, vPos) * alpha + glow * vTint.a * alpha * t; c += sunAt(vPos) * net(vPos) * 0.35 * pow(max(dot(n, normalize(v + uSun.xyz)), 0.0), 50.0) * t * (1.0 - step(0.5, part));
    oCol = vec4(c, alpha * 0.8);
}
