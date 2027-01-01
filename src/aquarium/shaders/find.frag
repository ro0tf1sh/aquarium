// Things people have lost: a cassette, floppy disks, a television, a tape head, a bottle.
in vec3 vPos, vNor, vCol; in vec2 vFree; flat in int vSide; out vec4 oCol;
uniform sampler2D uPrint, uScreen; uniform int uKind; uniform vec4 uTint; uniform float uReel, uPower, uCells;
vec2 coarse(vec2 u) { return uCells > 0.0 ? (floor(u * vec2(uCells, uCells * 0.66)) + 0.5) / vec2(uCells, uCells * 0.66) : u; }
void main() {
    vec3 view = normalize(uEye.xyz - vPos), n = normalize(vNor), col = vCol, glow = vec3(0); if (dot(n, view) < 0.0 && vSide != 9) n = -n; float wet = 0.4, a = 1.0; vec2 u = coarse(vFree);
    if (vSide < 2) {
        if (uKind == 0) for (int s = -1; s <= 1; s += 2) { vec2 c = vec2(0.5 + float(s) * 0.1914, 0.52), d = (u - c) * vec2(1.58, 1.0); if (length(d) < 0.082) { float q = uReel, cs = cos(q), sn = sin(q); u = c + mat2(cs, sn, -sn, cs) * d / vec2(1.58, 1.0); } }
        vec4 t = uCells > 0.0 ? textureLod(uPrint, u, 0.0) : texture(uPrint, u); if (t.a < 0.5) discard; col = pow(t.rgb, vec3(2.2)); if (uKind == 2) { col *= min(min(t.r, t.g), t.b) > 0.985 ? uTint.rgb : vec3(1); } if (uKind == 1 && vSide == 1) col = vec3(0.03);
    } else if (vSide < 6) { col = uKind == 0 ? vec3(0.018, 0.021, 0.026) : uKind == 2 ? uTint.rgb * 0.8 : vec3(0.13, 0.055, 0.02) * (0.6 + 0.8 * texture(uNoise, vFree * vec2(0.1, 1.5)).r); }
    else if (vSide == 7) {
        float line = uCells > 0.0 ? 1.0 : 0.82 + 0.18 * sin(vFree.y * 480.0 * 3.14159); vec3 t = pow(texture(uScreen, u).rgb, vec3(1.8)); vec2 q = abs(vFree * 2.0 - 1.0); float corner = smoothstep(1.0, 0.94, pow(pow(q.x, 9.0) + pow(q.y, 9.0), 1.0 / 9.0));
        col = vec3(0.012, 0.016, 0.016); glow = (t * line * 2.0 + vec3(0.010, 0.022, 0.028)) * uPower * corner; wet = 1.6;
    } else if (vSide == 8) { col = vec3(0.30, 0.32, 0.35); wet = 2.0; if (abs(vFree.x - 0.5) < 0.012) col = vec3(0.01); }
    // what lay in the sea long enough carries a little green
    if (vSide < 7) { float g = smoothstep(0.58, 0.75, texture(uNoise, vPos.xy * 0.9 + 0.3).r); col = mix(col, vec3(0.10, 0.14, 0.05), g * 0.35 * max(n.y * 0.5 + 0.5, 0.2)); }
    vec3 c = col * lightOn(vPos, n, 0.85, uTint.a), back = reflect(-view, n); float f = 0.04 + 0.96 * pow(1.0 - max(dot(n, view), 0.0), 5.0);
    c += waterCol(back) * (vSide == 8 ? 0.75 : f * wet); c += sunAt(vPos) * net(vPos) * uTint.a * 0.35 * wet * pow(max(dot(n, normalize(view + uSun.xyz)), 0.0), 45.0);
    if (vSide == 9) { a = 0.16 + 0.75 * f; c = vec3(0.05, 0.22, 0.13) * lightOn(vPos, n, 1.0, 1.0) + waterCol(back) * (0.25 + f); }
    oCol = vec4(throughWater(c, vPos) + glow * exp(-uFade.rgb * length(uEye.xyz - vPos)), a);
}
