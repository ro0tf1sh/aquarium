// The surface of the water on a square that repeats: height and slope, from waves running in many directions.
in vec2 vAt; out vec4 oCol; uniform float uTime;
void main() {
    vec2 k[14] = vec2[](vec2(1, 0), vec2(0, 1), vec2(1, 1), vec2(-1, 2), vec2(2, 1), vec2(2, -2), vec2(-3, 1), vec2(1, 3), vec2(3, 2), vec2(-2, 4), vec2(4, -1), vec2(4, 3), vec2(-5, 2), vec2(3, -5));
    float h = 0.0; vec2 g = vec2(0);
    for (int i = 0; i < 14; i++) { float l = length(k[i]), a = 1.0 / pow(l, 1.35), ph = 6.2831853 * dot(k[i], vAt) + uTime * 1.05 * sqrt(l) * (i % 2 == 0 ? 1.0 : -1.0) + float(i * i) * 1.7; h += a * sin(ph); g += a * k[i] * cos(ph); }
    oCol = vec4(h, g, 0);
}
