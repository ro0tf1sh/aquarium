// A jellyfish: the bell beats, and its arms and threads follow a moment later.
layout(location = 0) in vec3 aPos; layout(location = 1) in vec3 aNor; layout(location = 2) in vec4 aCol; layout(location = 3) in vec2 aFree;
layout(location = 4) in vec4 iPos; layout(location = 5) in vec4 iWay; layout(location = 6) in vec4 iTint; layout(location = 7) in vec4 iMore;
uniform int uArms; out vec3 vPos, vNor; out vec4 vBody; out vec2 vFree; flat out vec4 vTint; flat out float vPhase, vChance;
vec2 bell(float u, float ph) {
    float q = sin(ph - u * 0.9), c = 1.0 - 0.20 * q * u * u, r = sin(min(u * 1.62, 1.5708)) * c, h = 0.62 * cos(u * 1.62) * (1.0 + 0.13 * q); if (u > 0.9) r -= (u - 0.9) * (0.9 + 0.9 * q); return vec2(r, h);
}
void main() {
    float u = aCol.x, a = aCol.y, part = aCol.z, ph = iWay.z; vec3 p, n;
    if (part < 0.5) {
        vec2 b = bell(u, ph), b2 = bell(u + 0.01, ph), d = normalize(b2 - b); float lap = u > 0.85 ? 1.0 + 0.045 * (u - 0.85) / 0.15 * cos(a * 16.0) : 1.0; p = vec3(cos(a) * b.x * lap, b.y, sin(a) * b.x * lap); n = normalize(vec3(-d.y * cos(a), d.x, -d.y * sin(a)) * vec3(1, 1, 1));
        if (u < 0.01) n = vec3(0, 1, 0);
    } else {
        float l = -aPos.y; vec2 rim = bell(part < 1.5 ? 0.985 : 0.16, ph - 0.1); float r = part < 1.5 ? rim.x : 0.12 + 0.10 * u, lag = ph - u * 3.4 - 0.5, w = 0.05 + 0.20 * u;
        p = vec3(cos(a) * r, (part < 1.5 ? rim.y : 0.30) - l * (1.0 + 0.07 * sin(lag)), sin(a) * r); p.x += w * sin(uEye.w * 0.6 + u * 4.0 + aCol.w * 6.0 + iWay.w * 9.0) * l; p.z += w * cos(uEye.w * 0.5 + u * 3.3 + aCol.w * 9.0) * l; p.xz *= 1.0 - 0.10 * sin(lag) * u;
        vec3 side = normalize(vec3(-sin(a + u * 2.0), 0.0, cos(a + u * 2.0)));
        if (part < 1.5) p += normalize(cross(uAhead.xyz, vec3(0, 1, 0.01))) * aFree.y * max((uArms == 1 ? 0.016 : 0.009) * (1.1 - u), uAhead.w * 1.1 * length(iPos.xyz - uEye.xyz) / iPos.w);
        else { float wd = (uArms == 1 ? 0.24 : 0.17) * sin(3.1416 * min(1.0, u * 0.85 + 0.12)); p += side * aFree.y * wd + vec3(cos(a), 0, sin(a)) * abs(aFree.y) * 0.11 * sin(u * 34.0 + aFree.y * 2.0 + ph * 0.5); }
        n = normalize(cross(side, vec3(0, 1, 0)) + 0.3 * side * aFree.y);
    }
    p.x += iWay.x * -p.y * 1.2; p.z += iWay.y * p.y; vPos = iPos.xyz + p * iPos.w; vNor = n; vBody = aCol; vFree = aFree; vTint = iTint; vPhase = ph; vChance = iWay.w; gl_Position = uView * vec4(vPos, 1);
}
