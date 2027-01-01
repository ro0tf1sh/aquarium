// Shafts of light: walks along the line of sight and adds up what the waves let through. With music they are a little stronger and breathe with the beat.
in vec2 vAt; out vec4 oCol; uniform sampler2D uDepth; uniform vec2 uRange;
void main() {
    float z = texture(uDepth, vAt).r * 2.0 - 1.0, far = 2.0 * uRange.x * uRange.y / (uRange.y + uRange.x - z * (uRange.y - uRange.x));
    vec2 s = vAt * 2.0 - 1.0; vec3 d = uAhead.xyz + uRight.xyz * s.x * uRight.w + uUp.xyz * s.y * uUp.w; float k = length(d); d /= k;
    float end = min(far * k, 30.0), sum = 0.0, jit = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715)))); const int N = 18;
    for (int i = 0; i < N; i++) {
        float u = (float(i) + jit) / float(N), l = 1.0 + (end - 1.0) * u; if (end < 1.0) break; vec3 p = uEye.xyz + d * l; if (p.y > uFade.w) break;
        vec2 q = p.xz + uSun.xz / uSun.y * (uFade.w - p.y);
        float w = textureLod(uNet, q / (TILE * 2.2), 1.2).r * 0.6 + textureLod(uNet, mat2(0.8, 0.6, -0.6, 0.8) * q / (TILE * 1.4), 2.0).r * 0.4;
        w = max(w - 0.80, 0.0); sum += w * w * exp(-(uFade.w - p.y) * 0.20) * exp(-l * 0.045);
    }
    oCol = vec4(sum * (end - 1.0) / float(N) * 0.019 * (1.0 + 0.22 * uMood.y + 0.40 * uMood.z) * uSunCol.rgb * mix(uHigh.rgb * 3.0, vec3(1), 0.35), 1);
}
