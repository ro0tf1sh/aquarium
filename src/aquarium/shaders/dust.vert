// What floats in the water. Needs no memory: every speck finds its own way, and one that leaves on one side comes in on the other.
out vec2 vAt; out vec3 vCol;
float h(float n) { return fract(sin(n * 12.9898) * 43758.5453); }
void main() {
    int i = gl_VertexID / 6, c = gl_VertexID % 6; vec2 q = vec2(c == 1 || c == 2 || c == 4 ? 1.0 : -1.0, c == 2 || c == 4 || c == 5 ? 1.0 : -1.0); float k = float(i) + 1.0, t = uEye.w; vec3 box = vec3(15, 7.5, 13);
    vec3 p = vec3(h(k), h(k + 0.31), h(k + 0.67)) * box; p += vec3(0.055 * t + 0.25 * sin(t * 0.13 + k), -0.012 * t + 0.16 * sin(t * 0.21 + k * 1.7), 0.02 * t + 0.2 * cos(t * 0.17 + k)) * (0.6 + 0.8 * h(k + 0.9));
    vec3 o = vec3(uEye.x - 7.5, 0.3, uEye.z - 14.2); p = o + mod(p - o, box); float l = length(p - uEye.xyz), s = mix(0.0022, 0.0060, pow(h(k + 0.5), 5.0)), least = uAhead.w * l * 0.9, size = max(s, least);
    vec3 light = sunAt(p) * min(net(p), 2.5) * 0.55 + uAmbUp.rgb * 0.5 + lamps(p, normalize(uEye.xyz - p)) * 1.5;
    vCol = light * 0.5 * (s * s) / (size * size) * exp(-uFade.rgb * l) * smoothstep(1.2, 2.6, l) * smoothstep(13.5, 9.0, l); vAt = q; gl_Position = uView * vec4(p + (uRight.xyz * q.x + uUp.xyz * q.y) * size * 2.0, 1);
}
