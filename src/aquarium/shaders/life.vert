// Everything that swims. The body is one shape; its bending is worked out here.
layout(location = 0) in vec3 aPos; layout(location = 1) in vec3 aNor; layout(location = 2) in vec4 aCol; layout(location = 3) in vec2 aFree;
layout(location = 4) in vec4 iPos;    // place, length
layout(location = 5) in vec4 iDir;    // where it looks, phase of the beat
layout(location = 6) in vec4 iMove;   // bend of the body, roll, strength of the beat, chance
layout(location = 7) in vec4 iTint;   // shade of its own, sunlight
uniform int uMode;                    // 0 fish, 1 whale, 2 turtle, 3 disc that flies like a ray, 4 crab, 5 eel in the sand
uniform float uSupple;
out vec3 vPos, vNor, vOwnNor; out vec4 vBody; out vec2 vFree; flat out vec4 vTint; flat out float vChance, vPhase;
void main() {
    vec3 p = aPos, n = aNor; float s = aCol.x, ph = iDir.w, part = aCol.z, amp = iMove.z * uSupple;
    if (uMode == 0) {
        float a = amp * (0.012 - 0.03 * s + 0.115 * s * s), w = sin(ph - s * 5.4), b = s - 0.33;
        float z = a * w + iMove.x * b * abs(b), slope = amp * (-0.03 + 0.23 * s) * w - 5.4 * a * cos(ph - s * 5.4) + 2.0 * iMove.x * abs(b);
        if (part > 1.5 && part < 2.5) { float row = sin(ph * 0.55 + iMove.w * 6.0 + aCol.w * 0.8) * 0.5 + 0.5; p.z += aCol.w * aFree.y * (0.01 + 0.13 * row) ; p.x += aFree.y * aFree.y * 0.04 * row; }
        if (part > 0.5 && part < 1.5) z += amp * aFree.y * aFree.y * 0.018 * sin(ph * 1.3 - s * 9.0 + aFree.x * 3.0);
        p.z += z; p.x += slope * p.z * 0.25; n.x += slope * n.z;
    } else if (uMode == 1) {
        float a = amp * (0.012 + 0.10 * s * s), w = sin(ph - s * 2.6); p.y += a * w; n.x += (amp * 0.20 * s * w - 2.6 * a * cos(ph - s * 2.6)) * n.y; p.z += iMove.x * (s - 0.33) * abs(s - 0.33) * 0.5;
        if (part > 1.5 && part < 2.5) p.y += sin(ph * 0.5 + 1.0) * aFree.y * aFree.y * 0.07;
    } else if (uMode == 2) {
        // front flippers fly like wings, tips later than roots; the hind ones only steer
        if (part > 1.5) { float w = aFree.y, k = part > 2.5 ? 0.25 : 1.0, up = sin(ph - w * 0.9); p.y += k * up * w * 0.52; p.x += k * cos(ph - w * 0.9) * w * 0.16; n.x += k * cos(ph - w) * 0.5; }
        p.y += 0.02 * sin(ph + 2.4);
    } else if (uMode == 3) {
        float d = abs(p.z), w = sin(ph - d * 3.6); p.y += w * d * d * 0.38; n.z -= sign(p.z) * d * w * 0.76;
    } else if (uMode == 4) {
        if (part > 1.5) { float l = aFree.x, w = aFree.y; p.y += amp * max(sin(ph + l * 2.1), 0.0) * w * 0.25; p.z += amp * cos(ph + l * 2.1) * w * 0.14; }
        if (part > 2.5) { p.y += iMove.x * aFree.y * 0.75; }
    } else {
        float w = aPos.y; p.x += sin(ph + w * 2.5 + iMove.w * 6.0) * w * w * 0.16 + w * w * 0.25; p.z += cos(ph * 0.7 + w * 2.0 + iMove.w * 9.0) * w * w * 0.10;
    }
    vec3 f = iDir.xyz, r = normalize(cross(f, vec3(0, 1, 0))), u = cross(r, f); float cr = cos(iMove.y), sr = sin(iMove.y); vec3 r2 = r * cr + u * sr, u2 = u * cr - r * sr;
    vOwnNor = aNor; vPos = iPos.xyz + (f * p.x + u2 * p.y + r2 * p.z) * iPos.w; vNor = f * n.x + u2 * n.y + r2 * n.z;
    vBody = vec4(s, aCol.y, part, aCol.w); vFree = aFree; vTint = iTint; vChance = iMove.w; vPhase = ph; gl_Position = uView * vec4(vPos, 1);
}
