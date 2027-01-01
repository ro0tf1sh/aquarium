// Prepared once: four kinds of irregularity that join up at the edges.
in vec2 vAt; out vec4 oCol;
uint mixUp(uvec2 v) { uint h = v.x * 0x8da6b343u ^ v.y * 0xd8163841u; h = (h ^ (h >> 15)) * 0x2c1b3c6du; h = (h ^ (h >> 12)) * 0x297a2d39u; return h ^ (h >> 15); }
float rnd(ivec2 p, int per, int s) { p = ivec2((p.x % per + per) % per, (p.y % per + per) % per); return float(mixUp(uvec2(p + s * 131)) & 0xffffffu) / 16777215.0; }
float smoothN(vec2 p, int per, int s) { ivec2 i = ivec2(floor(p)); vec2 f = fract(p); f = f * f * f * (f * (f * 6.0 - 15.0) + 10.0);
    return mix(mix(rnd(i, per, s), rnd(i + ivec2(1, 0), per, s), f.x), mix(rnd(i + ivec2(0, 1), per, s), rnd(i + ivec2(1, 1), per, s), f.x), f.y); }
float layers(vec2 u, int per, int s) { float a = 0.5, v = 0.0; for (int i = 0; i < 6; i++) { v += a * smoothN(u * float(per), per, s + i); per *= 2; a *= 0.5; } return v; }
vec2 cells(vec2 u, int per, int s) { vec2 p = u * float(per); ivec2 i = ivec2(floor(p)); vec2 best = vec2(9);
    for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) { ivec2 c = i + ivec2(x, y); vec2 q = vec2(c) + 0.15 + 0.7 * vec2(rnd(c, per, s), rnd(c, per, s + 7)) - p; float d = length(q); if (d < best.x) best = vec2(d, best.x); else if (d < best.y) best.y = d; }
    return best; }
void main() {
    vec2 w = vec2(layers(vAt, 5, 11), layers(vAt, 5, 23)) - 0.5;
    float groove = abs(smoothN((vAt + w * 0.10) * 22.0, 22, 41) - 0.5) * 2.0;
    vec2 c = cells(vAt, 30, 3), k = cells(vAt + w * 0.06, 9, 5);
    oCol = vec4(layers(vAt, 6, 1), clamp(c.x * 1.3, 0.0, 1.0), clamp(groove * 1.6, 0.0, 1.0), clamp((k.y - k.x) * 1.4, 0.0, 1.0));
}
